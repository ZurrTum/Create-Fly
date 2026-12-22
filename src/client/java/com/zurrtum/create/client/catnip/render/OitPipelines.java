package com.zurrtum.create.client.catnip.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A pipeline together with its order independent transparency stages, usable directly as a render type's pipeline provider.
 */
public record OitPipelines(RenderPipeline pipeline, RenderPipeline depthBounds, RenderPipeline transmittance,
                           RenderPipeline accumulate) implements Function<@Nullable OitStage, RenderPipeline> {
    public static OitPipelines create(
        RenderPipeline pipeline,
        Identifier id,
        RenderPipeline.Snippet snippet,
        Consumer<RenderPipeline.Builder> accumulateModifier
    ) {
        RenderPipeline.Builder accumulate = RenderPipeline.builder(snippet, RenderPipelines.OIT_ACCUMULATE_SNIPPET)
            .withLocation(id.withPrefix("pipeline/oit_accumulate_"));
        accumulateModifier.accept(accumulate);
        return PrecompiledPipelines.registerOit(new OitPipelines(
            pipeline,
            RenderPipeline.builder(snippet, RenderPipelines.OIT_DEPTH_BOUNDS_SNIPPET)
                .withLocation(id.withPrefix("pipeline/oit_depth_bounds_")).build(),
            RenderPipeline.builder(snippet, RenderPipelines.OIT_TRANSMITTANCE_SNIPPET)
                .withLocation(id.withPrefix("pipeline/oit_transmittance_")).build(),
            accumulate.build()
        ));
    }

    @Override
    public RenderPipeline apply(@Nullable OitStage stage) {
        return switch (stage) {
            case null -> pipeline;
            case DEPTH_BOUNDS -> depthBounds;
            case TRANSMITTANCE -> transmittance;
            case ACCUMULATE -> accumulate;
        };
    }
}
