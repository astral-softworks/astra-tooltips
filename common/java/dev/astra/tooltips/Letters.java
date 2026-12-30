package dev.astra.tooltips;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;

/**
 * A word whose letters can move, change color and burn one by one, together with small pixel art around them.
 * Everything sits on whole pixels, and works with any font and language.
 */
class Letters {

    static final int ROWS = 9;
    /** The room above the letters that belongs to a line, so that effects never touch the line before it. */
    static final int ABOVE = 3;
    static final int HEIGHT = ABOVE + 10;
    static final IntUnaryOperator NONE = i -> 0;
    // The rows where the four shades of a letter begin.
    private static final int[] BANDS = {-8, 2, 4, 6, 16};

    private static int leftEdge = Integer.MIN_VALUE;
    private static int rightEdge = Integer.MAX_VALUE;

    final int count;
    final int width;
    final float t;
    /** The shades of a letter from top to bottom. */
    IntFunction<int[]> paint;
    /** How much of a letter can be seen, up to 100. */
    IntUnaryOperator seen = i -> 100;
    /** How far the four parts of every letter lean to the right. */
    int[] lean = new int[4];
    int glow = 0xFFFFFF;

    private final GuiGraphicsExtractor graphics;
    private final Font font;
    private final List<FormattedCharSequence> letters = new ArrayList<>();
    private final List<Integer> starts = new ArrayList<>();
    private final int x;
    private final int y;

    Letters(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence text, int x, int y) {
        this.graphics = graphics;
        this.font = font;
        this.x = x;
        this.y = y;
        t = Config.get().animation ? (Util.getMillis() % 3_600_000) / 1000f : 0;
        int[] at = {0};
        text.accept((index, style, point) -> {
            var letter = FormattedCharSequence.codepoint(point, style);
            letters.add(letter);
            starts.add(at[0]);
            at[0] += font.width(letter);
            return true;
        });
        width = at[0];
        count = letters.size();
    }

    /** Pixel art never leaves the card, so the card says where it ends. */
    static void bounds(int left, int right) {
        leftEdge = left;
        rightEdge = right;
    }

    int start(int i) {
        return starts.get(i);
    }

    int end(int i) {
        return i + 1 < count ? starts.get(i + 1) : width;
    }

    int middle(int i) {
        return (start(i) + end(i) - 1) / 2;
    }

    /** The whole word in its shades, with a shadow. */
    void word(IntUnaryOperator lit, IntUnaryOperator dx, IntUnaryOperator dy) {
        for (int i = 0; i < count; i++) {
            letter(i, dx.applyAsInt(i) + 1 + lean[1], dy.applyAsInt(i) + 1, Painter.mix(paint.apply(i)[2], 0x000000, 0.82f), seen.applyAsInt(i) / 100f, false);
        }
        for (int band = 0; band < 4; band++) {
            clip(-12, BANDS[band], width + 14, BANDS[band + 1]);
            for (int i = 0; i < count; i++) {
                int color = Painter.mix(paint.apply(i)[band], glow, Mth.clamp(lit.applyAsInt(i), 0, 100) / 100f);
                letter(i, dx.applyAsInt(i) + lean[band], dy.applyAsInt(i), color, seen.applyAsInt(i) / 100f, false);
            }
            graphics.disableScissor();
        }
    }

    /** The letters between two columns, in one color. */
    void slice(int from, int top, int to, int bottom, int dy, int color) {
        if (to <= from || bottom <= top) return;
        clip(from, top, to, bottom);
        for (int i = 0; i < count; i++) if (start(i) < to && end(i) > from) letter(i, 0, dy, color, 1, false);
        graphics.disableScissor();
    }

    void outline(IntUnaryOperator color, IntUnaryOperator offsetX, IntUnaryOperator offsetY) {
        // The copies that make the outline lie over each other, so they have to be thinner while the tooltip fades.
        float alpha = (Tooltips.fade(0xFF000000) >>> 24) / 255f;
        float thin = alpha <= 0 || alpha >= 1 ? 1 : (1 - (float) Math.pow(1 - alpha, 0.3)) / alpha;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                for (int i = 0; i < count; i++) letter(i, dx + offsetX.applyAsInt(i), dy + offsetY.applyAsInt(i), color.applyAsInt(i), thin, false);
            }
        }
    }

    /**
     * Something that grows out of a letter: the letter drawn again, moved by as much as each column grows,
     * so it always starts at an edge of the letter. Colors go from the letter to the tip.
     */
    void grow(int i, boolean up, IntUnaryOperator height, int... colors) {
        for (int column = start(i); column < end(i); ) {
            int tall = height.applyAsInt(column), from = column;
            while (column < end(i) && height.applyAsInt(column) == tall) column++;
            if (tall <= 0) continue;
            if (up) clip(from, top(i) - tall, column, top(i));
            else clip(from, bottom(i), column, bottom(i) + tall);
            for (int far = tall; far > 0; far--) letter(i, 0, up ? -far : far, colors[Math.min(far, colors.length) - 1], 1, false);
            graphics.disableScissor();
        }
    }

    static int flame(int column, int frame, float power) {
        float lick = 1.5f + 1.1f * Mth.sin(column * 0.9f - frame * 0.45f) + 0.8f * Mth.sin(column * 0.37f + frame * 0.33f) + 1.4f * (rnd(column, frame / 2) - 0.5f);
        return Mth.clamp((int) (lick * power), 0, 3);
    }

    // The rows where a letter starts and ends, so that what grows out of it doesn't fill the holes in it.
    private int top(int i) {
        return is(i, "acegmnopqrsuvwxyz") ? 2 : 0;
    }

    private int bottom(int i) {
        return is(i, "gjpqy") ? 8 : 7;
    }

    private boolean is(int i, String kind) {
        boolean[] found = {false};
        letters.get(i).accept((index, style, point) -> {
            found[0] = kind.indexOf(point) >= 0;
            return true;
        });
        return found[0];
    }

    void letters(int dx, int dy, IntUnaryOperator color) {
        for (int i = 0; i < count; i++) letter(i, dx, dy, color.applyAsInt(i), 1, false);
    }

    void letter(int i, int dx, int dy, int color, float alpha, boolean shadow) {
        if (alpha <= 0.03f) return;
        var letter = letters.get(i);
        FormattedCharSequence tinted = sink -> letter.accept((index, style, point) -> sink.accept(index, style.withColor(color & 0xFFFFFF), point));
        graphics.text(font, tinted, x + start(i) + dx, y + dy, (int) (alpha * 255) << 24 | 0xFFFFFF, shadow);
    }

    // Only some rows of pixels of the word, which is how letters get more than one color.
    // An offset of one down and to the right makes the shadow.
    void rows(int from, int to, int dx, int offset, IntUnaryOperator color) {
        clip(-4, from, width + 5, to);
        letters(dx + offset, offset, color);
        graphics.disableScissor();
    }

    void unclip() {
        graphics.disableScissor();
    }

    void clip(int left, int top, int right, int bottom) {
        // While a card changes size the game would round a row of one pixel down to nothing, so round its edges here.
        var pose = graphics.pose();
        var start = pose.transformPosition(x + left, y + top, new Vector2f());
        var end = pose.transformPosition(x + right, y + bottom, new Vector2f());
        pose.pushMatrix();
        pose.identity();
        graphics.enableScissor(Math.round(start.x), Math.round(start.y), Math.round(end.x), Math.round(end.y));
        pose.popMatrix();
    }

    void pixel(int column, int row, int color, float alpha) {
        if (alpha <= 0.03f || row < -ABOVE - 1 || row > 9 || x + column < leftEdge || x + column >= rightEdge) return;
        int shade = (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | color & 0xFFFFFF;
        graphics.fill(x + column, y + row, x + column + 1, y + row + 1, Tooltips.fade(shade));
    }

    /** Rows of letters, where each letter stands for one of the colors. */
    void sprite(int column, int row, float alpha, String art, int... colors) {
        int dx = 0, dy = 0;
        for (int i = 0; i < art.length(); i++) {
            char c = art.charAt(i);
            if (c == ' ') {
                dx = 0;
                dy++;
                continue;
            }
            if (c != '.') pixel(column + dx, row + dy, colors[c - 'a'], alpha);
            dx++;
        }
    }

    /** Lights the letters close to a column. */
    IntUnaryOperator near(float column, float reach) {
        return i -> (int) Mth.clamp(100 - Math.abs(start(i) + 3 - column) * 100 / reach, 0, 100);
    }

    float cycle(float period) {
        return Mth.positiveModulo(t, period);
    }

    int turn(float period) {
        return Mth.floor(t / period);
    }

    int frame() {
        // The game's own animated textures move in frames too.
        return (int) (t * 12);
    }

    /** How far something is that runs between two moments. */
    static float ramp(float p, float from, float to) {
        return Mth.clamp((p - from) / (to - from), 0, 1);
    }

    static boolean during(float p, float from, float to) {
        return p > from && p < to;
    }

    static float arc(float q) {
        return Mth.sin(Mth.clamp(q, 0, 1) * Mth.PI);
    }

    static float ease(float q) {
        return 1 - (1 - q) * (1 - q);
    }

    static float rnd(int i, int salt) {
        int v = i * 73856093 ^ salt * 19349663;
        v ^= v >>> 13;
        v *= 0x5bd1e995;
        v ^= v >>> 15;
        return (v & 0xFFFF) / 65536f;
    }
}
