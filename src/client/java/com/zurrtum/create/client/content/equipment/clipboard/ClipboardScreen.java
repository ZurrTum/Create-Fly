package com.zurrtum.create.client.content.equipment.clipboard;

import net.minecraft.core.Holder;
import com.zurrtum.create.catnip.math.MathHelper;
import com.google.common.collect.Lists;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.client.catnip.gui.AbstractSimiScreen;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import com.zurrtum.create.client.foundation.gui.AllIcons;
import com.zurrtum.create.client.foundation.gui.widget.IconButton;
import com.zurrtum.create.client.foundation.utility.CreateLang;
import com.zurrtum.create.infrastructure.component.ClipboardContent;
import com.zurrtum.create.infrastructure.component.ClipboardEntry;
import com.zurrtum.create.infrastructure.component.ClipboardType;
import com.zurrtum.create.infrastructure.packet.c2s.ClipboardEditPacket;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.IMEPreeditOverlay;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableInt;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ClipboardScreen extends AbstractSimiScreen {
    @Nullable
    public ClipboardContent content;
    @Nullable
    public BlockPos targetedBlock;

    List<List<ClipboardEntry>> pages;
    List<ClipboardEntry> currentEntries;
    int editingIndex = -1;
    int frameTick;
    PageButton forward;
    PageButton backward;
    int currentPage;
    long lastClickTime;
    int lastIndex = -1;

    int hoveredEntry;
    boolean hoveredCheck;
    boolean readonly;

    @Nullable DisplayCache displayCache = DisplayCache.EMPTY;
    TextFieldHelper editContext;
    @Nullable IMEPreeditOverlay preeditOverlay;

    IconButton closeBtn;
    @Nullable IconButton clearBtn;

    private final int targetSlot;

    public ClipboardScreen(int targetSlot, DataComponentMap components, @Nullable BlockPos pos) {
        this.targetSlot = targetSlot;
        targetedBlock = pos;
        reopenWith(components.getOrDefault(AllDataComponents.CLIPBOARD_CONTENT, ClipboardContent.EMPTY));
    }

    public void reopenWith(@Nullable ClipboardContent content) {
        this.content = content;
        pages = ClipboardEntry.readAll(content);
        if (pages.isEmpty()) {
            pages.add(new ArrayList<>());
        }
        if (clearBtn == null) {
            if (content != null) {
                currentPage = content.previouslyOpenedPage();
            }
            currentPage = MathHelper.clamp(currentPage, 0, pages.size() - 1);
        }
        currentEntries = pages.get(currentPage);
        boolean startEmpty = currentEntries.isEmpty();
        if (startEmpty) {
            currentEntries.add(new ClipboardEntry(false, Component.empty()));
        }
        int prevIndex = editingIndex;
        editingIndex = 0;
        editContext = new TextFieldHelper(
            this::getCurrentEntryText,
            this::setCurrentEntryText,
            this::getClipboard,
            this::setClipboard,
            this::validateTextForEntry
        );
        readonly = content != null && content.readOnly();
        if (!readonly && startEmpty) {
            if (prevIndex == -1) {
                minecraft.onTextInputFocusChange(this, true);
            }
        } else {
            if (prevIndex != -1) {
                minecraft.onTextInputFocusChange(this, false);
            }
            editingIndex = -1;
        }
        if (clearBtn != null) {
            init();
        }
    }

    @Override
    protected void init() {
        setWindowSize(256, 256);
        super.init();
        clearDisplayCache();

        int x = guiLeft;
        int y = guiTop - 8;

        clearWidgets();
        clearBtn = new IconButton(x + 234, y + 153, AllIcons.I_CLEAR_CHECKED).withCallback(() -> {
            if (editingIndex != -1) {
                minecraft.onTextInputFocusChange(this, false);
                editingIndex = -1;
            }
            currentEntries.removeIf(ce -> ce.checked);
            if (currentEntries.isEmpty()) {
                currentEntries.add(new ClipboardEntry(false, Component.empty()));
            }
            sendIfEditingBlock();
        });
        clearBtn.setToolTip(CreateLang.translateDirect("gui.clipboard.erase_checked"));
        closeBtn = new IconButton(
            x + 234,
            y + 175,
            AllIcons.I_PRIORITY_VERY_LOW
        ).withCallback(() -> minecraft.gui.setScreen(null));
        closeBtn.setToolTip(CreateLang.translateDirect("station.close"));
        addRenderableWidget(closeBtn);
        addRenderableWidget(clearBtn);

        forward = new PageButton(x + 176, y + 229, true, $ -> changePage(true), true);
        backward = new PageButton(x + 53, y + 229, false, $ -> changePage(false), true);
        addRenderableWidget(forward);
        addRenderableWidget(backward);

        forward.setVisible(currentPage < 50 && (!readonly || currentPage + 1 < pages.size()));
        backward.setVisible(currentPage > 0);
    }

    private int getNumPages() {
        return pages.size();
    }

    @Override
    public void tick() {
        super.tick();
        frameTick++;

        if (targetedBlock != null) {
            if (!minecraft.player.blockPosition().closerThan(targetedBlock, 10)) {
                removed();
                return;
            }
            if (!minecraft.level.getBlockState(targetedBlock).is(AllBlocks.CLIPBOARD)) {
                removed();
                return;
            }
        }

        Window window = minecraft.getWindow();
        int mx = (int) (minecraft.mouseHandler.getScaledXPos(window));
        int my = (int) (minecraft.mouseHandler.getScaledYPos(window));

        mx -= guiLeft + 35;
        my -= guiTop + 41;

        hoveredCheck = false;
        hoveredEntry = -1;

        if (mx > 0 && mx < 183 && my > 0 && my < 190) {
            hoveredCheck = mx < 20;
            int totalHeight = 0;
            for (int i = 0; i < currentEntries.size(); i++) {
                ClipboardEntry clipboardEntry = currentEntries.get(i);
                String text = clipboardEntry.text.getString();
                totalHeight += Math.max(
                    12,
                    font.split(Component.literal(text), clipboardEntry.icon.isEmpty() ? 150 : 130).size() * 9 + 3
                );

                if (totalHeight > my) {
                    hoveredEntry = i;
                    return;
                }
            }
            hoveredEntry = currentEntries.size();
        }
    }

    private String getCurrentEntryText() {
        return currentEntries.get(editingIndex).text.getString();
    }

    private void setCurrentEntryText(String text) {
        currentEntries.get(editingIndex).text = Component.literal(text);
        sendIfEditingBlock();
    }

    private void setClipboard(String p_98148_) {
        if (minecraft != null) {
            TextFieldHelper.setClipboardContents(minecraft, p_98148_);
        }
    }

    private String getClipboard() {
        return minecraft != null ? TextFieldHelper.getClipboardContents(minecraft) : "";
    }

    private boolean validateTextForEntry(String newText) {
        int totalHeight = 0;
        for (int i = 0; i < currentEntries.size(); i++) {
            ClipboardEntry clipboardEntry = currentEntries.get(i);
            String text = i == editingIndex ? newText : clipboardEntry.text.getString();
            totalHeight += Math.max(12, font.split(Component.literal(text), 150).size() * 9 + 3);
        }
        return totalHeight < 185;
    }

    private int yOffsetOfEditingEntry() {
        int totalHeight = 0;
        for (int i = 0; i < currentEntries.size(); i++) {
            if (i == editingIndex) {
                break;
            }
            ClipboardEntry clipboardEntry = currentEntries.get(i);
            totalHeight += Math.max(12, font.split(clipboardEntry.text, 150).size() * 9 + 3);
        }
        return totalHeight;
    }

    private void changePage(boolean next) {
        int previously = currentPage;
        currentPage = MathHelper.clamp(currentPage + (next ? 1 : -1), 0, 50);
        if (currentPage == previously) {
            return;
        }
        if (pages.size() <= currentPage) {
            if (readonly) {
                currentPage = previously;
                return;
            }
            pages.add(new ArrayList<>());
        }
        currentEntries = pages.get(currentPage);
        if (currentEntries.isEmpty()) {
            currentEntries.add(new ClipboardEntry(false, Component.empty()));
            if (!readonly) {
                if (editingIndex == -1) {
                    minecraft.onTextInputFocusChange(this, true);
                }
                editingIndex = 0;
                editContext.setCursorToEnd();
                clearDisplayCacheAfterChange();
            }
        } else if (editingIndex != -1) {
            minecraft.onTextInputFocusChange(this, false);
            editingIndex = -1;
        }

        forward.setVisible(currentPage < 50 && (!readonly || currentPage + 1 < pages.size()));
        backward.setVisible(currentPage > 0);

        if (next) {
            return;
        }
        if (pages.get(currentPage + 1).stream().allMatch(ce -> ce.text.getString().isBlank())) {
            pages.remove(currentPage + 1);
        }
    }

    @Override
    protected void renderWindow(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        int x = guiLeft;
        int y = guiTop - 8;

        AllGuiTextures.CLIPBOARD.render(graphics, x, y);
        graphics.text(
            font,
            Component.translatable("book.pageIndicator", currentPage + 1, getNumPages()),
            x + 150,
            y + 9,
            0x43ffffff,
            false
        );

        for (int i = 0; i < currentEntries.size(); i++) {
            ClipboardEntry clipboardEntry = currentEntries.get(i);
            boolean checked = clipboardEntry.checked;
            int iconOffset = clipboardEntry.icon.isEmpty() ? 0 : 16;

            MutableComponent text = clipboardEntry.text;
            String string = text.getString();
            boolean isAddress = string.startsWith("#") && !string.substring(1).isBlank();

            if (isAddress) {
                (checked ? AllGuiTextures.CLIPBOARD_ADDRESS_INACTIVE :
                    AllGuiTextures.CLIPBOARD_ADDRESS).render(graphics, x + 44, y + 50);
                text = Component.literal(string.substring(1).stripLeading());
            } else {
                graphics.text(font, "\u25A1", x + 45, y + 51, checked ? 0x668D7F6B : 0xff8D7F6B, false);
                if (checked) {
                    graphics.text(font, "\u2714", x + 45, y + 50, 0xff31B25D, false);
                }
            }

            List<FormattedCharSequence> split = font.split(text, 150 - iconOffset);
            if (split.isEmpty()) {
                y += 12;
                continue;
            }

            if (!clipboardEntry.icon.isEmpty()) {
                graphics.item(clipboardEntry.icon, x + 54, y + 50);
            }

            for (FormattedCharSequence sequence : split) {
                if (i != editingIndex) {
                    graphics.text(
                        font,
                        sequence,
                        x + 58 + iconOffset,
                        y + 50,
                        checked ? isAddress ? 0x668D7F6B : 0xff31B25D : 0xff311A00,
                        false
                    );
                }
                y += 9;
            }
            y += 3;
        }

        if (editingIndex == -1) {
            return;
        }

        setFocused(null);
        DisplayCache cache = getDisplayCache();

        for (LineInfo line : cache.lines) {
            graphics.text(font, line.asComponent, line.x, line.y, 0xff311A00, false);
        }

        renderHighlight(graphics, cache.selection);
        renderCursor(graphics, cache.cursor, cache.cursorAtEnd);
    }

    @Override
    public boolean preeditUpdated(@Nullable PreeditEvent event) {
        if (event != null) {
            preeditOverlay = new IMEPreeditOverlay(event, font, 10);
        } else {
            preeditOverlay = null;
        }
        return true;
    }

    @Override
    public void removed() {
        if (editingIndex != -1) {
            minecraft.onTextInputFocusChange(this, false);
            editingIndex = -1;
        }
        pages.forEach(list -> list.removeIf(ce -> ce.text.getString().isBlank()));
        pages.removeIf(List::isEmpty);

        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i) == currentEntries) {
                content = content.setPreviouslyOpenedPage(i);
            }
        }

        send();

        super.removed();
    }

    private void sendIfEditingBlock() {
        ClientPacketListener handler = minecraft.player.connection;
        if (handler.getOnlinePlayers().size() > 1 && targetedBlock != null) {
            send();
        }
    }

    private void send() {
        content = content.setPages(pages);
        content = content.setType(ClipboardType.WRITTEN);

        if (pages.isEmpty()) {
            content = null;
        }

        minecraft.player.connection.send(new ClipboardEditPacket(targetSlot, content, targetedBlock));
    }

    @Override
    public boolean mouseScrolled(double pMouseX, double pMouseY, double pScrollX, double pScrollY) {
        changePage(pScrollY < 0);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int pKeyCode = input.key();
        if (pKeyCode == InputConstants.KEY_PAGEUP) {
            backward.onPress(input);
            return true;
        }
        if (pKeyCode == InputConstants.KEY_PAGEDOWN) {
            forward.onPress(input);
            return true;
        }
        if (editingIndex != -1 && pKeyCode != InputConstants.KEY_ESCAPE) {
            keyPressedWhileEditing(input);
            clearDisplayCache();
            return true;
        }
        super.keyPressed(input);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        if (super.charTyped(input)) {
            return true;
        }
        if (!input.isAllowedChatCharacter()) {
            return false;
        }
        if (editingIndex == -1) {
            return false;
        }
        editContext.insertText(input.codepointAsString());
        clearDisplayCache();
        return true;
    }

    private boolean keyPressedWhileEditing(KeyEvent input) {
        if (input.isSelectAll()) {
            editContext.selectAll();
            return true;
        }
        if (input.isCopy()) {
            editContext.copy();
            return true;
        }
        if (input.isPaste()) {
            editContext.paste();
            return true;
        }
        if (input.isCut()) {
            editContext.cut();
            return true;
        }
        switch (input.key()) {
            case InputConstants.KEY_RETURN:
            case InputConstants.KEY_NUMPADENTER:
                if (input.hasShiftDown()) {
                    editContext.insertText("\n");
                    return true;
                }
                if (!input.hasControlDown()) {
                    editingIndex += 1;
                    if (currentEntries.size() <= editingIndex || !currentEntries.get(editingIndex).text.getString()
                        .isEmpty()) {
                        currentEntries.add(editingIndex, new ClipboardEntry(false, Component.empty()));
                    }
                    editContext.setCursorToEnd();
                    if (validateTextForEntry(" ")) {
                        return true;
                    }
                    currentEntries.remove(editingIndex);
                    editingIndex -= 1;
                    editContext.setCursorToEnd();
                    return true;
                }
                minecraft.onTextInputFocusChange(this, false);
                editingIndex = -1;
                return true;
            case InputConstants.KEY_BACKSPACE:
                if (currentEntries.get(editingIndex).text.getString().isEmpty() && currentEntries.size() > 1) {
                    currentEntries.remove(editingIndex);
                    editingIndex = Math.max(0, editingIndex - 1);
                    editContext.setCursorToEnd();
                    return true;
                }
                if (input.hasControlDown()) {
                    int prevPos = editContext.getCursorPos();
                    editContext.moveByWords(-1);
                    if (prevPos != editContext.getCursorPos()) {
                        editContext.removeCharsFromCursor(prevPos - editContext.getCursorPos());
                    }
                    return true;
                }
                editContext.removeCharsFromCursor(-1);
                return true;
            case InputConstants.KEY_DELETE:
                if (input.hasControlDown()) {
                    int prevPos = editContext.getCursorPos();
                    editContext.moveByWords(1);
                    if (prevPos != editContext.getCursorPos()) {
                        editContext.removeCharsFromCursor(prevPos - editContext.getCursorPos());
                    }
                    return true;
                }
                editContext.removeCharsFromCursor(1);
                return true;
            case InputConstants.KEY_RIGHT:
                if (input.hasControlDown()) {
                    editContext.moveByWords(1, input.hasShiftDown());
                    return true;
                }
                editContext.moveByChars(1, input.hasShiftDown());
                return true;
            case InputConstants.KEY_LEFT:
                if (input.hasControlDown()) {
                    editContext.moveByWords(-1, input.hasShiftDown());
                    return true;
                }
                editContext.moveByChars(-1, input.hasShiftDown());
                return true;
            case InputConstants.KEY_DOWN:
                keyDown(input);
                return true;
            case InputConstants.KEY_UP:
                keyUp(input);
                return true;
            case InputConstants.KEY_HOME:
                keyHome(input);
                return true;
            case InputConstants.KEY_END:
                keyEnd(input);
                return true;
            default:
                return false;
        }
    }

    private void keyUp(KeyEvent input) {
        changeLine(input, -1);
    }

    private void keyDown(KeyEvent input) {
        changeLine(input, 1);
    }

    private void changeLine(KeyEvent input, int pYChange) {
        int i = editContext.getCursorPos();
        int j = getDisplayCache().changeLine(i, pYChange);
        editContext.setCursorPos(j, input.hasShiftDown());
    }

    private void keyHome(KeyEvent input) {
        int i = editContext.getCursorPos();
        int j = getDisplayCache().findLineStart(i);
        editContext.setCursorPos(j, input.hasShiftDown());
    }

    private void keyEnd(KeyEvent input) {
        DisplayCache cache = getDisplayCache();
        int i = editContext.getCursorPos();
        int j = cache.findLineEnd(i);
        editContext.setCursorPos(j, input.hasShiftDown());
    }

    private void renderCursor(GuiGraphicsExtractor graphics, Pos2i pCursorPos, boolean pIsEndOfText) {
        Pos2i pos = convertLocalToScreen(pCursorPos);
        int x = pos.x;
        int y = pos.y;
        if (frameTick / 6 % 2 == 0) {
            if (!pIsEndOfText) {
                graphics.fill(x, y - 1, x + 1, y + 9, -16777216);
            } else {
                graphics.text(font, "_", x, y, 0xFF000000, false);
            }
        }
        if (preeditOverlay != null) {
            preeditOverlay.updateInputPosition(x, y);
            graphics.setPreeditOverlay(preeditOverlay);
        } else {
            Minecraft.getInstance().textInputManager().setTextInputArea(x, y + 14, x + 1, y + 23);
        }
    }

    private void renderHighlight(GuiGraphicsExtractor graphics, Rect2i[] pSelected) {
        for (Rect2i rect2i : pSelected) {
            int i = rect2i.getX();
            int j = rect2i.getY();
            int k = i + rect2i.getWidth();
            int l = j + rect2i.getHeight();
            graphics.textHighlight(i, j, k, l, true);
        }
    }

    private Pos2i convertScreenToLocal(Pos2i pScreenPos) {
        return new Pos2i(
            pScreenPos.x - (width - 192) / 2 - 36 + 10,
            pScreenPos.y - 32 - 24 - yOffsetOfEditingEntry() - guiTop + 14
        );
    }

    private Pos2i convertLocalToScreen(Pos2i pLocalScreenPos) {
        return new Pos2i(
            pLocalScreenPos.x + (width - 192) / 2 + 36 - 10,
            pLocalScreenPos.y + 32 + 24 + yOffsetOfEditingEntry() + guiTop - 14
        );
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) {
            return true;
        }
        if (click.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return true;
        }

        if (hoveredEntry != -1) {
            if (hoveredCheck) {
                if (editingIndex != -1) {
                    minecraft.onTextInputFocusChange(this, false);
                    editingIndex = -1;
                }
                if (hoveredEntry < currentEntries.size()) {
                    currentEntries.get(hoveredEntry).checked ^= true;
                    if (currentEntries.get(hoveredEntry).checked) {
                        minecraft.getSoundManager()
                            .play(SimpleSoundInstance.forUI(
                                Holder.direct(AllSoundEvents.CLIPBOARD_CHECKMARK.getMainEvent()),
                                0.95f + (float) Math.random() * 0.05f,
                                0.25F
                            ));
                    } else {
                        minecraft.getSoundManager()
                            .play(SimpleSoundInstance.forUI(
                                Holder.direct(AllSoundEvents.CLIPBOARD_ERASE.getMainEvent()),
                                0.90f + (float) Math.random() * 0.2f,
                                0.25F
                            ));
                    }
                }
                sendIfEditingBlock();
                return true;
            }

            if (hoveredEntry != editingIndex && !readonly) {
                if (hoveredEntry >= currentEntries.size()) {
                    currentEntries.add(new ClipboardEntry(false, Component.empty()));
                    int prevIndex = editingIndex;
                    editingIndex = hoveredEntry;
                    if (!validateTextForEntry(" ")) {
                        currentEntries.remove(hoveredEntry);
                        if (prevIndex != -1) {
                            minecraft.onTextInputFocusChange(this, false);
                        }
                        editingIndex = -1;
                        return true;
                    }
                    if (prevIndex == -1) {
                        minecraft.onTextInputFocusChange(this, true);
                    }
                } else {
                    if (editingIndex == -1) {
                        minecraft.onTextInputFocusChange(this, true);
                    }
                    editingIndex = hoveredEntry;
                }
                clearDisplayCacheAfterChange();
            }
        }

        if (editingIndex == -1) {
            return false;
        }

        double pMouseX = click.x();
        double pMouseY = click.y();
        if (pMouseX < guiLeft + 50 || pMouseX > guiLeft + 220 || pMouseY < guiTop + 30 || pMouseY > guiTop + 230) {
            setFocused(null);
            clearDisplayCache();
            minecraft.onTextInputFocusChange(this, false);
            editingIndex = -1;
            return false;
        }

        long i = Util.getMillis();
        DisplayCache cache = getDisplayCache();
        int j = cache.getIndexAtPosition(font, convertScreenToLocal(new Pos2i((int) pMouseX, (int) pMouseY)));
        if (j >= 0) {
            if (j == lastIndex && i - lastClickTime < 250L) {
                if (!editContext.isSelecting()) {
                    selectWord(j);
                } else {
                    editContext.selectAll();
                }
            } else {
                editContext.setCursorPos(j, click.hasShiftDown());
            }

            clearDisplayCache();
        }

        lastIndex = j;
        lastClickTime = i;
        return true;
    }

    private void selectWord(int pIndex) {
        String s = getCurrentEntryText();
        editContext.setSelectionRange(
            StringSplitter.getWordPosition(s, -1, pIndex, false),
            StringSplitter.getWordPosition(s, 1, pIndex, false)
        );
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double pDragX, double pDragY) {
        if (super.mouseDragged(click, pDragX, pDragY)) {
            return true;
        }
        if (click.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return true;
        }
        if (editingIndex == -1) {
            return false;
        }

        DisplayCache cache = getDisplayCache();
        int i = cache.getIndexAtPosition(font, convertScreenToLocal(new Pos2i((int) click.x(), (int) click.y())));
        editContext.setCursorPos(i, true);
        clearDisplayCache();
        return true;
    }

    private DisplayCache getDisplayCache() {
        if (displayCache == null) {
            displayCache = rebuildDisplayCache();
        }
        return displayCache;
    }

    private void clearDisplayCache() {
        displayCache = null;
    }

    private void clearDisplayCacheAfterChange() {
        editContext.setCursorToEnd();
        clearDisplayCache();
    }

    private DisplayCache rebuildDisplayCache() {
        String current = getCurrentEntryText();
        boolean address = current.startsWith("#") && !current.substring(1).isBlank();
        int offset = 0;

        if (address) {
            String stripped = current.substring(1).stripLeading();
            offset = current.length() - stripped.length();
            current = stripped;
        }

        if (current.isEmpty()) {
            return DisplayCache.EMPTY;
        }

        String s = current;
        int i = editContext.getCursorPos();
        int j = editContext.getSelectionPos();
        i = MathHelper.clamp(i - offset, 0, s.length());
        j = MathHelper.clamp(j - offset, 0, s.length());

        IntList intlist = new IntArrayList();
        List<LineInfo> list = Lists.newArrayList();
        MutableInt mutableint = new MutableInt();
        MutableBoolean mutableboolean = new MutableBoolean();
        StringSplitter stringsplitter = font.getSplitter();
        stringsplitter.splitLines(
            s, 150, Style.EMPTY, true, (p_98132_, p_98133_, p_98134_) -> {
                int k3 = mutableint.getAndIncrement();
                String s2 = s.substring(p_98133_, p_98134_);
                mutableboolean.setValue(s2.endsWith("\n"));
                String s3 = StringUtils.stripEnd(s2, " \n");
                int l3 = k3 * 9;
                Pos2i pos1 = convertLocalToScreen(new Pos2i(0, l3));
                intlist.add(p_98133_);
                list.add(new LineInfo(p_98132_, s3, pos1.x, pos1.y));
            }
        );

        int[] aint = intlist.toIntArray();
        boolean flag = i == s.length();
        Pos2i pos;
        if (flag && mutableboolean.isTrue()) {
            pos = new Pos2i(0, list.size() * 9);
        } else {
            int k = findLineFromPos(aint, i);
            int l = font.width(s.substring(aint[k], i));
            pos = new Pos2i(l, k * 9);
        }

        List<Rect2i> list1 = Lists.newArrayList();
        if (i != j) {
            int l2 = Math.min(i, j);
            int i1 = Math.max(i, j);
            int j1 = findLineFromPos(aint, l2);
            int k1 = findLineFromPos(aint, i1);
            if (j1 == k1) {
                int l1 = j1 * 9;
                int i2 = aint[j1];
                list1.add(createPartialLineSelection(s, stringsplitter, l2, i1, l1, i2));
            } else {
                int i3 = j1 + 1 > aint.length ? s.length() : aint[j1 + 1];
                list1.add(createPartialLineSelection(s, stringsplitter, l2, i3, j1 * 9, aint[j1]));

                for (int j3 = j1 + 1; j3 < k1; ++j3) {
                    int j2 = j3 * 9;
                    String s1 = s.substring(aint[j3], aint[j3 + 1]);
                    int k2 = (int) stringsplitter.stringWidth(s1);
                    list1.add(createSelection(new Pos2i(0, j2), new Pos2i(k2, j2 + 9)));
                }

                list1.add(createPartialLineSelection(s, stringsplitter, aint[k1], i1, k1 * 9, aint[k1]));
            }
        }

        return new DisplayCache(s, pos, flag, aint, list.toArray(new LineInfo[0]), list1.toArray(new Rect2i[0]));
    }

    static int findLineFromPos(int[] pLineStarts, int pFind) {
        int i = Arrays.binarySearch(pLineStarts, pFind);
        return i < 0 ? -(i + 2) : i;
    }

    private Rect2i createPartialLineSelection(
        String pInput,
        StringSplitter pSplitter,
        int p_98122_,
        int p_98123_,
        int p_98124_,
        int p_98125_
    ) {
        String s = pInput.substring(p_98125_, p_98122_);
        String s1 = pInput.substring(p_98125_, p_98123_);
        Pos2i firstPos = new Pos2i((int) pSplitter.stringWidth(s), p_98124_);
        Pos2i secondPos = new Pos2i((int) pSplitter.stringWidth(s1), p_98124_ + 9);
        return createSelection(firstPos, secondPos);
    }

    private Rect2i createSelection(Pos2i pCorner1, Pos2i pCorner2) {
        Pos2i firstPos = convertLocalToScreen(pCorner1);
        Pos2i secondPos = convertLocalToScreen(pCorner2);
        int i = Math.min(firstPos.x, secondPos.x);
        int j = Math.max(firstPos.x, secondPos.x);
        int k = Math.min(firstPos.y, secondPos.y);
        int l = Math.max(firstPos.y, secondPos.y);
        return new Rect2i(i, k, j - i, l - k);
    }

    static class DisplayCache {
        static final DisplayCache EMPTY = new DisplayCache(
            "",
            new Pos2i(0, 0),
            true,
            new int[]{0},
            new LineInfo[]{new LineInfo(Style.EMPTY, "", 0, 0)},
            new Rect2i[0]
        );
        private final String fullText;
        final Pos2i cursor;
        final boolean cursorAtEnd;
        private final int[] lineStarts;
        final LineInfo[] lines;
        final Rect2i[] selection;

        public DisplayCache(
            String pFullText,
            Pos2i pCursor,
            boolean pCursorAtEnd,
            int[] pLineStarts,
            LineInfo[] pLines,
            Rect2i[] pSelection
        ) {
            fullText = pFullText;
            cursor = pCursor;
            cursorAtEnd = pCursorAtEnd;
            lineStarts = pLineStarts;
            lines = pLines;
            selection = pSelection;
        }

        public int getIndexAtPosition(Font pFont, Pos2i pCursorPosition) {
            int i = pCursorPosition.y / 9;
            if (i < 0) {
                return 0;
            }
            if (i >= lines.length) {
                return fullText.length();
            }
            LineInfo line = lines[i];
            return lineStarts[i] + pFont.getSplitter().plainIndexAtWidth(line.contents, pCursorPosition.x, line.style);
        }

        public int changeLine(int pXChange, int pYChange) {
            int i = findLineFromPos(lineStarts, pXChange);
            int j = i + pYChange;
            int k;
            if (0 <= j && j < lineStarts.length) {
                int l = pXChange - lineStarts[i];
                int i1 = lines[j].contents.length();
                k = lineStarts[j] + Math.min(l, i1);
            } else {
                k = pXChange;
            }

            return k;
        }

        public int findLineStart(int pLine) {
            int i = findLineFromPos(lineStarts, pLine);
            return lineStarts[i];
        }

        public int findLineEnd(int pLine) {
            int i = findLineFromPos(lineStarts, pLine);
            return lineStarts[i] + lines[i].contents.length();
        }
    }

    static class LineInfo {
        final Style style;
        final String contents;
        final Component asComponent;
        final int x;
        final int y;

        public LineInfo(Style pStyle, String pContents, int pX, int pY) {
            style = pStyle;
            contents = pContents;
            x = pX;
            y = pY;
            asComponent = Component.literal(pContents).setStyle(pStyle);
        }
    }

    record Pos2i(int x, int y) {
    }

}
