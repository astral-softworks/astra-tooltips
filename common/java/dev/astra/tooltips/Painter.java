package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.util.Mth;

public final class Painter {

    private static final int MARGIN = 20;
    private static final Outline OUTLINE = new Outline();

    private final Mesh mesh;
    private final Config config;
    private final Kind kind;
    private final boolean foil;
    private final int color;
    private final int left;
    private final int top;
    private final int right;
    private final int bottom;
    private final long now;

    private Painter(Mesh mesh, Config config, Kind kind, boolean foil, int left, int top, int right, int bottom, long now) {
        this.mesh = mesh;
        this.config = config;
        this.kind = kind;
        this.foil = foil;
        this.color = config.color(kind);
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.now = now;
    }

    public static void draw(GuiGraphicsExtractor graphics, Kind kind, boolean foil, int x, int y, int width, int height, float alpha, long now) {
        var config = Config.get();
        var area = new ScreenRectangle(x - 4 - MARGIN, y - 4 - MARGIN, width + 8 + MARGIN * 2, height + 8 + MARGIN * 2);
        var mesh = new Mesh(graphics.pose(), area, alpha);
        var painter = new Painter(mesh, config, kind, foil, x - 4, y - 4, x + width + 4, y + height + 4, now);
        switch (config.theme) {
            case ASTRA -> painter.astra();
            case DUNGEONS -> painter.dungeons();
            case BEDROCK -> painter.bedrock();
            case JADE -> painter.jade();
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private void astra() {
        OUTLINE.set(left - 1, top - 1, right + 1, bottom + 1, 5);
        if (config.glow) glow(kind == Kind.COMMON ? 0.35f : 1f, 10);

        float cx = (left + right) / 2f;
        float cy = (top + bottom) / 2f;
        int upper = mix(0x12142A, color, 0.16f);
        int lower = mix(0x080914, color, 0.05f);
        int middle = argb(mix(upper, lower, 0.5f), panel(240));
        for (int i = 0; i < Outline.COUNT; i++) {
            mesh.triangle(cx, cy, middle, OUTLINE.x[i], OUTLINE.y[i], shade(upper, lower, i), OUTLINE.x[i + 1], OUTLINE.y[i + 1], shade(upper, lower, i + 1));
        }

        stars();
        rays(left + 10, top + 10);
        shimmer();

        for (int i = 0; i < Outline.COUNT; i++) {
            int a = flow(OUTLINE.along[i]);
            int b = flow(OUTLINE.along[i + 1]);
            mesh.quad(OUTLINE.x(i, 0), OUTLINE.y(i, 0), a, OUTLINE.x(i + 1, 0), OUTLINE.y(i + 1, 0), b,
                    OUTLINE.x(i + 1, -1), OUTLINE.y(i + 1, -1), b, OUTLINE.x(i, -1), OUTLINE.y(i, -1), a);
        }
        sparkles(false);
    }

    private void dungeons() {
        OUTLINE.set(left - 1, top - 1, right + 1, bottom + 1, 1);
        if (config.glow && kind != Kind.COMMON) glow(0.7f, 7);

        int frame = argb(0x050405, panel(255));
        mesh.rect(left - 1, top + 1, right + 1, bottom - 1, frame);
        mesh.rect(left + 1, top - 1, right - 1, top + 1, frame);
        mesh.rect(left + 1, bottom - 1, right - 1, bottom + 1, frame);
        mesh.vertical(left + 1, top + 1, right - 1, bottom - 1, argb(0x1D191C, panel(255)), argb(0x0E0C0E, panel(255)));

        int band = Math.min(top + 15, bottom - 1);
        mesh.horizontal(left + 1, top + 1, right - 1, band, argb(color, 125), argb(color, 12));
        rays(left + 10, top + 8);
        shimmer();

        int bright = argb(color, 255);
        int dark = argb(mix(0x050405, color, 0.4f), 255);
        mesh.rect(left + 2, top, right - 2, top + 1, bright);
        mesh.rect(left + 2, bottom - 1, right - 2, bottom, dark);
        mesh.vertical(left, top + 2, left + 1, bottom - 2, bright, dark);
        mesh.vertical(right - 1, top + 2, right, bottom - 2, bright, dark);
        for (int x : new int[] {left + 1, right - 2}) {
            mesh.rect(x, top + 1, x + 1, top + 2, bright);
            mesh.rect(x, bottom - 2, x + 1, bottom - 1, dark);
        }

        float cx = (left + right) / 2f;
        diamond(cx, top, 5, argb(0x050405, 255));
        diamond(cx, top, 3.5f, bright);
        diamond(cx, top - 0.7f, 1.4f, argb(mix(color, 0xFFFFFF, 0.7f), 255));
        sparkles(true);
    }

    private void bedrock() {
        int back = argb(0x100110, panel(240));
        mesh.rect(left + 1, top, right - 1, top + 1, back);
        mesh.rect(left + 1, bottom - 1, right - 1, bottom, back);
        mesh.rect(left, top + 1, right, bottom - 1, back);
        shimmer();
        frame(argb(color, panel(255)), argb(color, panel(255)));
        sparkles(true);
    }

    private void jade() {
        int back = argb(0x131313, panel(179));
        mesh.rect(left + 1, top, right - 1, top + 1, back);
        mesh.rect(left + 1, bottom - 1, right - 1, bottom, back);
        mesh.rect(left, top + 1, left + 1, bottom - 1, back);
        mesh.rect(right - 1, top + 1, right, bottom - 1, back);
        mesh.rect(left + 2, top + 2, right - 2, bottom - 2, back);
        frame(argb(color, panel(179)), argb(mix(0, color, 0.643f), panel(179)));
    }

    private void frame(int upper, int lower) {
        mesh.rect(left + 1, top + 1, right - 1, top + 2, upper);
        mesh.rect(left + 1, bottom - 2, right - 1, bottom - 1, lower);
        mesh.vertical(left + 1, top + 2, left + 2, bottom - 2, upper, lower);
        mesh.vertical(right - 2, top + 2, right - 1, bottom - 2, upper, lower);
    }

    private void glow(float strength, float reach) {
        float pulse = 0.8f + 0.2f * Mth.sin(now % 60000 / 480f);
        if (kind == Kind.CURSED && noise(now / 90, 1) < 0.18f) pulse = 0.35f;
        int alpha = (int) Math.min(150 * strength * pulse * Math.min(config.amount, 1.6f), 255);
        int inner = argb(color, alpha);
        int middle = argb(color, alpha * 3 / 10);
        int outer = argb(color, 0);
        for (int i = 0; i < Outline.COUNT; i++) {
            ring(i, 0, reach * 0.4f, inner, middle);
            ring(i, reach * 0.4f, reach, middle, outer);
        }
    }

    private void ring(int i, float from, float to, int near, int far) {
        mesh.quad(OUTLINE.x(i, from), OUTLINE.y(i, from), near, OUTLINE.x(i, to), OUTLINE.y(i, to), far,
                OUTLINE.x(i + 1, to), OUTLINE.y(i + 1, to), far, OUTLINE.x(i + 1, from), OUTLINE.y(i + 1, from), near);
    }

    private int flow(float along) {
        float light = 0;
        if (kind != Kind.COMMON) {
            float head = now % 4200 / 4200f;
            float first = Mth.frac(head - along);
            float second = Mth.frac(head + 0.5f - along);
            light = Mth.square(Math.max(0, 1 - Math.min(first, second) * 4));
        }
        float height = 1 - Math.abs(along - 0.35f);
        return argb(mix(mix(mix(0x15172C, color, 0.35f), color, height), 0xFFFFFF, light * 0.85f), 255);
    }

    private int shade(int upper, int lower, int i) {
        return argb(mix(upper, lower, (OUTLINE.y[i] - top) / (bottom - top)), panel(240));
    }

    private void stars() {
        if (!config.sparkles) return;
        int count = (int) (Math.min((right - left) * (bottom - top) / 420, 28) * config.amount);
        for (int i = 0; i < count; i++) {
            float x = left + 3 + noise(i, 11) * (right - left - 6);
            float y = top + 3 + noise(i, 12) * (bottom - top - 6);
            float twinkle = 0.5f + 0.5f * Mth.sin(now % 600000 / (500f + noise(i, 13) * 900f) + i);
            int tint = argb(mix(0xFFFFFF, color, 0.45f), (int) (20 + 75 * twinkle));
            mesh.rect(x, y, x + 0.5f, y + 0.5f, tint);
        }
    }

    private void rays(float x, float y) {
        if (!config.rays || kind.rays == 0) return;
        for (int i = 0; i < kind.rays; i++) {
            float direction = (i & 1) == 0 ? 1 : -0.6f;
            float angle = now % 1000000 / 3200f * direction + i * Mth.TWO_PI / kind.rays;
            float dx = Mth.cos(angle);
            float dy = Mth.sin(angle);
            float length = 26 + noise(i, 2) * 26;
            float spread = length * 0.09f;
            if (dx > 0) length = Math.min(length, (right - 3 - x) / dx);
            if (dx < 0) length = Math.min(length, (left + 1 - x) / dx);
            if (dy > 0) length = Math.min(length, (bottom - 3 - y) / dy);
            if (dy < 0) length = Math.min(length, (top + 1 - y) / dy);
            float ex = x + dx * length;
            float ey = y + dy * length;
            int near = argb(mix(color, 0xFFFFFF, 0.25f), (int) Math.min(95 * config.amount, 255));
            mesh.triangle(x, y, near, ex - dy * spread, ey + dx * spread, argb(color, 0), ex + dy * spread, ey - dx * spread, argb(color, 0));
        }
    }

    private void shimmer() {
        if (!config.shimmer || !foil) return;
        int tint = mix(color, 0xFFFFFF, 0.55f);
        int light = argb(tint, (int) Math.min(60 * config.amount, 255));
        int none = argb(tint, 0);
        float height = bottom - top - 2;
        float sweep = left - 30 + now % 3600 / 1700f * (right - left + height * 0.5f + 60);
        int rows = Math.max(1, (int) height / 2);
        float step = height / rows;
        for (int i = 0; i < rows; i++) {
            float x = sweep - i * step * 0.5f;
            float y = top + 1 + i * step;
            band(x - 13, x, y, y + step, none, light);
            band(x, x + 13, y, y + step, light, none);
        }
    }

    private void band(float x0, float x1, float y0, float y1, int from, int to) {
        float a = Mth.clamp(x0, left + 1, right - 1);
        float b = Mth.clamp(x1, left + 1, right - 1);
        if (b <= a) return;
        int start = blend(from, to, (a - x0) / (x1 - x0));
        int end = blend(from, to, (b - x0) / (x1 - x0));
        mesh.horizontal(a, y0, b, y1, start, end);
    }

    private void sparkles(boolean pixels) {
        if (!config.sparkles) return;
        int count = (int) ((foil ? Math.max(kind.sparkles, 8) : kind.sparkles) * config.amount);
        float width = right - left;
        float height = bottom - top;
        for (int i = 0; i < count; i++) {
            float time = now % 100000000 / 10f / (110 + noise(i, 3) * 120) + noise(i, 4);
            long cycle = (long) time;
            float phase = time - cycle;
            float along = noise(cycle * 31 + i, 5) * (width + height) * 2;
            float x = right;
            float y = top + along - width * 2 - height;
            if (along < width) {
                x = left + along;
                y = top;
            } else if (along < width * 2) {
                x = left + along - width;
                y = bottom;
            } else if (along < width * 2 + height) {
                x = left;
                y = top + along - width * 2;
            }

            float fade = Mth.sin(phase * Mth.PI);
            int tint = argb(color, (int) (255 * fade));
            int core = argb(mix(color, 0xFFFFFF, 0.8f), (int) (255 * fade));
            if (kind == Kind.CURSED) {
                y += phase * phase * 13;
                mesh.vertical(x, y - 3, x + 1, y + 1, argb(color, 0), tint);
                continue;
            }

            y -= phase * 10;
            if (pixels) {
                int px = (int) x;
                int py = (int) y;
                mesh.rect(px, py, px + 1, py + 1, i % 3 == 0 ? core : tint);
                continue;
            }

            x += Mth.sin(phase * 5 + i) * 2;
            float size = (1.4f + noise(i, 6) * 2.2f) * fade;
            star(x, y, size, core, argb(color, 0));
        }
    }

    private void star(float x, float y, float size, int core, int tip) {
        float waist = size * 0.24f;
        for (int i = 0; i < 4; i++) {
            float dx = i == 0 ? 1 : i == 2 ? -1 : 0;
            float dy = i == 1 ? 1 : i == 3 ? -1 : 0;
            mesh.triangle(x - dy * waist, y + dx * waist, core, x + dy * waist, y - dx * waist, core, x + dx * size, y + dy * size, tip);
        }
    }

    private void diamond(float x, float y, float size, int color) {
        mesh.quad(x, y - size, color, x - size, y, color, x, y + size, color, x + size, y, color);
    }

    private int panel(int alpha) {
        return (int) (alpha * config.opacity);
    }

    private static int argb(int rgb, int alpha) {
        return Mth.clamp(alpha, 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    private static int mix(int from, int to, float delta) {
        delta = Mth.clamp(delta, 0, 1);
        int r = (int) Mth.lerp(delta, from >> 16 & 255, to >> 16 & 255);
        int g = (int) Mth.lerp(delta, from >> 8 & 255, to >> 8 & 255);
        int b = (int) Mth.lerp(delta, from & 255, to & 255);
        return r << 16 | g << 8 | b;
    }

    private static int blend(int from, int to, float delta) {
        return argb(mix(from, to, delta), (int) Mth.lerp(delta, from >>> 24, to >>> 24));
    }

    private static float noise(long seed, int salt) {
        long v = seed * 0x9E3779B97F4A7C15L + salt * 0xC2B2AE3D27D4EB4FL;
        v ^= v >>> 29;
        v *= 0xBF58476D1CE4E5B9L;
        v ^= v >>> 32;
        return (v >>> 40) / (float) (1 << 24);
    }
}
