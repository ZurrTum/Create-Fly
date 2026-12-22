package com.zurrtum.create.impl.contraption.dispenser;

import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.tags.ItemTags;
import net.minecraft.core.dispenser.ShootProjectileDispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Holder;
import java.util.List;
import com.zurrtum.create.AllItemTags;
import com.zurrtum.create.Create;
import com.zurrtum.create.api.contraption.dispenser.DefaultMountedDispenseBehavior;
import com.zurrtum.create.api.contraption.dispenser.MountedDispenseBehavior;
import com.zurrtum.create.api.contraption.dispenser.MountedProjectileDispenseBehavior;
import com.zurrtum.create.api.registry.SimpleRegistry;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public enum DispenserBehaviorConverter implements SimpleRegistry.Provider<Item, MountedDispenseBehavior> {
    INSTANCE;

    @Override
    @Nullable
    @SuppressWarnings("deprecation")
    public MountedDispenseBehavior get(Item item, Level world) {
        Holder<List<DispenseBehavior>> vanilla = item.components().get(DataComponents.DISPENSE_BEHAVIOR);
        if (vanilla == null) {
            return null;
        }

        // when the default, return null. The default will be used anyway, avoid caching it for no reason.
        if (vanilla.is(DispenseBehaviorIds.DEFAULT) && !item.builtInRegistryHolder().is(ItemTags.SULFUR_CUBE_SWALLOWABLE)) {
            return null;
        }

        // if the item is explicitly blocked from having its behavior wrapped, ignore it
        if (item.builtInRegistryHolder().is(AllItemTags.DISPENSE_BEHAVIOR_WRAP_BLACKLIST)) {
            return null;
        }

        if (item instanceof ProjectileItem projectile && vanilla.value()
            .getFirst() instanceof ShootProjectileDispenseBehavior behavior) {
            return MountedProjectileDispenseBehavior.of(projectile, behavior);
        }

        // other behaviors are more dangerous due to BlockPointer providing a BlockEntity, which contraptions can't do.
        // wrap in a fallback that will watch for errors.
        return new FallbackBehavior(item, vanilla.value());
    }

    @Override
    @Nullable
    public MountedDispenseBehavior get(Item item) {
        Create.LOGGER.warn("Requires World parameter");
        return null;
    }

    @Override
    public void onRegister(Runnable invalidate) {
        // invalidate if the blacklist tag might've changed
        //TODO
        //        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> {
        //            if (event.shouldUpdateStaticData()) {
        //                invalidate.run();
        //            }
        //        });
    }

    private static final class FallbackBehavior extends DefaultMountedDispenseBehavior {
        private final Item item;
        private final List<DispenseBehavior> wrapped;
        private boolean hasErrored;
        private boolean playedEffects;

        private FallbackBehavior(Item item, List<DispenseBehavior> wrapped) {
            this.item = item;
            this.wrapped = wrapped;
        }

        @Override
        protected ItemStack execute(ItemStack stack, MovementContext context, BlockPos pos, Vec3 facing) {
            playedEffects = false;
            if (hasErrored) {
                return stack;
            }

            MinecraftServer server = context.world.getServer();
            ServerLevel serverLevel = server != null ? server.getLevel(context.world.dimension()) : null;

            Direction nearestFacing = MountedDispenseBehavior.getClosestFacingDirection(facing);
            BlockState state = context.state;
            if (state.hasProperty(BlockStateProperties.FACING)) {
                state = state.setValue(BlockStateProperties.FACING, nearestFacing);
            }

            BlockSource source = new BlockSource(serverLevel, pos, state, null);

            try {
                // use a copy in case of implosion after modifying it
                return dispense(source, stack.copy(), context, pos, facing);
            } catch (NullPointerException e) {
                // likely due to the lack of a BlockEntity
                Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
                String message = "Error dispensing item '" + itemId + "' from contraption, not doing that anymore";
                Create.LOGGER.error(message, e);
                hasErrored = true;
                return stack;
            }
        }

        private ItemStack dispense(
            BlockSource source,
            ItemStack stack,
            MovementContext context,
            BlockPos pos,
            Vec3 facing
        ) {
            for (DispenseBehavior behavior : wrapped) {
                // the mounted version also carries over the contraption's motion
                if (behavior instanceof DropItemDispenseBehavior) {
                    return super.execute(stack, context, pos, facing);
                }
                DispenseBehavior.DispenseResult result = behavior.execute(source, stack);
                if (!result.shouldStop()) {
                    continue;
                }
                playedEffects = true;
                behavior.playAnimation(source, MountedDispenseBehavior.getClosestFacingDirection(facing));
                if (result instanceof DispenseBehavior.DispenseResult.Success(ItemStack remaining)) {
                    behavior.playSuccessSound(source);
                    return remaining;
                }
                behavior.playFailureSound(source);
                return stack;
            }
            super.playAnimation(context.world, pos, MountedDispenseBehavior.getClosestFacingDirection(facing));
            context.world.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, pos, 0);
            playedEffects = true;
            return stack;
        }

        @Override
        protected void playSound(LevelAccessor level, BlockPos pos) {
            if (!playedEffects) {
                super.playSound(level, pos);
            }
        }

        @Override
        protected void playAnimation(LevelAccessor level, BlockPos pos, Direction direction) {
            if (!playedEffects) {
                super.playAnimation(level, pos, direction);
            }
        }
    }
}
