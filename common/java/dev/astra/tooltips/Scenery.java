package dev.astra.tooltips;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * What grows on a card, made of the game's own block and particle textures: snow and icicles on cold items, fire
 * behind fiery ones, water, falling leaves, portal dust and souls. A resource pack restyles
 * these along with the game.
 */
final class Scenery {
    private static final Identifier SNOW = block("snow");
    private static final Identifier ICE = block("packed_ice");
    private static final Identifier FIRE = block("fire_0");
    private static final Identifier WATER = block("water_still");
    private static final Identifier BUBBLE = particle("bubble");
    private static final Identifier DRIP = particle("drip_hang");
    private static final Identifier DROP = particle("drip_fall");
    private static final Identifier FLAME = particle("flame");
    private static final Identifier EMBER = particle("lava");
    private static final Identifier[] LEAVES = frames("leaf_", 12);
    private static final Identifier[] DUST = frames("generic_", 8);
    private static final Identifier[] SOULS = frames("soul_", 11);

    private static final int LEAF_GREEN = 0xC4FF8C;
    private static final int WATER_BLUE = 0x3F76E4;

    private Scenery() {
    }

    private static Identifier block(String name) {
        return Identifier.withDefaultNamespace("textures/block/" + name + ".png");
    }

    private static Identifier particle(String name) {
        return Identifier.withDefaultNamespace("textures/particle/" + name + ".png");
    }

    private static Identifier[] frames(String name, int count) {
        var frames = new Identifier[count];
        for (int i = 0; i < count; i++) frames[i] = particle(name + i);
        return frames;
    }

    /** What the card stands in front of: the fire licking up from behind a fiery one. */
    static void behind(GuiGraphicsExtractor graphics, Element element, float left, float top, float right, float alpha, float time) {
        if (element != Element.FIRE) return;
        int frame = (int) (time * 20) % 32;
        int from = Math.round(left) + 2, to = Math.round(right) - 2;
        for (int x = from, i = 0; x < to; x += 14, i++) {
            int wide = Math.min(16, to - x);
            // Neighbours a few frames apart, so that they don't move as one.
            int own = (frame + i * 7) % 32;
            blit(graphics, FIRE, x, Math.round(top) - 12, 0, own * 16, wide, 15, 16, 512, 0xFFFFFF, alpha);
        }
    }

    /** What sits on the card and drifts across it, under the text. */
    static void over(GuiGraphicsExtractor graphics, Element element, float left, float top, float right, float bottom, float alpha, float time) {
        int x0 = Math.round(left), y0 = Math.round(top), x1 = Math.round(right), y1 = Math.round(bottom);
        switch (element) {
            case FROST -> frost(graphics, x0, y0, x1, y1, alpha, time);
            case FIRE -> fire(graphics, x0, y0, x1, y1, alpha, time);
            case WATER -> water(graphics, x0, y0, x1, y1, alpha, time);
            case NATURE -> nature(graphics, x0, y0, x1, y1, alpha, time);
            case ENDER -> ender(graphics, x0, y0, x1, y1, alpha, time);
            case CURSE -> curse(graphics, x0, y0, x1, y1, alpha, time);
            default -> {
            }
        }
    }

    private static void frost(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, float alpha, float time) {
        // Snowflakes first, so that the ice stays in front.
        int count = count(left, top, right, bottom, 900);
        for (int i = 0; i < count; i++) {
            float way = way(i, time, 4, bottom - top);
            int x = drift(i, left, right, time, 3), y = top + 1 + (int) (way * (bottom - top - 9));
            // The game's dust, whitened, falls like its snow.
            sprite(graphics, DUST[(int) (noise(i, 6) * 4)], x - 4, y, 8, 0xEEF6FF, edges(way) * alpha * 0.85f);
        }
        // A lumpy layer of snow along the top, with a shadowed underside.
        for (int x = left + 1, i = 0; x < right - 1; x += 3, i++) {
            int wide = Math.min(3, right - 1 - x);
            int up = 2 + (int) (noise(i, 1) * 3);
            int down = 1 + (noise(i, 2) > 0.7f ? 1 + (int) (noise(i, 3) * 2) : 0);
            if (x == left + 1 || x + 3 >= right - 1) up = 1;
            blit(graphics, SNOW, x, top - up, x % 13, i % 8, wide, up + down, 16, 16, 0xFFFFFF, alpha);
            blit(graphics, SNOW, x, top + down - 1, x % 13, 0, wide, 1, 16, 16, 0xA9C4F0, alpha);
        }
        // Icicles cut from packed ice, long and short by turns.
        for (int x = left + 5, i = 0; x < right - 8; i++) {
            int length = 5 + (int) (noise(i, 4) * 7);
            icicle(graphics, x, bottom - 1, length, alpha);
            if (noise(i, 5) > 0.4f) icicle(graphics, x + 5, bottom - 1, length / 2, alpha);
            x += 11 + (int) (noise(i, 7) * 9);
        }
    }

    private static void icicle(GuiGraphicsExtractor graphics, int x, int y, int length, float alpha) {
        for (int row = 0; row < length; row++) {
            float left = 1 - row / (float) length;
            int wide = Math.max(1, Mth.ceil(left * 4));
            blit(graphics, ICE, x + (4 - wide) / 2, y + row, 2 + row % 3, row % 16, wide, 1, 16, 16, 0xFFFFFF, alpha);
            // The side toward the light.
            if (wide > 1) graphics.fill(x + (4 - wide) / 2, y + row, x + (4 - wide) / 2 + 1, y + row + 1, tint(0xEAF4FF, alpha * 0.7f));
        }
    }

    private static void fire(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, float alpha, float time) {
        int count = count(left, top, right, bottom, 800);
        for (int i = 0; i < count; i++) {
            float way = way(i, time, 9, bottom - top);
            int x = drift(i, left, right, time, 2), y = bottom - 7 - (int) (way * (bottom - top - 7));
            var art = noise(i, 6) < 0.4f ? FLAME : EMBER;
            sprite(graphics, art, x - 4, y - 1, 8, 0xFFFFFF, edges(way) * alpha * 0.85f);
        }
    }

    private static void water(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, float alpha, float time) {
        int frame = (int) (time * 10) % 32;
        // The surface of the water along the top.
        for (int x = left + 1; x < right - 1; x += 16) {
            int wide = Math.min(16, right - 1 - x);
            blit(graphics, WATER, x, top - 1, 0, frame * 16, wide, 4, 16, 512, WATER_BLUE, alpha);
        }
        int count = count(left, top, right, bottom, 900);
        for (int i = 0; i < count; i++) {
            float way = way(i, time, 6, bottom - top);
            int x = drift(i, left, right, time, 2), y = bottom - 8 - (int) (way * (bottom - top - 10));
            sprite(graphics, BUBBLE, x - 4, y, 8, 0xFFFFFF, edges(way) * alpha * 0.8f);
        }
        // Drips gather under the card and let go.
        for (int x = left + 7, i = 0; x < right - 7; i++) {
            float fall = (time * 0.55f + noise(i, 3)) % 1;
            if (fall < 0.6f) sprite(graphics, DRIP, x - 3, bottom - 1, 8, WATER_BLUE, alpha);
            else sprite(graphics, DROP, x - 3, bottom - 1 + (int) ((fall - 0.6f) * 30), 8, WATER_BLUE, alpha * (1 - fall) * 2.5f);
            x += 14 + (int) (noise(i, 4) * 12);
        }
    }

    private static void nature(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, float alpha, float time) {
        int count = count(left, top, right, bottom, 1100);
        for (int i = 0; i < count; i++) {
            float way = way(i, time, 5, bottom - top);
            int x = drift(i, left, right, time, 6), y = top + 1 + (int) (way * (bottom - top - 7));
            var art = LEAVES[(int) (noise(i, 6) * LEAVES.length + time * 4) % LEAVES.length];
            sprite(graphics, art, x - 2, y, 5, LEAF_GREEN, edges(way) * alpha);
        }
    }

    private static void ender(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, float alpha, float time) {
        // Like around an Enderman: the game's portal dust, drawn in toward a few spots and gone.
        int count = count(left, top, right, bottom, 300);
        for (int i = 0; i < count; i++) {
            float way = way(i, time, 14, bottom - top);
            int x = drift(i, left, right, time, 0), y = top + 6 + (int) (noise(i, 8) * Math.max(1, bottom - top - 12));
            float angle = noise(i, 4) * Mth.TWO_PI + way * 1.5f;
            float reach = (1 - way * way) * (6 + noise(i, 5) * 8);
            int px = Mth.clamp(x + (int) (Mth.cos(angle) * reach), left + 4, right - 4);
            int py = Mth.clamp(y + (int) (Mth.sin(angle) * reach), top + 4, bottom - 4);
            int color = noise(i, 7) < 0.5f ? 0xE079FA : 0x8A2BE2;
            sprite(graphics, DUST[(int) (noise(i, 6) * DUST.length)], px - 4, py - 4, 8, color, edges(way) * alpha * 0.9f);
        }
    }

    /** Souls rising, as they do off soul sand. */
    private static void curse(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, float alpha, float time) {
        int count = Math.max(3, count(left, top, right, bottom, 1600));
        for (int i = 0; i < count; i++) {
            float way = way(i, time, 4, bottom - top);
            int x = drift(i, left, right, time, 4), y = bottom - 9 - (int) (way * (bottom - top - 10));
            sprite(graphics, SOULS[(int) (way * (SOULS.length - 1))], x - 4, y, 8, 0xFFFFFF, edges(way) * alpha * 0.8f);
        }
    }

    private static int count(int left, int top, int right, int bottom, int share) {
        return Mth.clamp((right - left) * (bottom - top) / share, 4, 22);
    }

    /** How far along its trip the particle is. */
    private static float way(int i, float time, float speed, float height) {
        return Mth.positiveModulo(noise(i, 2) + time * speed * (0.6f + noise(i, 1) * 0.8f) / height, 1);
    }

    /** Each keeps to its own stretch of the card, so that they don't bunch up. */
    private static int drift(int i, int left, int right, float time, float sway) {
        float lane = (i + noise(i, 3)) / Math.max(1, i + 1 + (int) (noise(i, 9) * 8));
        float x = left + 6 + Mth.frac(lane + i * 0.618f) * (right - left - 12) + Mth.sin(time * 0.7f + noise(i, 4) * Mth.TWO_PI) * sway;
        return Mth.clamp((int) x, left + 5, right - 5);
    }

    private static float edges(float way) {
        return Math.min(1, Math.min(way, 1 - way) * 7);
    }

    private static void sprite(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int size, int color, float alpha) {
        blit(graphics, texture, x, y, 0, 0, size, size, size, size, color, alpha);
    }

    private static void blit(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int u, int v, int width, int height,
                             int textureWidth, int textureHeight, int color, float alpha) {
        if (width <= 0 || height <= 0 || alpha <= 0.02f) return;
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight, tint(color, alpha));
    }

    private static int tint(int rgb, float alpha) {
        return Mth.clamp((int) (alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    private static float noise(int seed, int salt) {
        long v = seed * 0x9E3779B97F4A7C15L + salt * 0xC2B2AE3D27D4EB4FL;
        v ^= v >>> 29;
        v *= 0xBF58476D1CE4E5B9L;
        v ^= v >>> 32;
        return (v & 0xFFFF) / 65536f;
    }
}
