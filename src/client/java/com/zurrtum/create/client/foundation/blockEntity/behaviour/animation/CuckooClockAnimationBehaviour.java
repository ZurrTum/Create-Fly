package com.zurrtum.create.client.foundation.blockEntity.behaviour.animation;

import com.zurrtum.create.catnip.animation.LerpedFloat;
import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.content.kinetics.clock.CuckooClockBlockEntity;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.animal.pig.PigSoundVariant;
import net.minecraft.world.entity.animal.pig.PigSoundVariants;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.timeline.Timelines;

public class CuckooClockAnimationBehaviour extends AnimationBehaviour<CuckooClockBlockEntity> {
    public LerpedFloat hourHand = LerpedFloat.angular();
    public LerpedFloat minuteHand = LerpedFloat.angular();

    public CuckooClockAnimationBehaviour(CuckooClockBlockEntity be) {
        super(be);
    }

    @Override
    public void tickAnimation() {
        if (blockEntity.getSpeed() == 0) {
            return;
        }

        Level world = blockEntity.getLevel();
        RegistryAccess registryAccess = world.registryAccess();
        int dayTime = world.dimensionType().defaultClock().or(() -> registryAccess.get(WorldClocks.OVERWORLD))
            .map(clock -> (int) (world.clockManager().getInstance(clock)
                .totalTicks() % registryAccess.get(Timelines.OVERWORLD_DAY)
                .flatMap(timeline -> timeline.value().periodTicks()).orElse(24000))).orElse(0);
        int hours = (dayTime / 1000 + 6) % 24;
        int minutes = dayTime % 1000 * 60 / 1000;
        moveHands(hours, minutes);

        CuckooClockBlockEntity.Animation animationType = blockEntity.animationType;
        if (animationType == CuckooClockBlockEntity.Animation.NONE) {
            if (AnimationTickHolder.getTicks() % 32 == 0) {
                playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 1 / 16.0f, 2.0f);
            } else if (AnimationTickHolder.getTicks() % 16 == 0) {
                playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 1 / 16.0f, 1.5f);
            }
        } else {
            boolean isSurprise = animationType == CuckooClockBlockEntity.Animation.SURPRISE;
            float value = blockEntity.getAndIncrementProgress();
            if (value > 100) {
                animationType = null;
            }

            // sounds

            if (value == 1) {
                playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 2, 0.5f);
            }
            if (value == 21) {
                playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 2, 0.793701f);
            }

            if (value > 30 && isSurprise) {
                Vec3 pos = VecHelper.offsetRandomly(
                    VecHelper.getCenterOf(blockEntity.getBlockPos()),
                    world.getRandom(),
                    0.5f
                );
                world.addParticle(ParticleTypes.LARGE_SMOKE, pos.x, pos.y, pos.z, 0, 0, 0);
            }
            if (value == 40 && isSurprise) {
                playSound(SoundEvents.TNT_PRIMED, 1.0f, 1.0f);
            }

            int step = isSurprise ? 3 : 15;
            for (int phase = 30; phase <= 60; phase += step) {
                if (value == phase - step / 3) {
                    playSound(SoundEvents.CHEST_OPEN, 1 / 16.0f, 2.0f);
                }
                if (value == phase) {
                    if (animationType == CuckooClockBlockEntity.Animation.PIG) {
                        Registry<PigSoundVariant> pigSoundVariants = registryAccess.lookupOrThrow(Registries.PIG_SOUND_VARIANT);
                        Holder.Reference<PigSoundVariant> holder = pigSoundVariants.get(PigSoundVariants.CLASSIC)
                            .or(pigSoundVariants::getAny).orElseThrow();
                        holder.value().adultSounds().ambientSound()
                            .ifPresent(sound -> playSound(sound.value(), 1 / 4.0f, 1.0f));
                    } else {
                        playSound(SoundEvents.CREEPER_HURT, 1 / 4.0f, 3.0f);
                    }
                }
                if (value == phase + step / 3) {
                    playSound(SoundEvents.CHEST_CLOSE, 1 / 16.0f, 2.0f);
                }

            }

        }
    }

    private void moveHands(int hours, int minutes) {
        float hourTarget = 360 / 12 * (hours % 12);
        float minuteTarget = 360 / 60 * minutes;

        hourHand.chase(hourTarget, 0.2f, LerpedFloat.Chaser.EXP);
        minuteHand.chase(minuteTarget, 0.2f, LerpedFloat.Chaser.EXP);

        hourHand.tickChaser();
        minuteHand.tickChaser();
    }

    private void playSound(SoundEvent sound, float volume, float pitch) {
        Vec3 vec = VecHelper.getCenterOf(blockEntity.getBlockPos());
        blockEntity.getLevel().playLocalSound(vec.x, vec.y, vec.z, sound, SoundSource.BLOCKS, volume, pitch, false);
    }
}
