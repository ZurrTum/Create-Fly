package com.zurrtum.create.client.foundation.ponder.element;

import com.zurrtum.create.AllSynchedDatas;
import com.zurrtum.create.client.ponder.api.element.ParrotElement;
import com.zurrtum.create.client.ponder.api.element.ParrotPose;
import com.zurrtum.create.client.ponder.api.level.PonderLevel;
import com.zurrtum.create.client.ponder.foundation.PonderScene;
import com.zurrtum.create.client.ponder.foundation.element.ParrotElementImpl;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

public class ExpandedParrotElement extends ParrotElementImpl {

    protected boolean deferConductor;

    protected ExpandedParrotElement(Vec3 location, Supplier<? extends ParrotPose> pose) {
        super(location, pose);
    }

    public static ParrotElement create(Vec3 location, Supplier<? extends ParrotPose> pose) {
        return new ExpandedParrotElement(location, pose);
    }

    @Override
    protected Parrot createParrot(PonderLevel level) {
        Parrot parrot = super.createParrot(level);
        AllSynchedDatas.PARROT_TRAIN_HAT.set(parrot, deferConductor);
        return parrot;
    }

    @Override
    public void reset(PonderScene scene) {
        super.reset(scene);
        assert entity != null;
        AllSynchedDatas.PARROT_TRAIN_HAT.set(entity, false);
        deferConductor = false;
    }

    public void setConductor(boolean isConductor) {
        if (entity == null) {
            deferConductor = isConductor;
            return;
        }
        AllSynchedDatas.PARROT_TRAIN_HAT.set(entity, isConductor);
    }
}