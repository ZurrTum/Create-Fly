package com.zurrtum.create.infrastructure.fluids;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

public class FluidEntry {
    public final FlowableFluid fluid;
    public @Nullable FluidBlock block;

    public FluidEntry() {
        this(FlowableFluid.properties());
    }

    public FluidEntry(Fluid.Properties properties) {
        fluid = new EntryFluid(properties);
    }

    private class EntryFluid extends FlowableFluid {
        private EntryFluid(Fluid.Properties properties) {
            super(properties);
        }

        @Override
        public BlockState createLegacyBlock(FluidState state) {
            if (block == null) {
                return Blocks.AIR.defaultBlockState();
            }
            return block.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
        }
    }
}
