package com.zurrtum.create.content.kinetics.mechanicalArm;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.api.registry.CreateRegistries;
import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import com.zurrtum.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.zurrtum.create.content.kinetics.crafter.MechanicalCrafterBlock;
import com.zurrtum.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.zurrtum.create.content.kinetics.crafter.MechanicalCrafterBlockEntity.CrafterItemHandler;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlock;
import com.zurrtum.create.content.kinetics.saw.SawBlock;
import com.zurrtum.create.content.logistics.chute.AbstractChuteBlock;
import com.zurrtum.create.content.logistics.funnel.AbstractFunnelBlock;
import com.zurrtum.create.content.logistics.funnel.BeltFunnelBlock;
import com.zurrtum.create.content.logistics.funnel.BeltFunnelBlock.Shape;
import com.zurrtum.create.content.logistics.funnel.FunnelBlock;
import com.zurrtum.create.content.logistics.funnel.FunnelBlockEntity;
import com.zurrtum.create.content.logistics.tunnel.BeltTunnelBlock;
import com.zurrtum.create.content.processing.basin.BasinBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import com.zurrtum.create.infrastructure.items.ContainerExtension.CountFunc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

import static com.zurrtum.create.Create.MOD_ID;

public class AllArmInteractionPointTypes {
    public static final BasinType BASIN = register("basin", new BasinType());
    public static final BeltType BELT = register("belt", new BeltType());
    public static final BlazeBurnerType BLAZE_BURNER = register("blaze_burner", new BlazeBurnerType());
    public static final ChuteType CHUTE = register("chute", new ChuteType());
    public static final CrafterType CRAFTER = register("crafter", new CrafterType());
    public static final CrushingWheelsType CRUSHING_WHEELS = register("crushing_wheels", new CrushingWheelsType());
    public static final DeployerType DEPLOYER = register("deployer", new DeployerType());
    public static final DepotType DEPOT = register("depot", new DepotType());
    public static final FunnelType FUNNEL = register("funnel", new FunnelType());
    public static final MillstoneType MILLSTONE = register("millstone", new MillstoneType());
    public static final PackagerType PACKAGER = register("packager", new PackagerType());
    public static final SawType SAW = register("saw", new SawType());
    public static final CampfireType CAMPFIRE = register("campfire", new CampfireType());
    public static final ComposterType COMPOSTER = register("composter", new ComposterType());
    public static final JukeboxType JUKEBOX = register("jukebox", new JukeboxType());
    public static final RespawnAnchorType RESPAWN_ANCHOR = register("respawn_anchor", new RespawnAnchorType());

    private static <T extends ArmInteractionPointType> T register(String name, T type) {
        return Registry.register(
            CreateRegistries.ARM_INTERACTION_POINT_TYPE,
            Identifier.fromNamespaceAndPath(MOD_ID, name),
            type
        );
    }

    public static void register() {
    }

    public static class BasinType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return BasinBlock.isBasin(level, pos);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new ArmInteractionPoint(this, level, pos, state);
        }
    }

    public static class BeltType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(AllBlocks.BELT) && !(level.getBlockState(pos.above())
                .getBlock() instanceof BeltTunnelBlock) && BeltBlock.canTransportObjects(state);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new BeltPoint(this, level, pos, state);
        }
    }

    public static class BlazeBurnerType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(AllBlocks.BLAZE_BURNER);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new BlazeBurnerPoint(this, level, pos, state);
        }
    }

    public static class ChuteType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return AbstractChuteBlock.isChute(state);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new TopFaceArmInteractionPoint(this, level, pos, state);
        }
    }

    public static class CrafterType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(AllBlocks.MECHANICAL_CRAFTER);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new CrafterPoint(this, level, pos, state);
        }
    }

    public static class CrushingWheelsType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(AllBlocks.CRUSHING_WHEEL_CONTROLLER);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new CrushingWheelPoint(this, level, pos, state);
        }
    }

    public static class DeployerType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(AllBlocks.DEPLOYER);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new DeployerPoint(this, level, pos, state);
        }
    }

    public static class DepotType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(AllBlocks.DEPOT) || state.is(AllBlocks.WEIGHTED_EJECTOR) || state.is(AllBlocks.TRACK_STATION);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new DepotPoint(this, level, pos, state);
        }
    }

    public static class FunnelType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.getBlock() instanceof AbstractFunnelBlock && !(state.hasProperty(FunnelBlock.EXTRACTING) && state.getValue(
                FunnelBlock.EXTRACTING)) && !(state.hasProperty(BeltFunnelBlock.SHAPE) && state.getValue(BeltFunnelBlock.SHAPE) == Shape.PUSHING);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new FunnelPoint(this, level, pos, state);
        }
    }

    public static class MillstoneType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(AllBlocks.MILLSTONE);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new ArmInteractionPoint(this, level, pos, state);
        }
    }

    public static class PackagerType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(AllBlocks.PACKAGER) || state.is(AllBlocks.REPACKAGER);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new ArmInteractionPoint(this, level, pos, state);
        }
    }

    public static class SawType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(AllBlocks.MECHANICAL_SAW) && state.getValue(SawBlock.FACING) == Direction.UP && ((KineticBlockEntity) level.getBlockEntity(
                pos)).getSpeed() != 0;
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new DepotPoint(this, level, pos, state);
        }
    }

    public static class CampfireType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.getBlock() instanceof CampfireBlock;
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new CampfirePoint(this, level, pos, state);
        }
    }

    public static class ComposterType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(Blocks.COMPOSTER);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new ComposterPoint(this, level, pos, state);
        }
    }

    public static class JukeboxType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(Blocks.JUKEBOX);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new JukeboxPoint(this, level, pos, state);
        }
    }

    public static class RespawnAnchorType extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(Blocks.RESPAWN_ANCHOR);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new RespawnAnchorPoint(this, level, pos, state);
        }
    }

    //

    public static class DepositOnlyArmInteractionPoint extends ArmInteractionPoint {
        public DepositOnlyArmInteractionPoint(
            ArmInteractionPointType type,
            Level level,
            BlockPos pos,
            BlockState state
        ) {
            super(type, level, pos, state);
        }

        @Override
        public void cycleMode() {
        }

        @Override
        public boolean anyMatch(ArmBlockEntity armBlockEntity, Predicate<ItemStack> predicate) {
            return false;
        }

        @Override
        public ItemStack extract(ArmBlockEntity armBlockEntity, CountFunc func) {
            return ItemStack.EMPTY;
        }
    }

    public static class TopFaceArmInteractionPoint extends ArmInteractionPoint {
        public TopFaceArmInteractionPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        protected Vec3 getInteractionPositionVector() {
            return Vec3.atLowerCornerOf(pos).add(0.5f, 1, 0.5f);
        }
    }

    public static class BeltPoint extends DepotPoint {
        public BeltPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        public void keepAlive() {
            super.keepAlive();
            BeltBlockEntity beltBE = BeltHelper.getSegmentBE(level, pos);
            if (beltBE == null) {
                return;
            }
            TransportedItemStackHandlerBehaviour transport = beltBE.getBehaviour(TransportedItemStackHandlerBehaviour.TYPE);
            if (transport == null) {
                return;
            }
            MutableBoolean found = new MutableBoolean(false);
            transport.handleProcessingOnAllItems(tis -> {
                if (found.isTrue()) {
                    return TransportedResult.doNothing();
                }
                tis.lockedExternally = true;
                found.setTrue();
                return TransportedResult.doNothing();
            });
        }
    }

    public static class BlazeBurnerPoint extends DepositOnlyArmInteractionPoint {
        public BlazeBurnerPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        public int countSpace(ArmBlockEntity armBlockEntity, ItemStack stack, int count) {
            ItemStack input = stack.copyWithCount(count);
            BlazeBurnerBlock.tryInsert(cachedState, level, pos, input, false, false, true);
            return count - input.getCount();
        }

        @Override
        public int insert(ArmBlockEntity armBlockEntity, ItemStack stack, int count) {
            ItemStack input = stack.copyWithCount(count);
            InteractionResult res = BlazeBurnerBlock.tryInsert(cachedState, level, pos, input, false, false, false);
            if (res instanceof InteractionResult.Success success) {
                dropItem = success.heldItemTransformedTo();
            }
            return count - input.getCount();
        }
    }

    public static class CrafterPoint extends ArmInteractionPoint {
        public CrafterPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        protected Direction getInteractionDirection() {
            return cachedState.getValueOrElse(MechanicalCrafterBlock.HORIZONTAL_FACING, Direction.SOUTH).getOpposite();
        }

        @Override
        protected Vec3 getInteractionPositionVector() {
            return super.getInteractionPositionVector()
                .add(Vec3.atLowerCornerOf(getInteractionDirection().getUnitVec3i()).scale(0.5f));
        }

        @Override
        public void updateCachedState() {
            BlockState oldState = cachedState;
            super.updateCachedState();
            if (oldState != cachedState) {
                cachedAngles = null;
            }
        }

        @Override
        public boolean anyMatch(ArmBlockEntity armBlockEntity, Predicate<ItemStack> predicate) {
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof MechanicalCrafterBlockEntity crafter)) {
                return false;
            }
            CrafterItemHandler inventory = crafter.getInventory();
            ItemStack stack = inventory.getStack();
            if (stack.isEmpty()) {
                return false;
            }
            return predicate.test(stack);
        }

        @Override
        public ItemStack extract(ArmBlockEntity armBlockEntity, CountFunc func) {
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof MechanicalCrafterBlockEntity crafter)) {
                return ItemStack.EMPTY;
            }
            CrafterItemHandler inventory = crafter.getInventory();
            ItemStack stack = inventory.getStack();
            int count = stack.getCount();
            if (count == 0) {
                return ItemStack.EMPTY;
            }
            int remaining = func.compute(stack, count);
            if (remaining == count) {
                return ItemStack.EMPTY;
            }
            if (remaining > 0) {
                stack.setCount(remaining);
                stack = stack.copyWithCount(count - remaining);
            } else {
                inventory.setStack(ItemStack.EMPTY);
            }
            inventory.setChanged();
            return inventory.onExtract(stack);
        }
    }

    public static class DeployerPoint extends ArmInteractionPoint {
        public DeployerPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        protected Direction getInteractionDirection() {
            return cachedState.getValueOrElse(DeployerBlock.FACING, Direction.UP).getOpposite();
        }

        @Override
        protected Vec3 getInteractionPositionVector() {
            return super.getInteractionPositionVector()
                .add(Vec3.atLowerCornerOf(getInteractionDirection().getUnitVec3i()).scale(0.65f));
        }

        @Override
        public void updateCachedState() {
            BlockState oldState = cachedState;
            super.updateCachedState();
            if (oldState != cachedState) {
                cachedAngles = null;
            }
        }
    }

    public static class DepotPoint extends ArmInteractionPoint {
        public DepotPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        protected Vec3 getInteractionPositionVector() {
            return Vec3.atLowerCornerOf(pos).add(0.5f, 14 / 16.0f, 0.5f);
        }
    }

    public static class FunnelPoint extends DepositOnlyArmInteractionPoint {
        public FunnelPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        protected Vec3 getInteractionPositionVector() {
            Direction funnelFacing = FunnelBlock.getFunnelFacing(cachedState);
            Vec3i normal = funnelFacing != null ? funnelFacing.getUnitVec3i() : Vec3i.ZERO;
            return VecHelper.getCenterOf(pos).add(Vec3.atLowerCornerOf(normal).scale(-0.15f));
        }

        @Override
        protected Direction getInteractionDirection() {
            Direction funnelFacing = FunnelBlock.getFunnelFacing(cachedState);
            return funnelFacing != null ? funnelFacing.getOpposite() : Direction.UP;
        }

        @Override
        public void updateCachedState() {
            BlockState oldState = cachedState;
            super.updateCachedState();
            if (oldState != cachedState) {
                cachedAngles = null;
            }
        }

        @Override
        public int countSpace(ArmBlockEntity armBlockEntity, ItemStack stack, int count) {
            if (cachedState.getValueOrElse(BlockStateProperties.POWERED, false)) {
                return 0;
            }
            InvManipulationBehaviour inserter = BlockEntityBehaviour.get(level, pos, InvManipulationBehaviour.TYPE);
            if (inserter == null) {
                return 0;
            }
            ServerFilteringBehaviour filtering = BlockEntityBehaviour.get(level, pos, ServerFilteringBehaviour.TYPE);
            if (filtering != null && !filtering.test(stack)) {
                return 0;
            }
            return inserter.countSpace(stack, count);
        }

        @Override
        public int insert(ArmBlockEntity armBlockEntity, ItemStack stack, int count) {
            if (cachedState.getValueOrElse(BlockStateProperties.POWERED, false)) {
                return 0;
            }
            InvManipulationBehaviour inserter = BlockEntityBehaviour.get(level, pos, InvManipulationBehaviour.TYPE);
            if (inserter == null) {
                return 0;
            }
            ServerFilteringBehaviour filtering = BlockEntityBehaviour.get(level, pos, ServerFilteringBehaviour.TYPE);
            if (filtering != null && !filtering.test(stack)) {
                return 0;
            }
            int insert = inserter.insert(stack, count);
            if (insert > 0) {
                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity instanceof FunnelBlockEntity funnelBlockEntity) {
                    funnelBlockEntity.onTransfer(stack);
                    if (funnelBlockEntity.hasFlap()) {
                        funnelBlockEntity.flap(true);
                    }
                }
            }
            return insert;
        }
    }

    public static class CampfirePoint extends DepositOnlyArmInteractionPoint {
        public CampfirePoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        public int countSpace(ArmBlockEntity armBlockEntity, ItemStack stack, int limit) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (!(blockEntity instanceof CampfireBlockEntity campfireBE)) {
                return 0;
            }
            if (!level.recipeAccess().propertySet(RecipePropertySet.CAMPFIRE_INPUT).test(stack)) {
                return 0;
            }
            for (ItemStack campfireStack : campfireBE.getItems()) {
                if (campfireStack.isEmpty()) {
                    return 1;
                }
            }
            return 0;
        }

        @Override
        public int insert(ArmBlockEntity armBlockEntity, ItemStack stack, int count) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (!(blockEntity instanceof CampfireBlockEntity campfireBE)) {
                return 0;
            }
            if (!level.recipeAccess().propertySet(RecipePropertySet.CAMPFIRE_INPUT).test(stack)) {
                return 0;
            }
            campfireBE.placeFood((ServerLevel) level, null, stack.copyWithCount(count));
            return 1;
        }
    }

    public static class ComposterPoint extends ArmInteractionPoint {
        public ComposterPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        protected Vec3 getInteractionPositionVector() {
            return Vec3.atLowerCornerOf(pos).add(0.5f, 13 / 16.0f, 0.5f);
        }

        @Nullable
        @Override
        protected Container getHandler(ArmBlockEntity armBlockEntity) {
            ComposterBlock composterBlock = (ComposterBlock) Blocks.COMPOSTER;
            return composterBlock.getContainer(cachedState, level, pos);
        }

        @Override
        public boolean anyMatch(ArmBlockEntity armBlockEntity, Predicate<ItemStack> predicate) {
            Container handler = getHandler(armBlockEntity);
            if (handler == null) {
                return false;
            }
            return handler.anyMatch(predicate, Direction.DOWN);
        }

        @Override
        public ItemStack extract(ArmBlockEntity armBlockEntity, CountFunc func) {
            Container handler = getHandler(armBlockEntity);
            if (handler == null) {
                return ItemStack.EMPTY;
            }
            return handler.extract(func, Direction.DOWN);
        }
    }

    public static class JukeboxPoint extends TopFaceArmInteractionPoint {
        public JukeboxPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        public int countSpace(ArmBlockEntity armBlockEntity, ItemStack stack, int limit) {
            if (stack.get(DataComponents.JUKEBOX_PLAYABLE) == null) {
                return 0;
            }
            if (cachedState.getValueOrElse(JukeboxBlock.HAS_RECORD, true)) {
                return 0;
            }
            if (!(level.getBlockEntity(pos) instanceof JukeboxBlockEntity jukeboxBE)) {
                return 0;
            }
            return jukeboxBE.getTheItem().isEmpty() ? 1 : 0;
        }

        @Override
        public int insert(ArmBlockEntity armBlockEntity, ItemStack stack, int limit) {
            if (stack.get(DataComponents.JUKEBOX_PLAYABLE) == null) {
                return 0;
            }
            if (cachedState.getValueOrElse(JukeboxBlock.HAS_RECORD, true)) {
                return 0;
            }
            if (!(level.getBlockEntity(pos) instanceof JukeboxBlockEntity jukeboxBE)) {
                return 0;
            }
            if (jukeboxBE.getTheItem().isEmpty()) {
                jukeboxBE.setTheItem(stack.copyWithCount(1));
                return 1;
            }
            return 0;
        }

        @Override
        public boolean anyMatch(ArmBlockEntity armBlockEntity, Predicate<ItemStack> predicate) {
            if (!cachedState.getValueOrElse(JukeboxBlock.HAS_RECORD, false)) {
                return false;
            }
            if (!(level.getBlockEntity(pos) instanceof JukeboxBlockEntity jukeboxBE)) {
                return false;
            }
            return predicate.test(jukeboxBE.getTheItem());
        }

        @Override
        public ItemStack extract(ArmBlockEntity armBlockEntity, CountFunc func) {
            if (!cachedState.getValueOrElse(JukeboxBlock.HAS_RECORD, false)) {
                return ItemStack.EMPTY;
            }
            if (!(level.getBlockEntity(pos) instanceof JukeboxBlockEntity jukeboxBE)) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = jukeboxBE.getTheItem();
            int count = stack.getCount();
            int remaining = func.compute(stack, count);
            if (remaining == count) {
                return ItemStack.EMPTY;
            }
            return jukeboxBE.splitTheItem(count - remaining);
        }
    }

    public static class RespawnAnchorPoint extends DepositOnlyArmInteractionPoint {
        public RespawnAnchorPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        protected Vec3 getInteractionPositionVector() {
            return Vec3.atLowerCornerOf(pos).add(0.5f, 1, 0.5f);
        }

        @Override
        public int countSpace(ArmBlockEntity armBlockEntity, ItemStack stack, int limit) {
            if (!stack.is(Items.GLOWSTONE)) {
                return 0;
            }
            if (cachedState.getValueOrElse(RespawnAnchorBlock.CHARGE, 4) == 4) {
                return 0;
            }
            return 1;
        }

        @Override
        public int insert(ArmBlockEntity armBlockEntity, ItemStack stack, int limit) {
            if (!stack.is(Items.GLOWSTONE)) {
                return 0;
            }
            if (cachedState.getValueOrElse(RespawnAnchorBlock.CHARGE, 4) == 4) {
                return 0;
            }
            RespawnAnchorBlock.charge(null, level, pos, cachedState);
            return 1;
        }
    }

    public static class CrushingWheelPoint extends DepositOnlyArmInteractionPoint {
        public CrushingWheelPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
            super(type, level, pos, state);
        }

        @Override
        protected Vec3 getInteractionPositionVector() {
            return Vec3.atLowerCornerOf(pos).add(0.5f, 1, 0.5f);
        }
    }
}