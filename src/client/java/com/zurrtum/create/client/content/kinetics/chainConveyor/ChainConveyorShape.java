package com.zurrtum.create.client.content.kinetics.chainConveyor;

import com.zurrtum.create.catnip.math.MathHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import com.zurrtum.create.AllShapes;
import com.zurrtum.create.catnip.math.VecHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public abstract class ChainConveyorShape {

    @Nullable
    public abstract Vec3 intersect(Vec3 from, Vec3 to);

    public abstract float getChainPosition(Vec3 intersection);

    protected abstract void submitOutline(
        Minecraft mc,
        BlockPos anchor,
        PoseStack ms,
        SubmitNodeCollector queue,
        float width
    );

    public abstract Vec3 getVec(BlockPos anchor, float position);

    public static class ChainConveyorOBB extends ChainConveyorShape {

        public BlockPos connection;
        double yaw, pitch;
        AABB bounds;
        Vec3 pivot;
        final double radius = 0.175;
        VoxelShape voxelShape;

        public ChainConveyorOBB(BlockPos connection, Vec3 start, Vec3 end) {
            this.connection = connection;
            Vec3 diff = end.subtract(start);
            double d = diff.length();
            double dxz = diff.multiply(1, 0, 1).length();
            yaw = Mth.RAD_TO_DEG * Mth.atan2(diff.x, diff.z);
            pitch = Mth.RAD_TO_DEG * Mth.atan2(-diff.y, dxz);
            bounds = new AABB(start, start).expandTowards(0, 0, d).inflate(radius, radius, 0);
            pivot = start;
            voxelShape = Shapes.create(bounds);
        }

        @Override
        public Vec3 intersect(Vec3 from, Vec3 to) {
            from = counterTransform(from);
            to = counterTransform(to);

            Vec3 result = bounds.clip(from, to).orElse(null);
            if (result == null) {
                return null;
            }

            result = transform(result);
            return result;
        }

        private Vec3 counterTransform(Vec3 from) {
            from = from.subtract(pivot);
            from = VecHelper.rotate(from, -yaw, Direction.Axis.Y);
            from = VecHelper.rotate(from, -pitch, Direction.Axis.X);
            from = from.add(pivot);
            return from;
        }

        private Vec3 transform(Vec3 result) {
            result = result.subtract(pivot);
            result = VecHelper.rotate(result, pitch, Direction.Axis.X);
            result = VecHelper.rotate(result, yaw, Direction.Axis.Y);
            result = result.add(pivot);
            return result;
        }

        @Override
        public void submitOutline(Minecraft mc, BlockPos anchor, PoseStack ms, SubmitNodeCollector queue, float width) {
            Pose pose = ms.last();
            float x = (float) pivot.x;
            float y = (float) pivot.y;
            float z = (float) pivot.z;
            pose.translate(x, y, z);
            if (yaw != 0) {
                pose.rotate(Axis.YP, Mth.DEG_TO_RAD * (float) yaw);
            }
            if (pitch != 0) {
                pose.rotate(Axis.XP, Mth.DEG_TO_RAD * (float) pitch);
            }
            pose.translate(-x, -y, -z);
            RenderType blockOutlineRenderType;
            if (mc.gameRenderer.useImprovedTransparency()) {
                blockOutlineRenderType = RenderTypes.linesTranslucentNoDepthWrite();
            } else {
                blockOutlineRenderType = RenderTypes.linesTranslucent();
            }
            queue.submitShapeOutline(ms, voxelShape, blockOutlineRenderType, 0x66000000, width, true);
        }

        @Override
        public float getChainPosition(Vec3 intersection) {
            int dots = (int) Math.round(Vec3.atLowerCornerOf(connection).length() - 3);
            double length = bounds.getZsize();
            double selection = Math.min(bounds.getZsize(), intersection.distanceTo(pivot));

            double margin = length - dots;
            selection = MathHelper.clamp(selection - margin, 0, length - margin * 2);
            selection = Math.round(selection);

            return (float) (selection + margin + 0.025);
        }

        @Override
        public Vec3 getVec(BlockPos anchor, float position) {
            float x = (float) bounds.getCenter().x;
            float y = (float) bounds.getCenter().y;
            Vec3 from = new Vec3(x, y, bounds.minZ);
            Vec3 to = new Vec3(x, y, bounds.maxZ);
            Vec3 point = from.lerp(to, MathHelper.clamp(position / from.distanceTo(to), 0, 1));
            point = transform(point);
            return point.add(Vec3.atLowerCornerOf(anchor));
        }
    }

    public static class ChainConveyorBB extends ChainConveyorShape {

        Vec3 lb, rb;
        final double radius = 0.875;
        AABB bounds;

        public ChainConveyorBB(Vec3 center) {
            lb = center.add(0, 0, 0);
            rb = center.add(0, 0.5, 0);
            bounds = new AABB(lb, rb).inflate(1, 0, 1);
        }

        @Override
        @Nullable
        public Vec3 intersect(Vec3 from, Vec3 to) {
            return bounds.clip(from, to).orElse(null);
        }

        @Override
        public void submitOutline(Minecraft mc, BlockPos anchor, PoseStack ms, SubmitNodeCollector queue, float width) {
            RenderType blockOutlineRenderType;
            if (mc.gameRenderer.useImprovedTransparency()) {
                blockOutlineRenderType = RenderTypes.linesTranslucentNoDepthWrite();
            } else {
                blockOutlineRenderType = RenderTypes.linesTranslucent();
            }
            queue.submitShapeOutline(
                ms,
                AllShapes.CHAIN_CONVEYOR_INTERACTION,
                blockOutlineRenderType,
                0x66000000,
                width,
                true
            );
        }

        @Override
        public float getChainPosition(Vec3 intersection) {
            Vec3 diff = bounds.getCenter().subtract(intersection);
            float angle = (float) (Mth.RAD_TO_DEG * Mth.atan2(diff.x, diff.z) + 360 + 180) % 360;
            return Math.round(angle / 45) * 45.0f;
        }

        @Override
        public Vec3 getVec(BlockPos anchor, float position) {
            Vec3 point = bounds.getCenter();
            point = point.add(VecHelper.rotate(new Vec3(0, 0, radius), position, Direction.Axis.Y));
            return point.add(Vec3.atLowerCornerOf(anchor)).add(0, -0.125, 0);
        }

    }

}
