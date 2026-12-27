package com.zurrtum.create.foundation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

/**
 * Waterlog checklist: <br>
 * 1. createBlockStateDefinition -> add WATERLOGGED <br>
 * 2. constructor -> default WATERLOGGED to false <br>
 * 3. getFluidState -> return fluidState <br>
 * 4. getStateForPlacement -> call withWater <br>
 * 5. updateShape -> call updateWater
 */
public interface ProperWaterloggedBlock extends SimpleWaterloggedBlock {

    BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    default FluidState fluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : Fluids.EMPTY.defaultFluidState();
    }

    default void updateWater(LevelReader level, ScheduledTickAccess tickView, BlockState state, BlockPos pos) {
        if (state.getValue(BlockStateProperties.WATERLOGGED)) {
            tickView.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
    }

    @Nullable
    default BlockState withWater(@Nullable BlockState placementState, BlockPlaceContext ctx) {
        return withWater(ctx.getLevel(), placementState, ctx.getClickedPos());
    }

    @Nullable
    static BlockState withWater(LevelReader level, @Nullable BlockState placementState, BlockPos pos) {
        if (placementState == null) {
            return null;
        }
        FluidState ifluidstate = level.getFluidState(pos);
        if (placementState.isAir()) {
            return ifluidstate.isSourceOfType(Fluids.WATER) ? ifluidstate.createLegacyBlock() : placementState;
        }
        if (!(placementState.getBlock() instanceof SimpleWaterloggedBlock)) {
            return placementState;
        }
        return placementState.setValue(BlockStateProperties.WATERLOGGED, ifluidstate.isSourceOfType(Fluids.WATER));
    }

}