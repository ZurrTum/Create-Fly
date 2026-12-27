package com.zurrtum.create.client.mixin;

import org.spongepowered.asm.mixin.Unique;
import net.minecraft.client.renderer.pipeline.variant.ParticleRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.BlockRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.zurrtum.create.client.catnip.render.PonderRenderPipelines;
import com.zurrtum.create.client.foundation.render.AllRenderPipelines;
import it.unimi.dsi.fastutil.Function;
import net.irisshaders.iris.pipeline.IrisPipelines;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.pipeline.programs.ShaderKey;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IrisPipelines.class)
public abstract class IrisPipelinesMixin {
    @Shadow(remap = false)
    private static void assignToShadow(RenderPipeline pipeline, Function<IrisRenderingPipeline, ShaderKey> o) {
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void add(CallbackInfo ci) {
        IrisPipelines.copyPipeline(entity(EntityRenderPipelineVariant.CUTOUT_CULL), PonderRenderPipelines.ENTITY_BLOCK_SOLID);
        IrisPipelines.copyPipeline(entity(EntityRenderPipelineVariant.CUTOUT_CULL), PonderRenderPipelines.ENTITY_BLOCK_CUTOUT);
        IrisPipelines.copyPipeline(entity(EntityRenderPipelineVariant.TRANSLUCENT_CULL), PonderRenderPipelines.ENTITY_BLOCK_TRANSLUCENT.pipeline());
        IrisPipelines.copyPipeline(block(BlockRenderPipelineVariant.SOLID), PonderRenderPipelines.ENTITY_BLOCK_LIGHT_SOLID);
        IrisPipelines.copyPipeline(block(BlockRenderPipelineVariant.CUTOUT), PonderRenderPipelines.ENTITY_BLOCK_LIGHT_CUTOUT);
        IrisPipelines.copyPipeline(block(BlockRenderPipelineVariant.TRANSLUCENT), PonderRenderPipelines.ENTITY_BLOCK_LIGHT_TRANSLUCENT.pipeline());
        IrisPipelines.copyPipeline(entity(EntityRenderPipelineVariant.CUTOUT_CULL), PonderRenderPipelines.NETHER_ENTITY_BLOCK_SOLID);
        IrisPipelines.copyPipeline(entity(EntityRenderPipelineVariant.CUTOUT_CULL), PonderRenderPipelines.NETHER_ENTITY_BLOCK_CUTOUT);
        IrisPipelines.copyPipeline(entity(EntityRenderPipelineVariant.TRANSLUCENT_CULL), PonderRenderPipelines.NETHER_ENTITY_BLOCK_TRANSLUCENT.pipeline());
        IrisPipelines.copyPipeline(block(BlockRenderPipelineVariant.SOLID), PonderRenderPipelines.NETHER_ENTITY_BLOCK_LIGHT_SOLID);
        IrisPipelines.copyPipeline(block(BlockRenderPipelineVariant.CUTOUT), PonderRenderPipelines.NETHER_ENTITY_BLOCK_LIGHT_CUTOUT);
        IrisPipelines.copyPipeline(block(BlockRenderPipelineVariant.TRANSLUCENT), PonderRenderPipelines.NETHER_ENTITY_BLOCK_LIGHT_TRANSLUCENT.pipeline());
        IrisPipelines.copyPipeline(entity(EntityRenderPipelineVariant.TRANSLUCENT_CULL), PonderRenderPipelines.ENTITY_TRANSLUCENT_CULL.apply(null));
        IrisPipelines.copyPipeline(entity(EntityRenderPipelineVariant.TRANSLUCENT), PonderRenderPipelines.ENTITY_TRANSLUCENT.apply(null));
        IrisPipelines.copyPipeline(particle(ParticleRenderPipelineVariant.TRANSLUCENT), AllRenderPipelines.CUBE);
        IrisPipelines.assignPipeline(AllRenderPipelines.GLOWING, ShaderKey.BLOCK_ENTITY_BRIGHT);
        IrisPipelines.assignPipeline(AllRenderPipelines.GLOWING_TRANSLUCENT.pipeline(), ShaderKey.BE_TRANSLUCENT);
        IrisPipelines.assignPipeline(AllRenderPipelines.ADDITIVE.apply(null), ShaderKey.BE_TRANSLUCENT);
        assignToShadow(AllRenderPipelines.ADDITIVE.apply(null), p -> ShaderKey.SHADOW_TRANSLUCENT);
        assignToShadow(AllRenderPipelines.GLOWING, p -> ShaderKey.SHADOW_LIGHTNING);
        assignToShadow(AllRenderPipelines.GLOWING_TRANSLUCENT.pipeline(), p -> ShaderKey.SHADOW_LIGHTNING);
    }

    @Unique
    private static RenderPipeline entity(EntityRenderPipelineVariant variant) {
        return RenderPipelines.entity(new RenderPipelines.EntityParameters(variant, null));
    }

    @Unique
    private static RenderPipeline block(BlockRenderPipelineVariant variant) {
        return RenderPipelines.block(new RenderPipelines.BlockParameters(variant, null));
    }

    @Unique
    private static RenderPipeline particle(ParticleRenderPipelineVariant variant) {
        return RenderPipelines.particle(new RenderPipelines.ParticleParameters(variant, null));
    }
}
