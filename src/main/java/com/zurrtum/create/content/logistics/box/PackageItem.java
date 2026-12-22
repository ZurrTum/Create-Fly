package com.zurrtum.create.content.logistics.box;

import net.minecraft.world.item.component.TypedEntityData;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllEntityTypes;
import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.catnip.data.Glob;
import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.content.logistics.box.PackageStyles.PackageStyle;
import com.zurrtum.create.foundation.item.EntityItem;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.infrastructure.component.PackageOrderData;
import com.zurrtum.create.infrastructure.component.PackageOrderWithCrafts;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public class PackageItem extends Item implements EntityItem {
    public static final int SLOTS = 9;

    public PackageStyle style;

    public PackageItem(Properties properties, PackageStyle style) {
        super(properties);
        this.style = style;
        PackageStyles.ALL_BOXES.add(this);
        (style.rare() ? PackageStyles.RARE_BOXES : PackageStyles.STANDARD_BOXES).add(this);
    }

    public static Function<Properties, Item> styled(PackageStyle style) {
        return properties -> new PackageItem(properties, style);
    }

    public static boolean isPackage(ItemStack stack) {
        return stack.getItem() instanceof PackageItem;
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public Entity createEntity(Level world, Entity location, ItemStack itemstack) {
        return PackageEntity.fromDroppedItem(world, location, itemstack);
    }

    public static ItemStack containing(List<ItemStack> stacks) {
        return containing(stacks.isEmpty() ? ItemContainerContents.EMPTY : ItemContainerContents.fromItems(stacks));
    }

    public static ItemStack containing(ItemStackHandler handler) {
        return containing(ItemContainerContents.fromItems(handler.getStacks()));
    }

    public static ItemStack containing(ItemContainerContents contents) {
        ItemStack box = PackageStyles.getRandomBox();
        box.set(AllDataComponents.PACKAGE_CONTENTS, contents);
        return box;
    }

    public static void clearAddress(ItemStack box) {
        box.remove(AllDataComponents.PACKAGE_ADDRESS);
    }

    public static void addAddress(ItemStack box, String address) {
        box.set(AllDataComponents.PACKAGE_ADDRESS, address);
    }

    public static void setOrder(
        ItemStack box,
        int orderId,
        int linkIndex,
        boolean isFinalLink,
        int fragmentIndex,
        boolean isFinal,
        @Nullable PackageOrderWithCrafts orderContext
    ) {
        PackageOrderData order = new PackageOrderData(
            orderId,
            linkIndex,
            isFinalLink,
            fragmentIndex,
            isFinal,
            orderContext
        );
        box.set(AllDataComponents.PACKAGE_ORDER_DATA, order);
    }

    public static int getOrderId(ItemStack box) {
        if (box.has(AllDataComponents.PACKAGE_ORDER_DATA)) {
            //noinspection DataFlowIssue
            return box.get(AllDataComponents.PACKAGE_ORDER_DATA).orderId();
        }
        return -1;
    }

    public static boolean hasOrderData(ItemStack box) {
        return box.has(AllDataComponents.PACKAGE_ORDER_DATA);
    }

    public static int getIndex(ItemStack box) {
        if (box.has(AllDataComponents.PACKAGE_ORDER_DATA)) {
            //noinspection DataFlowIssue
            return box.get(AllDataComponents.PACKAGE_ORDER_DATA).fragmentIndex();
        }
        return -1;
    }

    public static boolean isFinal(ItemStack box) {
        //noinspection DataFlowIssue
        return box.has(AllDataComponents.PACKAGE_ORDER_DATA) && box.get(AllDataComponents.PACKAGE_ORDER_DATA).isFinal();
    }

    public static int getLinkIndex(ItemStack box) {
        if (box.has(AllDataComponents.PACKAGE_ORDER_DATA)) {
            //noinspection DataFlowIssue
            return box.get(AllDataComponents.PACKAGE_ORDER_DATA).linkIndex();
        }
        return -1;
    }

    public static boolean isFinalLink(ItemStack box) {
        //noinspection DataFlowIssue
        return box.has(AllDataComponents.PACKAGE_ORDER_DATA) && box.get(AllDataComponents.PACKAGE_ORDER_DATA)
            .isFinalLink();
    }

    /**
     * Ordered items and their amount in the original, combined request\n
     * (Present in all non-redstone packages)
     */
    @Nullable
    public static PackageOrderWithCrafts getOrderContext(ItemStack box) {
        if (box.has(AllDataComponents.PACKAGE_ORDER_DATA)) {
            PackageOrderData data = box.get(AllDataComponents.PACKAGE_ORDER_DATA);
            //noinspection DataFlowIssue
            return data.orderContext();
        }
        if (box.has(AllDataComponents.PACKAGE_ORDER_CONTEXT)) {
            return box.get(AllDataComponents.PACKAGE_ORDER_CONTEXT);
        }
        return null;
    }

    public static void addOrderContext(ItemStack box, PackageOrderWithCrafts orderContext) {
        box.set(AllDataComponents.PACKAGE_ORDER_CONTEXT, orderContext);
    }

    public static boolean matchAddress(ItemStack box, String address) {
        return matchAddress(getAddress(box), address);
    }

    public static boolean matchAddress(String boxAddress, String address) {
        if (address.isBlank()) {
            return boxAddress.isBlank();
        }
        if (address.equals("*") || boxAddress.equals("*")) {
            return true;
        }
        if (address.equals(boxAddress)) {
            return true;
        }
        return address.matches(Glob.toRegexPattern(boxAddress, "")) || boxAddress.matches(Glob.toRegexPattern(
            address,
            ""
        ));
    }

    public static String getAddress(ItemStack box) {
        return box.getOrDefault(AllDataComponents.PACKAGE_ADDRESS, "");
    }

    public static float getWidth(ItemStack box) {
        if (box.getItem() instanceof PackageItem pi) {
            return pi.style.width() / 16.0f;
        }
        return 1;
    }

    public static float getHeight(ItemStack box) {
        if (box.getItem() instanceof PackageItem pi) {
            return pi.style.height() / 16.0f;
        }
        return 1;
    }

    public static float getHookDistance(ItemStack box) {
        if (box.getItem() instanceof PackageItem pi) {
            return pi.style.riggingOffset() / 16.0f;
        }
        return 1;
    }

    public static ItemStackHandler getContents(ItemStack box) {
        ItemStackHandler newInv = new ItemStackHandler(9);
        ItemContainerContents contents = box.getOrDefault(
            AllDataComponents.PACKAGE_CONTENTS,
            ItemContainerContents.EMPTY
        );
        ItemHelper.fillItemStackHandler(contents, newInv);
        return newInv;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(
        ItemStack stack,
        TooltipContext tooltipContext,
        TooltipDisplay displayComponent,
        Consumer<Component> textConsumer,
        TooltipFlag type
    ) {
        super.appendHoverText(stack, tooltipContext, displayComponent, textConsumer, type);

        if (stack.has(AllDataComponents.PACKAGE_ADDRESS)) {
            textConsumer.accept(Component.literal("→ " + stack.get(AllDataComponents.PACKAGE_ADDRESS))
                .withStyle(ChatFormatting.GOLD));
        }

        /*
         * Debug Fragmentation Data if (tag.contains("Fragment")) { CompoundTag
         * fragTag = tag.getCompound("Fragment");
         * pTooltipComponents.add(Component.literal("Order Information (Temporary)")
         * .withStyle(ChatFormatting.GREEN)); pTooltipComponents.add(Components
         * .literal(" Link " + fragTag.getInt("LinkIndex") +
         * (fragTag.getBoolean("IsFinalLink") ? " Final" : "") + " | Fragment " +
         * fragTag.getInt("Index") + (fragTag.getBoolean("IsFinal") ? " Final" : ""))
         * .withStyle(ChatFormatting.DARK_GREEN)); if (fragTag.contains("OrderContext"))
         * pTooltipComponents.add(Component.literal("Has Context!")
         * .withStyle(ChatFormatting.DARK_GREEN)); }
         */

        // From stack nbt
        if (!stack.has(AllDataComponents.PACKAGE_CONTENTS)) {
            return;
        }

        int visibleNames = 0;
        int skippedNames = 0;
        ItemStackHandler contents = getContents(stack);
        for (int i = 0, size = contents.getContainerSize(); i < size; i++) {
            ItemStack itemstack = contents.getItem(i);
            if (itemstack.isEmpty()) {
                continue;
            }
            if (itemstack.getItem() instanceof SpawnEggItem) {
                continue;
            }
            if (visibleNames > 2) {
                skippedNames++;
                continue;
            }

            visibleNames++;
            textConsumer.accept(Component.translatable(
                "item.container.item_count",
                itemstack.getHoverName(),
                itemstack.getCount()
            ).withStyle(ChatFormatting.GRAY));
        }

        if (skippedNames > 0) {
            textConsumer.accept(Component.translatable("item.container.more_items", skippedNames)
                .withStyle(ChatFormatting.ITALIC));
        }
    }

    // Throwing stuff

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    public InteractionResult open(Level worldIn, Player playerIn, InteractionHand handIn) {
        ItemStack box = playerIn.getItemInHand(handIn);
        ItemStackHandler contents = getContents(box);
        ItemStack particle = box.copy();

        playerIn.setItemInHand(handIn, box.getCount() <= 1 ? ItemStack.EMPTY : box.copyWithCount(box.getCount() - 1));

        if (!worldIn.isClientSide()) {
            for (int i = 0, size = contents.getContainerSize(); i < size; i++) {
                ItemStack itemstack = contents.getItem(i);
                if (itemstack.isEmpty()) {
                    continue;
                }

                if (itemstack.getItem() instanceof SpawnEggItem && worldIn instanceof ServerLevel sl) {
                    EntityType<?> entitytype = TypedEntityData.getType(itemstack);
                    if (entitytype != null) {
                        Entity entity = entitytype.spawn(
                            sl,
                            itemstack,
                            null,
                            BlockPos.containing(playerIn.position()
                                .add(playerIn.getLookAngle().multiply(1, 0, 1).normalize())),
                            EntitySpawnReason.SPAWN_ITEM_USE,
                            false,
                            false
                        );
                        if (entity != null) {
                            itemstack.shrink(1);
                        }
                    }
                }

                playerIn.getInventory().placeItemBackInInventory(itemstack.copy(), Prediction.SERVER_ONLY);
            }
        }

        Vec3 position = playerIn.position();
        AllSoundEvents.PACKAGE_POP.playOnServer(worldIn, playerIn.blockPosition());

        if (worldIn.isClientSide() && !particle.isEmpty()) {
            ItemParticleOption option = new ItemParticleOption(
                ParticleTypes.ITEM,
                ItemStackTemplate.fromNonEmptyStack(particle)
            );
            for (int i = 0; i < 10; i++) {
                Vec3 motion = VecHelper.offsetRandomly(Vec3.ZERO, worldIn.getRandom(), 0.125f);
                Vec3 pos = position.add(0, 0.5, 0).add(playerIn.getLookAngle().scale(0.5)).add(motion.scale(4));
                worldIn.addParticle(option, pos.x, pos.y, pos.z, motion.x, motion.y, motion.z);
            }
        }

        return InteractionResult.SUCCESS.heldItemTransformedTo(box);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer().isShiftKeyDown()) {
            return open(context.getLevel(), context.getPlayer(), context.getHand());
        }

        Vec3 point = context.getClickLocation();
        float h = style.height() / 16.0f;
        float r = style.width() / 2.0f / 16.0f;

        if (context.getClickedFace() == Direction.DOWN) {
            point = point.subtract(0, h + 0.25f, 0);
        } else if (context.getClickedFace().getAxis().isHorizontal()) {
            point = point.add(Vec3.atLowerCornerOf(context.getClickedFace().getUnitVec3i()).scale(r));
        }

        AABB scanBB = new AABB(point, point).inflate(r, 0, r).expandTowards(0, h, 0);
        Level world = context.getLevel();
        if (!world.getEntities(AllEntityTypes.PACKAGE, scanBB, e -> true).isEmpty()) {
            return super.useOn(context);
        }

        PackageEntity packageEntity = new PackageEntity(world, point.x, point.y, point.z);
        ItemStack itemInHand = context.getItemInHand();
        packageEntity.setBox(itemInHand.copy());
        world.addFreshEntity(packageEntity);
        itemInHand.shrink(1);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            return open(world, player, hand);
        }
        ItemStack itemstack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResult.SUCCESS.heldItemTransformedTo(itemstack);
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level world, LivingEntity entity, int ticks) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        int i = getUseDuration(stack, entity) - ticks;
        if (i < 0) {
            return false;
        }

        float f = getPackageVelocity(i);
        if (f < 0.1D) {
            return false;
        }
        if (world.isClientSide()) {
            stack.consume(1, player);
            return false;
        }

        world.playSound(
            null,
            player.getX(),
            player.getY(),
            player.getZ(),
            SoundEvents.SNOWBALL_THROW,
            SoundSource.NEUTRAL,
            0.5F,
            0.5F
        );

        ItemStack copy = stack.copy();
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        Vec3 vec = new Vec3(entity.getX(), entity.getY() + entity.getBoundingBox().getYsize() / 2.0f, entity.getZ());
        Vec3 motion = entity.getLookAngle().scale(f * 2);
        vec = vec.add(motion);

        PackageEntity packageEntity = new PackageEntity(world, vec.x, vec.y, vec.z);
        packageEntity.setBox(copy);
        packageEntity.setDeltaMovement(motion);
        packageEntity.tossedBy = new WeakReference<>(player);
        world.addFreshEntity(packageEntity);
        return false;
    }

    public static float getPackageVelocity(int p_185059_0_) {
        float f = p_185059_0_ / 20.0F;
        f = (f * f + f * 2.0F) / 3.0F;
        if (f > 1.0F) {
            f = 1.0F;
        }
        return f;
    }
}