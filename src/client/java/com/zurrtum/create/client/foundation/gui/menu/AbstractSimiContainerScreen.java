package com.zurrtum.create.client.foundation.gui.menu;

import java.util.Optional;
import java.util.ArrayList;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.Holder;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.gui.TickableGuiEventListener;
import com.zurrtum.create.client.catnip.gui.widget.AbstractSimiWidget;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

public abstract class AbstractSimiContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    private static @Nullable ExclusionZoneSync exclusionZoneSync;
    protected int windowXOffset, windowYOffset;

    public AbstractSimiContainerScreen(T container, Inventory inv, Component title, int imageWidth, int imageHeight) {
        super(container, inv, title, imageWidth, imageHeight);
    }

    public int getGuiLeft() {
        return leftPos;
    }

    public int getGuiTop() {
        return topPos;
    }

    /**
     * This method must be called before {@code super.init()}!
     */
    protected void setWindowOffset(int xOffset, int yOffset) {
        windowXOffset = xOffset;
        windowYOffset = yOffset;
    }

    @Override
    protected void init() {
        super.init();
        leftPos += windowXOffset;
        topPos += windowYOffset;
        updateSlotWidgets();
    }

    @Override
    protected void updateSlotWidgets() {
        SlotWidget.TooltipProvider tooltips = new SlotWidget.TooltipProvider() {
            @Override
            public Tooltip forFilledSlot(Slot slot, ItemStack contents) {
                return Tooltip.createForItem(getTooltipFromItem(minecraft, contents), contents);
            }

            @Override
            public @Nullable Tooltip forSlot(Slot slot) {
                if (!menu.getCarried().isEmpty()) {
                    return SlotWidget.TooltipProvider.super.forSlot(slot);
                }
                List<Component> lines = getSlotTooltip(slot);
                return lines.isEmpty() ? null : Tooltip.createForItem(lines, slot.getItem());
            }
        };
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : menu.slots) {
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos, tooltips));
        }
        setSlotWidgets(widgets);
    }

    /**
     * Lines shown when hovering a slot without carrying an item, none if empty.
     */
    protected List<Component> getSlotTooltip(Slot slot) {
        return slot.hasItem() ? getTooltipFromItem(minecraft, slot.getItem()) : new ArrayList<>();
    }

    /**
     * A slot group spans the gaps between its slots, so widgets placed there have to come first.
     */
    @Override
    public Optional<GuiEventListener> getChildAt(double x, double y) {
        SlotGroup slots = null;
        for (GuiEventListener child : children()) {
            if (!child.isMouseOver(x, y)) {
                continue;
            }
            if (!(child instanceof SlotGroup group)) {
                return Optional.of(child);
            }
            if (group.getChildAt(x, y).isPresent()) {
                slots = group;
            }
        }
        return Optional.ofNullable(slots);
    }

    @Override
    public void init(int width, int height) {
        super.init(width, height);
        if (exclusionZoneSync != null) {
            exclusionZoneSync.set(getExtraAreas());
        }
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        if (exclusionZoneSync != null) {
            exclusionZoneSync.set(getExtraAreas());
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (exclusionZoneSync != null) {
            exclusionZoneSync.clear();
        }
    }

    @Override
    protected void containerTick() {
        for (GuiEventListener listener : children()) {
            if (listener instanceof TickableGuiEventListener tickable) {
                tickable.tick();
            }
        }
    }

    protected void addRenderableOnly(Renderable renderable) {
        renderables.add(renderable);
    }

    @SuppressWarnings("unchecked")
    protected <W extends GuiEventListener & Renderable & NarratableEntry> void addRenderableWidgets(W... widgets) {
        for (W widget : widgets) {
            addRenderableWidget(widget);
        }
    }

    protected <W extends GuiEventListener & Renderable & NarratableEntry> void addRenderableWidgets(Collection<W> widgets) {
        for (W widget : widgets) {
            addRenderableWidget(widget);
        }
    }

    protected void removeWidgets(GuiEventListener... widgets) {
        for (GuiEventListener widget : widgets) {
            removeWidget(widget);
        }
    }

    protected void removeWidgets(Collection<? extends GuiEventListener> widgets) {
        for (GuiEventListener widget : widgets) {
            removeWidget(widget);
        }
    }

	/*@Override
	public void renderBackground(GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
		NeoForge.EVENT_BUS.post(new ContainerScreenEvent.Render.Background(this, pGuiGraphics, pMouseX, pMouseY));
		renderBg(pGuiGraphics, pPartialTick, pMouseX, pMouseY);
	}*/

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTicks = AnimationTickHolder.getPartialTicksUI(minecraft.getDeltaTracker());

        super.extractRenderState(graphics);

        renderForeground(graphics, mouseX, mouseY, partialTicks);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        // no-op to prevent screen- and inventory-title from being rendered at incorrect
        // location
        // could also set this.titleX/Y and this.playerInventoryTitleX/Y to the proper
        // values instead
    }

    protected void renderForeground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        for (Renderable widget : renderables) {
            if (widget instanceof AbstractSimiWidget simiWidget && simiWidget.isMouseOver(mouseX, mouseY)) {
                List<Component> tooltip = simiWidget.getToolTip();
                if (tooltip.isEmpty()) {
                    continue;
                }
                int ttx = simiWidget.lockedTooltipX == -1 ? mouseX : simiWidget.lockedTooltipX + simiWidget.getX();
                int tty = simiWidget.lockedTooltipY == -1 ? mouseY : simiWidget.lockedTooltipY + simiWidget.getY();
                graphics.setComponentTooltipForNextFrame(font, tooltip, ttx, tty);
            }
        }
    }

    public int getLeftOfCentered(int textureWidth) {
        return leftPos - windowXOffset + (imageWidth - textureWidth) / 2;
    }

    public void renderPlayerInventory(GuiGraphicsExtractor graphics, int x, int y) {
        AllGuiTextures.PLAYER_INVENTORY.render(graphics, x, y);
        graphics.text(font, playerInventoryTitle, x + 8, y + 6, 0xFF404040, false);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (getFocused() instanceof EditBox editBox && !input.isEscape()) {
            return editBox.keyPressed(input);
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (getFocused() != null && !getFocused().isMouseOver(click.x(), click.y())) {
            setFocused(null);
        }
        GuiEventListener widget = getChildAt(click.x(), click.y()).orElse(null);
        if (widget != null && !(widget instanceof SlotGroup) && widget.mouseClicked(click, doubled)) {
            if (widget.shouldTakeFocusAfterInteraction()) {
                setFocused(widget);
                if (click.isLeftMouse()) {
                    setDragging(true);
                }
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    @Nullable
    public GuiEventListener getFocused() {
        GuiEventListener focused = super.getFocused();
        if (focused instanceof AbstractWidget && !focused.isFocused()) {
            focused = null;
        }
        setFocused(focused);
        return focused;
    }

    /**
     * Used for moving JEI out of the way of extra things like block renders.
     *
     * @return the space that the GUI takes up outside the normal rectangle defined
     * by {@link ContainerScreen}.
     */
    public List<Rect2i> getExtraAreas() {
        return Collections.emptyList();
    }

    @Deprecated
    protected void debugWindowArea(GuiGraphicsExtractor graphics) {
        graphics.fill(leftPos + imageWidth, topPos + imageHeight, leftPos, topPos, 0xD3D3D3D3);
    }

    @Deprecated
    protected void debugExtraAreas(GuiGraphicsExtractor graphics) {
        for (Rect2i area : getExtraAreas()) {
            graphics.fill(
                area.getX() + area.getWidth(),
                area.getY() + area.getHeight(),
                area.getX(),
                area.getY(),
                0xD3D3D3D3
            );
        }
    }

    protected void playUiSound(SoundEvent sound, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(sound), pitch, volume * 0.25f));
    }

    public static ItemStack getStack(RegistryFriendlyByteBuf extraData) {
        return ItemStack.STREAM_CODEC.decode(extraData);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public static <T extends BlockEntity> T getBlockEntity(Minecraft mc, RegistryFriendlyByteBuf extraData) {
        ClientLevel world = mc.level;
        if (world == null) {
            return null;
        }
        return (T) world.getBlockEntity(extraData.readBlockPos());
    }

    public static void setExclusionZoneSync(ExclusionZoneSync exclusionZoneSync) {
        AbstractSimiContainerScreen.exclusionZoneSync = exclusionZoneSync;
    }
}
