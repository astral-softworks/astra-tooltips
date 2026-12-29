package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.util.Locale;

public final class Painter {

    private static final int MARGIN = 20;
    private static final Outline OUTLINE = new Outline();

    private final Mesh mesh;
    private final Config config;
    private final Kind kind;
    private final boolean foil;
    private final int color;
    private final float left;
    private final float top;
    private final float right;
    private final float bottom;
    private final float focusX;
    private final float focusY;
    private final long now;

    private Painter(Mesh mesh, Config config, Kind kind, boolean foil, int color, float left, float top, float right, float bottom, float focusX, float focusY, long now) {
        this.mesh = mesh;
        this.config = config;
        this.kind = kind;
        this.foil = foil;
        this.color = color;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.focusX = focusX;
        this.focusY = focusY;
        this.now = now;
    }

    public static void draw(GuiGraphicsExtractor graphics, Kind kind, boolean foil, int color, int x, int y, float width, float height, int focusX, int focusY, float alpha, long now) {
        var config = Config.get();
        var area = new ScreenRectangle(x - 4 - MARGIN, y - 4 - MARGIN, (int) width + 9 + MARGIN * 2, (int) height + 9 + MARGIN * 2);
        var mesh = new Mesh(graphics.pose(), area, alpha);
        var painter = new Painter(mesh, config, kind, foil, color, x - 4, y - 4, x + width + 4, y + height + 4, x + focusX, y + focusY, now);
        switch (config.theme) {
            case ASTRA -> painter.astra();
            case DUNGEONS -> painter.dungeons();
            case BEDROCK -> painter.bedrock();
            case JADE -> painter.jade();
            case CREATE -> painter.create();
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
        ornaments(graphics, config, kind, color, x - 4, y - 4, x + width + 4, y + height + 4, alpha);
    }

    public static void slot(GuiGraphicsExtractor graphics, int x, int y, int color, float alpha) {
        var theme = Config.get().theme;
        if (theme != Theme.JADE) sprite(graphics, theme, "slot", x, y, 20, 20, color, alpha);
    }

    public static void divider(GuiGraphicsExtractor graphics, int x, int y, int width, int color, float alpha) {
        var theme = Config.get().theme;
        if (theme == Theme.JADE) return;
        if (theme == Theme.BEDROCK) color = mix(color, 0xFFD060, 0.5f);
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y, width, 1), alpha);
        mesh.horizontal(x, y, x + width, y + 1, argb(color, 170), argb(color, 0));
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    public static void stage(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color, float alpha) {
        if (Config.get().theme == Theme.JADE) return;
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y, width, height), alpha);
        float cx = x + width / 2f;
        float cy = y + height / 2f;
        int inner = argb(color, 70);
        int none = argb(color, 0);
        for (int i = 0; i < 24; i++) {
            float a = i * Mth.TWO_PI / 24;
            float b = (i + 1) * Mth.TWO_PI / 24;
            float rx = width / 2f;
            float ry = Math.min(height, 58) / 2f;
            mesh.triangle(cx, cy, inner, cx + Mth.cos(a) * rx, cy + Mth.sin(a) * ry, none, cx + Mth.cos(b) * rx, cy + Mth.sin(b) * ry, none);
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static void ornaments(GuiGraphicsExtractor graphics, Config config, Kind kind, int color, float left, float top, float right, float bottom, float alpha) {
        var theme = config.theme;
        if (theme == Theme.DUNGEONS) {
            sprite(graphics, theme, "corner_top_left", left - 2, top - 2, 9, 9, color, alpha);
            sprite(graphics, theme, "corner_top_right", right - 7, top - 2, 9, 9, color, alpha);
            sprite(graphics, theme, "corner_bottom_left", left - 2, bottom - 7, 9, 9, color, alpha);
            sprite(graphics, theme, "corner_bottom_right", right - 7, bottom - 7, 9, 9, color, alpha);
            sprite(graphics, theme, "gem", Tooltips.snap((left + right) / 2 - 4.5f), top - 6, 9, 9, color, alpha);
        }
        if (theme == Theme.CREATE) {
            sprite(graphics, theme, "bolt", left - 2, top - 2, 6, 6, color, alpha);
            sprite(graphics, theme, "bolt", right - 4, top - 2, 6, 6, color, alpha);
            sprite(graphics, theme, "bolt", left - 2, bottom - 4, 6, 6, color, alpha);
            sprite(graphics, theme, "bolt", right - 4, bottom - 4, 6, 6, color, alpha);
        }
        if (theme == Theme.BEDROCK && kind != Kind.COMMON) {
            int trim = trim(kind, color);
            sprite(graphics, theme, "corner_top_left", left - 2, top - 2, 10, 10, trim, alpha);
            sprite(graphics, theme, "corner_top_right", right - 8, top - 2, 10, 10, trim, alpha);
            sprite(graphics, theme, "corner_bottom_left", left - 2, bottom - 8, 10, 10, trim, alpha);
            sprite(graphics, theme, "corner_bottom_right", right - 8, bottom - 8, 10, 10, trim, alpha);
            if (right - left > 56) {
                float x = Tooltips.snap((left + right) / 2 - 13.5f);
                sprite(graphics, theme, "crest_top", x, top - 5, 27, 8, trim, alpha);
                sprite(graphics, theme, "crest_bottom", x, bottom - 3, 27, 8, trim, alpha);
            }
        }
        if (theme == Theme.ASTRA && kind != Kind.COMMON) {
            sprite(graphics, theme, "star", left - 5, top - 5, 11, 11, color, alpha);
            sprite(graphics, theme, "star", right - 6, bottom - 6, 11, 11, color, alpha);
        }
    }

    private static void sprite(GuiGraphicsExtractor graphics, Theme theme, String name, float x, float y, int width, int height, int color, float alpha) {
        var id = Identifier.fromNamespaceAndPath("astra_tooltips", theme.name().toLowerCase(Locale.ROOT) + "/" + name);
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, id, 0, 0, width, height, argb(color, (int) (255 * alpha)));
        graphics.pose().popMatrix();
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
        rays(focusX, focusY);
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
        mesh.rect(left, top - 1, right, top + 1, frame);
        mesh.rect(left, bottom - 1, right, bottom + 1, frame);
        mesh.rect(left - 1, top, left, bottom, frame);
        mesh.rect(right, top, right + 1, bottom, frame);
        mesh.rect(left, top + 1, left + 1, bottom - 1, frame);
        mesh.rect(right - 1, top + 1, right, bottom - 1, frame);
        mesh.vertical(left + 1, top + 1, right - 1, bottom - 1, argb(0x1D191C, panel(255)), argb(0x0E0C0E, panel(255)));

        float band = Math.min(top + 22, bottom - 1);
        mesh.rect(left + 1, top + 1, right - 1, band, argb(color, 150), argb(color, 0), argb(color, 0), argb(color, 25));
        rays(focusX, focusY);
        shimmer();

        int bright = argb(color, 255);
        int dark = argb(mix(0x050405, color, 0.4f), 255);
        mesh.rect(left + 1, top, right - 1, top + 1, bright);
        mesh.rect(left + 1, bottom - 1, right - 1, bottom, dark);
        mesh.vertical(left, top + 1, left + 1, bottom - 1, bright, dark);
        mesh.vertical(right - 1, top + 1, right, bottom - 1, bright, dark);

        sparkles(true);
    }

    private void bedrock() {
        boolean plain = kind == Kind.COMMON;
        OUTLINE.set(left, top, right, bottom, 1);
        if (config.glow && !plain) glow(0.9f, 10);

        int back = argb(mix(0x100110, color, 0.06f), panel(244));
        mesh.rect(left + 1, top, right - 1, top + 1, back);
        mesh.rect(left + 1, bottom - 1, right - 1, bottom, back);
        mesh.rect(left, top + 1, right, bottom - 1, back);

        if (config.glow) aura(plain ? 0.5f : 1);
        int trim = trim(kind, color);
        if (config.rays && !plain) {
            ribbon(trim, 0, 6200);
            ribbon(mix(color, 0xFFFFFF, 0.2f), 1, 7900);
        }
        rays(focusX, focusY);
        shimmer();

        if (plain) {
            int line = argb(color, panel(255));
            frame(line, line);
        } else {
            gild(argb(trim, panel(255)), argb(color, panel(255)));
        }
        if (config.sparkles && !plain) {
            glints(trim);
            twinkles();
        }
        sparkles(true);
    }

    private void aura(float strength) {
        int columns = Math.max(2, (int) (right - left) / 8);
        int rows = Math.max(2, (int) (bottom - top) / 8);
        float w = (right - left - 2) / columns;
        float h = (bottom - top - 2) / rows;
        float[] above = new float[columns + 1];
        float[] below = new float[columns + 1];
        for (int row = 0; row <= rows; row++) {
            float y = top + 1 + row * h;
            for (int i = 0; i <= columns; i++) below[i] = haze(left + 1 + i * w, y) * strength;
            for (int i = 0; row > 0 && i < columns; i++) {
                float x = left + 1 + i * w;
                mesh.rect(x, y - h, x + w, y, tint(above[i]), tint(below[i]), tint(below[i + 1]), tint(above[i + 1]));
            }
            var swap = above;
            above = below;
            below = swap;
        }
    }

    private float haze(float x, float y) {
        float time = now % 6283185 / 1000f;
        x -= left;
        y -= top;
        float edge = Math.min(Math.min(x, right - left - x), Math.min(y, bottom - top - y));
        float rim = Mth.square(1 - Math.min(edge / 20, 1)) * (0.75f + 0.25f * Mth.sin(x * 0.035f - y * 0.05f - time));
        float cloud = 0.5f + 0.5f * Mth.sin(x * 0.03f + 1.8f * Mth.sin(y * 0.05f + time) + time);
        return rim * 165 + cloud * cloud * 34;
    }

    private int tint(float strength) {
        return argb(color, (int) (strength * config.amount * config.opacity));
    }

    private void ribbon(int tint, int index, int period) {
        float time = now % 6283185 / 1000f;
        float head = now % period / (float) period * 2.2f - 0.1f;
        float width = right - left - 2;
        float height = bottom - top - 4;
        int points = 30;
        float lastX = 0, lastY = 0, lastSize = 0;
        int lastColor = 0;
        for (int i = 0; i <= points; i++) {
            float along = i / (float) points;
            float place = index == 0 ? along : 1 - along;
            float behind = head - place;
            float light = behind < 0 ? Math.max(0, 1 + behind * 12) : Math.max(0, 1 - behind * 1.1f);
            light *= Math.min(1, Math.min(along, 1 - along) * 8);
            float x = left + 1 + along * width;
            float wave = Mth.sin(along * 4.2f + time + index * 2.4f) * 0.3f + Mth.sin(along * 7.5f - time * 2 + index) * 0.1f;
            float y = top + 2 + height * (index == 0 ? 0.66f : 0.36f) + wave * height;
            float size = 3 + 7 * Mth.square(Mth.sin(along * 5 + time + index));
            int shade = argb(tint, (int) (105 * light * Math.min(config.amount, 2)));
            if (i > 0 && (shade | lastColor) >>> 24 != 0) {
                strip(lastX, lastY, lastSize, lastColor, x, y, size, shade);
                strip(lastX, lastY, -lastSize * 0.5f, lastColor, x, y, -size * 0.5f, shade);
            }
            lastX = x;
            lastY = y;
            lastSize = size;
            lastColor = shade;
        }
    }

    private void strip(float x0, float y0, float size0, int c0, float x1, float y1, float size1, int c1) {
        mesh.quad(x0, inside(y0), c0, x1, inside(y1), c1, x1, inside(y1 + size1), c1 & 0xFFFFFF, x0, inside(y0 + size0), c0 & 0xFFFFFF);
    }

    private float inside(float y) {
        return Mth.clamp(y, top + 2, bottom - 2);
    }

    private void glints(int tint) {
        int count = (int) (4 * config.amount);
        for (int i = 0; i < count; i++) {
            float time = now % 100000000 / (1500 + noise(i, 21) * 1800) + noise(i, 22);
            long cycle = (long) time;
            float phase = time - cycle;
            float x = left + 8 + noise(cycle * 17 + i, 23) * (right - left - 34) + phase * 12;
            float y = top + 6 + noise(cycle * 17 + i, 24) * (bottom - top - 14) + phase * 4;
            float fade = Mth.sin(phase * Mth.PI);
            float length = 13 * fade;
            int core = argb(mix(tint, 0xFFFFFF, 0.6f), (int) (170 * fade));
            mesh.triangle(x + length, y + length * 0.32f + 0.4f, core, x + length, y + length * 0.32f - 0.4f, core, x, y, argb(tint, 0));
        }
    }

    private void twinkles() {
        for (int i = 0; i < 7; i++) {
            float time = now % 100000000 / (900 + noise(i, 31) * 900) + noise(i, 32);
            long cycle = (long) time;
            float phase = time - cycle;
            float angle = noise(cycle * 13 + i, 33) * Mth.TWO_PI;
            float reach = 10 + noise(cycle * 13 + i, 34) * 5;
            int x = (int) Mth.clamp(focusX + Mth.cos(angle) * reach, left + 3, right - 4);
            int y = (int) Mth.clamp(focusY + Mth.sin(angle) * reach, top + 3, bottom - 4);
            float fade = Mth.sin(phase * Mth.PI);
            int arm = argb(mix(color, 0xFFFFFF, 0.45f), (int) (150 * fade));
            if (fade > 0.55f) {
                mesh.rect(x - 1, y, x + 2, y + 1, arm);
                mesh.rect(x, y - 1, x + 1, y + 2, arm);
            }
            mesh.rect(x, y, x + 1, y + 1, argb(mix(color, 0xFFFFFF, 0.85f), (int) (255 * fade)));
        }
    }

    private void gild(int corner, int middle) {
        float cx = (left + right) / 2;
        float cy = (top + bottom) / 2;
        for (int i = 0; i < 2; i++) {
            float y = i == 0 ? top + 1 : bottom - 2;
            mesh.horizontal(left + 1, y, cx, y + 1, corner, middle);
            mesh.horizontal(cx, y, right - 1, y + 1, middle, corner);
            float x = i == 0 ? left + 1 : right - 2;
            mesh.vertical(x, top + 2, x + 1, cy, corner, middle);
            mesh.vertical(x, cy, x + 1, bottom - 2, middle, corner);
        }
    }

    private static int trim(Kind kind, int color) {
        return switch (kind) {
            case RARE -> mix(color, 0xFFFFFF, 0.68f);
            case CURSED -> mix(color, 0xFFB060, 0.7f);
            case ENCHANTED -> mix(color, 0xFFFFFF, 0.65f);
            default -> 0xFFD060;
        };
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

    private void create() {
        float size = Mth.clamp((bottom - top) / 48, 0.5f, 1);
        float turn = config.animation ? now % 6283185 / 1000f * (kind == Kind.COMMON ? 0.6f : 1) : 0;
        OUTLINE.set(left, top, right, bottom, 1);
        if (config.glow && kind != Kind.COMMON) glow(0.6f, 8);
        cog(right + 2 * size, top - 2 * size, 13.5f * size, 16, turn);
        cog(right - 17.5f * size, top - 2 * size, 9 * size, 8, 0.3927f - turn * 2);
        cog(left - size, bottom + size, 12 * size, 16, turn + 0.2f);
        if (config.sparkles && kind != Kind.COMMON) steam();

        int edge = argb(0x0D0A08, panel(255));
        mesh.rect(left - 1, top, right + 1, bottom, edge);
        mesh.rect(left, top - 1, right, bottom + 1, edge);
        int shine = argb(mix(color, 0xFFFFFF, 0.3f), panel(255));
        int metal = argb(color, panel(255));
        int shade = argb(mix(color, 0x1A100A, 0.5f), panel(255));
        mesh.vertical(left, top, right, bottom, shine, shade);
        mesh.rect(left + 1, top + 1, right - 1, bottom - 1, metal);
        mesh.vertical(left + 2, top + 2, right - 2, bottom - 2, argb(mix(0x2E2620, color, 0.05f), 255), argb(0x17120F, 255));
        mesh.rect(left + 2, top + 2, right - 2, top + 3, argb(0, 110));
        mesh.rect(left + 2, top + 3, left + 3, bottom - 2, argb(0, 80));

        if (config.glow) aura(kind == Kind.COMMON ? 0.18f : 0.5f);
        float wheel = Math.min((bottom - top) / 2 - 4, 30);
        if (config.rays && wheel > 10) ghost(right - wheel - 5, (top + bottom) / 2, wheel, turn * 0.35f);
        shimmer();
        belt(turn);
        sparkles(true);
    }

    private void belt(float turn) {
        float move = Mth.positiveModulo(turn * 5, 8);
        int groove = argb(mix(color, 0x1A100A, 0.65f), panel(210));
        for (float x = left - 8; x < right; x += 8) {
            float a = x + move;
            float b = x + 8 - move;
            mesh.rect(Math.max(a, left + 1), top, Math.min(a + 2, right - 1), top + 2, groove);
            mesh.rect(Math.max(b, left + 1), bottom - 2, Math.min(b + 2, right - 1), bottom, groove);
        }
    }

    private void cog(float x, float y, float radius, int teeth, float turn) {
        int light = mix(0xC2935A, color, 0.08f);
        int wood = mix(0x9A6E40, color, 0.08f);
        int dark = mix(0x65452A, color, 0.05f);
        int end = argb(0x3F2A1B, 255);
        int line = argb(0x140D08, 255);
        float plate = radius * 0.6f;
        float half = radius * (teeth > 8 ? 0.085f : 0.15f);
        float rim = 0.7f;

        for (int i = 0; i < teeth; i++) {
            block(x, y, turn + i * Mth.TWO_PI / teeth, plate * 0.8f, -half - rim, radius + rim, half + rim, line);
        }
        plank(x, y, turn + Mth.PI / 4, plate + rim, line);
        plank(x, y, turn, plate + rim, line);
        for (int i = 0; i < teeth; i++) {
            float angle = turn + i * Mth.TWO_PI / teeth;
            float tip = radius * 0.86f;
            block(x, y, angle, plate * 0.8f, -half, tip, 0, argb(light, 255));
            block(x, y, angle, plate * 0.8f, 0, tip, half, argb(wood, 255));
            block(x, y, angle, tip, -half, radius, half, end);
        }

        plank(x, y, turn + Mth.PI / 4, plate, argb(dark, 255));
        plank(x, y, turn, plate, argb(dark, 255));
        float inner = plate * 0.84f;
        int cells = teeth > 8 ? 8 : 6;
        float cell = inner * 2 / cells;
        for (int row = 0; row < cells; row++) {
            for (int i = 0; i < cells; i++) {
                float grain = noise(row * 31 + i / 2, 51) * 0.7f + noise(row, 52) * 0.3f;
                block(x, y, turn, i * cell - inner, row * cell - inner, (i + 1) * cell - inner, (row + 1) * cell - inner, argb(mix(wood, light, grain), 255));
            }
        }
        ring(x, y, turn, plate * 0.6f, plate * 0.48f, argb(dark, 255));
        float shaft = radius * (teeth > 8 ? 0.17f : 0.22f);
        plank(x, y, turn, shaft + rim, line);
        plank(x, y, turn, shaft, argb(0x7F8785, 255));
        block(x, y, turn, -shaft, -shaft, shaft, -shaft * 0.4f, argb(0xA9B1AD, 255));
        plank(x, y, turn, shaft * 0.4f, argb(0xC6CCC7, 255));
    }

    private void ghost(float x, float y, float radius, float turn) {
        int tint = argb(color, (int) Math.min(30 * config.amount, 90));
        float plate = radius * 0.6f;
        for (int i = 0; i < 16; i++) {
            float angle = i * Mth.TWO_PI / 16;
            float start = plate / Math.max(Math.abs(Mth.cos(angle)), Math.abs(Mth.sin(angle))) + 0.8f;
            block(x, y, turn + angle, start, -radius * 0.085f, radius, radius * 0.085f, tint);
        }
        ring(x, y, turn, plate, plate * 0.82f, tint);
        ring(x, y, turn, plate * 0.62f, plate * 0.48f, tint);
        plank(x, y, turn, radius * 0.17f, tint);
    }

    private void ring(float x, float y, float turn, float outer, float inner, int tint) {
        block(x, y, turn, -outer, -outer, outer, -inner, tint);
        block(x, y, turn, -outer, inner, outer, outer, tint);
        block(x, y, turn, -outer, -inner, -inner, inner, tint);
        block(x, y, turn, inner, -inner, outer, inner, tint);
    }

    private void plank(float x, float y, float turn, float size, int tint) {
        block(x, y, turn, -size, -size, size, size, tint);
    }

    private void block(float x, float y, float turn, float x0, float y0, float x1, float y1, int tint) {
        float dx = Mth.cos(turn);
        float dy = Mth.sin(turn);
        mesh.quad(x + dx * x0 - dy * y0, y + dy * x0 + dx * y0, tint, x + dx * x0 - dy * y1, y + dy * x0 + dx * y1, tint,
                x + dx * x1 - dy * y1, y + dy * x1 + dx * y1, tint, x + dx * x1 - dy * y0, y + dy * x1 + dx * y0, tint);
    }

    private void steam() {
        int count = (int) (Math.max(4, kind.sparkles * 0.7f) * config.amount);
        for (int i = 0; i < count; i++) {
            float time = now % 100000000 / (1300 + noise(i, 41) * 1100) + noise(i, 42);
            long cycle = (long) time;
            float phase = time - cycle;
            int x = (int) (left + 6 + noise(cycle * 19 + i, 43) * (right - left - 12) + Mth.sin(phase * 4 + i) * 2);
            int y = (int) (top - phase * 15);
            int size = 1 + (int) (phase * 3);
            int tint = argb(mix(0xE8E4DC, color, 0.12f), (int) (135 * (1 - phase)));
            mesh.rect(x - size, y - size, x + size, y + size, tint);
        }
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
        int count = (int) (Math.min((int) ((right - left) * (bottom - top) / 420), 28) * config.amount);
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
            float full = length;
            if (dx > 0) length = Math.min(length, (right - 3 - x) / dx);
            if (dx < 0) length = Math.min(length, (left + 1 - x) / dx);
            if (dy > 0) length = Math.min(length, (bottom - 3 - y) / dy);
            if (dy < 0) length = Math.min(length, (top + 1 - y) / dy);
            float ex = x + dx * length;
            float ey = y + dy * length;
            float spread = length * 0.13f;
            float shine = Math.min(1, length / full + 0.25f);
            int near = argb(mix(color, 0xFFFFFF, 0.25f), (int) Math.min(120 * shine * config.amount, 255));
            int none = argb(color, 0);
            mesh.triangle(x, y, near, ex, ey, none, ex - dy * spread, ey + dx * spread, none);
            mesh.triangle(x, y, near, ex, ey, none, ex + dy * spread, ey - dx * spread, none);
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

    private int panel(int alpha) {
        return (int) (alpha * config.opacity);
    }

    private static int argb(int rgb, int alpha) {
        return Mth.clamp(alpha, 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    public static int mix(int from, int to, float delta) {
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
