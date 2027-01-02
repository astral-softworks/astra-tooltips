package dev.astra.tooltips;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;

class AnimatedText {

    static final int ROWS = 9;
    static final int ABOVE = 3;
    static final int HEIGHT = ABOVE + 10;
    static final IntUnaryOperator NONE = i -> 0;
    private static final int[] BANDS = {-8, 2, 4, 6, 16};

    private static int leftEdge = Integer.MIN_VALUE;
    private static int rightEdge = Integer.MAX_VALUE;

    final int count;
    final int width;
    final float time;
    IntFunction<int[]> letterColors;
    IntUnaryOperator letterAlpha = i -> 100;
    int[] slant = new int[4];
    int highlightColor = 0xFFFFFF;

    final GlyphBatch batch;
    private final List<FormattedCharSequence> letters = new ArrayList<>();
    private final List<List<GlyphBatch.Glyph>> glyphs = new ArrayList<>();
    private final List<Integer> starts = new ArrayList<>();
    private final int left;
    private final int right;

    AnimatedText(Font font, FormattedCharSequence text, int left, int right) {
        batch = new GlyphBatch(font);
        this.left = left;
        this.right = right;
        time = Config.get().animation ? (Util.getMillis() % 3_600_000) / 1000f : 0;
        int[] at = {0};
        text.accept((index, style, point) -> {
            var letter = FormattedCharSequence.codepoint(point, style);
            letters.add(letter);
            glyphs.add(GlyphBatch.glyphs(font, letter));
            starts.add(at[0]);
            at[0] += font.width(letter);
            return true;
        });
        width = at[0];
        count = letters.size();
    }

    static void setBounds(int left, int right) {
        leftEdge = left;
        rightEdge = right;
    }

    static int getLeftLimit(int x) {
        return leftEdge - x;
    }

    static int getRightLimit(int x) {
        return rightEdge - x;
    }

    void render(GuiGraphicsExtractor graphics, int x, int y) {
        batch.draw(graphics, x, y, new ScreenRectangle(left, -ABOVE, Math.max(1, right - left), HEIGHT));
    }

    int getStart(int i) {
        return starts.get(i);
    }

    int getEnd(int i) {
        return i + 1 < count ? starts.get(i + 1) : width;
    }

    int getCenter(int i) {
        return (getStart(i) + getEnd(i) - 1) / 2;
    }

    void drawText(IntUnaryOperator lit, IntUnaryOperator dx, IntUnaryOperator dy) {
        for (int i = 0; i < count; i++) {
            drawLetter(i, dx.applyAsInt(i) + 1 + slant[1], dy.applyAsInt(i) + 1,
                    TooltipRenderer.mix(letterColors.apply(i)[2], 0x000000, 0.82f), letterAlpha.applyAsInt(i) / 100f, false);
        }
        for (int band = 0; band < 4; band++) {
            pushClip(-12, BANDS[band], width + 14, BANDS[band + 1]);
            for (int i = 0; i < count; i++) {
                int color = TooltipRenderer.mix(letterColors.apply(i)[band], highlightColor, Mth.clamp(lit.applyAsInt(i), 0, 100) / 100f);
                drawLetter(i, dx.applyAsInt(i) + slant[band], dy.applyAsInt(i), color, letterAlpha.applyAsInt(i) / 100f, false);
            }
            batch.popClip();
        }
    }

    void drawSlice(int from, int top, int to, int bottom, int dy, int color) {
        if (to <= from || bottom <= top) return;
        pushClip(from, top, to, bottom);
        for (int i = 0; i < count; i++) if (getStart(i) < to && getEnd(i) > from) drawLetter(i, 0, dy, color, 1, false);
        batch.popClip();
    }

    void drawOutline(IntUnaryOperator color, IntUnaryOperator offsetX, IntUnaryOperator offsetY) {
        float alpha = (TooltipManager.applyAlpha(0xFF000000) >>> 24) / 255f;
        float thin = alpha <= 0 || alpha >= 1 ? 1 : (1 - (float) Math.pow(1 - alpha, 0.3)) / alpha;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                for (int i = 0; i < count; i++) drawLetter(i, dx + offsetX.applyAsInt(i), dy + offsetY.applyAsInt(i), color.applyAsInt(i),
                        thin, false);
            }
        }
    }

    void drawGrowth(int i, boolean up, IntUnaryOperator height, int... colors) {
        for (int column = getStart(i); column < getEnd(i); ) {
            int tall = height.applyAsInt(column), from = column;
            while (column < getEnd(i) && height.applyAsInt(column) == tall) column++;
            if (tall <= 0) continue;
            if (up) pushClip(from, getLetterTop(i) - tall, column, getLetterTop(i));
            else pushClip(from, getLetterBottom(i), column, getLetterBottom(i) + tall);
            for (int far = tall; far > 0; far--) drawLetter(i, 0, up ? -far : far, colors[Math.min(far, colors.length) - 1], 1, false);
            batch.popClip();
        }
    }

    static int getFlameHeight(int column, int frame, float power) {
        float lick = 1.5f + 1.1f * Mth.sin(column * 0.9f - frame * 0.45f) + 0.8f * Mth.sin(column * 0.37f + frame * 0.33f)
                + 1.4f * (random(column, frame / 2) - 0.5f);
        return Mth.clamp((int) (lick * power), 0, 3);
    }

    private int getLetterTop(int i) {
        return isLetterIn(i, "acegmnopqrsuvwxyz") ? 2 : 0;
    }

    private int getLetterBottom(int i) {
        return isLetterIn(i, "gjpqy") ? 8 : 7;
    }

    private boolean isLetterIn(int i, String kind) {
        boolean[] found = {false};
        letters.get(i).accept((index, style, point) -> {
            found[0] = kind.indexOf(point) >= 0;
            return true;
        });
        return found[0];
    }

    void drawLetters(int dx, int dy, IntUnaryOperator color) {
        for (int i = 0; i < count; i++) drawLetter(i, dx, dy, color.applyAsInt(i), 1, false);
    }

    void drawLetter(int i, int dx, int dy, int color, float alpha, boolean shadow) {
        if (alpha <= 0.03f) return;
        int seen = (int) (Math.min(alpha, 1) * 255) << 24;
        for (var glyph : glyphs.get(i)) {
            if (shadow) batch.addGlyph(glyph, getStart(i) + dx + 1, dy + 1, seen | color >> 2 & 0x3F3F3F);
            batch.addGlyph(glyph, getStart(i) + dx, dy, seen | color & 0xFFFFFF);
        }
    }

    void drawRows(int from, int to, int dx, int offset, IntUnaryOperator color) {
        pushClip(-4, from, width + 5, to);
        drawLetters(dx + offset, offset, color);
        batch.popClip();
    }

    void popClip() {
        batch.popClip();
    }

    void pushClip(int left, int top, int right, int bottom) {
        batch.pushClip(left, top, right, bottom);
    }

    void drawPixel(int column, int row, int color, float alpha) {
        if (alpha <= 0.03f || row < -ABOVE - 1 || row > 9 || column < left || column >= right) return;
        int shade = (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | color & 0xFFFFFF;
        batch.addPixel(column, row, shade);
    }

    void drawSprite(int column, int row, float alpha, String art, int... colors) {
        int dx = 0, dy = 0;
        for (int i = 0; i < art.length(); i++) {
            char c = art.charAt(i);
            if (c == ' ') {
                dx = 0;
                dy++;
                continue;
            }
            if (c != '.') drawPixel(column + dx, row + dy, colors[c - 'a'], alpha);
            dx++;
        }
    }

    IntUnaryOperator highlightNear(float column, float reach) {
        return i -> (int) Mth.clamp(100 - Math.abs(getStart(i) + 3 - column) * 100 / reach, 0, 100);
    }

    float getCycleTime(float period) {
        return Mth.positiveModulo(time, period);
    }

    int getCycleIndex(float period) {
        return Mth.floor(time / period);
    }

    int getFrame() {
        return (int) (time * 12);
    }

    static float progress(float p, float from, float to) {
        return Mth.clamp((p - from) / (to - from), 0, 1);
    }

    static boolean isBetween(float p, float from, float to) {
        return p > from && p < to;
    }

    static float arc(float q) {
        return Mth.sin(Mth.clamp(q, 0, 1) * Mth.PI);
    }

    static float easeOut(float q) {
        return 1 - (1 - q) * (1 - q);
    }

    static float random(int i, int salt) {
        int v = i * 73856093 ^ salt * 19349663;
        v ^= v >>> 13;
        v *= 0x5bd1e995;
        v ^= v >>> 15;
        return (v & 0xFFFF) / 65536f;
    }
}
