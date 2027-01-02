package dev.astra.tooltips;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.astra.tooltips.mixin.gui.GuiGraphicsExtractorAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class GlyphBatch {

    private static final Matrix3x2f STILL = new Matrix3x2f();
    private static final int BRIGHT = 0xF000F0;

    record Glyph(TextRenderable source, float[] corners) {}

    private final List<Sheet> sheets = new ArrayList<>();
    private final List<int[]> clips = new ArrayList<>();
    private final Glyph white;
    private int[] clip;

    GlyphBatch(Font font) {
        var found = new ArrayList<Glyph>();
        font.prepareText(FormattedCharSequence.codepoint('a', Style.EMPTY.withStrikethrough(true)), 0, 0, -1, false, false,
                0).visit(new Font.GlyphVisitor() {
            @Override
            public void acceptEffect(TextRenderable effect) {
                readGlyph(effect, found);
            }
        });
        white = found.isEmpty() ? null : found.getFirst();
    }

    static List<Glyph> glyphs(Font font, FormattedCharSequence text) {
        var found = new ArrayList<Glyph>();
        font.prepareText(text, 0, 0, -1, false, false, 0).visit(new Font.GlyphVisitor() {
            @Override
            public void acceptGlyph(TextRenderable.Styled glyph) {
                readGlyph(glyph, found);
            }

            @Override
            public void acceptEffect(TextRenderable effect) {
                readGlyph(effect, found);
            }
        });
        return found;
    }

    private static void readGlyph(TextRenderable source, List<Glyph> into) {
        var reader = new VertexReader();
        source.render(new Matrix4f(), reader, BRIGHT, true);
        for (int i = 0; i + 16 <= reader.size; i += 16) into.add(new Glyph(source, Arrays.copyOfRange(reader.data, i, i + 16)));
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

    private Sheet getSheet(TextRenderable source) {
        if (!sheets.isEmpty()) {
            var last = sheets.getLast().source;
            if (last == source || last.textureView() == source.textureView()
                    && last.guiPipeline() == source.guiPipeline()) return sheets.getLast();
        }
        var sheet = new Sheet(source);
        sheets.add(sheet);
        return sheet;
    }

    void draw(GuiGraphicsExtractor graphics, int x, int y, ScreenRectangle area) {
        var pose = new Matrix3x2f(graphics.pose()).translate(x, y);
        var window = GuiMesh.getWindowBounds();
        var full = area.transformMaxBounds(pose);
        var bounds = window == null ? full : full.intersection(window);
        if (bounds == null) return;
        float alpha = (TooltipManager.applyAlpha(0xFF000000) >>> 24) / 255f;
        for (var sheet : sheets) ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(new BatchRenderState(sheet, pose,
                alpha, bounds,
                window));
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static final class Sheet {

        final TextRenderable source;
        float[] data = new float[1024];
        int[] colors = new int[256];
        int size;

        Sheet(TextRenderable source) {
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

    private record BatchRenderState(Sheet sheet, Matrix3x2f pose, float alpha, ScreenRectangle bounds,
            ScreenRectangle scissorArea) implements GuiElementRenderState {

        @Override
        public void buildVertices(VertexConsumer consumer) {
            var data = sheet.data;
            for (int i = 0; i < sheet.size; i++) {
                float x = data[i * 4], y = data[i * 4 + 1];
                int color = sheet.colors[i];
                if (alpha < 1) color = (int) ((color >>> 24) * alpha) << 24 | color & 0xFFFFFF;
                consumer.addVertex(pose.m00 * x + pose.m10 * y + pose.m20, pose.m01 * x + pose.m11 * y + pose.m21, 0)
                        .setColor(color).setUv(data[i * 4 + 2], data[i * 4 + 3]).setLight(BRIGHT);
            }
        }

        @Override
        public RenderPipeline pipeline() {
            return sheet.source.guiPipeline();
        }

        @Override
        public TextureSetup textureSetup() {
            return new GlyphRenderState(STILL, sheet.source, null).textureSetup();
        }
    }

    private static final class VertexReader implements VertexConsumer {

        float[] data = new float[16];
        int size;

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

        public VertexConsumer setUv3(float u, float v) {
            return this;
        }

        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }
}
