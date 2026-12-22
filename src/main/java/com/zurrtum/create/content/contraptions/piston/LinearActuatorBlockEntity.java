package com.zurrtum.create.content.contraptions.piston;

import com.zurrtum.create.catnip.math.MathHelper;
import com.zurrtum.create.AllAdvancements;
import com.zurrtum.create.AllClientHandle;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.contraptions.*;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.transmission.sequencer.SequencerInstructions;
import com.zurrtum.create.foundation.advancement.CreateTrigger;
import com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerScrollOptionBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

public abstract class LinearActuatorBlockEntity extends KineticBlockEntity implements IControlContraption {

    public float offset;
    public boolean running;
    public boolean assembleNextTick;
    public boolean needsContraption;
    public @Nullable AbstractContraptionEntity movedContraption;
    protected boolean forceMove;
    protected ServerScrollOptionBehaviour<MovementMode> movementMode;
    protected boolean waitingForSpeedChange;
    protected @Nullable AssemblyException lastException;
    protected double sequencedOffsetLimit;

    // Custom position sync
    protected float clientOffsetDiff;

    public LinearActuatorBlockEntity(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
        super(typeIn, pos, state);
        setLazyTickRate(3);
        forceMove = true;
        needsContraption = true;
        sequencedOffsetLimit = -1;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        super.addBehaviours(behaviours);
        movementMode = new ServerScrollOptionBehaviour<>(MovementMode.class, this);
        movementMode.withCallback(t -> waitingForSpeedChange = false);
        behaviours.add(movementMode);
    }

    @Override
    public List<CreateTrigger> getAwardables() {
        return List.of(AllAdvancements.CONTRAPTION_ACTORS);
    }

    @Override
    protected boolean syncSequenceContext() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();

        if (movedContraption != null) {
            if (!movedContraption.isAlive()) {
                movedContraption = null;
            }
        }

        if (isPassive()) {
            return;
        }

        if (level.isClientSide()) {
            clientOffsetDiff *= 0.75f;
        }

        if (waitingForSpeedChange) {
            if (movedContraption != null) {
                if (level.isClientSide()) {
                    float syncSpeed = clientOffsetDiff / 2.0f;
                    offset += syncSpeed;
                    movedContraption.setContraptionMotion(toMotionVector(syncSpeed));
                    return;
                }
                movedContraption.setContraptionMotion(Vec3.ZERO);
            }
            return;
        }

        if (!level.isClientSide() && assembleNextTick) {
            assembleNextTick = false;
            if (running) {
                if (getSpeed() == 0) {
                    tryDisassemble();
                } else {
                    sendData();
                }
                return;
            }
            if (getSpeed() != 0) {
                try {
                    assemble();
                    lastException = null;
                } catch (AssemblyException e) {
                    lastException = e;
                }
            }
            sendData();
            return;
        }

        if (!running) {
            return;
        }

        boolean contraptionPresent = movedContraption != null;
        if (needsContraption && !contraptionPresent) {
            return;
        }

        float movementSpeed = getMovementSpeed();
        boolean locked = false;
        if (sequencedOffsetLimit > 0) {
            sequencedOffsetLimit = Math.max(0, sequencedOffsetLimit - Math.abs(movementSpeed));
            locked = sequencedOffsetLimit == 0;
        }
        float newOffset = offset + movementSpeed;
        if ((int) newOffset != (int) offset) {
            visitNewPosition();
        }

        if (locked) {
            forceMove = true;
            resetContraptionToOffset();
            sendData();
        }

        if (contraptionPresent) {
            if (moveAndCollideContraption()) {
                movedContraption.setContraptionMotion(Vec3.ZERO);
                offset = getGridOffset(offset);
                resetContraptionToOffset();
                collided();
                return;
            }
        }

        if (!contraptionPresent || !movedContraption.isStalled()) {
            offset = newOffset;
        }

        int extensionRange = getExtensionRange();
        if (offset <= 0 || offset >= extensionRange) {
            offset = offset <= 0 ? 0 : extensionRange;
            if (!level.isClientSide()) {
                moveAndCollideContraption();
                resetContraptionToOffset();
                tryDisassemble();
                if (waitingForSpeedChange) {
                    forceMove = true;
                    sendData();
                }
            }
        }
    }

    protected boolean isPassive() {
        return false;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (movedContraption != null && !level.isClientSide()) {
            sendData();
        }
    }

    protected int getGridOffset(float offset) {
        return MathHelper.clamp((int) (offset + 0.5f), 0, getExtensionRange());
    }

    public float getInterpolatedOffset(float partialTicks) {
        return MathHelper.clamp(offset + (partialTicks - 0.5f) * getMovementSpeed(), 0, getExtensionRange());
    }

    @Override
    public void onSpeedChanged(float prevSpeed) {
        super.onSpeedChanged(prevSpeed);
        sequencedOffsetLimit = -1;

        if (isPassive()) {
            return;
        }

        assembleNextTick = true;
        waitingForSpeedChange = false;

        if (movedContraption != null && Math.signum(prevSpeed) != Math.signum(getSpeed()) && prevSpeed != 0) {
            if (!movedContraption.isStalled()) {
                offset = Math.round(offset * 16) / 16;
                resetContraptionToOffset();
            }
            movedContraption.getContraption().stop(level);
        }

        if (sequenceContext != null && sequenceContext.instruction() == SequencerInstructions.TURN_DISTANCE) {
            sequencedOffsetLimit = sequenceContext.getEffectiveValue(getTheoreticalSpeed());
        }
    }

    @Override
    public void remove() {
        remove = true;
        if (!level.isClientSide()) {
            disassemble();
        }
        super.remove();
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        view.putBoolean("Running", running);
        view.putBoolean("Waiting", waitingForSpeedChange);
        view.putFloat("Offset", offset);
        if (sequencedOffsetLimit >= 0) {
            view.putDouble("SequencedOffsetLimit", sequencedOffsetLimit);
        }
        if (lastException != null) {
            view.store("LastException", AssemblyException.CODEC, lastException);
        }
        super.write(view, clientPacket);

        if (clientPacket && forceMove) {
            view.putBoolean("ForceMovement", forceMove);
            forceMove = false;
        }
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        boolean forceMovement = view.getBooleanOr("ForceMovement", false);
        float offsetBefore = offset;

        running = view.getBooleanOr("Running", false);
        waitingForSpeedChange = view.getBooleanOr("Waiting", false);
        offset = view.getFloatOr("Offset", 0);
        sequencedOffsetLimit = view.getDoubleOr("SequencedOffsetLimit", -1);
        lastException = view.read("LastException", AssemblyException.CODEC).orElse(null);
        super.read(view, clientPacket);

        if (!clientPacket) {
            return;
        }
        if (forceMovement) {
            resetContraptionToOffset();
        } else if (running) {
            clientOffsetDiff = offset - offsetBefore;
            offset = offsetBefore;
        }
        if (!running) {
            movedContraption = null;
        }
    }

    @Nullable
    public AssemblyException getLastAssemblyException() {
        return lastException;
    }

    public abstract void disassemble();

    protected abstract void assemble() throws AssemblyException;

    protected abstract int getExtensionRange();

    protected abstract int getInitialOffset();

    protected abstract Vec3 toMotionVector(float speed);

    protected abstract Vec3 toPosition(float offset);

    protected void visitNewPosition() {
    }

    protected void tryDisassemble() {
        if (remove) {
            disassemble();
            return;
        }
        if (getMovementMode() == MovementMode.MOVE_NEVER_PLACE) {
            waitingForSpeedChange = true;
            return;
        }
        int initial = getInitialOffset();
        if ((int) (offset + 0.5f) != initial && getMovementMode() == MovementMode.MOVE_PLACE_RETURNED) {
            waitingForSpeedChange = true;
            return;
        }
        disassemble();
    }

    protected MovementMode getMovementMode() {
        return movementMode.get();
    }

    protected boolean moveAndCollideContraption() {
        if (movedContraption == null) {
            return false;
        }
        if (movedContraption.isStalled()) {
            movedContraption.setContraptionMotion(Vec3.ZERO);
            return false;
        }

        Vec3 motion = getMotionVector();
        movedContraption.setContraptionMotion(getMotionVector());
        movedContraption.move(motion.x, motion.y, motion.z);
        return ContraptionCollider.collideBlocks(movedContraption);
    }

    protected void collided() {
        if (level.isClientSide()) {
            waitingForSpeedChange = true;
            return;
        }
        offset = getGridOffset(offset - getMovementSpeed());
        resetContraptionToOffset();
        tryDisassemble();
    }

    protected void resetContraptionToOffset() {
        if (movedContraption == null) {
            return;
        }
        if (!movedContraption.isAlive()) {
            return;
        }
        Vec3 vec = toPosition(offset);
        movedContraption.setPos(vec.x, vec.y, vec.z);
        if (getSpeed() == 0 || waitingForSpeedChange) {
            movedContraption.setContraptionMotion(Vec3.ZERO);
        }
    }

    public float getMovementSpeed() {
        float movementSpeed = MathHelper.clamp(convertToLinear(getSpeed()), -0.49f, 0.49f) + clientOffsetDiff / 2.0f;
        if (level.isClientSide()) {
            movementSpeed *= AllClientHandle.INSTANCE.getServerSpeed();
        }
        if (sequencedOffsetLimit >= 0) {
            movementSpeed = (float) MathHelper.clamp(movementSpeed, -sequencedOffsetLimit, sequencedOffsetLimit);
        }
        return movementSpeed;
    }

    public Vec3 getMotionVector() {
        return toMotionVector(getMovementSpeed());
    }

    @Override
    public void onStall() {
        if (!level.isClientSide()) {
            forceMove = true;
            sendData();
        }
    }

    public void onLengthBroken() {
        offset = 0;
        sendData();
    }

    @Override
    public boolean isValid() {
        return !isRemoved();
    }

    @Override
    public void attach(ControlledContraptionEntity contraption) {
        movedContraption = contraption;
        if (!level.isClientSide()) {
            running = true;
            sendData();
        }
    }

    @Override
    public boolean isAttachedTo(AbstractContraptionEntity contraption) {
        return movedContraption == contraption;
    }

    @Override
    public BlockPos getBlockPosition() {
        return worldPosition;
    }
}
