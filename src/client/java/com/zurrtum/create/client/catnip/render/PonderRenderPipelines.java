package com.zurrtum.create.client.catnip.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.function.Function;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.gui.GuiPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.Optional;

import static com.zurrtum.create.client.ponder.Ponder.MOD_ID;

public class PonderRenderPipelines {
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    public static final Optional<DepthStencilState> DEFAULT_TEST_NOT_WRITE = Optional.of(new DepthStencilState(
        CompareOp.GREATER_THAN_OR_EQUAL,
        false
    ));
    private static final Identifier ENTITY_BLOCK_ID = Identifier.fromNamespaceAndPath(MOD_ID, "entity_block");
    public static final Snippet ENTITY_BLOCK_NO_FORMAT_SNIPPET = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
        .withVertexShader(ENTITY_BLOCK_ID).withFragmentShader(ENTITY_BLOCK_ID)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2).withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withDepthStencilState(DepthStencilState.DEFAULT).buildSnippet();
    public static final Snippet OIT_ENTITY_BLOCK_NO_FORMAT_SNIPPET = RenderPipeline.builder()
        .withVertexShader(ENTITY_BLOCK_ID).withFragmentShader(ENTITY_BLOCK_ID)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.FOG)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0).withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withDepthStencilState(DEFAULT_TEST_NOT_WRITE).withShaderDefine("ALPHA_CUTOUT", 0.1F).buildSnippet();
    public static final Snippet ENTITY_BLOCK_SNIPPET = RenderPipeline.builder(ENTITY_BLOCK_NO_FORMAT_SNIPPET)
        .withVertexBinding(0, DefaultVertexFormat.ENTITY).buildSnippet();
    public static final Snippet ENTITY_BLOCK_LIGHT_SNIPPET = RenderPipeline.builder(ENTITY_BLOCK_NO_FORMAT_SNIPPET)
        .withVertexBinding(0, DefaultVertexFormat.BLOCK).buildSnippet();
    public static final Snippet OIT_ENTITY_BLOCK_SNIPPET = RenderPipeline.builder(OIT_ENTITY_BLOCK_NO_FORMAT_SNIPPET)
        .withVertexBinding(0, DefaultVertexFormat.ENTITY).buildSnippet();
    public static final Snippet OIT_ENTITY_BLOCK_LIGHT_SNIPPET = RenderPipeline.builder(
        OIT_ENTITY_BLOCK_NO_FORMAT_SNIPPET).withVertexBinding(0, DefaultVertexFormat.BLOCK).buildSnippet();
    public static final RenderPipeline ENTITY_BLOCK_SOLID = PrecompiledPipelines.register(RenderPipeline.builder(ENTITY_BLOCK_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/entity_block_solid")).withShaderDefine("OVERWORLD")
        .withColorTargetState(ColorTargetState.DEFAULT).build());
    public static final RenderPipeline ENTITY_BLOCK_CUTOUT = PrecompiledPipelines.register(RenderPipeline.builder(ENTITY_BLOCK_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/entity_block_cutout")).withShaderDefine("OVERWORLD").withShaderDefine("ALPHA_CUTOUT", 0.5F)
        .withColorTargetState(ColorTargetState.DEFAULT).build());
    public static final OitPipelines ENTITY_BLOCK_TRANSLUCENT = OitPipelines.create(
        RenderPipeline.builder(ENTITY_BLOCK_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/entity_block_translucent")).withShaderDefine("OVERWORLD").withShaderDefine("ALPHA_CUTOUT", 0.1F)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build(),
        Identifier.fromNamespaceAndPath(MOD_ID, "entity_block_translucent"),
        RenderPipeline.builder(OIT_ENTITY_BLOCK_SNIPPET).withShaderDefine("OVERWORLD").buildSnippet(),
        accumulate -> accumulate.withBindGroupLayout(BindGroupLayouts.SAMPLER2)
    );
    public static final RenderPipeline ENTITY_BLOCK_LIGHT_SOLID = PrecompiledPipelines.register(RenderPipeline.builder(ENTITY_BLOCK_LIGHT_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/entity_block_light_solid"))
        .withColorTargetState(ColorTargetState.DEFAULT).build());
    public static final RenderPipeline ENTITY_BLOCK_LIGHT_CUTOUT = PrecompiledPipelines.register(RenderPipeline.builder(ENTITY_BLOCK_LIGHT_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/entity_block_light_cutout")).withShaderDefine("ALPHA_CUTOUT", 0.5F)
        .withColorTargetState(ColorTargetState.DEFAULT).build());
    public static final OitPipelines ENTITY_BLOCK_LIGHT_TRANSLUCENT = OitPipelines.create(
        RenderPipeline.builder(ENTITY_BLOCK_LIGHT_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/entity_block_light_translucent")).withShaderDefine("ALPHA_CUTOUT", 0.1F)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build(),
        Identifier.fromNamespaceAndPath(MOD_ID, "entity_block_light_translucent"),
        OIT_ENTITY_BLOCK_LIGHT_SNIPPET,
        accumulate -> accumulate.withBindGroupLayout(BindGroupLayouts.SAMPLER2)
    );
    public static final RenderPipeline NETHER_ENTITY_BLOCK_SOLID = PrecompiledPipelines.register(RenderPipeline.builder(ENTITY_BLOCK_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/nether_entity_block_solid")).withShaderDefine("NETHER")
        .withColorTargetState(ColorTargetState.DEFAULT).build());
    public static final RenderPipeline NETHER_ENTITY_BLOCK_CUTOUT = PrecompiledPipelines.register(RenderPipeline.builder(ENTITY_BLOCK_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/nether_entity_block_cutout")).withShaderDefine("NETHER").withShaderDefine("ALPHA_CUTOUT", 0.5F)
        .withColorTargetState(ColorTargetState.DEFAULT).build());
    public static final OitPipelines NETHER_ENTITY_BLOCK_TRANSLUCENT = OitPipelines.create(
        RenderPipeline.builder(ENTITY_BLOCK_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/nether_entity_block_translucent")).withShaderDefine("NETHER").withShaderDefine("ALPHA_CUTOUT", 0.1F)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build(),
        Identifier.fromNamespaceAndPath(MOD_ID, "nether_entity_block_translucent"),
        RenderPipeline.builder(OIT_ENTITY_BLOCK_SNIPPET).withShaderDefine("NETHER").buildSnippet(),
        accumulate -> accumulate.withBindGroupLayout(BindGroupLayouts.SAMPLER2)
    );
    public static final RenderPipeline NETHER_ENTITY_BLOCK_LIGHT_SOLID = PrecompiledPipelines.register(RenderPipeline.builder(ENTITY_BLOCK_LIGHT_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/nether_entity_block_light_solid")).withShaderDefine("NETHER_LIGHT")
        .withColorTargetState(ColorTargetState.DEFAULT).build());
    public static final RenderPipeline NETHER_ENTITY_BLOCK_LIGHT_CUTOUT = PrecompiledPipelines.register(RenderPipeline.builder(ENTITY_BLOCK_LIGHT_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/nether_entity_block_light_cutout")).withShaderDefine("NETHER_LIGHT").withShaderDefine("ALPHA_CUTOUT", 0.5F)
        .withColorTargetState(ColorTargetState.DEFAULT).build());
    public static final OitPipelines NETHER_ENTITY_BLOCK_LIGHT_TRANSLUCENT = OitPipelines.create(
        RenderPipeline.builder(ENTITY_BLOCK_LIGHT_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/nether_entity_block_light_translucent")).withShaderDefine("NETHER_LIGHT").withShaderDefine("ALPHA_CUTOUT", 0.1F)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build(),
        Identifier.fromNamespaceAndPath(MOD_ID, "nether_entity_block_light_translucent"),
        RenderPipeline.builder(OIT_ENTITY_BLOCK_LIGHT_SNIPPET).withShaderDefine("NETHER_LIGHT").buildSnippet(),
        accumulate -> accumulate.withBindGroupLayout(BindGroupLayouts.SAMPLER2)
    );
    public static final RenderPipeline GUI = PrecompiledPipelines.register(RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/gui"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withVertexShader("core/gui").withFragmentShader("core/gui")
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR).withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withDepthStencilState(DEFAULT_TEST_NOT_WRITE).build());
    public static final Function<@Nullable OitStage, RenderPipeline> ENTITY_TRANSLUCENT_CULL = PrecompiledPipelines.registerOit(
        entityTranslucent("ponder_translucent_cull", EntityRenderPipelineVariant.Lighting.DEFAULT, true));
    public static final Function<@Nullable OitStage, RenderPipeline> ENTITY_TRANSLUCENT = PrecompiledPipelines.registerOit(
        entityTranslucent("ponder_translucent", EntityRenderPipelineVariant.Lighting.PER_FACE, false));
    private static final Snippet GUI_SHAPE_SNIPPET = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
        .withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withVertexShader("core/position_color").withFragmentShader("core/position_color")
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR).withCull(false).buildSnippet();
    public static final GuiPipeline GUI_QUADS = guiShape("gui_quads", PrimitiveTopology.QUADS);
    public static final GuiPipeline GUI_TRIANGLES = guiShape("gui_triangles", PrimitiveTopology.TRIANGLES);
    public static final GuiPipeline GUI_TRIANGLE_FAN = guiShape("gui_triangle_fan", PrimitiveTopology.TRIANGLE_FAN);
    public static final GuiPipeline GUI_TRIANGLE_STRIP = guiShape(
        "gui_triangle_strip",
        PrimitiveTopology.TRIANGLE_STRIP
    );

    private static GuiPipeline guiShape(String name, PrimitiveTopology topology) {
        RenderPipeline pipeline = PrecompiledPipelines.registerGui(RenderPipeline.builder(GUI_SHAPE_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/" + name)).withPrimitiveTopology(topology)
            .build());
        return GuiPipeline.of(() -> pipeline);
    }

    /**
     * Vanilla's translucent entity pipelines, without depth writes.
     */
    private static Function<@Nullable OitStage, RenderPipeline> entityTranslucent(
        String name,
        EntityRenderPipelineVariant.Lighting lighting,
        boolean cull
    ) {
        EntityRenderPipelineVariant variant = new EntityRenderPipelineVariant(
            name,
            new ColorTargetState(BlendFunction.TRANSLUCENT),
            new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false),
            lighting,
            true,
            true,
            true,
            cull,
            false,
            false,
            false,
            false,
            false
        );
        return stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(variant, stage));
    }
}
