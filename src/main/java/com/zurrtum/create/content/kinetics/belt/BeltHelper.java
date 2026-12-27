package com.zurrtum.create.content.kinetics.belt;

import com.zurrtum.create.catnip.math.MathHelper;
import com.zurrtum.create.AllItemTags;
import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.foundation.fluid.FluidHelper;
import com.zurrtum.create.foundation.utility.CreateResourceReloader;
import it.unimi.dsi.fastutil.objects.Object2BooleanOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public class BeltHelper {

    public static Map<Item, Boolean> uprightCache = new Object2BooleanOpenHashMap<>();
    public static final ResourceManagerReloadListener LISTENER = new ReloadListener();

    public static boolean isItemUpright(ItemStack stack) {
        return uprightCache.computeIfAbsent(
            stack.getItem(),
            item -> (FluidHelper.hasFluidInventory(stack) || stack.is(AllItemTags.UPRIGHT_ON_BELT)) && !stack.is(
                AllItemTags.NOT_UPRIGHT_ON_BELT)
        );
    }

    @Nullable
    public static BeltBlockEntity getSegmentBE(LevelAccessor world, BlockPos pos) {
        if (world instanceof Level l && !l.isLoaded(pos)) {
            return null;
        }
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (!(blockEntity instanceof BeltBlockEntity)) {
            return null;
        }
        return (BeltBlockEntity) blockEntity;
    }

    @Nullable
    public static BeltBlockEntity getControllerBE(LevelAccessor world, BlockPos pos) {
        BeltBlockEntity segment = getSegmentBE(world, pos);
        if (segment == null) {
            return null;
        }
        BlockPos controllerPos = segment.controller;
        if (controllerPos == null) {
            return null;
        }
        return getSegmentBE(world, controllerPos);
    }

    @Nullable
    public static BeltBlockEntity getBeltForOffset(BeltBlockEntity controller, float offset) {
        return getBeltAtSegment(controller, (int) Math.floor(offset));
    }

    @Nullable
    public static BeltBlockEntity getBeltAtSegment(BeltBlockEntity controller, int segment) {
        BlockPos pos = getPositionForOffset(controller, segment);
        BlockEntity be = controller.getLevel().getBlockEntity(pos);
        if (!(be instanceof BeltBlockEntity belt)) {
            return null;
        }
        return belt;
    }

    public static BlockPos getPositionForOffset(BeltBlockEntity controller, int offset) {
        BlockPos pos = controller.getBlockPos();
        Vec3i vec = controller.getBeltFacing().getUnitVec3i();
        BeltSlope slope = controller.getBlockState().getValue(BeltBlock.SLOPE);
        int verticality = slope == BeltSlope.DOWNWARD ? -1 : slope == BeltSlope.UPWARD ? 1 : 0;

        return pos.offset(
            offset * vec.getX(),
            MathHelper.clamp(offset, 0, controller.beltLength - 1) * verticality,
            offset * vec.getZ()
        );
    }

    public static Vec3 getVectorForOffset(BeltBlockEntity controller, float offset) {
        BeltSlope slope = controller.getBlockState().getValue(BeltBlock.SLOPE);
        float verticalMovement = slope == BeltSlope.DOWNWARD ? -1 : slope == BeltSlope.UPWARD ? 1 : 0;
        if (offset < 0.5) {
            verticalMovement = 0;
        }
        verticalMovement = verticalMovement * (Math.min(offset, controller.beltLength - 0.5f) - 0.5f);
        Vec3 vec = VecHelper.getCenterOf(controller.getBlockPos());
        Vec3 horizontalMovement = Vec3.atLowerCornerOf(controller.getBeltFacing().getUnitVec3i()).scale(offset - 0.5f);

        if (slope == BeltSlope.VERTICAL) {
            horizontalMovement = Vec3.ZERO;
        }

        vec = vec.add(horizontalMovement).add(0, verticalMovement, 0);
        return vec;
    }

    public static Vec3 getVectorForOffset(
        BlockPos pos,
        BeltSlope slope,
        int verticality,
        int beltLength,
        Vec3i directionVec,
        float offset
    ) {
        float verticalMovement = verticality;
        if (offset < 0.5) {
            verticalMovement = 0;
        }
        verticalMovement = verticalMovement * (Math.min(offset, beltLength - 0.5f) - 0.5f);
        Vec3 vec = VecHelper.getCenterOf(pos);
        Vec3 horizontalMovement = Vec3.atLowerCornerOf(directionVec).scale(offset - 0.5f);

        if (slope == BeltSlope.VERTICAL) {
            horizontalMovement = Vec3.ZERO;
        }

        vec = vec.add(horizontalMovement).add(0, verticalMovement, 0);
        return vec;
    }

    public static Vec3 getBeltVector(BlockState state) {
        BeltSlope slope = state.getValue(BeltBlock.SLOPE);
        int verticality = slope == BeltSlope.DOWNWARD ? -1 : slope == BeltSlope.UPWARD ? 1 : 0;
        Vec3 horizontalMovement = Vec3.atLowerCornerOf(state.getValue(BeltBlock.HORIZONTAL_FACING).getUnitVec3i());
        if (slope == BeltSlope.VERTICAL) {
            return new Vec3(0, state.getValue(BeltBlock.HORIZONTAL_FACING).getAxisDirection().getStep(), 0);
        }
        return new Vec3(0, verticality, 0).add(horizontalMovement);
    }

    private static class ReloadListener extends CreateResourceReloader {
        public ReloadListener() {
            super("belt");
        }

        @Override
        public void onResourceManagerReload(ResourceManager resourceManager) {
            uprightCache.clear();
        }
    }
}
