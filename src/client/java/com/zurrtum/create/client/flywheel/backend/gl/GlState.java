package com.zurrtum.create.client.flywheel.backend.gl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.opengl.GlCommandEncoder;
import com.mojang.renderpearl.backend.opengl.GlDevice;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.mojang.renderpearl.frontend.FrontendGpuDevice;
import org.lwjgl.opengl.GL33C;

public final class GlState {
    private GlState() {
    }

    public static GlDevice device() {
        return (GlDevice) ((FrontendGpuDevice) RenderSystem.getDevice()).backend;
    }

    /**
     * The state cache shared with vanilla. State it tracks must only be changed through it.
     */
    public static GlStateManager manager() {
        return device().stateManager();
    }

    /**
     * Hands the context back to vanilla, which sets a vertex array and program whenever it switches pipelines.
     */
    public static void release() {
        GL33C.glBindVertexArray(0);
        GL33C.glUseProgram(0);
        ((GlCommandEncoder) device().createCommandEncoder()).lastPipeline = null;
    }
}
