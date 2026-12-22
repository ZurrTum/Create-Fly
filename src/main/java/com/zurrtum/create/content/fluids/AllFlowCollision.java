package com.zurrtum.create.content.fluids;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllFluids;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.HashMap;
import java.util.Map;

public class AllFlowCollision {
    public static final Map<FlowEntry, BlockState> Flow = new HashMap<>();
    public static final Map<SpillEntry, BlockState> Spill = new HashMap<>();

    public static void register() {
        Flow.put(new FlowEntry(Fluids.WATER, Fluids.LAVA), Blocks.COBBLESTONE.defaultBlockState());
        Flow.put(new FlowEntry(Fluids.LAVA, AllFluids.HONEY), AllBlocks.LIMESTONE.defaultBlockState());
        Flow.put(new FlowEntry(Fluids.LAVA, AllFluids.CHOCOLATE), AllBlocks.SCORIA.defaultBlockState());
        Spill.put(new SpillEntry(Fluids.LAVA, true, Fluids.WATER), Blocks.OBSIDIAN.defaultBlockState());
        Spill.put(new SpillEntry(Fluids.LAVA, false, Fluids.WATER), Blocks.COBBLESTONE.defaultBlockState());
        Spill.put(new SpillEntry(Fluids.WATER, true, Fluids.LAVA), Blocks.STONE.defaultBlockState());
        Spill.put(new SpillEntry(Fluids.WATER, false, Fluids.LAVA), Blocks.COBBLESTONE.defaultBlockState());
        Spill.put(new SpillEntry(AllFluids.HONEY, true, Fluids.LAVA), AllBlocks.LIMESTONE.defaultBlockState());
        Spill.put(new SpillEntry(AllFluids.CHOCOLATE, true, Fluids.LAVA), AllBlocks.SCORIA.defaultBlockState());
        Spill.put(new SpillEntry(Fluids.LAVA, false, AllFluids.HONEY), AllBlocks.LIMESTONE.defaultBlockState());
        Spill.put(new SpillEntry(Fluids.LAVA, false, AllFluids.CHOCOLATE), AllBlocks.SCORIA.defaultBlockState());
    }

    public record SpillEntry(Fluid worldFluid, boolean worldSource, Fluid pipeFluid) {
    }

    public record FlowEntry(Fluid firstFluid, Fluid secondFluid) {
        public FlowEntry {
            if (BuiltInRegistries.FLUID.getId(firstFluid) > BuiltInRegistries.FLUID.getId(secondFluid)) {
                Fluid swap = firstFluid;
                firstFluid = secondFluid;
                secondFluid = swap;
            }
        }
    }
}
