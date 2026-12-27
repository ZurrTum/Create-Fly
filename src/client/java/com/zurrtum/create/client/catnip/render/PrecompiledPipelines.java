package com.zurrtum.create.client.catnip.render;

import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.oit.OitStage;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Pipelines compiled during resource loading, so their first use does not stall a frame.
 */
public final class PrecompiledPipelines {
    private static final List<RenderPipeline> LEVEL = new ArrayList<>();
    private static final List<RenderPipeline> GUI = new ArrayList<>();
    private static final List<Function<@Nullable OitStage, RenderPipeline>> OIT = new ArrayList<>();

    private PrecompiledPipelines() {
    }

    public static RenderPipeline register(RenderPipeline pipeline) {
        LEVEL.add(pipeline);
        return pipeline;
    }

    public static RenderPipeline registerGui(RenderPipeline pipeline) {
        GUI.add(pipeline);
        return pipeline;
    }

    public static <T extends Function<@Nullable OitStage, RenderPipeline>> T registerOit(T pipelines) {
        OIT.add(pipelines);
        return pipelines;
    }

    public static List<PipelineCache.Key> keys(boolean improvedTransparency) {
        List<PipelineCache.Key> keys = new ArrayList<>();
        for (RenderPipeline pipeline : LEVEL) {
            keys.add(new PipelineCache.Key(pipeline, RenderPassLayouts.COLOR_DEPTH.subpass(0)));
        }
        for (RenderPipeline pipeline : GUI) {
            keys.add(new PipelineCache.Key(pipeline, RenderPassLayouts.COLOR_ONLY.subpass(0)));
        }
        for (Function<@Nullable OitStage, RenderPipeline> pipelines : OIT) {
            keys.add(new PipelineCache.Key(pipelines.apply(null), RenderPassLayouts.COLOR_DEPTH.subpass(0)));
            if (improvedTransparency) {
                for (OitStage stage : OitStage.values()) {
                    keys.add(new PipelineCache.Key(pipelines.apply(stage), stage.subpass()));
                }
            }
        }
        return keys;
    }
}
