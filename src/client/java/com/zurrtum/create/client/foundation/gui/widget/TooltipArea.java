package com.zurrtum.create.client.foundation.gui.widget;

import com.zurrtum.create.client.catnip.gui.widget.AbstractSimiWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.List;

public class TooltipArea extends AbstractSimiWidget {

    public TooltipArea(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
    }

    public TooltipArea withTooltip(List<Component> tooltip) {
        toolTip = tooltip;
        return this;
    }

}
