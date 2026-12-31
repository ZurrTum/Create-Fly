package com.zurrtum.create.foundation.fluid;

import com.zurrtum.create.AllFluidItemInventory;
import com.zurrtum.create.AllTransfer;
import com.zurrtum.create.catnip.data.Pair;
import com.zurrtum.create.catnip.data.WorldAttached;
import com.zurrtum.create.content.fluids.tank.CreativeFluidTankBlockEntity;
import com.zurrtum.create.content.fluids.transfer.GenericItemEmptying;
import com.zurrtum.create.content.fluids.transfer.GenericItemFilling;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidInventoryProvider;
import com.zurrtum.create.infrastructure.fluids.FluidItemInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import it.unimi.dsi.fastutil.objects.Object2ReferenceOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.function.Supplier;

public class FluidHelper {
    private static final WorldAttached<Map<BlockPos, @Nullable WeakReference<FluidInventoryCache>[]>> INV_CACHE = new WorldAttached<>(
        $ -> new Object2ReferenceOpenHashMap<>());

    public enum FluidExchange {
        ITEM_TO_TANK, TANK_TO_ITEM
    }

    public static boolean isWater(Fluid fluid) {
        return convertToStill(fluid) == Fluids.WATER;
    }

    public static boolean isLava(Fluid fluid) {
        return convertToStill(fluid) == Fluids.LAVA;
    }

    public static boolean isSame(FluidStack fluidStack, FluidStack fluidStack2) {
        return fluidStack.getFluid() == fluidStack2.getFluid();
    }

    public static boolean isSame(FluidStack fluidStack, Fluid fluid) {
        return fluidStack.getFluid() == fluid;
    }

    @SuppressWarnings("deprecation")
    public static boolean isTag(Fluid fluid, TagKey<Fluid> tag) {
        return fluid.is(tag);
    }

    public static boolean isTag(FluidState fluid, TagKey<Fluid> tag) {
        return fluid.is(tag);
    }

    public static boolean isTag(FluidStack fluid, TagKey<Fluid> tag) {
        return isTag(fluid.getFluid(), tag);
    }

    public static SoundEvent getFillSound(FluidStack fluid) {
        //TODO
        SoundEvent soundevent = null;//fluid.getFluid().getFluidType().getSound(fluid, SoundActions.BUCKET_FILL);
        if (soundevent == null) {
            soundevent = isTag(fluid, FluidTags.LAVA) ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL;
        }
        return soundevent;
    }

    public static SoundEvent getEmptySound(FluidStack fluid) {
        //TODO
        SoundEvent soundevent = null;//fluid.getFluid().getFluidType().getSound(fluid, SoundActions.BUCKET_EMPTY);
        if (soundevent == null) {
            soundevent = isTag(fluid, FluidTags.LAVA) ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY;
        }
        return soundevent;
    }

    public static boolean hasBlockState(Fluid fluid) {
        BlockState blockState = fluid.defaultFluidState().createLegacyBlock();
        return blockState != null && blockState != Blocks.AIR.defaultBlockState();
    }

    public static FluidStack copyStackWithAmount(FluidStack fs, int amount) {
        if (amount <= 0) {
            return FluidStack.EMPTY;
        }
        if (fs.isEmpty()) {
            return FluidStack.EMPTY;
        }
        FluidStack copy = fs.copy();
        copy.setAmount(amount);
        return copy;
    }

    public static Fluid convertToFlowing(Fluid fluid) {
        if (fluid instanceof FlowingFluid flowableFluid) {
            return flowableFluid.getFlowing();
        }
        return fluid;
    }

    public static Fluid convertToStill(Fluid fluid) {
        if (fluid instanceof FlowingFluid flowableFluid) {
            return flowableFluid.getSource();
        }
        return fluid;
    }

    @Nullable
    public static FluidInventory getFluidInventory(Level world, BlockPos pos, Direction direction) {
        return getFluidInventory(world, pos, null, null, direction);
    }

    @Nullable
    public static FluidInventory getFluidInventory(
        Level world,
        BlockPos pos,
        @Nullable BlockState state,
        @Nullable BlockEntity blockEntity,
        @Nullable Direction direction
    ) {
        if (state == null) {
            state = blockEntity != null ? blockEntity.getBlockState() : world.getBlockState(pos);
        }
        if (state.getBlock() instanceof FluidInventoryProvider<?> provider) {
            return provider.getFluidInventory(state, world, pos, blockEntity, direction);
        }
        return AllTransfer.getFluidInventory(world, pos, state, blockEntity, direction);
    }

    public static boolean hasFluidInventory(
        Level world,
        BlockPos pos,
        @Nullable BlockState state,
        @Nullable BlockEntity blockEntity,
        @Nullable Direction direction
    ) {
        if (state == null) {
            state = blockEntity != null ? blockEntity.getBlockState() : world.getBlockState(pos);
        }
        if (state.getBlock() instanceof FluidInventoryProvider<?>) {
            return true;
        }
        return AllTransfer.hasFluidInventory(world, pos, state, blockEntity, direction);
    }

    @Nullable
    public static FluidItemInventory getFluidInventory(ItemStack stack) {
        FluidItemInventory inventory = AllFluidItemInventory.of(stack);
        if (inventory != null) {
            return inventory;
        }
        return AllTransfer.getFluidInventory(stack);
    }

    public static boolean hasFluidInventory(ItemStack stack) {
        return AllFluidItemInventory.has(stack) || AllTransfer.hasFluidInventory(stack);
    }

    public static boolean tryEmptyItemIntoBE(
        Level worldIn,
        Player player,
        InteractionHand handIn,
        ItemStack heldItem,
        SmartBlockEntity be
    ) {
        if (!GenericItemEmptying.canItemBeEmptied(worldIn, heldItem)) {
            return false;
        }

        FluidInventory capability = getFluidInventory(worldIn, be.getBlockPos(), null, be, null);
        if (capability == null) {
            return false;
        }
        if (worldIn.isClientSide()) {
            return true;
        }
        Pair<FluidStack, ItemStack> emptyingResult = GenericItemEmptying.emptyItem(worldIn, heldItem, true);
        FluidStack fluidStack = emptyingResult.getFirst();
        if (!capability.preciseInsert(fluidStack, null)) {
            return false;
        }

        ItemStack copyOfHeld = heldItem.copy();
        emptyingResult = GenericItemEmptying.emptyItem(worldIn, copyOfHeld, false);

        if (!player.isCreative() && !(be instanceof CreativeFluidTankBlockEntity)) {
            if (copyOfHeld.isEmpty()) {
                player.setItemInHand(handIn, emptyingResult.getSecond());
            } else {
                player.setItemInHand(handIn, copyOfHeld);
                player.getInventory().placeItemBackInInventory(emptyingResult.getSecond(), Prediction.SERVER_ONLY);
            }
        }
        return true;
    }

    public static boolean tryFillItemFromBE(
        Level world,
        Player player,
        InteractionHand handIn,
        ItemStack heldItem,
        SmartBlockEntity be
    ) {
        if (!GenericItemFilling.canItemBeFilled(world, heldItem)) {
            return false;
        }

        FluidInventory capability = getFluidInventory(world, be.getBlockPos(), null, be, null);

        if (capability == null) {
            return false;
        }

        for (FluidStack fluid : capability) {
            if (fluid.isEmpty()) {
                continue;
            }
            int requiredAmountForItem = GenericItemFilling.getRequiredAmountForItem(world, heldItem, fluid.copy());
            if (requiredAmountForItem == -1) {
                continue;
            }
            if (requiredAmountForItem > fluid.getAmount()) {
                continue;
            }

            if (world.isClientSide()) {
                return true;
            }

            if (player.isCreative() || be instanceof CreativeFluidTankBlockEntity) {
                heldItem = heldItem.copy();
            }
            ItemStack out = GenericItemFilling.fillItem(world, requiredAmountForItem, heldItem, fluid.copy());

            FluidStack copy = fluid.copy();
            copy.setAmount(requiredAmountForItem);
            capability.extract(copy, null);

            if (!player.isCreative()) {
                player.getInventory().placeItemBackInInventory(out, Prediction.SERVER_ONLY);
            }
            be.notifyUpdate();
            return true;
        }

        return false;
    }

    @SuppressWarnings("unchecked")
    public static Supplier<@Nullable FluidInventory> getFluidInventoryCache(
        ServerLevel world,
        BlockPos pos,
        Direction direction
    ) {
        BlockPos key = pos.immutable();
        Map<BlockPos, @Nullable WeakReference<FluidInventoryCache>[]> cachesByPos = INV_CACHE.get(world);
        @Nullable WeakReference<FluidInventoryCache>[] caches = cachesByPos.computeIfAbsent(
            key,
            $ -> new WeakReference[7]
        );
        int index = direction == null ? 6 : direction.get3DDataValue();
        WeakReference<FluidInventoryCache> ref = caches[index];
        FluidInventoryCache cache = ref != null ? ref.get() : null;
        if (cache == null) {
            cache = new FluidInventoryCache(world, key, direction);
            caches[index] = new WeakReference<>(cache);
        }
        return cache;
    }

    public static void invalidateInventoryCache(ServerLevel world, BlockPos pos) {
        Map<BlockPos, @Nullable WeakReference<FluidInventoryCache>[]> cachesByPos = INV_CACHE.get(world);
        @Nullable WeakReference<FluidInventoryCache>[] caches = cachesByPos.get(pos);
        if (caches == null) {
            return;
        }
        boolean anyAlive = false;
        for (int i = 0; i < caches.length; i++) {
            WeakReference<FluidInventoryCache> ref = caches[i];
            if (ref == null) {
                continue;
            }
            FluidInventoryCache cache = ref.get();
            if (cache != null) {
                cache.invalidate();
                anyAlive = true;
            } else {
                caches[i] = null;
            }
        }
        if (!anyAlive) {
            cachesByPos.remove(pos);
        }
    }
}
