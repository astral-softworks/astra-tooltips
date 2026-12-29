package dev.astra.tooltips;

import dev.astra.tooltips.mixin.ContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

public final class Tooltips {

    private static final float POP_TIME = 170;

    private static ItemStack last = ItemStack.EMPTY;
    private static ItemStack pending = ItemStack.EMPTY;
    private static Kind kind = Kind.COMMON;
    private static boolean foil;
    private static long opened;
    private static long seen;
    private static boolean drawing;
    private static boolean pushed;

    public static void queue(ItemStack stack) {
        pending = stack;
    }

    public static void begin() {
        drawing = true;
    }

    public static void end(GuiGraphicsExtractor graphics) {
        if (pushed) graphics.pose().popMatrix();
        pushed = false;
        drawing = false;
        pending = ItemStack.EMPTY;
    }

    public static void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        var stack = current();
        long now = Util.getMillis();
        boolean changed = stack != last && !ItemStack.isSameItemSameComponents(stack, last);
        if (changed) {
            last = stack.copy();
            kind = Kind.of(stack);
            foil = stack.hasFoil();
        }
        if (changed || now - seen > 120) opened = now;
        seen = now;

        float progress = Config.get().animation ? Math.min(1f, (now - opened) / POP_TIME) : 1f;
        float ease = 1f - (1f - progress) * (1f - progress) * (1f - progress);
        if (drawing && !pushed && progress < 1f) {
            float scale = 0.88f + 0.12f * ease;
            float cx = x + width / 2f;
            float cy = y + height / 2f;
            graphics.pose().pushMatrix();
            graphics.pose().translate(cx, cy);
            graphics.pose().scale(scale, scale);
            graphics.pose().translate(-cx, -cy);
            pushed = true;
        }
        Painter.draw(graphics, kind, foil, x, y, width, height, 0.3f + 0.7f * ease, now);
    }

    private static ItemStack current() {
        if (Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> screen) {
            var slot = ((ContainerScreenAccessor) screen).astra$slot();
            if (slot != null && slot.hasItem()) return slot.getItem();
        }
        return pending;
    }
}
