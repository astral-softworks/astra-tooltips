package dev.astra.tooltips;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

public final class Hotbar {

    public static void draw(GuiGraphicsExtractor graphics, Font font, ItemStack stack, Component name, int x, int y, int width, int color) {
        var config = Config.get();
        if (!config.enabled || !config.hotbar) {
            graphics.textWithBackdrop(font, name, x, y, width, color);
            return;
        }
        var kind = Kind.of(stack);
        boolean vanilla = config.theme == Theme.VANILLA;
        int wide = font.width(name);
        int left = (graphics.guiWidth() - wide) / 2;
        int top = y - 2;
        if (vanilla) Painter.shape(0);
        Painter.draw(graphics, kind, stack.hasFoil(), config.color(kind), left, vanilla ? top - 2 : top, wide, 9, wide / 2, 4, ARGB.alpha(color) / 255f, Util.getMillis());
        var text = vanilla ? Component.literal(name.getString()).withStyle(name.getStyle().withColor(0xFFFFFF)) : name;
        graphics.text(font, text, left, top, color);
    }
}
