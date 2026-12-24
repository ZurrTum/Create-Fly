package com.zurrtum.create.content.logistics.box;

import java.util.function.BooleanSupplier;
import net.minecraft.world.item.component.TypedEntityData;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllEntityTypes;
import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.Create;
import com.zurrtum.create.catnip.math.AngleHelper;
import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.content.logistics.chute.ChuteBlock;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import com.zurrtum.create.infrastructure.packet.s2c.PackageDestroyPacket;
import com.zurrtum.create.infrastructure.packet.s2c.PackageSpawnPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.List;

public class PackageEntity extends LivingEntity {

    private @Nullable Entity originalEntity;
    public ItemStack box;

    public int insertionDelay;

    public Vec3 vec2 = Vec3.ZERO, vec3 = Vec3.ZERO;

    public WeakReference<@Nullable Player> tossedBy = new WeakReference<>(null);

    public PackageEntity(EntityType<? extends PackageEntity> entityTypeIn, Level worldIn) {
        super(entityTypeIn, worldIn);
        box = ItemStack.EMPTY;
        setYRot(random.nextFloat() * 360.0F);
        setYHeadRot(getYRot());
        yRotO = getYRot();
        insertionDelay = 30;
    }

    public PackageEntity(Level worldIn, double x, double y, double z) {
        this(AllEntityTypes.PACKAGE, worldIn);
        setPos(x, y, z);
        refreshDimensions();
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        super.move(type, movement);
        if (movement.lengthSqr() >= 0.01f) {
            needsSync = true;
        }
    }

    public static PackageEntity fromDroppedItem(Level world, Entity originalEntity, ItemStack itemstack) {
        PackageEntity packageEntity = new PackageEntity(AllEntityTypes.PACKAGE, world);

        Vec3 position = originalEntity.position();
        packageEntity.setPos(position);
        packageEntity.setBox(itemstack);
        packageEntity.setDeltaMovement(originalEntity.getDeltaMovement().scale(1.5f));
        packageEntity.originalEntity = originalEntity;

        if (world != null && !world.isClientSide()) {
            if (ChuteBlock.isChute(world.getBlockState(BlockPos.containing(
                position.x,
                position.y + 0.5f,
                position.z
            )))) {
                packageEntity.setYRot((int) packageEntity.getYRot() / 90 * 90);
            }
        }

        return packageEntity;
    }

    public static PackageEntity fromItemStack(Level world, Vec3 position, ItemStack itemstack) {
        PackageEntity packageEntity = new PackageEntity(AllEntityTypes.PACKAGE, world);
        packageEntity.setPos(position);
        packageEntity.setBox(itemstack);
        return packageEntity;
    }

    @Override
    public ItemStack getPickResult() {
        return box.copy();
    }

    public static AttributeSupplier.Builder createPackageAttributes() {
        return createLivingAttributes().add(Attributes.MAX_HEALTH, 5.0f).add(Attributes.MOVEMENT_SPEED, 1.0f);
    }

    @Override
    public MoveSimulationType getMoveSimulationType() {
        return MoveSimulationType.SERVER_AND_CLIENT;
    }

    @Override
    public boolean isEffectiveAi() {
        return true;
    }

    @Override
    public void travel(Vec3 p_213352_1_) {
        super.travel(p_213352_1_);

        if (!level().isClientSide()) {
            return;
        }
        if (getDeltaMovement().length() < 1 / 128.0f) {
            return;
        }
        if (tickCount >= 20) {
            return;
        }

        Vec3 motion = getDeltaMovement().scale(0.75f);
        AABB bb = getBoundingBox();
        List<VoxelShape> entityStream = level().getEntityCollisions(this, bb.expandTowards(motion));
        motion = collideBoundingBox(this, motion, bb, level(), entityStream);

        Vec3 clientPos = position().add(motion);
        InterpolationHandler interpolation = getInterpolation();
        if (interpolation.hasActiveInterpolation()) {
            clientPos = VecHelper.lerp(
                Math.min(1, tickCount / 20.0f),
                clientPos,
                ((AbstractInterpolationHandler) interpolation).interpolationData().position()
            );
        }
        if (tickCount < 5) {
            setPos(clientPos.x, clientPos.y, clientPos.z);
        }
        if (tickCount < 20) {
            interpolation.interpolateTo(PositionPath.of(clientPos), getYRot(), getXRot(), true);
        }
    }

    @Override
    public void lerpMotion(Vec3 clientVelocity) {
        setDeltaMovement(getDeltaMovement().add(clientVelocity).scale(0.5f));
    }

    public String getAddress() {
        return box.get(AllDataComponents.PACKAGE_ADDRESS);
    }

    @Override
    public void tick() {
        if (firstTick) {
            verifyInitialEntity();
            originalEntity = null;
        }

        //        if (getWorld() instanceof PonderLevel) {
        //            setVelocity(getVelocity().add(0, -0.06, 0));
        //            if (getPos().y < 0.125)
        //                discard();
        //        }

        insertionDelay = Math.min(insertionDelay + 1, 30);
        super.tick();

        if (!PackageItem.isPackage(box)) {
            discard();
        }
    }

    /*
     * Forge created package entities even when an ItemEntity is spawned as 'fake'.
     * See: GiveCommand#giveItem. This method discards the package if it originated
     * from such a fake item
     */
    protected void verifyInitialEntity() {
        if (!(originalEntity instanceof ItemEntity itemEntity)) {
            return;
        }
        try (ProblemReporter.ScopedCollector logging = new ProblemReporter.ScopedCollector(
            problemPath(),
            Create.LOGGER
        )) {
            TagValueOutput view = TagValueOutput.createWithContext(logging, registryAccess());
            itemEntity.addAdditionalSaveData(view);
            if (view.buildResult().getIntOr("PickupDelay", 0) != 32767) // See: ItemEntity#setDespawnImmediately
            {
                return;
            }
            discard();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        if (box == null) {
            return super.getDefaultDimensions(pose);
        }
        return EntityDimensions.fixed(PackageItem.getWidth(box), PackageItem.getHeight(box));
    }

    public ItemStack getBox() {
        return box;
    }

    public static boolean centerPackage(Entity entity, Vec3 target) {
        if (!(entity instanceof PackageEntity packageEntity)) {
            return true;
        }
        return packageEntity.decreaseInsertionTimer(target);
    }

    public boolean decreaseInsertionTimer(@Nullable Vec3 targetSpot) {
        if (targetSpot != null) {
            setDeltaMovement(getDeltaMovement().scale(0.75f).multiply(1, 0.25f, 1));
            Vec3 pos = position().add(targetSpot.subtract(position()).scale(0.2f));
            setPos(pos.x, pos.y, pos.z);
            float yawTarget = (int) getYRot() / 90 * 90;
            setYRot(AngleHelper.angleLerp(0.5f, getYRot(), yawTarget));
        }
        insertionDelay = Math.max(insertionDelay - 3, 0);
        return insertionDelay == 0;
    }

    public void setBox(ItemStack box) {
        this.box = box.copy();
        refreshDimensions();
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public boolean canCollideWith(Entity pEntity) {
        return pEntity instanceof PackageEntity && pEntity.getBoundingBox().maxY < getBoundingBox().minY + 0.125f;
    }

    @Override
    public InteractionResult interact(Player pPlayer, InteractionHand pHand, Vec3 location) {
        if (!pPlayer.getItemInHand(pHand).isEmpty()) {
            return super.interact(pPlayer, pHand, location);
        }
        if (pPlayer.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        pPlayer.setItemInHand(pHand, box);
        level().playSound(
            null,
            blockPosition(),
            SoundEvents.ITEM_PICKUP,
            SoundSource.PLAYERS,
            0.2f,
            0.75f + level().getRandom().nextFloat()
        );
        remove(RemovalReason.DISCARDED);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void push(Entity entityIn) {
        boolean isOtherPackage = entityIn instanceof PackageEntity;

        if (!isOtherPackage && tossedBy.get() != null) {
            tossedBy = new WeakReference<>(null); // no nudging
        }

        if (isOtherPackage) {
            if (entityIn.getBoundingBox().minY < getBoundingBox().maxY) {
                super.push(entityIn);
            }
        } else if (entityIn.getBoundingBox().minY <= getBoundingBox().minY) {
            super.push(entityIn);
        }
    }

    @Override
    public Vec3 getPassengerRidingPosition(Entity entity) {
        return position().add(0, entity.getDimensions(getPose()).height(), 0);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        return super.getPassengerAttachmentPoint(entity, dimensions, partialTick).add(0, 2 / 16.0f, 0);
    }

    @Override
    protected void onInsideBlock(BlockState state, BooleanSupplier centerInsideBlock) {
        super.onInsideBlock(state, centerInsideBlock);
        if (!isAlive()) {
            return;
        }
        if (state.getBlock() == Blocks.WATER || state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(
            BlockStateProperties.WATERLOGGED)) {
            destroy(damageSources().drown());
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel world, DamageSource source, float amount) {
        if (level().isClientSide() || !isAlive()) {
            return false;
        }

        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            remove(RemovalReason.KILLED);
            return false;
        }

        if (source.equals(damageSources().inWall()) && (isPassenger() || insertionDelay < 20)) {
            return false;
        }

        if (source.is(DamageTypeTags.IS_FALL)) {
            return false;
        }

        if (isInvulnerableTo((ServerLevel) level(), source)) {
            return false;
        }

        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            destroy(source);
            remove(RemovalReason.KILLED);
            return false;
        }

        if (source.is(DamageTypeTags.IS_FIRE)) {
            if (isOnFire()) {
                takeDamage(source, 0.15F);
            } else {
                setRemainingFireTicks(100); // 5 seconds
            }
            return false;
        }

        boolean shotCanPierce;
        if (source.getDirectEntity() instanceof AbstractArrow persistentProjectileEntity) {
            shotCanPierce = persistentProjectileEntity.getPierceLevel() > 0;
        } else {
            shotCanPierce = false;
        }

        if (source.getEntity() instanceof Player player && !player.getAbilities().mayBuild) {
            return false;
        }

        destroy(source);
        remove(RemovalReason.KILLED);
        return shotCanPierce;
    }

    private void takeDamage(DamageSource source, float amount) {
        float hp = getHealth();
        hp = hp - amount;
        if (hp <= 0.5F) {
            destroy(source);
            remove(RemovalReason.KILLED);
        } else {
            setHealth(hp);
        }
    }

    private void destroy(DamageSource source) {
        AllSoundEvents.PACKAGE_POP.playOnServer(level(), blockPosition());
        if (level() instanceof ServerLevel serverLevel) {
            dropAllDeathLoot(serverLevel, source);
            serverLevel.getChunkSource()
                .sendToTrackingPlayers(this, new PackageDestroyPacket(getBoundingBox().getCenter(), box));
        }
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource pDamageSource) {
        super.dropAllDeathLoot(level, pDamageSource);
        ItemStackHandler contents = PackageItem.getContents(box);
        for (int i = 0, size = contents.getContainerSize(); i < size; i++) {
            ItemStack itemstack = contents.getItem(i);

            if (itemstack.getItem() instanceof SpawnEggItem) {
                EntityType<?> entitytype = TypedEntityData.getType(itemstack);
                if (entitytype != null) {
                    Entity entity = entitytype.spawn(
                        level,
                        itemstack,
                        null,
                        blockPosition(),
                        EntitySpawnReason.SPAWN_ITEM_USE,
                        false,
                        false
                    );
                    if (entity != null) {
                        itemstack.shrink(1);
                    }
                }
            }

            if (itemstack.isEmpty()) {
                continue;
            }
            ItemEntity entityIn = new ItemEntity(level, getX(), getY(), getZ(), itemstack);
            level.addFreshEntity(entityIn);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
        super.readAdditionalSaveData(view);
        box = view.read("Box", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        refreshDimensions();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
        super.addAdditionalSaveData(view);
        if (!box.isEmpty()) {
            view.store("Box", ItemStack.CODEC, box);
        }
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot pSlot) {
        if (pSlot == EquipmentSlot.MAINHAND) {
            return getBox();
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot pSlot, ItemStack pStack) {
        if (pSlot == EquipmentSlot.MAINHAND) {
            setBox(pStack);
        }
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public InteractionHand getUsedItemHand() {
        return InteractionHand.MAIN_HAND;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity entityTrackerEntry) {
        return new PackageSpawnPacket(this, entityTrackerEntry);
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        PackageSpawnPacket spawnPacket = (PackageSpawnPacket) packet;
        setBox(spawnPacket.getBox());
    }

    @Override
    public float getVoicePitch() {
        return 1.5f;
    }

    @Override
    public Fallsounds getFallSounds() {
        return new Fallsounds(SoundEvents.CHISELED_BOOKSHELF.fallSound().orElseThrow().value(), SoundEvents.CHISELED_BOOKSHELF.fallSound().orElseThrow().value());
    }

    @Override
    @Nullable
    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return null;
    }

    @Override
    @Nullable
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return box.has(DataComponents.DAMAGE_RESISTANT) || super.fireImmune();
    }
}