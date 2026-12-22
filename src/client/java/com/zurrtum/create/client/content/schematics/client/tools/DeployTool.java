package com.zurrtum.create.client.content.schematics.client.tools;

import com.zurrtum.create.catnip.math.MathHelper;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.outliner.AABBOutline;
import com.zurrtum.create.client.content.schematics.client.SchematicTransformation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class DeployTool extends PlacementToolBase {

    @Override
    public void init() {
        super.init();
        selectionRange = -1;
    }

    @Override
    public void updateSelection(Minecraft mc) {
        if (schematicHandler.isActive() && selectionRange == -1) {
            selectionRange = (int) (schematicHandler.getBounds().getCenter().length() / 2);
            selectionRange = MathHelper.clamp(selectionRange, 1, 100);
        }
        selectIgnoreBlocks = InputConstants.isKeyDown(InputConstants.KEY_LCONTROL);
        super.updateSelection(mc);
    }

    @Override
    public void renderTool(Minecraft mc, PoseStack ms, SubmitNodeCollector queue, Vec3 camera) {
        super.renderTool(mc, ms, queue, camera);

        if (selectedPos == null) {
            return;
        }

        ms.pushPose();
        float pt = AnimationTickHolder.getPartialTicks();
        double x = Mth.lerp(pt, lastChasingSelectedPos.x, chasingSelectedPos.x);
        double y = Mth.lerp(pt, lastChasingSelectedPos.y, chasingSelectedPos.y);
        double z = Mth.lerp(pt, lastChasingSelectedPos.z, chasingSelectedPos.z);

        SchematicTransformation transformation = schematicHandler.getTransformation();
        AABB bounds = schematicHandler.getBounds();
        Vec3 center = bounds.getCenter();
        Vec3 rotationOffset = transformation.getRotationOffset(true);
        int centerX = (int) center.x;
        int centerZ = (int) center.z;

        Pose pose = ms.last();
        pose.translate((float) (x - centerX - camera.x), (float) (y - camera.y), (float) (z - centerZ - camera.z));
        float currentRotation = transformation.getCurrentRotation();
        if (currentRotation != 0) {
            pose.rotateYAround(
                Mth.DEG_TO_RAD * currentRotation,
                (float) (bounds.getXsize() / 2 + rotationOffset.x),
                (float) rotationOffset.y,
                (float) (bounds.getZsize() / 2 + rotationOffset.z)
            );
        }

        AABBOutline outline = schematicHandler.getOutline();
        outline.submit(mc, ms, queue, Vec3.ZERO, pt);
        outline.getParams().clearTextures();
        ms.popPose();
    }

    @Override
    public boolean handleMouseWheel(double delta) {
        if (!selectIgnoreBlocks) {
            return super.handleMouseWheel(delta);
        }
        selectionRange += delta;
        selectionRange = MathHelper.clamp(selectionRange, 1, 100);
        return true;
    }

    @Override
    public boolean handleRightClick(Minecraft mc) {
        if (selectedPos == null) {
            return super.handleRightClick(mc);
        }
        Vec3 center = schematicHandler.getBounds().getCenter();
        BlockPos target = selectedPos.offset(-((int) center.x), 0, -((int) center.z));

        ItemStack item = schematicHandler.getActiveSchematicItem();
        if (item != null) {
            item.set(AllDataComponents.SCHEMATIC_DEPLOYED, true);
            item.set(AllDataComponents.SCHEMATIC_ANCHOR, target);
            schematicHandler.getTransformation().startAt(target);
        }

        schematicHandler.getTransformation().moveTo(target);
        schematicHandler.markDirty();
        schematicHandler.deploy(mc);
        return true;
    }

}
