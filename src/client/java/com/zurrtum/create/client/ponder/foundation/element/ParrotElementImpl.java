package com.zurrtum.create.client.ponder.foundation.element;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import com.zurrtum.create.catnip.math.AngleHelper;
import com.zurrtum.create.client.ponder.api.element.ParrotElement;
import com.zurrtum.create.client.ponder.api.element.ParrotPose;
import com.zurrtum.create.client.ponder.api.level.PonderLevel;
import com.zurrtum.create.client.ponder.foundation.PonderScene;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

public class ParrotElementImpl extends AnimatedSceneElementBase implements ParrotElement {

    protected Vec3 location;
    @Nullable
    protected Parrot entity;
    protected ParrotPose pose;
    protected Supplier<? extends ParrotPose> initialPose;

    public static ParrotElement create(Vec3 location, Supplier<? extends ParrotPose> pose) {
        return new ParrotElementImpl(location, pose);
    }

    protected ParrotElementImpl(Vec3 location, Supplier<? extends ParrotPose> pose) {
        this.location = location;
        initialPose = pose;
        this.pose = initialPose.get();
    }

    protected Parrot createParrot(PonderLevel level) {
        Parrot entity = pose.create(level);
        entity.setYRot(entity.yRotO = 180);
        return entity;
    }

    @Override
    public void reset(PonderScene scene) {
        super.reset(scene);
        setPose(initialPose.get());
        assert entity != null;
        entity.setPosRaw(0, 0, 0);
        entity.xo = 0;
        entity.yo = 0;
        entity.zo = 0;
        entity.xOld = 0;
        entity.yOld = 0;
        entity.zOld = 0;
        entity.setXRot(entity.xRotO = 0);
        entity.setYRot(entity.yRotO = 180);
    }

    @Override
    public void tick(PonderScene scene) {
        super.tick(scene);
        if (entity == null) {
            entity = createParrot(scene.getLevel());
        }

        entity.tickCount++;
        entity.yHeadRotO = entity.yHeadRot;
        entity.oFlapSpeed = entity.flapSpeed;
        entity.oFlap = entity.flap;
        entity.setOnGround(true);

        entity.xo = entity.getX();
        entity.yo = entity.getY();
        entity.zo = entity.getZ();
        entity.yRotO = entity.getYRot();
        entity.xRotO = entity.getXRot();

        pose.tick(scene, entity, location);

        entity.xOld = entity.getX();
        entity.yOld = entity.getY();
        entity.zOld = entity.getZ();
    }

    @Override
    public void setPositionOffset(Vec3 position, boolean immediate) {
        if (entity == null) {
            return;
        }
        entity.setPosRaw(position.x, position.y, position.z);
        if (!immediate) {
            return;
        }
        entity.xo = position.x;
        entity.yo = position.y;
        entity.zo = position.z;
    }

    @Override
    public void setRotation(Vec3 eulers, boolean immediate) {
        if (entity == null) {
            return;
        }
        entity.setXRot((float) eulers.x);
        entity.setYRot((float) eulers.y);
        if (!immediate) {
            return;
        }
        entity.xRotO = entity.getXRot();
        entity.yo = entity.getYRot();
    }

    @Override
    public Vec3 getPositionOffset() {
        return entity != null ? entity.position() : Vec3.ZERO;
    }

    @Override
    public Vec3 getRotation() {
        return entity != null ? new Vec3(entity.getXRot(), entity.getYRot(), 0) : Vec3.ZERO;
    }

    @Override
    protected void renderLast(
        EntityRenderDispatcher entityRenderManager,
        ItemModelResolver itemModelManager,
        PonderLevel world,
        SubmitNodeCollector queue,
        CameraRenderState cameraRenderState,
        PoseStack poseStack,
        float fade,
        float pt
    ) {
        if (entity == null) {
            entity = createParrot(world);
        }

        poseStack.pushPose();
        Pose pose = poseStack.last();
        pose.translate(
            (float) (location.x + Mth.lerp(pt, entity.xo, entity.getX())),
            (float) (location.y + Mth.lerp(pt, entity.yo, entity.getY())),
            (float) (location.z + Mth.lerp(pt, entity.zo, entity.getZ()))
        );

        float angle = AngleHelper.angleLerp(pt, entity.yRotO, entity.getYRot());
        pose.rotate(Axis.YP, Mth.DEG_TO_RAD * angle);

        EntityRenderState state = entityRenderManager.extractEntity(entity, pt);
        state.shadowPieces.clear();
        entityRenderManager.submit(state, cameraRenderState, 0, 0, 0, poseStack, queue);
        poseStack.popPose();
    }

    @Override
    public void setPose(ParrotPose pose) {
        this.pose = pose;
    }

}