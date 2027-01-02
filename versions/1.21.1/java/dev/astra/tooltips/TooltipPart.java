package dev.astra.tooltips;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

interface TooltipPart extends ClientTooltipComponent {

    int getHeight(Font font);

    default void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
    }

    default void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
    }

    @Override
    default int getHeight() {
        return getHeight(Minecraft.getInstance().font);
    }

    @Override
    default void renderImage(Font font, int x, int y, GuiGraphics base) {
        var graphics = new GuiGraphicsExtractor(base);
        extractText(graphics, font, x, y);
        extractImage(font, x, y, getWidth(font), getHeight(font), graphics);
    }
}
