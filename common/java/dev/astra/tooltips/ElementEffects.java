package dev.astra.tooltips;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

final class ElementEffects {
    private static final Identifier ICE = blockTexture("packed_ice");
    private static final Identifier BUBBLE = particleTexture("bubble");
    private static final Identifier DRIP = particleTexture("drip_hang");
    private static final Identifier DROP = particleTexture("drip_fall");
    private static final Identifier[] LEAVES = particleFrames("leaf_", 12);
    private static final Identifier[] DUST = particleFrames("generic_", 8);
    private static final Identifier[] SOULS = particleFrames("soul_", 11);

    private static final int LEAF_GREEN = 0xC4FF8C;
    private static final int WATER_BLUE = 0x3F76E4;

    private ElementEffects() {
    }

    private static Identifier blockTexture(String name) {
        return Identifier.withDefaultNamespace("textures/block/" + name + ".png");
    }

    private static Identifier particleTexture(String name) {
        return Identifier.withDefaultNamespace("textures/particle/" + name + ".png");
    }

    private static Identifier[] particleFrames(String name, int count) {
        var frames = new Identifier[count];
        for (int i = 0; i < count; i++) frames[i] = particleTexture(name + i);
        return frames;
    }

    static void draw(GuiGraphicsExtractor graphics, ItemElement element, float left, float top, float right, float bottom, float alpha,
            float time) {
        int x0 = Math.round(left), y0 = Math.round(top), x1 = Math.round(right), y1 = Math.round(bottom);
        switch (element) {
            case FROST -> drawFrost(graphics, x0, y0, x1, y1, alpha, time);
            case WATER -> drawWater(graphics, x0, y0, x1, y1, alpha, time);
            case NATURE -> drawNature(graphics, x0, y0, x1, y1, alpha, time);
            case CURSE -> drawCurse(graphics, x0, y0, x1, y1, alpha, time);
            default -> {
            }
        }
    }

    private static void drawFrost(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, float alpha, float time) {
        drawDrifting(2400, 4, true, 8, time, right - left - 10, bottom - top, (i, x, y, fade) ->
                drawSprite(graphics, DUST[(int) (noise(i, 6) * 4)], left + 1 + sway(i, x, time, 3), top + y, 8, 0xEEF6FF,
                        fade * alpha * 0.45f));
        for (int x = left + 5, i = 0; x < right - 8; i++) {
            int length = 3 + (int) (noise(i, 4) * 3);
            drawIcicle(graphics, x, bottom - 1, length, alpha);
            if (noise(i, 5) > 0.4f) drawIcicle(graphics, x + 5, bottom - 1, length / 2, alpha);
            x += 18 + (int) (noise(i, 7) * 14);
        }
    }

    private static void drawIcicle(GuiGraphicsExtractor graphics, int x, int y, int length, float alpha) {
        for (int row = 0; row < length; row++) {
            float left = 1 - row / (float) length;
            int wide = Math.max(1, Mth.ceil(left * 4));
            blit(graphics, ICE, x + (4 - wide) / 2, y + row, 2 + row % 3, row % 16, wide, 1, 16, 16, 0xFFFFFF, alpha);
            if (wide > 1) graphics.fill(x + (4 - wide) / 2, y + row, x + (4 - wide) / 2 + 1, y + row + 1,
                    withAlpha(0xEAF4FF, alpha * 0.7f));
        }
    }

    private static void drawWater(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, float alpha, float time) {
        drawDrifting(1100, 6, false, 8, time, right - left - 10, bottom - top, (i, x, y, fade) ->
                drawSprite(graphics, BUBBLE, left + 1 + sway(i, x, time, 2), top + y, 8, 0xFFFFFF, fade * alpha * 0.6f));
        for (int x = left + 7, i = 0; x < right - 7; i++) {
            float fall = (time * 0.55f + noise(i, 3)) % 1;
            if (fall < 0.6f) drawSprite(graphics, DRIP, x - 3, bottom - 1, 8, WATER_BLUE, alpha);
            else drawSprite(graphics, DROP, x - 3, bottom - 1 + (int) ((fall - 0.6f) * 30), 8, WATER_BLUE, alpha * (1 - fall) * 2.5f);
            x += 30 + (int) (noise(i, 4) * 26);
        }
    }

    private static void drawNature(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, float alpha, float time) {
        drawDrifting(1300, 5, true, 5, time, right - left - 10, bottom - top, (i, x, y, fade) ->
                drawSprite(graphics, LEAVES[(int) (noise(i, 6) * LEAVES.length + time * 4) % LEAVES.length], left + 3 + sway(i, x, time, 6),
                        top + y, 5, LEAF_GREEN, fade * alpha));
    }

    private static void drawCurse(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, float alpha, float time) {
        int height = bottom - top;
        drawDrifting(1600, 4, false, 8, time, right - left - 10, height, (i, x, y, fade) ->
                drawSprite(graphics, SOULS[(int) ((1 - y / (float) height) * (SOULS.length - 1))], left + 1 + sway(i, x, time, 4), top + y,
                        8, 0xFFFFFF, fade * alpha * 0.8f));
    }

    interface ParticleDrawer {
        void draw(int i, int x, int y, float fade);
    }

    private static final int FIELD_SIZE = 512;

    static void drawDrifting(int share, float speed, boolean falls, int size, float time, float width, float height, ParticleDrawer speck) {
        for (int i = 0; i < FIELD_SIZE * FIELD_SIZE / share; i++) {
            float x = Mth.frac(i * 0.7548777f) * FIELD_SIZE;
            if (x >= width) continue;
            float gone = time * speed * (0.6f + noise(i, 1) * 0.8f);
            float y = Mth.positiveModulo(Mth.frac(i * 0.5698403f) * FIELD_SIZE + (falls ? gone : -gone), FIELD_SIZE);
            float fade = Math.min(Math.min(y, height - size - y), width - x) / 6;
            if (fade > 0) speck.draw(i, (int) x, (int) y, Math.min(1, fade));
        }
    }

    private static int sway(int i, int x, float time, float reach) {
        return Math.max(0, x + Math.round(Mth.sin(time * 0.7f + noise(i, 4) * Mth.TWO_PI) * reach));
    }

    private static void drawSprite(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int size, int color, float alpha) {
        blit(graphics, texture, x, y, 0, 0, size, size, size, size, color, alpha);
    }

    private static void blit(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int u, int v, int width, int height,
                             int textureWidth, int textureHeight, int color, float alpha) {
        if (width <= 0 || height <= 0 || alpha <= 0.02f) return;
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight,
                withAlpha(color, alpha));
    }

    private static int withAlpha(int rgb, float alpha) {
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
