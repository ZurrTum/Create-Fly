package com.zurrtum.create.content.kinetics.crafter;

import com.zurrtum.create.catnip.math.MathHelper;
import com.zurrtum.create.*;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.api.contraption.transformable.TransformableBlockEntity;
import com.zurrtum.create.catnip.data.Pair;
import com.zurrtum.create.catnip.math.BlockFace;
import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.content.contraptions.StructureTransform;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.crafter.ConnectedInputHandler.ConnectedInput;
import com.zurrtum.create.content.kinetics.crafter.RecipeGridHandler.GroupedItems;
import com.zurrtum.create.foundation.advancement.CreateTrigger;
import com.zurrtum.create.foundation.blockEntity.behaviour.edgeInteraction.EdgeInteractionBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import com.zurrtum.create.infrastructure.items.SidedItemInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static com.zurrtum.create.content.kinetics.base.HorizontalKineticBlock.HORIZONTAL_FACING;

public class MechanicalCrafterBlockEntity extends KineticBlockEntity implements TransformableBlockEntity {

    public enum Phase {
        IDLE, ACCEPTING, ASSEMBLING, EXPORTING, WAITING, CRAFTING, INSERTING
    }

    public class CrafterItemHandler implements SidedItemInventory {
        private static final int[] SLOTS = {0};
        private ItemStack stack = ItemStack.EMPTY;

        @Override
        public int[] getSlotsForFace(Direction side) {
            return SLOTS;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction dir) {
            return phase == Phase.IDLE && !covered;
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
            return false;
        }

        @Override
        public ItemStack onExtract(ItemStack stack) {
            return removeMaxSize(stack, 1);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public int getContainerSize() {
            return 1;
        }

        @Override
        public ItemStack getItem(int slot) {
            if (slot != 0) {
                return ItemStack.EMPTY;
            }
            return stack;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (slot == 0) {
                setStack(stack);
            }
        }

        @Override
        public void setChanged() {
            notifyUpdate();
            if (stack.isEmpty()) {
                return;
            }
            if (phase == Phase.IDLE) {
                checkCompletedRecipe(false);
            }
        }

        public ItemStack getStack() {
            return stack;
        }

        public void setStack(ItemStack stack) {
            if (!stack.isEmpty()) {
                getLevel().playSound(
                    null,
                    getBlockPos(),
                    SoundEvents.ITEM_FRAME_ADD_ITEM,
                    SoundSource.BLOCKS,
                    0.25f,
                    0.5f
                );
            }
            if (stack != ItemStack.EMPTY) {
                setMaxSize(stack, 1);
            }
            this.stack = stack;
        }

        public void write(ValueOutput view) {
            view.store("Stack", ItemStack.OPTIONAL_CODEC, stack);
        }

        public void read(ValueInput view) {
            stack = view.read("Stack", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        }
    }

    protected CrafterItemHandler inventory;
    public GroupedItems groupedItems = new GroupedItems();
    protected ConnectedInput input = new ConnectedInput();
    @Nullable
    protected Container invCap;
    protected boolean reRender;
    public Phase phase;
    public int countDown;
    public boolean covered;
    protected boolean wasPoweredBefore;

    public GroupedItems groupedItemsBeforeCraft; // for rendering on client
    private InvManipulationBehaviour inserting;

    private ItemStack scriptedResult = ItemStack.EMPTY;

    public MechanicalCrafterBlockEntity(BlockPos pos, BlockState state) {
        super(AllBlockEntityTypes.MECHANICAL_CRAFTER, pos, state);
        setLazyTickRate(20);
        phase = Phase.IDLE;
        groupedItemsBeforeCraft = new GroupedItems();
        inventory = new CrafterItemHandler();

        // Does not get serialized due to active checking in tick
        wasPoweredBefore = true;
    }

    public Container getInvCapability() {
        if (invCap == null) {
            invCap = input.getItemHandler(getLevel(), getBlockPos());
        }
        return invCap;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        super.addBehaviours(behaviours);
        inserting = new InvManipulationBehaviour(this, this::getTargetFace);
        behaviours.add(inserting);
        //noinspection deprecation
        behaviours.add(new EdgeInteractionBehaviour(this, ConnectedInputHandler::toggleConnection).connectivity(
                ConnectedInputHandler::shouldConnect)
            .require(item -> item.builtInRegistryHolder().is(AllItemTags.TOOLS_WRENCH)));
    }

    @Override
    public List<CreateTrigger> getAwardables() {
        return List.of(AllAdvancements.CRAFTER, AllAdvancements.CRAFTER_LAZY);
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        if (!Mth.equal(getSpeed(), 0)) {
            award(AllAdvancements.CRAFTER);
            if (Math.abs(getSpeed()) < 5) {
                award(AllAdvancements.CRAFTER_LAZY);
            }
        }
    }

    public void blockChanged() {
        removeBehaviour(InvManipulationBehaviour.TYPE);
        inserting = new InvManipulationBehaviour(this, this::getTargetFace);
        attachBehaviourLate(inserting);
    }

    public BlockFace getTargetFace(Level world, BlockPos pos, BlockState state) {
        return new BlockFace(pos, MechanicalCrafterBlock.getTargetDirection(state));
    }

    public Direction getTargetDirection() {
        return MechanicalCrafterBlock.getTargetDirection(getBlockState());
    }

    @Override
    public void writeSafe(ValueOutput view) {
        super.writeSafe(view);
        if (input == null) {
            return;
        }

        input.write(view.child("ConnectedInput"));
    }

    @Override
    public void write(ValueOutput view, boolean clientPacket) {
        inventory.write(view);
        input.write(view.child("ConnectedInput"));
        if (groupedItemsBeforeCraft != null) {
            view.store("GroupedItemsBeforeCraft", GroupedItems.CODEC, groupedItemsBeforeCraft);
            groupedItemsBeforeCraft = null;
        }
        view.store("GroupedItems", GroupedItems.CODEC, groupedItems);
        view.putString("Phase", phase.name());
        view.putInt("CountDown", countDown);
        view.putBoolean("Cover", covered);

        super.write(view, clientPacket);

        if (clientPacket && reRender) {
            view.putBoolean("Redraw", true);
            reRender = false;
        }
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        Phase phaseBefore = phase;
        GroupedItems before = groupedItems;

        inventory.read(view);
        input.read(view.childOrEmpty("ConnectedInput"));
        groupedItems = view.read("GroupedItems", GroupedItems.CODEC).orElseGet(GroupedItems::new);
        phase = Phase.IDLE;
        String name = view.getStringOr("Phase", "");
        for (Phase phase : Phase.values()) {
            if (phase.name().equals(name)) {
                this.phase = phase;
            }
        }
        countDown = view.getIntOr("CountDown", 0);
        covered = view.getBooleanOr("Cover", false);
        super.read(view, clientPacket);
        if (!clientPacket) {
            return;
        }
        if (view.getBooleanOr("Redraw", false)) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 16);
        }
        if (phaseBefore != phase && phase == Phase.CRAFTING) {
            groupedItemsBeforeCraft = view.read("GroupedItemsBeforeCraft", GroupedItems.CODEC).orElse(before);
        }
        if (phaseBefore == Phase.EXPORTING && phase == Phase.WAITING) {
            if (before.onlyEmptyItems()) {
                return;
            }
            Direction facing = getBlockState().getValue(HORIZONTAL_FACING);
            Vec3 vec = Vec3.atLowerCornerOf(facing.getUnitVec3i()).scale(0.75)
                .add(VecHelper.getCenterOf(worldPosition));
            Direction targetDirection = MechanicalCrafterBlock.getTargetDirection(getBlockState());
            vec = vec.add(Vec3.atLowerCornerOf(targetDirection.getUnitVec3i()).scale(1));
            level.addParticle(ParticleTypes.CRIT, vec.x, vec.y, vec.z, 0, 0, 0);
        }
    }

    public int getCountDownSpeed() {
        if (getSpeed() == 0) {
            return 0;
        }
        return MathHelper.clamp((int) Math.abs(getSpeed()), 4, 250);
    }

    @Override
    public void tick() {
        super.tick();

        if (phase == Phase.ACCEPTING) {
            return;
        }

        boolean onClient = level.isClientSide();
        boolean runLogic = !onClient || isVirtual();

        if (wasPoweredBefore != level.hasNeighborSignal(worldPosition)) {
            wasPoweredBefore = level.hasNeighborSignal(worldPosition);
            if (wasPoweredBefore) {
                if (!runLogic) {
                    return;
                }
                checkCompletedRecipe(true);
            }
        }

        if (phase == Phase.ASSEMBLING) {
            countDown -= getCountDownSpeed();
            if (countDown < 0) {
                countDown = 0;
                if (!runLogic) {
                    return;
                }
                if (RecipeGridHandler.getTargetingCrafter(this) != null) {
                    phase = Phase.EXPORTING;
                    countDown = groupedItems.onlyEmptyItems() ? 0 : 1000;
                    sendData();
                    return;
                }

                ItemStack result = isVirtual() ? scriptedResult :
                    RecipeGridHandler.tryToApplyRecipe((ServerLevel) level, groupedItems);

                if (result != null) {
                    List<ItemStack> containers = new ArrayList<>();
                    groupedItems.grid.values().forEach(stack -> {
                        ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
                        if (remainder != null) {
                            containers.add(remainder.create());
                        }
                    });

                    groupedItemsBeforeCraft = groupedItems;

                    groupedItems = new GroupedItems(result);
                    for (int i = 0; i < containers.size(); i++) {
                        ItemStack stack = containers.get(i);
                        GroupedItems container = new GroupedItems();
                        container.grid.put(Pair.of(i, 0), stack);
                        container.mergeOnto(groupedItems, Pointing.LEFT);
                    }

                    phase = Phase.CRAFTING;
                    countDown = 2000;
                    sendData();
                    return;
                }
                ejectWholeGrid();
                return;
            }
        }

        if (phase == Phase.EXPORTING) {
            countDown -= getCountDownSpeed();

            if (countDown < 0) {
                countDown = 0;
                if (!runLogic) {
                    return;
                }

                MechanicalCrafterBlockEntity targetingCrafter = RecipeGridHandler.getTargetingCrafter(this);
                if (targetingCrafter == null) {
                    ejectWholeGrid();
                    return;
                }

                boolean empty = groupedItems.onlyEmptyItems();
                Pointing pointing = getBlockState().getValue(MechanicalCrafterBlock.POINTING);
                groupedItems.mergeOnto(targetingCrafter.groupedItems, pointing);
                groupedItems = new GroupedItems();

                float pitch = targetingCrafter.groupedItems.grid.size() / 16.0f + 0.5f;

                if (!empty) {
                    AllSoundEvents.CRAFTER_CLICK.playOnServer(level, worldPosition, 1, pitch);
                }

                phase = Phase.WAITING;
                countDown = 0;
                sendData();
                targetingCrafter.continueIfAllPrecedingFinished();
                targetingCrafter.sendData();
                return;
            }
        }

        if (phase == Phase.CRAFTING) {

            if (onClient) {
                Direction facing = getBlockState().getValue(HORIZONTAL_FACING);
                float progress = countDown / 2000.0f;
                Vec3 facingVec = Vec3.atLowerCornerOf(facing.getUnitVec3i());
                Vec3 vec = facingVec.scale(0.65).add(VecHelper.getCenterOf(worldPosition));
                Vec3 offset = VecHelper.offsetRandomly(Vec3.ZERO, level.getRandom(), 0.125f)
                    .multiply(VecHelper.axisAlingedPlaneOf(facingVec)).normalize().scale(progress * 0.5f).add(vec);
                if (progress > 0.5f) {
                    level.addParticle(ParticleTypes.CRIT, offset.x, offset.y, offset.z, 0, 0, 0);
                }

                if (!groupedItemsBeforeCraft.grid.isEmpty() && progress < 0.5f) {
                    if (groupedItems.grid.containsKey(Pair.of(0, 0))) {
                        groupedItemsBeforeCraft = new GroupedItems();
                        ItemStack stack = groupedItems.grid.get(Pair.of(0, 0));
                        if (!stack.isEmpty()) {
                            ItemParticleOption option = new ItemParticleOption(
                                ParticleTypes.ITEM,
                                ItemStackTemplate.fromNonEmptyStack(stack)
                            );
                            for (int i = 0; i < 10; i++) {
                                Vec3 randVec = VecHelper.offsetRandomly(Vec3.ZERO, level.getRandom(), 0.125f)
                                    .multiply(VecHelper.axisAlingedPlaneOf(facingVec)).normalize().scale(0.25f);
                                Vec3 offset2 = randVec.add(vec);
                                randVec = randVec.scale(0.35f);
                                level.addParticle(
                                    option,
                                    offset2.x,
                                    offset2.y,
                                    offset2.z,
                                    randVec.x,
                                    randVec.y,
                                    randVec.z
                                );
                            }
                        }
                    }
                }
            }

            int prev = countDown;
            countDown -= getCountDownSpeed();

            if (countDown < 1000 && prev >= 1000) {
                AllSoundEvents.CRAFTER_CLICK.playOnServer(level, worldPosition, 1, 2);
                AllSoundEvents.CRAFTER_CRAFT.playOnServer(level, worldPosition);
            }

            if (countDown < 0) {
                countDown = 0;
                if (!runLogic) {
                    return;
                }
                tryInsert();
                return;
            }
        }

        if (phase == Phase.INSERTING) {
            if (runLogic && isTargetingBelt()) {
                tryInsert();
            }
        }
    }

    protected boolean isTargetingBelt() {
        DirectBeltInputBehaviour behaviour = getTargetingBelt();
        return behaviour != null && behaviour.canInsertFromSide(getTargetDirection());
    }

    @Nullable
    protected DirectBeltInputBehaviour getTargetingBelt() {
        BlockPos targetPos = worldPosition.relative(getTargetDirection());
        return BlockEntityBehaviour.get(level, targetPos, DirectBeltInputBehaviour.TYPE);
    }

    public void tryInsert() {
        if (!inserting.hasInventory() && !isTargetingBelt()) {
            ejectWholeGrid();
            return;
        }

        boolean chagedPhase = phase != Phase.INSERTING;
        final List<Pair<Integer, Integer>> inserted = new LinkedList<>();

        DirectBeltInputBehaviour behaviour = getTargetingBelt();
        for (Map.Entry<Pair<Integer, Integer>, ItemStack> entry : groupedItems.grid.entrySet()) {
            Pair<Integer, Integer> pair = entry.getKey();
            ItemStack stack = entry.getValue();
            BlockFace face = getTargetFace(level, worldPosition, getBlockState());

            ItemStack remainder = behaviour == null ? inserting.insert(stack.copy()) :
                behaviour.handleInsertion(stack, face.getFace(), false);
            if (!remainder.isEmpty()) {
                stack.setCount(remainder.getCount());
                continue;
            }

            inserted.add(pair);
        }

        inserted.forEach(groupedItems.grid::remove);
        if (groupedItems.grid.isEmpty()) {
            ejectWholeGrid();
        } else {
            phase = Phase.INSERTING;
        }
        if (!inserted.isEmpty() || chagedPhase) {
            sendData();
        }
    }

    public void ejectWholeGrid() {
        List<MechanicalCrafterBlockEntity> chain = RecipeGridHandler.getAllCraftersOfChain(this);
        if (chain == null) {
            return;
        }
        chain.forEach(MechanicalCrafterBlockEntity::eject);
    }

    public void eject() {
        BlockState blockState = getBlockState();
        boolean present = blockState.is(AllBlocks.MECHANICAL_CRAFTER);
        Vec3 vec = present ? Vec3.atLowerCornerOf(blockState.getValue(HORIZONTAL_FACING).getUnitVec3i()).scale(0.75f) :
            Vec3.ZERO;
        Vec3 ejectPos = VecHelper.getCenterOf(worldPosition).add(vec);
        groupedItems.grid.forEach((pair, stack) -> dropItem(ejectPos, stack));
        if (!inventory.getStack().isEmpty()) {
            dropItem(ejectPos, inventory.onExtract(inventory.getStack()));
        }
        phase = Phase.IDLE;
        groupedItems = new GroupedItems();
        inventory.setStack(ItemStack.EMPTY);
        sendData();
    }

    public void dropItem(Vec3 ejectPos, ItemStack stack) {
        ItemEntity itemEntity = new ItemEntity(level, ejectPos.x, ejectPos.y, ejectPos.z, stack);
        itemEntity.setDefaultPickUpDelay();
        level.addFreshEntity(itemEntity);
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level.isClientSide() && !isVirtual()) {
            return;
        }
        if (phase == Phase.IDLE && craftingItemPresent()) {
            checkCompletedRecipe(false);
        }
        if (phase == Phase.INSERTING) {
            tryInsert();
        }
    }

    public boolean craftingItemPresent() {
        return !inventory.getStack().isEmpty();
    }

    public boolean craftingItemOrCoverPresent() {
        return !inventory.getStack().isEmpty() || covered;
    }

    public void checkCompletedRecipe(boolean poweredStart) {
        if (getSpeed() == 0) {
            return;
        }
        if (level.isClientSide() && !isVirtual()) {
            return;
        }
        List<MechanicalCrafterBlockEntity> chain = RecipeGridHandler.getAllCraftersOfChainIf(
            this,
            poweredStart ? MechanicalCrafterBlockEntity::craftingItemPresent :
                MechanicalCrafterBlockEntity::craftingItemOrCoverPresent,
            poweredStart
        );
        if (chain == null) {
            return;
        }
        chain.forEach(MechanicalCrafterBlockEntity::begin);
    }

    protected void begin() {
        phase = Phase.ACCEPTING;
        groupedItems = new GroupedItems(inventory.onExtract(inventory.getStack()));
        inventory.setStack(ItemStack.EMPTY);
        if (RecipeGridHandler.getPrecedingCrafters(this).isEmpty()) {
            phase = Phase.ASSEMBLING;
            countDown = 1;
        }
        sendData();
    }

    protected void continueIfAllPrecedingFinished() {
        List<MechanicalCrafterBlockEntity> preceding = RecipeGridHandler.getPrecedingCrafters(this);
        //        if (preceding == null) {
        //            ejectWholeGrid();
        //            return;
        //        }

        for (MechanicalCrafterBlockEntity blockEntity : preceding) {
            if (blockEntity.phase != Phase.WAITING) {
                return;
            }
        }

        phase = Phase.ASSEMBLING;
        countDown = 1;
    }

    public void connectivityChanged() {
        reRender = true;
        sendData();
        invCap = null;
    }

    public CrafterItemHandler getInventory() {
        return inventory;
    }

    public void setScriptedResult(ItemStack scriptedResult) {
        this.scriptedResult = scriptedResult;
    }

    public ConnectedInput getInput() {
        return input;
    }

    @Override
    public void transform(BlockEntity be, StructureTransform transform) {
        input.data.replaceAll(transform::applyWithoutOffset);
        notifyUpdate();
    }
}
