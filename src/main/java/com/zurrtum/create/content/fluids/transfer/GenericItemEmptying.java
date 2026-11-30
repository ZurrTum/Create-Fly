package com.zurrtum.create.content.fluids.transfer;

import com.zurrtum.create.AllRecipeSets;
import com.zurrtum.create.AllRecipeTypes;
import com.zurrtum.create.catnip.data.Pair;
import com.zurrtum.create.content.fluids.potion.PotionFluidHandler;
import com.zurrtum.create.foundation.fluid.FluidHelper;
import com.zurrtum.create.infrastructure.fluids.BucketFluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidItemInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.Level;

import java.util.Optional;

public class GenericItemEmptying {

    public static boolean canItemBeEmptied(Level world, ItemStack stack) {
        if (PotionFluidHandler.isPotionItem(stack)) {
            return true;
        }

        if (world.isClientSide() ? world.recipeAccess().propertySet(AllRecipeSets.EMPTYING).test(stack) :
            ((ServerLevel) world).recipeAccess()
                .getRecipeFor(AllRecipeTypes.EMPTYING, new SingleRecipeInput(stack), world).isPresent()) {
            return true;
        }

        try (FluidItemInventory capability = FluidHelper.getFluidInventory(stack)) {
            if (capability == null) {
                return false;
            }
            return capability.stream().anyMatch(fluidStack -> fluidStack.getAmount() > 0);
        }
    }

    public static Pair<FluidStack, ItemStack> emptyItem(BlockAndLightGetter level, ItemStack stack, boolean simulate) {
        if (PotionFluidHandler.isPotionItem(stack)) {
            return PotionFluidHandler.emptyPotion(stack, simulate);
        }

        //TODO client check recipe
        if (level instanceof ServerLevel serverLevel) {
            Optional<RecipeHolder<EmptyingRecipe>> recipe = serverLevel.recipeAccess()
                .getRecipeFor(AllRecipeTypes.EMPTYING, new SingleRecipeInput(stack), serverLevel);
            if (recipe.isPresent()) {
                if (!simulate) {
                    stack.shrink(1);
                }
                EmptyingRecipe emptyingRecipe = recipe.get().value();
                return Pair.of(emptyingRecipe.fluidResult(), emptyingRecipe.result().create());
            }
        }

        try (FluidItemInventory capability = FluidHelper.getFluidInventory(stack.copyWithCount(1))) {
            if (capability == null) {
                return Pair.of(FluidStack.EMPTY, ItemStack.EMPTY);
            }
            Optional<FluidStack> findFluid = capability.stream()
                .filter(fluid -> fluid.getAmount() > 0).findFirst();
            if (findFluid.isEmpty()) {
                return Pair.of(FluidStack.EMPTY, ItemStack.EMPTY);
            }
            FluidStack resultingFluid = findFluid.get();
            int extract = capability.extract(resultingFluid, BucketFluidInventory.CAPACITY);
            if (extract == 0) {
                return Pair.of(FluidStack.EMPTY, ItemStack.EMPTY);
            }
            resultingFluid.setAmount(extract);
            if (!simulate) {
                stack.shrink(1);
            }

            return Pair.of(resultingFluid, capability.getContainer());
        }
    }

}
