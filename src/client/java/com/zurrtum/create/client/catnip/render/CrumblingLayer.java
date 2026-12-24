package com.zurrtum.create.client.catnip.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.ModelBakery;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Block breaking cracks for block entities drawn without Flywheel, which vanilla only adds to entity models.
 */
public class CrumblingLayer {
    private static @Nullable CrumblingOverlay current;

    public static void begin(@Nullable CrumblingOverlay overlay) {
        current = overlay;
    }

    public static void end() {
        current = null;
    }

    static void submit(
        PoseStack matrices,
        OrderedSubmitNodeCollector queue,
        RenderType type,
        CustomGeometryRenderer renderer
    ) {
        CrumblingOverlay overlay = current;
        if (overlay == null || !type.affectsCrumbling()) {
            return;
        }
        // Submits of one phase are not sorted by type, so the cracks go one order after the geometry they cover.
        SubmitNodeCollection collection;
        if (queue instanceof SubmitNodeStorage storage) {
            collection = storage.order(1);
        } else if (queue instanceof SubmitNodeCollection) {
            collection = (SubmitNodeCollection) queue;
        } else {
            return;
        }
        boolean translucent = type.hasBlending();
        List<RenderType> types = translucent && Minecraft.getInstance().gameRenderer.useImprovedTransparency() ? ModelBakery.DESTROY_TYPES_OIT : ModelBakery.DESTROY_TYPES;
        SimpleFeatureRenderPhase phase = translucent ? collection.breakingOverlay : collection.solid;
        phase.submit(new CustomFeatureRenderer.Submit(
            matrices.last().copy(),
            types.get(overlay.progress()),
            (pose, buffer) -> renderer.render(pose, new QuadDecalGenerator(buffer, overlay.cameraPose()))
        ));
    }

    /**
     * The decal is projected along the face normal, which light layers do not provide, so it is taken from the quad.
     */
    private static class QuadDecalGenerator extends SheetedDecalTextureGenerator {
        private final Vector3f[] corners = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
        private final Vector3f edge = new Vector3f();
        private final Vector3f normal = new Vector3f();
        private int size;

        private QuadDecalGenerator(VertexConsumer delegate, Pose cameraPose) {
            super(delegate, cameraPose, 1);
        }

        @Override
        public void addVertex(
            float x,
            float y,
            float z,
            int color,
            float u,
            float v,
            int overlay,
            int light,
            float nx,
            float ny,
            float nz
        ) {
            corners[size++].set(x, y, z);
            if (size < 4) {
                return;
            }
            size = 0;
            corners[2].sub(corners[0], normal).cross(corners[3].sub(corners[1], edge)).normalize();
            for (Vector3f corner : corners) {
                super.addVertex(
                    corner.x,
                    corner.y,
                    corner.z,
                    color,
                    u,
                    v,
                    overlay,
                    light,
                    normal.x,
                    normal.y,
                    normal.z
                );
            }
        }
    }
}
