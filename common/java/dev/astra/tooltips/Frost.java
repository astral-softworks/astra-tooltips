package dev.astra.tooltips;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Astra's card for cold things, from painted textures: snow resting on top, icicles hanging underneath, rime in
 * the corners and a little snow falling.
 */
final class Frost {
    /** Texture pixels to a unit of the screen. */
    private static final int FINE = 6;
    // Painted at these widths, and stretched a little to fit.
    private static final int[] WIDTHS = {80, 110, 150, 200, 260, 340};
    private static final Identifier[] CAPS = new Identifier[WIDTHS.length];
    private static final Identifier[] ICICLES = new Identifier[WIDTHS.length];
    private static final Identifier RIME = texture("rime");
    private static final Identifier FLAKE = texture("flake");

    static {
        for (int i = 0; i < WIDTHS.length; i++) {
            CAPS[i] = texture("cap_" + WIDTHS[i]);
            ICICLES[i] = texture("icicles_" + WIDTHS[i]);
        }
    }

    private Frost() {
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("astra_tooltips", "textures/frost/" + name + ".png");
    }

    static void draw(GuiGraphicsExtractor graphics, float left, float top, float right, float bottom, float alpha, float time) {
        float width = right - left, height = bottom - top;
        float corner = Math.min(40, Math.min(width * 0.6f, height));
        // The second one is turned around into the far corner.
        rime(graphics, left, top, corner, 0, alpha * 0.85f);
        rime(graphics, right, bottom, corner, Mth.PI, alpha * 0.6f);
        snow(graphics, left, top, width, height, alpha, time);

        float across = width - 6;
        int art = 0;
        while (art < WIDTHS.length - 1 && across > (WIDTHS[art] + WIDTHS[art + 1]) / 2f) art++;
        strip(graphics, CAPS[art], left + 3, top - 7.5f, across, WIDTHS[art], 12, alpha);
        strip(graphics, ICICLES[art], left + 3, bottom - 2.5f, across, WIDTHS[art], 20, alpha);
    }

    private static void strip(GuiGraphicsExtractor graphics, Identifier texture, float x, float y, float width, int painted, int tall, float alpha) {
        int across = painted * FINE, down = tall * FINE;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(width / across, 1f / FINE);
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0, 0, across, down, across, down, white(alpha));
        pose.popMatrix();
    }

    private static void rime(GuiGraphicsExtractor graphics, float x, float y, float size, float turn, float alpha) {
        int painted = 40 * FINE;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.rotate(turn);
        pose.scale(size / painted);
        graphics.blit(RenderPipelines.GUI_TEXTURED, RIME, 0, 0, 0, 0, painted, painted, painted, painted, white(alpha));
        pose.popMatrix();
    }

    /** Slow soft flakes, a few near and many far. */
    private static void snow(GuiGraphicsExtractor graphics, float left, float top, float width, float height, float alpha, float time) {
        int count = Mth.clamp(Math.round(width * height / 700), 6, 26);
        var pose = graphics.pose();
        for (int i = 0; i < count; i++) {
            float near = noise(i, 1);
            float size = 1.6f + near * near * 3.4f;
            float way = Mth.positiveModulo(noise(i, 2) + time * (3 + near * 5) / height, 1);
            float x = left + 3 + (i + noise(i, 3)) / count * (width - 6) + Mth.sin(time * 0.6f + noise(i, 4) * Mth.TWO_PI) * 3;
            float y = top + 3 + way * (height - 6);
            float fade = Math.min(1, Math.min(way, 1 - way) * 6);
            pose.pushMatrix();
            pose.translate(x - size / 2, y - size / 2);
            pose.scale(size / 64);
            graphics.blit(RenderPipelines.GUI_TEXTURED, FLAKE, 0, 0, 0, 0, 64, 64, 64, 64, white(alpha * fade * (0.3f + near * 0.5f)));
            pose.popMatrix();
        }
    }

    private static int white(float alpha) {
        return Mth.clamp((int) (alpha * 255), 0, 255) << 24 | 0xFFFFFF;
    }

    private static float noise(int seed, int salt) {
        long v = seed * 0x9E3779B97F4A7C15L + salt * 0xC2B2AE3D27D4EB4FL;
        v ^= v >>> 29;
        v *= 0xBF58476D1CE4E5B9L;
        v ^= v >>> 32;
        return (v & 0xFFFF) / 65536f;
    }
}
