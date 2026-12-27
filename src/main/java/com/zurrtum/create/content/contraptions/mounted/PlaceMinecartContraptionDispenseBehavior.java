package com.zurrtum.create.content.contraptions.mounted;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

// Taken and adjusted from PlaceMinecartDispenseBehavior
public class PlaceMinecartContraptionDispenseBehavior implements DispenseBehavior {
    public static final PlaceMinecartContraptionDispenseBehavior INSTANCE = new PlaceMinecartContraptionDispenseBehavior();
    public static final MapCodec<PlaceMinecartContraptionDispenseBehavior> MAP_CODEC = MapCodec.unit(INSTANCE);

    private PlaceMinecartContraptionDispenseBehavior() {
    }

    @Override
    public DispenseResult execute(BlockSource source, ItemStack stack) {
        Direction direction = source.state().getValue(DispenserBlock.FACING);
        ServerLevel level = source.level();
        BlockPos front = source.pos().relative(direction);
        BlockState frontState = level.getBlockState(front);
        double yOffset;
        if (frontState.is(BlockTags.RAILS)) {
            yOffset = getRailShape(frontState).isSlope() ? 0.6 : 0.1;
        } else {
            BlockState belowState = level.getBlockState(front.below());
            if (!frontState.isAir() || !belowState.is(BlockTags.RAILS)) {
                return DispenseResult.failure();
            }
            yOffset = direction != Direction.DOWN && getRailShape(belowState).isSlope() ? -0.4 : -0.9;
        }

        Vec3 center = source.center();
        AbstractMinecart minecart = AbstractMinecart.createMinecart(
            level,
            center.x() + direction.getStepX() * 1.125,
            Math.floor(center.y()) + direction.getStepY() + yOffset,
            center.z() + direction.getStepZ() * 1.125,
            EntitySpawnReason.DISPENSER,
            stack,
            null
        );
        if (minecart == null) {
            return DispenseResult.failure();
        }
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            minecart.setCustomName(stack.getHoverName());
        }
        level.addFreshEntity(minecart);
        MinecartContraptionItem.addContraptionToMinecart(level, stack, minecart, direction);

        stack.shrink(1);
        return DispenseResult.success(stack);
    }

    private static RailShape getRailShape(BlockState state) {
        return state.getBlock() instanceof BaseRailBlock rail ? state.getValue(rail.getShapeProperty()) :
            RailShape.NORTH_SOUTH;
    }

    @Override
    public MapCodec<PlaceMinecartContraptionDispenseBehavior> codec() {
        return MAP_CODEC;
    }
}
