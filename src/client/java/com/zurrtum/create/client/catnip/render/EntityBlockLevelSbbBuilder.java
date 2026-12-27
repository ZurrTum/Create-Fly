package com.zurrtum.create.client.catnip.render;

import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;

public class EntityBlockLevelSbbBuilder extends EntityBlockSbbBuilder implements FluidRenderer.Output {
    private int fluidX, fluidY, fluidZ;

    public EntityBlockLevelSbbBuilder() {
        super();
    }

    public EntityBlockLevelSbbBuilder(EntityBlockSbbBuilder builder) {
        super(builder);
    }

    public void prepareForFluid(BlockPos pos) {
        fluidX = pos.getX() & -16;
        fluidY = pos.getY() & -16;
        fluidZ = pos.getZ() & -16;
    }

    @Override
    public void put(
        ChunkSectionLayer layer,
        float x,
        float y,
        float z,
        BakedQuad quad,
        int tintColor,
        int brightness,
        int lightCoords
    ) {
        BlockQuads.putFluid(
            buffers[layer.ordinal()],
            fluidX + x,
            fluidY + y,
            fluidZ + z,
            quad,
            tintColor,
            brightness,
            lightCoords
        );
    }
}
