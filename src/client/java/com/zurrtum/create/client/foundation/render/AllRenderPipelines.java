package com.zurrtum.create.client.foundation.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.*;
import com.zurrtum.create.client.catnip.render.OitPipelines;
import com.zurrtum.create.client.catnip.render.PonderRenderPipelines;
import com.zurrtum.create.client.catnip.render.PrecompiledPipelines;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.ParticleRenderPipelineVariant;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

import static com.zurrtum.create.Create.MOD_ID;

public class AllRenderPipelines {
    public static final Identifier GLOWING_ID = Identifier.fromNamespaceAndPath(MOD_ID, "core/glowing_shader");
    public static final RenderPipeline.Snippet GLOWING_SNIPPET = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
        .withVertexShader(GLOWING_ID).withFragmentShader(GLOWING_ID)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2).withVertexBinding(0, DefaultVertexFormat.BLOCK)
        .withPrimitiveTopology(PrimitiveTopology.QUADS).withDepthStencilState(DepthStencilState.DEFAULT).buildSnippet();
    private static final EntityRenderPipelineVariant ADDITIVE_VARIANT = new EntityRenderPipelineVariant(
        "create_additive",
        new ColorTargetState(BlendFunction.ADDITIVE),
        DepthStencilState.DEFAULT,
        EntityRenderPipelineVariant.Lighting.NONE,
        true,
        false,
        true,
        false,
        false,
        true,
        false,
        false,
        true
    );
    public static final Function<@Nullable OitStage, RenderPipeline> ADDITIVE = PrecompiledPipelines.registerOit(stage -> RenderPipelines.entity(
        new RenderPipelines.EntityParameters(ADDITIVE_VARIANT, stage)));
    public static final RenderPipeline GLOWING = PrecompiledPipelines.register(RenderPipeline.builder(GLOWING_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/glowing"))
        .withColorTargetState(ColorTargetState.DEFAULT).build());
    public static final OitPipelines GLOWING_TRANSLUCENT = OitPipelines.create(
        RenderPipeline.builder(GLOWING_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/glowing_translucent"))
            .withShaderDefine("ALPHA_CUTOUT", 0.1F)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build(),
        Identifier.fromNamespaceAndPath(MOD_ID, "glowing_translucent"),
        RenderPipeline.builder().withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.FOG).withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexShader(GLOWING_ID).withFragmentShader(GLOWING_ID).withVertexBinding(0, DefaultVertexFormat.BLOCK)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(PonderRenderPipelines.DEFAULT_TEST_NOT_WRITE).withShaderDefine("ALPHA_CUTOUT", 0.1F)
            .buildSnippet(),
        accumulate -> accumulate.withBindGroupLayout(BindGroupLayouts.SAMPLER2)
    );
    public static final RenderPipeline CUBE = PrecompiledPipelines.register(RenderPipelines.particle(new RenderPipelines.ParticleParameters(
        new ParticleRenderPipelineVariant(
            "create_cube",
            new ColorTargetState(new BlendFunction(
                BlendFactor.SRC_ALPHA,
                BlendFactor.ONE_MINUS_SRC_ALPHA,
                BlendFactor.SRC_ALPHA,
                BlendFactor.ONE_MINUS_SRC_ALPHA
            )),
            new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false),
            false,
            true
        ), null
    )));
}
