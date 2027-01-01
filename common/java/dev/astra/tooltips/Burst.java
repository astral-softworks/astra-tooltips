package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** How a first find is greeted: a flash, a ring and a ray of light, sparks off the frame and a tag. */
final class Burst {

    private static final int REACH = 24;
    private static final int SPARKS = 18;
    // How long the tag stays.
    private static final long TAG = 2600;

    private Burst() {}

    static void draw(GuiGraphicsExtractor graphics, float left, float top, float right, float bottom, int color, long age, float alpha, boolean tag, float above) {
        if (age < 0 || age > TAG) return;
        graphics.nextStratum();
        var area = new ScreenRectangle((int) left - REACH, (int) top - REACH, (int) (right - left) + REACH * 2 + 1, (int) (bottom - top) + REACH * 2 + 1);
        var mesh = new Mesh(graphics.pose(), area, alpha);
        float radius = switch (Config.get().theme) {
            case ASTRA -> Math.min(10, (bottom - top) / 2);
            case COZY -> Config.get().cozyRound ? 3 : 1;
            default -> 1;
        };
        int bright = Painter.mix(color, 0xFFFFFF, 0.6f);
        if (age < 320) {
            float left0 = 1 - age / 320f;
            Painter.round(mesh, left, top, right, bottom, radius, argb(bright, 105 * left0 * left0));
        }
        if (age < 620) {
            float t = age / 620f;
            float grow = 12 * (1 - (1 - t) * (1 - t) * (1 - t));
            Painter.edge(mesh, left - grow, top - grow, right + grow, bottom + grow, radius + grow, argb(bright, 160 * (1 - t) * (1 - t)));
        }
        if (age > 90 && age < 690) sweep(mesh, left + 1, top + 1, right - 1, bottom - 1, (age - 90) / 600f);
        if (age < 900) sparks(mesh, left, top, right, bottom, bright, age / 900f);
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);

        float in = Mth.clamp((age - 120) / 260f, 0, 1);
        if (in <= 0 || !tag) return;
        // Drops onto the top edge with a small bounce.
        float back = in - 1;
        float settle = 1 + 2.9f * back * back * back + 1.9f * back * back;
        var label = Component.translatable("astra_tooltips.first_find");
        graphics.pose().pushMatrix();
        graphics.pose().translate(0, -(1 - settle) * -8);
        // A name plate set into the top edge, in the frame's own colors, so that it reads as part of the card.
        var font = Minecraft.getInstance().font;
        int width = font.width(label) + 12;
        int x = Math.round((left + right - width) / 2);
        int y = above < 0 ? (int) bottom - 7 : Math.max(1, (int) above - 6);
        int frame = 0xFF000000 | color, light = 0xFF000000 | Painter.mix(color, 0xFFFFFF, 0.65f);
        // Dark round the outside, then the rank's color, then the card's own dark; corners left off like the game's.
        graphics.fill(x, y - 1, x + width, y + 14, 0xFF0B080E);
        graphics.fill(x - 1, y, x + width + 1, y + 13, 0xFF0B080E);
        graphics.fill(x + 1, y, x + width - 1, y + 13, frame);
        graphics.fill(x, y + 1, x + width, y + 12, frame);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 12, 0xFF000000 | Painter.mix(0x141018, color, 0.18f));
        graphics.text(font, label, x + 6, y + 3, light);
        graphics.pose().popMatrix();
    }

    /** A slanted band of light that crosses the card once. */
    private static void sweep(Mesh mesh, float left, float top, float right, float bottom, float t) {
        float slant = (bottom - top) * 0.45f;
        float width = 9;
        float x = left - width * 2 + (right - left + slant + width * 4) * t;
        int core = argb(0xFFFFFF, 80 * Mth.sin(Mth.PI * t));
        int[] shade = {0, core, 0};
        for (int i = 0; i < 2; i++) {
            float from = x + (i - 1) * width, to = x + i * width;
            mesh.quad(Math.clamp(from, left, right), top, shade[i], Math.clamp(from - slant, left, right), bottom, shade[i],
                    Math.clamp(to - slant, left, right), bottom, shade[i + 1], Math.clamp(to, left, right), top, shade[i + 1]);
        }
    }

    private static void sparks(Mesh mesh, float left, float top, float right, float bottom, int color, float t) {
        float width = right - left, height = bottom - top;
        float around = 2 * (width + height);
        float out = 1 - (1 - t) * (1 - t);
        for (int i = 0; i < SPARKS; i++) {
            float along = (i + 0.3f + 0.4f * (i * 7 % 5) / 4f) * around / SPARKS;
            float x, y, dx = 0, dy = 0;
            if (along < width) { x = left + along; y = top; dy = -1; }
            else if (along < width + height) { x = right; y = top + along - width; dx = 1; }
            else if (along < width * 2 + height) { x = right - (along - width - height); y = bottom; dy = 1; }
            else { x = left; y = bottom - (along - width * 2 - height); dx = -1; }
            float far = (7 + i * 5 % 11) * out;
            float size = (1.6f + i % 3 * 0.8f) * (1 - t);
            star(mesh, x + dx * far, y + dy * far, size, argb(i % 3 == 0 ? 0xFFFFFF : color, 255 * (1 - t * t)));
        }
    }

    /** Four thin points around a middle. */
    private static void star(Mesh mesh, float x, float y, float size, int color) {
        float thin = size * 0.3f;
        mesh.quad(x, y - size * 1.6f, color, x - thin, y, color, x, y + size * 1.6f, color, x + thin, y, color);
        mesh.quad(x - size * 1.6f, y, color, x, y + thin, color, x + size * 1.6f, y, color, x, y - thin, color);
    }

    private static int argb(int rgb, float alpha) {
        return Mth.clamp((int) alpha, 0, 255) << 24 | rgb & 0xFFFFFF;
    }
}
