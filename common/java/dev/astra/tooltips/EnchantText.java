package dev.astra.tooltips;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * Draws the name of an enchantment so that the letters show what it does.
 * Everything happens in and right around the letters, in whole pixels, and works with any font and language.
 */
final class EnchantText {

    private static final int ROWS = 9;

    private final GuiGraphicsExtractor graphics;
    private final Font font;
    private final List<FormattedCharSequence> letters = new ArrayList<>();
    private final List<Integer> starts = new ArrayList<>();
    private final int width;
    private final int x;
    private final int y;
    private final float t;

    private EnchantText(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence text, int x, int y) {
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
    }

    static void draw(GuiGraphicsExtractor graphics, Font font, String id, FormattedCharSequence text, int x, int y) {
        var drawn = new EnchantText(graphics, font, text, x, y);
        switch (id) {
            case "protection" -> drawn.protection();
            case "sharpness" -> drawn.sharpness();
            case "fire_aspect" -> drawn.fire();
            default -> drawn.plain(EnchantColors.of(id));
        }
    }

    /** All enchantments of an item, highest level first. */
    static List<Object2IntMap.Entry<Holder<Enchantment>>> ranked(ItemStack stack) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet().stream()
                .sorted(Comparator.<Object2IntMap.Entry<Holder<Enchantment>>>comparingInt(entry -> -entry.getIntValue()).thenComparing(entry -> id(entry.getKey())))
                .toList();
    }

    static String id(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(key -> key.identifier().getPath()).orElse("");
    }

    private void plain(EnchantColors colors) {
        for (int i = 0; i < letters.size(); i++) letter(i, 0, 0, colors.letter(i, t), 1, true);
    }

    // Burning letters: a yellow heart that turns orange, then red, in flames that grow out of the letters themselves.
    private void fire() {
        // The game's fire is an animated texture, so this moves in frames too.
        int frame = (int) (t * 12);
        letters(1, 1, i -> 0x160502);
        for (int i = 0; i < letters.size(); i++) flames(i, frame);
        for (int row = 0; row < ROWS; row++) {
            int at = row;
            rows(row, row + 1, 0, 0, i -> {
                float heat = (at - top(i)) / (6f - top(i)) + 0.18f * Mth.sin(frame * 0.7f + i * 1.9f);
                return heat < 0.5f ? Painter.mix(0xFFA62A, 0xFFD050, heat * 2) : Painter.mix(0xFFD050, 0xFFF49A, heat * 2 - 1);
            });
        }
    }

    // A flame is the letter drawn again, moved up by as much as each column burns, so it always starts at an edge of the letter.
    private void flames(int i, int frame) {
        int start = starts.get(i), end = i + 1 < starts.size() ? starts.get(i + 1) : width;
        for (int column = start; column < end; ) {
            int tall = flame(column, frame), from = column;
            while (column < end && flame(column, frame) == tall) column++;
            if (tall == 0) continue;
            clip(from, top(i) - tall, column, top(i));
            for (int up = tall; up > 0; up--) letter(i, 0, -up, up == 1 ? 0xF05A18 : up == 2 ? 0xD6380F : 0xA8260C, 1, false);
            graphics.disableScissor();
        }
    }

    private static int flame(int column, int frame) {
        float lick = 1.5f + 1.1f * Mth.sin(column * 0.9f - frame * 0.45f) + 0.8f * Mth.sin(column * 0.37f + frame * 0.33f) + 1.4f * (rnd(column, frame / 2) - 0.5f);
        return Mth.clamp((int) lick, 0, 3);
    }

    // The row where a letter starts, so that flames stay above it and don't fill the holes in it.
    private int top(int i) {
        int[] top = {0};
        letters.get(i).accept((index, style, point) -> {
            if ("acegmnopqrsuvwxyz".indexOf(point) >= 0) top[0] = 2;
            return true;
        });
        return top[0];
    }

    // Polished steel. Every few seconds a cut goes through the word, and the halves slide apart and back.
    private void sharpness() {
        float p = cycle(2.8f), cut = p - 0.5f;
        int slide = cut < 0 || cut > 0.55f ? 0 : cut < 0.3f ? 2 : 1;
        int glint = (int) ((p - 1.4f) * 110);
        int half = 4;
        for (int part = 0; part < 2; part++) {
            int from = part == 0 ? -1 : half, to = part == 0 ? half : ROWS + 1, shift = part == 0 ? slide : -slide;
            rows(from, to, shift, 1, i -> 0x090C0F);
            for (int row = Math.max(0, from); row < Math.min(ROWS, to); row++) {
                int at = row;
                rows(row, row + 1, shift, 0, i -> {
                    int steel = at < 2 ? 0xFFFFFF : at < 4 ? 0xD4E8F4 : at < 6 ? 0x9CBCD0 : 0x7898AE;
                    // A glint that runs over the blade at an angle.
                    int away = Math.abs(starts.get(i) + 3 - glint - (6 - at) * 2);
                    return away < 6 ? 0xFFFFFF : away < 10 ? Painter.mix(steel, 0xFFFFFF, 0.5f) : steel;
                });
            }
        }
        if (cut >= 0 && cut < 0.22f) {
            // The blade itself.
            float head = Math.min(1, cut / 0.09f), tail = Mth.clamp((cut - 0.07f) / 0.15f, 0, 1);
            int reach = width + 10;
            for (int i = (int) (tail * reach); i < head * reach; i++) {
                int row = half + 1 - Math.round(3f * (i / (float) reach - 0.5f));
                pixel(i - 5, row, 0xFFFFFF, 1);
                if (i > tail * reach + 3 && i < reach - 4) pixel(i - 5, row - 1, 0xBFE6FF, 0.8f);
            }
        }
        float fly = (cut - 0.07f) / 0.5f;
        for (int i = 0; i < 7 && fly > 0 && fly < 1; i++) {
            float way = (rnd(i, turn(2.8f)) - 0.4f) * 1.4f, speed = 6 + 9 * rnd(i, turn(2.8f) + 9);
            pixel((int) (width + 2 + Mth.cos(way) * speed * fly), (int) (3 - Mth.sin(way) * speed * fly + 9 * fly * fly), i % 2 == 0 ? 0xFFFFFF : 0x9CD0F0, fly > 0.7f ? 0.5f : 1);
        }
    }

    // Letters behind a barrier. A hit from the side lights it up, and the blow runs through the word and dies out.
    private void protection() {
        float p = cycle(2.6f), since = p - 0.5f;
        float wave = since * 95;
        IntUnaryOperator near = i -> since < 0 ? 0 : (int) Mth.clamp(100 - Math.abs(starts.get(i) + 3 - wave) * 7, 0, 100);
        // The copies that make the outline lie over each other, so they have to be thinner while the tooltip fades.
        float alpha = (Tooltips.fade(0xFF000000) >>> 24) / 255f;
        float thin = alpha <= 0 || alpha >= 1 ? 1 : (1 - (float) Math.pow(1 - alpha, 0.3)) / alpha;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                for (int i = 0; i < letters.size(); i++) {
                    float lit = near.applyAsInt(i) / 100f, breath = 0.12f * (1 + Mth.sin(t * 2.4f - i * 0.5f));
                    letter(i, dx, dy - lift(near.applyAsInt(i)), Painter.mix(0x12306E, 0x7CC4FF, Math.min(1, lit + breath)), thin, false);
                }
            }
        }
        for (int i = 0; i < letters.size(); i++) {
            int lit = near.applyAsInt(i);
            letter(i, 0, -lift(lit), Painter.mix(0xB4D8FF, 0xFFFFFF, lit / 100f), 1, false);
        }
        // What hits it, and the sparks that bounce back.
        float in = since / 0.18f + 1;
        if (in > 0 && in < 1) for (int i = 0; i < 4; i++) pixel((int) (-14 + in * 11) - i, 4, i == 0 ? 0xFFFFFF : 0xFFB060, 1 - i * 0.22f);
        float off = since / 0.45f;
        for (int i = 0; i < 6 && off > 0 && off < 1; i++) {
            float way = (i - 2.5f) * 0.5f, far = 2 + 8 * ease(off);
            pixel((int) (-2 - Mth.cos(way) * far * 0.8f), (int) (4 + Mth.sin(way) * far), i % 2 == 0 ? 0xFFFFFF : 0x7CC4FF, off > 0.7f ? 0.5f : 1);
        }
    }

    private static int lift(int lit) {
        return lit > 65 ? 1 : 0;
    }

    private void letters(int dx, int dy, IntUnaryOperator color) {
        for (int i = 0; i < letters.size(); i++) letter(i, dx, dy, color.applyAsInt(i), 1, false);
    }

    private void letter(int i, int dx, int dy, int color, float alpha, boolean shadow) {
        var letter = letters.get(i);
        FormattedCharSequence tinted = sink -> letter.accept((index, style, point) -> sink.accept(index, style.withColor(color & 0xFFFFFF), point));
        graphics.text(font, tinted, x + starts.get(i) + dx, y + dy, (int) (alpha * 255) << 24 | 0xFFFFFF, shadow);
    }

    // Only some rows of pixels of the word, which is how letters get more than one color.
    // An offset of one down and to the right makes the shadow.
    private void rows(int from, int to, int dx, int offset, IntUnaryOperator color) {
        clip(-4, from, width + 5, to);
        letters(dx + offset, offset, color);
        graphics.disableScissor();
    }

    private void clip(int left, int top, int right, int bottom) {
        // While a card changes size the game would round a row of one pixel down to nothing, so round its edges here.
        var pose = graphics.pose();
        var start = pose.transformPosition(x + left, y + top, new Vector2f());
        var end = pose.transformPosition(x + right, y + bottom, new Vector2f());
        pose.pushMatrix();
        pose.identity();
        graphics.enableScissor(Math.round(start.x), Math.round(start.y), Math.round(end.x), Math.round(end.y));
        pose.popMatrix();
    }

    private void pixel(int column, int row, int color, float alpha) {
        int shade = (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | color & 0xFFFFFF;
        graphics.fill(x + column, y + row, x + column + 1, y + row + 1, Tooltips.fade(shade));
    }

    private float cycle(float period) {
        return Mth.positiveModulo(t, period);
    }

    private int turn(float period) {
        return Mth.floor(t / period);
    }

    private static float ease(float q) {
        return 1 - (1 - q) * (1 - q);
    }

    private static float rnd(int i, int salt) {
        int v = i * 73856093 ^ salt * 19349663;
        v ^= v >>> 13;
        v *= 0x5bd1e995;
        v ^= v >>> 15;
        return (v & 0xFFFF) / 65536f;
    }
}
