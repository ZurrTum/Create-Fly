package com.zurrtum.create.content.redstone.link.controller;

import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllMenuTypes;
import com.zurrtum.create.foundation.gui.menu.HeldItemGhostItemMenu;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class LinkedControllerMenu extends HeldItemGhostItemMenu {
    public LinkedControllerMenu(int id, Inventory inv, ItemStack filterItem) {
        super(AllMenuTypes.LINKED_CONTROLLER, id, inv, filterItem);
    }

    @Override
    protected ItemStackHandler createGhostInventory() {
        return LinkedControllerItem.getFrequencyItems(contentHolder);
    }

    @Override
    protected void addSlots() {
        addPlayerSlots(8, 131);

        int x = 12;
        int y = 34;
        int slot = 0;

        for (int column = 0; column < 6; column++) {
            for (int row = 0; row < 2; ++row) {
                addSlot(new Slot(ghostInventory, slot++, x, y + row * 18, Slot.Section.CONTAINER));
            }
            x += 24;
            if (column == 3) {
                x += 11;
            }
        }
    }

    @Override
    protected void saveData(ItemStack contentHolder) {
        contentHolder.set(
            AllDataComponents.LINKED_CONTROLLER_ITEMS,
            ItemHelper.containerContentsFromHandler(ghostInventory)
        );
    }

    @Override
    protected boolean allowRepeats() {
        return true;
    }
}
