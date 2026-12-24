package com.zurrtum.create.client.catnip.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zurrtum.create.client.model.NormalsBakedQuad;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.ARGB;
import org.joml.Vector3fc;

/**
 * Writes block and fluid quads as plain vertices, which vanilla only does for chunk sections in their own format.
 */
public final class BlockQuads {
    public static final PoseStack.Pose IDENTITY = new PoseStack().last();

    private BlockQuads() {
    }

    public static void put(VertexConsumer consumer, float x, float y, float z, BakedQuad quad, QuadInstance instance) {
        Vector3fc normal = quad.direction().getUnitVec3f();
        if ((Object) quad instanceof NormalsBakedQuad normals) {
            normal = normals.create$getNormal(normal);
        }
        int lightEmission = quad.materialInfo().lightEmission();
        for (int vertex = 0; vertex < 4; vertex++) {
            Vector3fc pos = quad.position(vertex);
            long uv = quad.packedUV(vertex);
            consumer.addVertex(
                pos.x() + x,
                pos.y() + y,
                pos.z() + z,
                ARGB.scaleRGB(instance.getColor(), instance.getBrightness(vertex)),
                UVPair.unpackU(uv),
                UVPair.unpackV(uv),
                instance.overlayCoords(),
                instance.getLightCoordsWithEmission(vertex, lightEmission),
                normal.x(),
                normal.y(),
                normal.z()
            );
        }
    }

    public static void putFluid(
        VertexConsumer consumer,
        float x,
        float y,
        float z,
        BakedQuad quad,
        int tint,
        int brightness,
        int light
    ) {
        int color = ARGB.scaleRGB(tint, brightness);
        for (int vertex = 0; vertex < 4; vertex++) {
            Vector3fc pos = quad.position(vertex);
            long uv = quad.packedUV(vertex);
            consumer.addVertex(
                pos.x() + x,
                pos.y() + y,
                pos.z() + z,
                color,
                UVPair.unpackU(uv),
                UVPair.unpackV(uv),
                OverlayTexture.NO_OVERLAY,
                light,
                0,
                1,
                0
            );
        }
    }
}
