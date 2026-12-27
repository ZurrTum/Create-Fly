package com.zurrtum.create.client.vanillin.visuals;

import com.zurrtum.create.catnip.math.MathHelper;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationContext;
import com.zurrtum.create.client.flywheel.lib.instance.TransformedInstance;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import org.joml.Matrix4f;

public class TntMinecartVisual<T extends MinecartTNT> extends MinecartVisual<T> {
    private static final int WHITE_OVERLAY = OverlayTexture.pack(OverlayTexture.u(1.0F), 10);

    public TntMinecartVisual(VisualizationContext ctx, T entity, float partialTick) {
        super(ctx, entity, partialTick, ModelLayers.TNT_MINECART);
    }

    @Override
    protected void updateContents(TransformedInstance contents, Matrix4f pose, float partialTick) {
        int fuseTime = entity.getFuse();
        if (fuseTime > -1 && fuseTime - partialTick + 1.0F < 10.0F) {
            float f = 1.0F - (fuseTime - partialTick + 1.0F) / 10.0F;
            f = MathHelper.clamp(f, 0.0F, 1.0F);
            f *= f;
            f *= f;
            float scale = 1.0F + f * 0.3F;
            pose.scale(scale);
        }

        int overlay;
        if (fuseTime > -1 && fuseTime / 5 % 2 == 0) {
            overlay = WHITE_OVERLAY;
        } else {
            overlay = OverlayTexture.NO_OVERLAY;
        }

        contents.setTransform(pose).overlay(overlay).setChanged();
    }
}
