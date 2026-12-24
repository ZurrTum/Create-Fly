package com.zurrtum.create.content.kinetics.base;

import com.zurrtum.create.catnip.math.MathHelper;
import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.OrientedContraptionEntity;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import com.zurrtum.create.content.contraptions.mounted.MountedContraption;
import com.zurrtum.create.content.trains.entity.CarriageContraption;
import com.zurrtum.create.foundation.utility.BlockHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class BlockBreakingMovementBehaviour extends MovementBehaviour {

    @Override
    public void startMoving(MovementContext context) {
        if (context.world.isClientSide()) {
            return;
        }
        context.data.putInt("BreakerId", -BlockBreakingKineticBlockEntity.NEXT_BREAKER_ID.incrementAndGet());
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        Level world = context.world;
        BlockState stateVisited = world.getBlockState(pos);

        if (!stateVisited.isRedstoneConductor(world, pos)) {
            damageEntities(context, pos, world);
        }
        if (world.isClientSide()) {
            return;
        }

        if (!canBreak(world, pos, stateVisited)) {
            return;
        }
        context.data.store("BreakingPos", BlockPos.CODEC, pos);
        context.stall = true;
    }

    public void damageEntities(MovementContext context, BlockPos pos, Level world) {
        if (context.contraption.entity instanceof OrientedContraptionEntity oce && oce.nonDamageTicks > 0) {
            return;
        }
        DamageSource damageSource = getDamageSource(world);
        if (damageSource == null && !throwsEntities(world)) {
            return;
        }
        Entities:
        for (Entity entity : world.getEntitiesOfClass(Entity.class, new AABB(pos))) {
            if (entity instanceof ItemEntity) {
                continue;
            }
            if (entity instanceof AbstractContraptionEntity) {
                continue;
            }
            if (entity.isPassengerOfSameVehicle(context.contraption.entity)) {
                continue;
            }
            if (entity instanceof AbstractMinecart) {
                for (Entity passenger : entity.getIndirectPassengers()) {
                    if (passenger instanceof AbstractContraptionEntity && ((AbstractContraptionEntity) passenger).getContraption() == context.contraption) {
                        continue Entities;
                    }
                }
            }

            if (damageSource != null && !world.isClientSide()) {
                float damage = (float) MathHelper.clamp(6 * Math.pow(context.relativeMotion.length(), 0.4) + 1, 2, 10);
                entity.hurtServer((ServerLevel) world, damageSource, damage);
            }
            if (throwsEntities(world) && world.isClientSide() == entity instanceof Player) {
                throwEntity(context, entity);
            }
        }
    }

    protected void throwEntity(MovementContext context, Entity entity) {
        Vec3 motionBoost = context.motion.add(0, context.motion.length() / 4.0f, 0);
        int maxBoost = 4;
        if (motionBoost.length() > maxBoost) {
            motionBoost = motionBoost.subtract(motionBoost.normalize().scale(motionBoost.length() - maxBoost));
        }
        entity.setDeltaMovement(entity.getDeltaMovement().add(motionBoost));
        entity.syncVelocity = true;
    }

    @Nullable
    protected DamageSource getDamageSource(Level level) {
        return null;
    }

    protected boolean throwsEntities(Level level) {
        return getDamageSource(level) != null;
    }

    @Override
    public void cancelStall(MovementContext context) {
        CompoundTag data = context.data;
        if (context.world.isClientSide()) {
            return;
        }
        if (!data.contains("BreakingPos")) {
            return;
        }

        Level world = context.world;
        int id = data.getIntOr("BreakerId", 0);
        BlockPos breakingPos = data.read("BreakingPos", BlockPos.CODEC).orElse(BlockPos.ZERO);

        data.remove("Progress");
        data.remove("TicksUntilNextProgress");
        data.remove("BreakingPos");

        super.cancelStall(context);
        world.destroyBlockProgress(id, breakingPos, -1);
    }

    @Override
    public void stopMoving(MovementContext context) {
        cancelStall(context);
    }

    @Override
    public void tick(MovementContext context) {
        tickBreaker(context);

        CompoundTag data = context.data;
        if (!data.contains("WaitingTicks")) {
            return;
        }

        int waitingTicks = data.getIntOr("WaitingTicks", 0);
        if (waitingTicks-- > 0) {
            data.putInt("WaitingTicks", waitingTicks);
            context.stall = true;
            return;
        }

        BlockPos pos = data.read("LastPos", BlockPos.CODEC).orElse(BlockPos.ZERO);
        data.remove("WaitingTicks");
        data.remove("LastPos");
        context.stall = false;
        visitNewPosition(context, pos);
    }

    public void tickBreaker(MovementContext context) {
        CompoundTag data = context.data;
        if (context.world.isClientSide()) {
            return;
        }
        if (!data.contains("BreakingPos")) {
            context.stall = false;
            return;
        }
        if (context.relativeMotion.equals(Vec3.ZERO)) {
            context.stall = false;
            return;
        }

        int ticksUntilNextProgress = data.getIntOr("TicksUntilNextProgress", 0);
        if (ticksUntilNextProgress-- > 0) {
            data.putInt("TicksUntilNextProgress", ticksUntilNextProgress);
            return;
        }

        Level world = context.world;
        BlockPos breakingPos = data.read("BreakingPos", BlockPos.CODEC).orElse(BlockPos.ZERO);
        int destroyProgress = data.getIntOr("Progress", 0);
        int id = data.getIntOr("BreakerId", 0);
        BlockState stateToBreak = world.getBlockState(breakingPos);
        float blockHardness = stateToBreak.getDestroySpeed(world, breakingPos);

        if (!canBreak(world, breakingPos, stateToBreak)) {
            if (destroyProgress != 0) {
                data.remove("Progress");
                data.remove("TicksUntilNextProgress");
                data.remove("BreakingPos");
                world.destroyBlockProgress(id, breakingPos, -1);
            }
            context.stall = false;
            return;
        }

        float breakSpeed = getBlockBreakingSpeed(context);
        destroyProgress += MathHelper.clamp((int) (breakSpeed / blockHardness), 1, 10 - destroyProgress);
        BlockHelper.playHitSound(world, breakingPos, stateToBreak, SoundSource.NEUTRAL);

        if (destroyProgress >= 10) {
            world.destroyBlockProgress(id, breakingPos, -1);

            // break falling blocks from top to bottom
            BlockPos ogPos = breakingPos;
            BlockState stateAbove = world.getBlockState(breakingPos.above());
            while (stateAbove.getBlock() instanceof FallingBlock) {
                breakingPos = breakingPos.above();
                stateAbove = world.getBlockState(breakingPos.above());
            }
            stateToBreak = world.getBlockState(breakingPos);

            context.stall = false;
            if (shouldDestroyStartBlock(stateToBreak)) {
                destroyBlock(context, breakingPos);
            }
            onBlockBroken(context, ogPos, stateToBreak);
            ticksUntilNextProgress = -1;
            data.remove("Progress");
            data.remove("TicksUntilNextProgress");
            data.remove("BreakingPos");
            return;
        }

        ticksUntilNextProgress = (int) (blockHardness / breakSpeed);
        world.destroyBlockProgress(id, breakingPos, destroyProgress);
        data.putInt("TicksUntilNextProgress", ticksUntilNextProgress);
        data.putInt("Progress", destroyProgress);
    }

    protected void destroyBlock(MovementContext context, BlockPos breakingPos) {
        BlockHelper.destroyBlock(context.world, breakingPos, 1.0f, stack -> collectOrDropItem(context, stack));
    }

    protected float getBlockBreakingSpeed(MovementContext context) {
        float lowerLimit = 1 / 128.0f;
        if (context.contraption instanceof MountedContraption) {
            lowerLimit = 1.0f;
        }
        if (context.contraption instanceof CarriageContraption) {
            lowerLimit = 2.0f;
        }
        return MathHelper.clamp(Math.abs(context.getAnimationSpeed()) / 500.0f, lowerLimit, 16.0f);
    }

    protected boolean shouldDestroyStartBlock(BlockState stateToBreak) {
        return true;
    }

    public boolean canBreak(Level world, BlockPos breakingPos, BlockState state) {
        float blockHardness = state.getDestroySpeed(world, breakingPos);
        return BlockBreakingKineticBlockEntity.isBreakable(state, blockHardness);
    }

    protected void onBlockBroken(MovementContext context, BlockPos pos, BlockState brokenState) {
        // Check for falling blocks
        if (!(brokenState.getBlock() instanceof FallingBlock)) {
            return;
        }

        CompoundTag data = context.data;
        data.putInt("WaitingTicks", 10);
        data.store("LastPos", BlockPos.CODEC, pos);
        context.stall = true;
    }

}
