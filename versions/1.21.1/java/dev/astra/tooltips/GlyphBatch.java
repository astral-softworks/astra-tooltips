package dev.astra.tooltips;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class GlyphBatch {

    record Glyph(RenderType source, float[] corners) {}

    private final List<Sheet> sheets = new ArrayList<>();
    private final List<int[]> clips = new ArrayList<>();
    private final Glyph white;
    private int[] clip;

    GlyphBatch(Font font) {
        white = glyphs(font, FormattedCharSequence.codepoint('a', Style.EMPTY.withStrikethrough(true))).getLast();
    }

    static List<Glyph> glyphs(Font font, FormattedCharSequence text) {
        var readers = new ArrayList<VertexReader>();
        font.drawInBatch(text, 0, 0, -1, false, new Matrix4f(), type -> {
            var reader = new VertexReader(type);
            readers.add(reader);
            return reader;
        }, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
        var found = new ArrayList<Glyph>();
        for (var reader : readers) {
            for (int i = 0; i + 16 <= reader.size; i += 16) {
                var corners = Arrays.copyOfRange(reader.data, i, i + 16);
                if (corners[1] == corners[5]) corners = startAtTopLeft(corners);
                found.add(new Glyph(reader.type, corners));
            }
        }
        return found;
    }

    private static float[] startAtTopLeft(float[] effect) {
        var corners = new float[16];
        for (int i = 0; i < 16; i++) corners[i] = effect[(i + 12) % 16];
        return corners;
    }

    void pushClip(int left, int top, int right, int bottom) {
        clips.add(clip);
        clip = clip == null ? new int[] {left, top, right, bottom}
                : new int[] {Math.max(left, clip[0]), Math.max(top, clip[1]), Math.min(right, clip[2]), Math.min(bottom, clip[3])};
    }

    void popClip() {
        clip = clips.removeLast();
    }

    void addGlyph(Glyph glyph, float dx, float dy, int color) {
        var c = glyph.corners;
        float top = c[1] + dy, bottom = c[5] + dy;
        float from = 0, to = 1;
        if (clip != null) {
            if (bottom <= top) return;
            from = Math.max(0, (clip[1] - top) / (bottom - top));
            to = Math.min(1, (clip[3] - top) / (bottom - top));
            if (from >= to) return;
        }
        float left0 = lerp(c[0], c[4], from) + dx, left1 = lerp(c[0], c[4], to) + dx;
        float right0 = lerp(c[12], c[8], from) + dx, right1 = lerp(c[12], c[8], to) + dx;
        float a = 0, b = 1;
        if (clip != null) {
            float start = Math.min(left0, left1), end = Math.max(right0, right1);
            if (start >= clip[2] || end <= clip[0]) return;
            a = Math.max(0, (clip[0] - left0) / (right0 - left0));
            b = Math.min(1, (clip[2] - left0) / (right0 - left0));
            if (a >= b) return;
        }
        float v0 = lerp(c[3], c[7], from), v1 = lerp(c[3], c[7], to), u0 = lerp(c[2], c[14], a), u1 = lerp(c[2], c[14], b);
        var sheet = getSheet(glyph.source);
        sheet.vertex(lerp(left0, right0, a), top + (bottom - top) * from, u0, v0, color);
        sheet.vertex(lerp(left1, right1, a), top + (bottom - top) * to, u0, v1, color);
        sheet.vertex(lerp(left1, right1, b), top + (bottom - top) * to, u1, v1, color);
        sheet.vertex(lerp(left0, right0, b), top + (bottom - top) * from, u1, v0, color);
    }

    void addPixel(int x, int y, int color) {
        if (white == null || clip != null && (x < clip[0] || x >= clip[2] || y < clip[1] || y >= clip[3])) return;
        var c = white.corners;
        float u = (c[2] + c[10]) / 2, v = (c[3] + c[11]) / 2;
        var sheet = getSheet(white.source);
        sheet.vertex(x, y, u, v, color);
        sheet.vertex(x, y + 1, u, v, color);
        sheet.vertex(x + 1, y + 1, u, v, color);
        sheet.vertex(x + 1, y, u, v, color);
    }

    private Sheet getSheet(RenderType source) {
        if (!sheets.isEmpty() && sheets.getLast().source == source) return sheets.getLast();
        var sheet = new Sheet(source);
        sheets.add(sheet);
        return sheet;
    }

    void draw(GuiGraphicsExtractor graphics, int x, int y, ScreenRectangle area) {
        float alpha = (TooltipManager.applyAlpha(0xFF000000) >>> 24) / 255f;
        for (var sheet : sheets) {
            var buffer = graphics.base.bufferSource().getBuffer(sheet.source);
            for (int i = 0; i < sheet.size; i++) {
                int color = sheet.colors[i];
                if (alpha < 1) color = (int) ((color >>> 24) * alpha) << 24 | color & 0xFFFFFF;
                buffer.addVertex(graphics.pose().matrix(), x + sheet.data[i * 4], y + sheet.data[i * 4 + 1], 0).setColor(color)
                        .setUv(sheet.data[i * 4 + 2], sheet.data[i * 4 + 3]).setLight(LightTexture.FULL_BRIGHT);
            }
        }
        graphics.nextStratum();
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static final class Sheet {

        final RenderType source;
        float[] data = new float[1024];
        int[] colors = new int[256];
        int size;

        Sheet(RenderType source) {
            this.source = source;
        }

        void vertex(float x, float y, float u, float v, int color) {
            if (size == colors.length) {
                data = Arrays.copyOf(data, data.length * 2);
                colors = Arrays.copyOf(colors, colors.length * 2);
            }
            int at = size * 4;
            data[at] = x;
            data[at + 1] = y;
            data[at + 2] = u;
            data[at + 3] = v;
            colors[size++] = color;
        }
    }

    private static final class VertexReader implements VertexConsumer {

        final RenderType type;
        float[] data = new float[16];
        int size;

        VertexReader(RenderType type) {
            this.type = type;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (size == data.length) data = Arrays.copyOf(data, size * 2);
            data[size] = x;
            data[size + 1] = y;
            size += 4;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            data[size - 2] = u;
            data[size - 1] = v;
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int color) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}
