package com.zurrtum.create.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.pipeline.PipelineCache;
import com.zurrtum.create.client.catnip.render.PonderRenderTypes;
import com.zurrtum.create.client.catnip.render.PrecompiledPipelines;
import com.zurrtum.create.client.foundation.render.CreateRenderTypes;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.stream.Stream;

@Mixin(RenderPipelines.class)
public class RenderPipelinesMixin {
    @ModifyReturnValue(method = "dynamicPipelinesToPrecompile(Lnet/minecraft/client/renderer/ShaderManager$PipelineCompilationContext;)Ljava/util/stream/Stream;", at = @At("RETURN"))
    private static Stream<PipelineCache.Key> create$addPipelines(
        Stream<PipelineCache.Key> pipelines,
        ShaderManager.PipelineCompilationContext context
    ) {
        PonderRenderTypes.init();
        CreateRenderTypes.init();
        return Stream.concat(pipelines, PrecompiledPipelines.keys(context.options().improvedTransparency).stream());
    }
}
