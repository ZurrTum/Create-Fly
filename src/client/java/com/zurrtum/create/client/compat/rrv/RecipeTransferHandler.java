package com.zurrtum.create.client.compat.rrv;

import cc.cassian.rrv.api.recipe.ReliableClientRecipe;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.common.ReliableRecipeViewer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public interface RecipeTransferHandler {
    boolean checkApplicable(Screen screen, ReliableClientRecipeType type);

    boolean handle(Screen screen, ReliableClientRecipe current, RecipeButton button, boolean craft);

    static ItemContainerContents createContents(List<ItemStack> itemStacks) {
        int lastNonEmptySlot = -1;
        for (int i = itemStacks.size() - 1; i >= 0; i--) {
            if (!itemStacks.get(i).isEmpty()) {
                lastNonEmptySlot = i;
                break;
            }
        }
        if (lastNonEmptySlot == -1) {
            return ItemContainerContents.EMPTY;
        }
        List<Optional<ItemStackTemplate>> items = new ArrayList<>(Collections.nCopies(
            lastNonEmptySlot + 1,
            Optional.empty()
        ));
        for (int i = 0; i <= lastNonEmptySlot; i++) {
            ItemStack sourceStack = itemStacks.get(i);
            if (!sourceStack.isEmpty()) {
                items.set(i, Optional.of(ItemStackTemplate.fromStack(getRawStack(sourceStack))));
            }
        }
        return new ItemContainerContents(items);
    }

    static ItemStack getRawStack(ItemStack stack) {
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom != null && !custom.isEmpty()) {
            CompoundTag nbt = custom.copyTag();
            List<String> list = new ArrayList<>();
            String prefix = ReliableRecipeViewer.MOD_ID + "_";
            for (String key : nbt.keySet()) {
                if (key.startsWith(prefix)) {
                    list.add(key);
                }
            }
            if (!list.isEmpty()) {
                stack = stack.copy();
                if (nbt.size() == list.size()) {
                    stack.remove(DataComponents.CUSTOM_DATA);
                } else {
                    for (String key : list) {
                        nbt.remove(key);
                    }
                    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(nbt));
                }
            }
        }
        return stack;
    }
}