package dev.astra.tooltips;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

public final class TimeStopEffect {

    private static final float REACH = 15;

    private static long last;
    private static float held, outer, inner, x, y, reach;
    private static boolean placed, drawn;

    private TimeStopEffect() {}

    static void place(float centerX, float centerY, float scale) {
        x = centerX;
        y = centerY;
        reach = REACH * scale;
        placed = true;
    }

    static void draw(GuiGraphicsExtractor graphics, boolean clock) {
        if (!placed || drawn || Minecraft.getInstance().screen == null) return;
        drawn = true;
        long now = Util.getMillis();
        float delta = Math.min(now - last, 50);
        last = now;
        if (clock && Config.get().jojo) {
            held += Config.get().animation ? delta : 2000;
            outer = Math.max(outer, ease(held / 350));
            inner = Math.max(inner, ease((held - 150) / 400));
        } else {
            inner = Config.get().animation ? Math.max(0, inner - delta / 300) : 0;
            outer = inner;
            held = 0;
        }
        if (outer <= 0) return;
        graphics.nextStratum();
        TimeStopShader.draw(graphics, x, y, outer * reach, Mth.clamp(inner / outer, 0, 1));
        graphics.nextStratum();
    }

    static void endFrame() {
        if (!drawn) held = outer = inner = 0;
        placed = drawn = false;
    }

    private static float ease(float t) {
        t = 1 - Mth.clamp(t, 0, 1);
        return 1 - t * t * t;
    }
}
