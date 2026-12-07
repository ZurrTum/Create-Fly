package com.zurrtum.create.client.content.logistics;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.IMEPreeditOverlay;
import net.minecraft.client.input.PreeditEvent;

import java.util.List;
import java.util.function.BooleanSupplier;

public class EmptyPreeditOverlay extends IMEPreeditOverlay {
    private final BooleanSupplier check;

    public EmptyPreeditOverlay(Font font, BooleanSupplier check, int inputHeight) {
        super(new PreeditEvent("", 0, List.of(""), 0), font, inputHeight);
        this.check = check;
    }

    @Override
    public void updateInputPosition(int inputLeft, int inputTop) {
        if (check.getAsBoolean()) {
            int top = inputTop + inputHeight;
            Minecraft.getInstance().textInputManager().setTextInputArea(
                inputLeft - 2,
                top + 7,
                inputLeft + 3,
                top + 15
            );
        }
    }
}
