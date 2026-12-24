package com.zurrtum.create.client.foundation.entity.behaviour;

import com.zurrtum.create.catnip.math.MathHelper;
import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.AllSoundEvents.SoundEntry;
import com.zurrtum.create.api.behaviour.EntityBehaviour;
import com.zurrtum.create.catnip.animation.LerpedFloat;
import com.zurrtum.create.catnip.animation.LerpedFloat.Chaser;
import com.zurrtum.create.catnip.data.Couple;
import com.zurrtum.create.content.contraptions.Contraption;
import com.zurrtum.create.content.trains.entity.*;
import com.zurrtum.create.content.trains.entity.Carriage.DimensionalCarriageEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.BehaviourType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.SubtitleOverlay;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class CarriageAudioBehaviour extends EntityBehaviour<CarriageContraptionEntity> {
    public static final BehaviourType<CarriageAudioBehaviour> TYPE = new BehaviourType<>();

    LerpedFloat distanceFactor;
    LerpedFloat speedFactor;
    LerpedFloat approachFactor;
    LerpedFloat seatCrossfade;

    @Nullable LoopingSound minecartEsqueSound;
    @Nullable LoopingSound sharedWheelSound;
    @Nullable LoopingSound sharedWheelSoundSeated;
    @Nullable LoopingSound sharedHonkSound;

    @Nullable Couple<SoundEvent> bogeySounds;
    SoundEvent closestBogeySound;

    boolean arrived;

    int tick;
    int prevSharedTick;

    public CarriageAudioBehaviour(CarriageContraptionEntity entity) {
        super(entity);
        distanceFactor = LerpedFloat.linear();
        speedFactor = LerpedFloat.linear();
        approachFactor = LerpedFloat.linear();
        seatCrossfade = LerpedFloat.linear();
        arrived = true;
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    @Override
    public void tick() {
        Contraption contraption = entity.getContraption();
        if (contraption == null) {
            return;
        }
        if (!(contraption instanceof CarriageContraption)) {
            return;
        }
        Carriage carriage = entity.getCarriage();
        if (carriage == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Entity camEntity = mc.getCameraEntity();
        if (camEntity == null) {
            return;
        }
        DimensionalCarriageEntity dce = carriage.getDimensional(entity.level());
        if (!dce.pointsInitialised) {
            return;
        }
        Vec3 leadingAnchor = dce.leadingAnchor();
        if (leadingAnchor == null) {
            return;
        }
        Vec3 trailingAnchor = dce.trailingAnchor();
        if (trailingAnchor == null) {
            return;
        }
        if (bogeySounds == null) {
            bogeySounds = carriage.bogeys.map(bogey -> bogey != null && bogey.getStyle() != null ?
                bogey.getStyle().soundEvent.get() : AllSoundEvents.TRAIN2.getMainEvent());
            closestBogeySound = bogeySounds.getFirst();
        }

        tick++;

        Vec3 cam = camEntity.getEyePosition();
        Vec3 contraptionMotion = entity.position().subtract(entity.getPrevPositionVec());
        Vec3 combinedMotion = contraptionMotion.subtract(camEntity.getDeltaMovement());

        Train train = carriage.train;

        if (arrived && contraptionMotion.length() > 0.01f) {
            arrived = false;
        }
        if (arrived && entity.carriageIndex == 0) {
            train.accumulatedSteamRelease /= 2;
        }

        arrived |= entity.isStalled();

        if (entity.carriageIndex == 0) {
            train.accumulatedSteamRelease = (float) Math.min(
                train.accumulatedSteamRelease + Math.min(
                    0.5f,
                    Math.abs(contraptionMotion.length() / 10.0f)
                ), 10
            );
        }

        Vec3 toBogey1 = leadingAnchor.subtract(cam);
        Vec3 toBogey2 = trailingAnchor.subtract(cam);
        double distance1 = toBogey1.length();
        double distance2 = toBogey2.length();

        Couple<@Nullable CarriageBogey> bogeys = carriage.bogeys;
        CarriageBogey relevantBogey = bogeys.get(distance1 > distance2);
        if (relevantBogey == null) {
            relevantBogey = bogeys.getFirst();
        }
        if (relevantBogey != null) {
            closestBogeySound = relevantBogey.getStyle().soundEvent.get();
        }

        Vec3 toCarriage = distance1 > distance2 ? toBogey2 : toBogey1;
        double distance = Math.min(distance1, distance2);
        Vec3 soundLocation = cam.add(toCarriage);

        double dot = toCarriage.normalize().dot(combinedMotion.normalize());

        speedFactor.chase(contraptionMotion.length(), 0.25f, Chaser.exp(0.05f));
        distanceFactor.chase(Mth.clampedLerp((distance - 3) / 64.0d, 100, 0), 0.25f, Chaser.exp(50.0f));
        approachFactor.chase(Mth.clampedLerp(0.5f * (dot + 1), 50, 200), 0.25f, Chaser.exp(10.0f));
        seatCrossfade.chase(camEntity.getVehicle() instanceof CarriageContraptionEntity ? 1 : 0, 0.1f, Chaser.EXP);

        speedFactor.tickChaser();
        distanceFactor.tickChaser();
        approachFactor.tickChaser();
        seatCrossfade.tickChaser();

        minecartEsqueSound = playIfMissing(mc, minecartEsqueSound, AllSoundEvents.TRAIN.getMainEvent());
        sharedWheelSound = playIfMissing(mc, sharedWheelSound, closestBogeySound);
        sharedWheelSoundSeated = playIfMissing(mc, sharedWheelSoundSeated, AllSoundEvents.TRAIN3.getMainEvent());

        float volume = Math.min(
            Math.min(speedFactor.getValue(), distanceFactor.getValue() / 100),
            approachFactor.getValue() / 300 + 0.0125f
        );

        if (entity.carriageIndex == 0) {
            float v = volume * (1 - seatCrossfade.getValue() * 0.35f) * 0.75f;
            if ((3 + tick) % 4 == 0) {
                AllSoundEvents.STEAM.playAt(
                    entity.level(),
                    soundLocation,
                    v * ((tick + 7) % 8 == 0 ? 0.75f : 0.45f),
                    1.17f,
                    false
                );
            }
            if (tick % 16 == 0) {
                AllSoundEvents.STEAM.playAt(entity.level(), soundLocation, v * 1.5f, 0.8f, false);
            }
        }

        if (!arrived && speedFactor.getValue() < 0.002f && train.accumulatedSteamRelease > 1) {
            arrived = true;
            float releaseVolume = train.accumulatedSteamRelease / 10.0f;
            entity.level().playLocalSound(
                soundLocation.x,
                soundLocation.y,
                soundLocation.z,
                SoundEvents.LAVA_EXTINGUISH,
                SoundSource.NEUTRAL,
                0.25f * releaseVolume,
                0.78f,
                false
            );
            entity.level().playLocalSound(
                soundLocation.x,
                soundLocation.y,
                soundLocation.z,
                SoundEvents.WOODEN_TRAPDOOR_CLOSE,
                SoundSource.NEUTRAL,
                0.2f * releaseVolume,
                1.5f,
                false
            );
            AllSoundEvents.STEAM.playAt(entity.level(), soundLocation, 0.75f * releaseVolume, 0.5f, false);
        }

        float pitchModifier = (entity.getId() * 10 % 13) / 36.0f;

        volume = Math.min(volume, distanceFactor.getValue() / 800);

        float pitch = MathHelper.clamp(speedFactor.getValue() * 2 + 0.25f, 0.75f, 1.95f) - pitchModifier;
        //		float pitch2 = MathHelper.clamp(speedFactor.getValue() * 2, 0.75f, 1.25f) - pitchModifier;

        minecartEsqueSound.setPitch(pitch * 1.5f);

        volume = Math.min(volume, distanceFactor.getValue() / 1000);

        for (Carriage trainCarriage : train.carriages) {
            DimensionalCarriageEntity mainDCE = carriage.getDimensionalIfPresent(entity.level().dimension());
            if (mainDCE == null) {
                continue;
            }
            CarriageContraptionEntity mainEntity = mainDCE.entity.get();
            if (mainEntity == null) {
                continue;
            }
            CarriageAudioBehaviour behaviour = mainEntity.getBehaviour(TYPE);
            if (behaviour != null) {
                behaviour.submitSharedSoundVolume(mc, soundLocation, volume);
            }
            if (trainCarriage != carriage) {
                finalizeSharedVolume(0);
                return;
            }
            break;
        }

        //		finalizeSharedVolume(volume);
        //		minecartEsqueSound.setLocation(soundLocation);
        //		sharedWheelSound.setPitch(pitch2);
        //		sharedWheelSound.setLocation(soundLocation);
        //		sharedWheelSoundSeated.setPitch(pitch2);
        //		sharedWheelSoundSeated.setLocation(soundLocation);

        if (train.honkTicks == 0) {
            if (sharedHonkSound != null) {
                sharedHonkSound.stopSound();
                sharedHonkSound = null;
            }
            return;
        }

        train.honkTicks--;
        train.determineHonk(entity.level());

        if (train.lowHonk == null) {
            return;
        }

        boolean low = train.lowHonk;
        float honkPitch = (float) Math.pow(2, train.honkPitch / 12.0);

        SoundEntry endSound =
            !low ? AllSoundEvents.WHISTLE_TRAIN_MANUAL_END : AllSoundEvents.WHISTLE_TRAIN_MANUAL_LOW_END;
        SoundEntry continuousSound =
            !low ? AllSoundEvents.WHISTLE_TRAIN_MANUAL : AllSoundEvents.WHISTLE_TRAIN_MANUAL_LOW;

        if (train.honkTicks == 5) {
            endSound.playAt(mc.level, soundLocation, 1, honkPitch, false);
        }
        if (train.honkTicks == 19) {
            endSound.playAt(mc.level, soundLocation, 0.5f, honkPitch, false);
        }

        sharedHonkSound = playIfMissing(mc, sharedHonkSound, continuousSound.getMainEvent(), true);
        sharedHonkSound.setLocation(soundLocation);
        float fadeout = MathHelper.clamp((3 - train.honkTicks) / 3.0f, 0, 1);
        float fadein = MathHelper.clamp((train.honkTicks - 17) / 3.0f, 0, 1);
        sharedHonkSound.setVolume(1 - fadeout - fadein);
        sharedHonkSound.setPitch(honkPitch);

    }

    private LoopingSound playIfMissing(Minecraft mc, @Nullable LoopingSound loopingSound, SoundEvent sound) {
        return playIfMissing(mc, loopingSound, sound, false);
    }

    private LoopingSound playIfMissing(
        Minecraft mc,
        @Nullable LoopingSound loopingSound,
        SoundEvent sound,
        boolean continuouslyShowSubtitle
    ) {
        if (loopingSound == null) {
            loopingSound = new LoopingSound(sound, SoundSource.NEUTRAL, continuouslyShowSubtitle);
            mc.getSoundManager().play(loopingSound);
        }
        return loopingSound;
    }

    public void submitSharedSoundVolume(Minecraft mc, Vec3 location, float volume) {
        minecartEsqueSound = playIfMissing(mc, minecartEsqueSound, AllSoundEvents.TRAIN.getMainEvent());
        sharedWheelSound = playIfMissing(mc, sharedWheelSound, closestBogeySound);
        sharedWheelSoundSeated = playIfMissing(mc, sharedWheelSoundSeated, AllSoundEvents.TRAIN3.getMainEvent());

        boolean approach = true;

        if (tick != prevSharedTick) {
            prevSharedTick = tick;
            approach = false;
        } else if (sharedWheelSound.getVolume() > volume) {
            return;
        }

        Vec3 currentLoc = new Vec3(minecartEsqueSound.getX(), minecartEsqueSound.getY(), minecartEsqueSound.getZ());
        Vec3 newLoc = approach ? currentLoc.add(location.subtract(currentLoc).scale(0.125f)) : location;

        minecartEsqueSound.setLocation(newLoc);
        sharedWheelSound.setLocation(newLoc);
        sharedWheelSoundSeated.setLocation(newLoc);
        finalizeSharedVolume(volume);
    }

    public void finalizeSharedVolume(float volume) {
        float crossfade = seatCrossfade.getValue();
        minecartEsqueSound.setVolume((1 - crossfade * 0.65f) * volume / 2);
        volume = Math.min(volume, Math.max((speedFactor.getValue() - 0.25f) / 4 + 0.01f, 0));
        sharedWheelSoundSeated.setVolume(volume * crossfade);
        sharedWheelSound.setVolume(volume * (1 - crossfade) * 1.5f);
    }

    @Override
    public void destroy() {
        if (minecartEsqueSound != null) {
            minecartEsqueSound.stopSound();
        }
        if (sharedWheelSound != null) {
            sharedWheelSound.stopSound();
        }
        if (sharedWheelSoundSeated != null) {
            sharedWheelSoundSeated.stopSound();
        }
        if (sharedHonkSound != null) {
            sharedHonkSound.stopSound();
        }
    }

    static class LoopingSound extends AbstractTickableSoundInstance {
        private static final SubtitleOverlay OVERLAY = Minecraft.getInstance().gui.hud.subtitleOverlay;

        private final boolean repeatSubtitle;
        private final WeighedSoundEvents weighedSoundEvents = Minecraft.getInstance().getSoundManager()
            .getSoundEvent(identifier);
        private byte subtitleTimer;

        protected LoopingSound(SoundEvent soundEvent, SoundSource source, boolean repeatSubtitle) {
            super(soundEvent, source, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            volume = 0.0001f;
            this.repeatSubtitle = repeatSubtitle;
        }

        @Override
        public void tick() {
            if (repeatSubtitle) {
                subtitleTimer++;

                if (subtitleTimer == 20) {
                    OVERLAY.onPlaySound(this, weighedSoundEvents, sound.getAttenuationDistance(), true);
                    subtitleTimer = 0;
                }
            }
        }

        public void setVolume(float volume) {
            this.volume = volume;
        }

        @Override
        public float getVolume() {
            return volume;
        }

        public void setPitch(float pitch) {
            this.pitch = pitch;
        }

        @Override
        public float getPitch() {
            return pitch;
        }

        public void setLocation(Vec3 location) {
            x = location.x;
            y = location.y;
            z = location.z;
        }

        public void stopSound() {
            Minecraft.getInstance().getSoundManager().stop(this);
        }

    }
}
