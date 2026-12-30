package dev.astra.tooltips;

import java.util.List;
import java.util.Comparator;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.ItemStack;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/** Draws the name of an enchantment so that the letters show what it does. */
final class EnchantText extends Letters {

    private static final int[] WATER = {0x9CD4FF, 0x68B4F4, 0x3C8CE0, 0x2C6CC4};
    private static final int[] WORN = {0x9A9E94, 0x868A80, 0x70746C, 0x5E625A};
    private static final int[] HOT = {0xFF7A20, 0xFF9A28, 0xFFC040, 0xFFF07A};
    private static final int[] EMBER = {0xE8A080, 0xDC8864, 0xC87050, 0xB05C44};
    private static final int[][] ORES = {
            {0xE0FFFC, 0x7CF0E8, 0x4CD8D0, 0x2CA8A8},
            {0xFFF8B0, 0xFFE050, 0xF4BC30, 0xC88A18},
            {0xC8FFD8, 0x58F088, 0x2CD060, 0x149840},
            {0xFFC0B0, 0xFF5A48, 0xE83020, 0xB01810},
            {0xC0D4FF, 0x6C94FF, 0x4870F0, 0x2C48C0}};

    // The effects move by whole pixels, so there is no need to work them out again for every frame of a fast game.
    private static final long INTERVAL = 25;
    private static final Map<Key, Drawn> DRAWN = new HashMap<>();
    private static long swept;

    private record Key(String id, String text, int left, int right) {}

    private static final class Drawn {

        final EnchantText letters;
        final long made;
        final int fade;
        long used;

        Drawn(EnchantText letters, long made, int fade) {
            this.letters = letters;
            this.made = made;
            this.fade = fade;
        }
    }

    private final EnchantColors colors;

    private EnchantText(Font font, EnchantColors colors, FormattedCharSequence text, int left, int right) {
        super(font, text, left, right);
        this.colors = colors;
        var shades = colors.shades();
        paint = i -> shades;
    }

    static void draw(GuiGraphicsExtractor graphics, Font font, String id, FormattedCharSequence text, int x, int y) {
        long now = Util.getMillis();
        if (now - swept > 2000) {
            DRAWN.values().removeIf(entry -> now - entry.used > 1000);
            swept = now;
        }
        var words = new StringBuilder();
        text.accept((index, style, point) -> {
            words.appendCodePoint(point);
            return true;
        });
        int fade = Tooltips.fade(0xFF000000) >>> 24;
        var key = new Key(id, words.toString(), leftOf(x), rightOf(x));
        var entry = DRAWN.get(key);
        if (entry == null || now - entry.made >= INTERVAL || now < entry.made || entry.fade != fade) {
            var letters = new EnchantText(font, EnchantColors.of(id), text, leftOf(x), rightOf(x));
            if (letters.count == 0) return;
            letters.write(id);
            entry = new Drawn(letters, now, fade);
            DRAWN.put(key, entry);
        }
        entry.used = now;
        entry.letters.place(graphics, x, y);
    }

    private void write(String id) {
        switch (id) {
            case "protection" -> protection();
            case "fire_protection" -> fireProtection();
            case "blast_protection" -> blastProtection();
            case "projectile_protection" -> projectileProtection();
            case "thorns" -> thorns();
            case "respiration" -> respiration();
            case "aqua_affinity" -> aquaAffinity();
            case "depth_strider" -> depthStrider();
            case "frost_walker" -> frostWalker();
            case "soul_speed" -> soulSpeed();
            case "swift_sneak" -> swiftSneak();
            case "feather_falling" -> featherFalling();
            case "binding_curse" -> bindingCurse();
            case "vanishing_curse" -> vanishingCurse();
            case "sharpness" -> sharpness();
            case "smite" -> smite();
            case "bane_of_arthropods" -> baneOfArthropods();
            case "knockback" -> knockback();
            case "fire_aspect" -> fire();
            case "looting" -> looting();
            case "sweeping_edge" -> sweepingEdge();
            case "density" -> density();
            case "breach" -> breach();
            case "wind_burst" -> windBurst();
            case "lunge" -> lunge();
            case "mending" -> mending();
            case "unbreaking" -> unbreaking();
            case "efficiency" -> efficiency();
            case "fortune" -> fortune();
            case "silk_touch" -> silkTouch();
            case "power" -> power();
            case "punch" -> punch();
            case "flame" -> flame();
            case "infinity" -> infinity();
            case "multishot" -> multishot();
            case "piercing" -> piercing();
            case "quick_charge" -> quickCharge();
            case "impaling" -> impaling();
            case "loyalty" -> loyalty();
            case "riptide" -> riptide();
            case "channeling" -> channeling();
            case "luck_of_the_sea" -> luckOfTheSea();
            case "lure" -> lure();
            default -> plain();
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

    // Enchantments from other mods.
    private void plain() {
        for (int i = 0; i < count; i++) letter(i, 0, 0, colors.letter(i, t), 1, true);
    }

    // ---- Armor ----

    // Letters behind a barrier. A hit from the side lights it up, and the blow runs through the word and dies out.
    private void protection() {
        shield(2.6f, false, 0x12306E, 0x7CC4FF, 0xB4D8FF, NONE);
        float since = cycle(2.6f) - 0.5f, in = since / 0.18f + 1;
        if (in > 0 && in < 1) for (int i = 0; i < 4; i++) pixel((int) (-10 + in * 8) - i, 4, i == 0 ? 0xFFFFFF : 0xFFB060, 1 - i * 0.22f);
        bounce(since, -2, -1, 0xFFFFFF, 0x7CC4FF);
    }

    // The barrier again, but fire breaks against it and goes up in smoke.
    private void fireProtection() {
        float p = cycle(2.6f), since = p - 0.5f;
        shield(2.6f, false, 0x5E1C08, 0xFF9430, 0xFFD8A0, NONE);
        for (int i = 0; i < 9; i++) {
            float in = (since + 0.35f - i * 0.02f) / 0.35f;
            if (in > 0 && in < 1) pixel((int) (-9 + in * 8), 1 + (int) (rnd(i, turn(2.6f)) * 6), i % 3 == 0 ? 0xFFE070 : i % 3 == 1 ? 0xFF7A18 : 0xD42A10, 1);
            float up = (since - i * 0.05f) / 0.8f;
            if (up > 0 && up < 1) pixel((int) (-3 + rnd(i, 3) * width * 0.4f + Mth.sin(up * 6 + i) * 1.5f), (int) (1 - up * 7), 0x8A8A8A, 0.7f * (1 - up));
        }
    }

    // An explosion goes off next to the barrier. The word is shoved, but stays in one piece.
    private void blastProtection() {
        float p = cycle(3), since = p - 0.6f;
        int frame = frame();
        shield(3, false, 0x23401F, 0xE8FFB0, 0xC4E8A8, i -> since < 0 || since > 0.7f ? 0 : Math.round(3 * (1 - ease(since / 0.7f)) + (rnd(i, frame) - 0.5f) * 1.4f * (1 - since / 0.7f)));
        if (during(p, 0.2f, 0.6f)) {
            // Blinks white like something that is about to go off.
            boolean white = (int) (p * 14) % 2 == 0;
            sprite(-6, 2, 1, "aaa aba aaa", white ? 0xFFFFFF : 0x5FB24A, white ? 0xFFFFFF : 0x1C2A18);
        }
        float out = since / 0.45f;
        for (int i = 0; i < 16 && out > 0 && out < 1; i++) {
            float way = i * 0.4f, far = (3 + 8 * rnd(i, turn(3))) * ease(out);
            pixel((int) (-3 + Mth.cos(way) * far), (int) (3 + Mth.sin(way) * far), out < 0.25f ? 0xFFFFFF : out < 0.5f ? 0xFFD060 : 0x9A9A9A, 1 - out * 0.7f);
        }
    }

    // An arrow comes from the other side, bounces off and falls down.
    private void projectileProtection() {
        float p = cycle(2.8f), since = p - 0.7f;
        shield(2.8f, true, 0x4A2E14, 0xFFD9A0, 0xF2DDBE, NONE);
        if (during(p, 0.35f, 0.7f)) arrow((int) (width + 2 + (1 - ramp(p, 0.35f, 0.7f)) * 40), 2, -1, 1);
        float off = since / 0.6f;
        if (off > 0 && off < 1) sprite((int) (width + 2 + off * 10), (int) (2 - 5 * arc(off * 1.4f) + off * off * 9), 1 - off * off, (int) (off * 8) % 2 == 0 ? "a...... .bbb... ...bbbc" : "...a ..b. ..b. .b.. .b.. c...", 0xD8D8D8, 0x8A6238, 0xFFFFFF);
        bounce(since, width + 1, 1, 0xFFFFFF, 0xE8B870);
    }

    private void shield(float period, boolean fromRight, int dark, int bright, int text, IntUnaryOperator shove) {
        float since = cycle(period) - (period == 2.6f ? 0.5f : period == 3 ? 0.6f : 0.7f);
        float wave = fromRight ? width - since * 95 : since * 95;
        IntUnaryOperator near = since < 0 ? NONE : near(wave, 14), lift = i -> near.applyAsInt(i) > 65 ? -1 : 0;
        outline(i -> {
            float breath = 0.12f * (1 + Mth.sin(t * 2.4f - i * 0.5f));
            return Painter.mix(dark, bright, Math.min(1, near.applyAsInt(i) / 100f + breath));
        }, shove, lift);
        for (int i = 0; i < count; i++) letter(i, shove.applyAsInt(i), lift.applyAsInt(i), Painter.mix(text, 0xFFFFFF, near.applyAsInt(i) / 100f), 1, false);
    }

    private void bounce(float since, int column, int side, int bright, int color) {
        float off = since / 0.45f;
        for (int i = 0; i < 6 && off > 0 && off < 1; i++) {
            float way = (i - 2.5f) * 0.5f, far = 2 + 8 * ease(off);
            pixel((int) (column + side * Mth.cos(way) * far * 0.8f), (int) (4 + Mth.sin(way) * far), i % 2 == 0 ? bright : color, off > 0.7f ? 0.5f : 1);
        }
    }

    // Spikes grow out of the letters, and now and then they shoot out with blood on the tips.
    private void thorns() {
        float p = cycle(2.4f);
        boolean out = during(p, 1, 1.45f);
        int tip = out ? 0xF03A3A : 0x9AD85A;
        for (int i = 0; i < count; i++) {
            grow(i, true, column -> Math.floorMod(column, 4) == 1 ? out ? 3 : 1 : out && Math.floorMod(column, 4) == 2 ? 1 : 0, out ? 0x7CC048 : tip, 0xB8E878, tip);
            grow(i, false, column -> Math.floorMod(column, 4) == 3 ? out ? 2 : 1 : 0, 0x3E7A2A, tip);
        }
        word(i -> out ? 25 : 0, NONE, NONE);
    }

    // The word breathes, and bubbles come out of it.
    private void respiration() {
        word(i -> (int) (30 + 30 * Mth.sin(t * 2.2f)), NONE, i -> Mth.sin(t * 2.2f - i * 0.25f) > 0.35f ? -1 : 0);
        for (int i = 0; i < Math.max(3, width / 14); i++) {
            float life = t * (0.45f + 0.25f * rnd(i, 1)) + rnd(i, 2);
            int turn = Mth.floor(life);
            float up = life - turn;
            int column = (int) (rnd(turn, i + 5) * width + 1.5f * Mth.sin(up * 9 + i)), row = (int) (6 - up * 12);
            if (up > 0.92f) sprite(column - 1, row - 1, 1, "a.a ... a.a", 0xE8FCFF);
            else if (up > 0.35f && i % 2 == 0) sprite(column - 1, row - 1, 0.95f, ".a. b.a .b.", 0xF0FEFF, 0x6CC8F0);
            else pixel(column, row, 0xDDF8FF, 0.95f);
        }
    }

    // Water rises in the letters and runs out again.
    private void aquaAffinity() {
        float level = 3.2f + 2.8f * Mth.cos(cycle(4) * Mth.PI / 2);
        for (int i = 0; i < count; i++) letter(i, 1, 1, 0x06141E, 1, false);
        letters(0, 0, i -> 0xB4C8CC);
        for (int column = 0; column < width; ) {
            int from = column, top = surface(column, level);
            while (column < width && surface(column, level) == top) column++;
            slice(from, Math.max(top, 0), column, 4, 0, 0x38A4F0);
            slice(from, Math.max(top, 4), column, 10, 0, 0x2070DC);
            slice(from, top, column, top + 1, 0, 0xE0FCFF);
        }
        for (int i = 0; i < 3; i++) {
            float up = Mth.positiveModulo(t * 0.8f + rnd(i, 1), 1);
            int column = (int) (rnd(turn(1.25f), i) * width), row = (int) (8 - up * 8);
            if (row > level) pixel(column, row, 0xBCEBFF, 0.8f);
        }
    }

    private int surface(int column, float level) {
        return Math.round(level + 1.2f * Mth.sin(column * 0.35f + t * 4));
    }

    // The letters wade through a current, one step after the other.
    private void depthStrider() {
        float step = cycle(1.5f) / 1.5f * (width + 24) - 12;
        var near = near(step, 11);
        word(near, i -> near.applyAsInt(i) > 60 ? 1 : 0, i -> near.applyAsInt(i) > 45 ? -2 : near.applyAsInt(i) > 10 ? -1 : 0);
        for (int i = 0; i < 6; i++) {
            float way = 1 - Mth.positiveModulo(t * (0.5f + 0.3f * rnd(i, 1)) + rnd(i, 2), 1);
            int column = (int) (way * (width + 14)) - 7, row = i % 3 == 0 ? 9 : i % 3 == 1 ? 8 : -2;
            for (int k = 0; k < 6; k++) pixel(column + k, row, k < 2 ? 0xD8F4FF : 0x3C8CE0, 0.9f - k * 0.14f);
        }
    }

    // Ice spreads through the word, with icicles under it, and thaws again.
    private void frostWalker() {
        float p = cycle(4.2f);
        int ice = (int) (ramp(p, 0.4f, 1.5f) * (width + 6)), thaw = (int) (ramp(p, 3, 4) * (width + 6));
        paint = i -> WATER;
        word(NONE, NONE, NONE);
        if (ice <= thaw) return;
        for (int i = 0; i < count; i++) {
            grow(i, false, column -> column < thaw || column > ice - 4 || Math.floorMod(column, 3) != 1 ? 0 : 1 + (int) (rnd(column, 7) * 2.9f), 0xA8E0FF, 0xD4F2FF, 0xFFFFFF);
        }
        slice(thaw, -1, ice, 2, 0, 0xFFFFFF);
        slice(thaw, 2, ice, 4, 0, 0xDDF5FF);
        slice(thaw, 4, ice, 6, 0, 0xA6DEFC);
        slice(thaw, 6, ice, 10, 0, 0x74BEF0);
        for (int row = -1; row < 9 && ice < width; row++) if (rnd(row, frame()) > 0.4f) pixel(ice + (int) (rnd(row, 3) * 3), row, 0xFFFFFF, 0.9f);
        for (int i = 0; i < 4; i++) {
            float fall = Mth.positiveModulo(t * 0.5f + rnd(i, 1), 1);
            int column = (int) (rnd(i, turn(2) + 3) * width);
            if (column > thaw && column < ice) pixel(column + (int) (2 * Mth.sin(fall * 6)), (int) (-4 + fall * 14), 0xFFFFFF, 0.8f * arc(fall));
        }
    }

    // Leans into the run and leaves soul fire behind.
    private void soulSpeed() {
        int frame = (int) (t * 16);
        lean = new int[] {1, 1, 0, 0};
        for (int i = 0; i < count; i++) grow(i, true, column -> flame(column, frame, 0.9f), 0x18A8B4, 0x128090, 0x0C5868);
        word(i -> (int) (40 * Mth.sin(t * 5 - i * 0.7f)), NONE, i -> Math.floorMod(frame / 2 + i, 4) == 0 ? -1 : 0);
        for (int i = 0; i < 4; i++) {
            float life = t * 0.9f + rnd(i, 1);
            int turn = Mth.floor(life);
            float out = life - turn;
            pixel((int) (rnd(turn, i) * width - out * 12), (int) (4 - out * 7), out < 0.4f ? 0xD8FFFF : 0x2CC4CC, 1 - out);
        }
    }

    // The letters duck and creep, while a pulse goes through the dark.
    private void swiftSneak() {
        float p = cycle(3);
        IntUnaryOperator down = i -> {
            float at = p - 0.4f - i * 0.03f;
            return at > 0 && at < 1.5f ? at < 0.08f || at > 1.42f ? 1 : 2 : 0;
        };
        float pulse = Mth.positiveModulo(t * 45, width + 30) - 10;
        glow = 0x5CF4F0;
        var near = near(pulse, 12);
        seen = i -> down.applyAsInt(i) == 2 ? 75 : 100;
        word(near, i -> down.applyAsInt(i) == 2 && Math.floorMod(frame() / 2 + i, 2) == 0 ? 1 : 0, down);
        for (int i = 0; i < width / 9; i++) {
            int column = i * 9 + 4;
            float lit = 1 - Math.abs(column - pulse) / 14;
            pixel(column, 9, 0x2AD8D8, Math.max(0.25f, lit));
            if (lit > 0.4f) pixel(column + 1, 8, 0xA8FFFF, lit);
        }
    }

    // Every letter hops up and sinks back down like a feather.
    private void featherFalling() {
        float p = cycle(3.4f);
        word(NONE, i -> {
            float fall = (p - 0.5f - i * 0.05f) / 1.5f;
            return fall <= 0 || fall >= 1 ? 0 : Math.round(1.3f * Mth.sin(fall * 9) * (1 - fall));
        }, i -> {
            float fall = (p - 0.5f - i * 0.05f) / 1.5f;
            return fall <= 0 || fall >= 1 ? 0 : -Math.round(4 * Math.min(1, fall * 9) * (1 - fall));
        });
        for (int i = 0; i < 2; i++) {
            float fall = Mth.positiveModulo(t * 0.35f + i * 0.5f, 1);
            int column = (int) (width * (0.25f + 0.5f * rnd(i, Mth.floor(t * 0.35f + i * 0.5f))) + 5 * Mth.sin(fall * 8));
            boolean left = Mth.cos(fall * 8) < 0;
            sprite(column, (int) (-6 + fall * 15), 0.95f * arc(fall), left ? "..aa .aab ab.. c..." : "aa.. baa. ..ba ...c", 0xFFFFFF, 0xC8D8E8, 0x8898A8);
        }
    }

    // Chains shoot in from both sides and pull the letters together.
    private void bindingCurse() {
        float p = cycle(3.2f);
        float reach = p < 1.7f ? ease(ramp(p, 0.5f, 0.8f)) : 1 - ramp(p, 1.7f, 2.3f);
        boolean tight = during(p, 0.8f, 1.7f);
        word(i -> tight ? 20 : 0, i -> {
            if (!tight) return 0;
            float side = (width / 2f - middle(i)) / (width / 2f);
            return Math.round(side * 2.4f) + (p < 1.1f && Math.floorMod(frame() + i, 2) == 0 ? 1 : 0);
        }, NONE);
        int half = (int) (reach * (width / 2f + 5));
        for (int k = 0; k < half; k++) {
            for (int side = 0; side < 2; side++) {
                int column = side == 0 ? k - 5 : width + 4 - k;
                int link = Math.floorMod(side == 0 ? column : width - column, 5);
                pixel(column, 5, 0x120808, 0.8f);
                if (link < 3) pixel(column, 3, link == 0 ? 0xE0E4EA : 0xA8AEB8, 1);
                if (link < 3) pixel(column, 4, 0x6C727E, 1);
                if (link >= 3) pixel(column, 4, 0x888E9A, 1);
            }
        }
    }

    // Letter after letter crumbles into purple dust, and comes back.
    private void vanishingCurse() {
        float p = cycle(4);
        seen = i -> {
            float at = p - 0.6f - i * 0.09f, back = p - 2.7f - i * 0.05f;
            return (int) (100 * Math.max(0.3f, Math.max(1 - Mth.clamp(at / 0.4f, 0, 1), Mth.clamp(back / 0.3f, 0, 1))));
        };
        word(i -> seen.applyAsInt(i) > 30 && seen.applyAsInt(i) < 100 ? 60 : 0, NONE, NONE);
        for (int i = 0; i < count; i++) {
            float dust = (p - 0.65f - i * 0.09f) / 0.9f;
            if (dust <= 0 || dust >= 1) continue;
            for (int k = 0; k < 5; k++) {
                pixel((int) (start(i) + rnd(i, k) * 6 + dust * 5 * (rnd(i, k + 9) - 0.2f)), (int) (1 + rnd(i, k + 5) * 6 - dust * 8 * rnd(i, k + 14)), k % 2 == 0 ? 0xE08CFF : 0x8A3CC0, 1 - dust);
            }
        }
    }

    // ---- Swords, maces and spears ----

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
                    int away = Math.abs(start(i) + 3 - glint - (6 - at) * 2);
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

    // Burning letters: a yellow heart that turns orange, then red, in flames that grow out of the letters themselves.
    private void fire() {
        int frame = frame();
        letters(1, 1, i -> 0x160502);
        for (int i = 0; i < count; i++) grow(i, true, column -> flame(column, frame, 1), 0xC42A0E, 0xA01E0C, 0x78140A);
        for (int row = 0; row < ROWS; row++) {
            int at = row;
            rows(row, row + 1, 0, 0, i -> {
                float heat = (at - 1) / 5f + 0.18f * Mth.sin(frame * 0.7f + i * 1.7f);
                return heat < 0.5f ? Painter.mix(0xEE3A12, 0xFF8A1C, heat * 2) : Painter.mix(0xFF8A1C, 0xFFF07A, heat * 2 - 1);
            });
        }
    }

    // A ray of light comes down on one letter after the other.
    private void smite() {
        float period = 1.6f, p = cycle(period);
        int struck = (int) (rnd(turn(period), 3) * count);
        int column = middle(struck);
        var near = near(column + 1, 18);
        float light = p < 0.35f ? 0 : 1 - ramp(p, 0.5f, 1.2f);
        for (int row = -6; row < 8 && light > 0; row++) {
            int wide = p < 0.42f ? 0 : p < 0.7f ? 2 : 1;
            for (int k = -wide; k <= wide; k++) pixel(column + k, row, Math.abs(k) < 2 ? 0xFFFFE8 : 0xFFE070, light * (Math.abs(k) == 2 ? 0.45f : 0.85f));
        }
        word(i -> (int) (near.applyAsInt(i) * light), NONE, i -> i == struck && during(p, 0.35f, 0.5f) ? 1 : 0);
        for (int i = 0; i < 6; i++) {
            float out = (p - 0.4f) / 0.6f;
            if (out > 0 && out < 1) pixel((int) (column + (i - 2.5f) * 4 * ease(out)), (int) (8 - 5 * arc(out) * rnd(i, turn(period))), i % 2 == 0 ? 0xFFFFFF : 0xFFD850, 1 - out);
        }
    }

    // A spider runs over the letters until they kick it off.
    private void baneOfArthropods() {
        float p = cycle(3.6f), stop = 1.7f;
        float walk = Math.min(p, stop) / stop;
        int column = (int) (-6 + walk * (width * 0.6f + 6));
        var near = near(column + 6, 12);
        float kick = p - stop;
        word(kick < 0 || kick > 0.5f ? NONE : i -> near.applyAsInt(i) / 2, NONE,
                i -> kick > 0 && kick < 0.35f ? -Math.round(3 * arc(kick / 0.35f) * near.applyAsInt(i) / 100f) : kick < 0 && near.applyAsInt(i) > 50 && frame() % 4 < 2 ? 1 : 0);
        boolean step = (int) (t * 14) % 2 == 0;
        if (kick < 0) {
            sprite(column, -4, 1, step ? "a.....a .abbba. ..cbc.. a.a.a.a" : ".a...a. a.bbb.a ..cbc.. .a.a.a.", 0xC8B8A8, 0x7C6A60, 0xFF3838);
        } else {
            float fly = kick / 0.8f;
            if (fly < 1) sprite((int) (column + fly * 26), (int) (-3 - 2 * arc(fly * 1.6f) + fly * fly * 12), 1 - fly * fly, (int) (fly * 9) % 2 == 0 ? "a.a.a.a .bcbca. a.bbb.a" : "a.ba.a .bbc. .bbb. .bbc. a.ba.a", 0xC8B8A8, 0x7C6A60, 0xFF3838);
        }
    }

    // A punch from the left: the letters fly to the right and spring back.
    private void knockback() {
        float p = cycle(2.2f);
        word(i -> (int) (100 - (p - 0.4f - i * 0.02f) * 350) * (p > 0.4f + i * 0.02f ? 1 : 0), i -> {
            float since = p - 0.4f - i * 0.02f;
            return since < 0 ? 0 : Math.round(5 * (float) Math.exp(-4.5f * since) * Mth.cos(since * 11));
        }, NONE);
        if (during(p, 0.38f, 0.6f)) sprite(-5, 1, 1 - ramp(p, 0.45f, 0.6f), "a..a..a .a.a.a. ..bbb.. aabbbaa ..bbb.. .a.a.a. a..a..a", 0xFFD060, 0xFFFFFF);
        float wind = (p - 0.4f) / 0.4f;
        if (wind > 0 && wind < 1) for (int i = 0; i < 3; i++) for (int k = 0; k < 7; k++) pixel((int) (ease(wind) * (width + 6)) - k - i * 5, i * 4 - 1, 0xFFFFFF, (1 - wind) * (1 - k / 7f));
    }

    // Loot hops out of the letters.
    private void looting() {
        float period = 0.9f, p = cycle(period);
        int turn = turn(period), from = (int) (rnd(turn, 1) * count);
        word(near(cycle(2.4f) * 60 - 20, 9), NONE, i -> i == from && p < 0.12f ? 1 : i == from && p < 0.3f ? -2 : 0);
        for (int back = 0; back < 2; back++) {
            int which = turn - back;
            float fly = (p + back * period - 0.12f) / 1.1f;
            if (fly <= 0 || fly >= 1) continue;
            int column = (int) (middle((int) (rnd(which, 1) * count)) - 1 + (rnd(which, 2) - 0.5f) * 26 * fly), row = (int) (-2 - 6 * arc(fly * 1.25f) + 13 * fly * fly);
            gem(column, Math.max(-4, row), Math.floorMod(which, 4), fly > 0.8f ? 0.5f : 1);
        }
    }

    // One wide swing goes over the whole word.
    private void sweepingEdge() {
        float p = cycle(2.4f);
        float swing = ease(ramp(p, 0.5f, 1)) * (width + 26) - 12;
        var near = during(p, 0.5f, 1.05f) ? near(swing - 4, 16) : NONE;
        word(near, i -> near.applyAsInt(i) > 35 ? 2 : near.applyAsInt(i) > 5 ? 1 : 0, NONE);
        if (!during(p, 0.5f, 1.05f)) return;
        for (int row = -4; row <= 9; row++) {
            float bend = (row - 2.5f) / 6.5f;
            int edge = (int) (swing - bend * bend * 9);
            int thick = Math.round(6 * (1 - bend * bend)) + 1;
            for (int k = 0; k < thick; k++) pixel(edge - k, row, k == 0 ? 0xFFFFFF : 0xD8E4F0, (k == 0 ? 1 : 0.6f * (1 - k / (float) thick)) * (1 - ramp(p, 0.85f, 1.05f)));
        }
    }

    // The word is lifted slowly and slams down with its whole weight.
    private void density() {
        float p = cycle(2.6f);
        int lift = p < 0.5f ? 0 : p < 1.3f ? -Math.round(3 * ramp(p, 0.5f, 1.2f)) : p < 1.36f ? -2 : p < 1.5f ? 2 : p < 1.6f ? 1 : 0;
        float hit = p - 1.36f;
        word(i -> hit > 0 && hit < 0.12f ? 80 : 0, i -> hit > 0 && hit < 0.3f ? Math.round((rnd(i, frame()) - 0.5f) * 2.4f) : 0, i -> lift);
        for (int i = 0; i < 18; i++) {
            float out = hit / 0.6f;
            if (out <= 0 || out >= 1) break;
            float side = i / 17f * 2 - 1;
            pixel((int) (width / 2f + side * (width / 2f + 7 * ease(out))), (int) (9 - 4 * arc(out) * rnd(i, turn(2.6f))), i % 3 == 0 ? 0xD8DCE4 : 0x8890A0, 1 - out);
        }
    }

    // A blow cracks the word open down the middle.
    private void breach() {
        float p = cycle(3), hit = p - 0.7f;
        int open = hit < 0 ? 0 : hit < 1.2f ? 2 : hit < 1.35f ? 1 : 0;
        int cut = count / 2;
        int column = start(Math.min(cut, count - 1));
        word(i -> hit > 0 && hit < 0.15f ? 90 : 0, i -> i < cut ? -open : open, i -> open == 2 && i == cut ? 1 : open == 2 && i == cut - 1 ? -1 : 0);
        if (hit > 0 && hit < 1.35f) {
            int grown = (int) (ramp(hit, 0, 0.1f) * 12);
            for (int row = -2; row < grown - 2; row++) {
                int zig = row % 4 < 2 ? 0 : 1;
                pixel(column - 1 + zig, row, hit < 0.3f ? 0xFFFFFF : 0xFF8A40, hit < 1.1f ? 1 : 0.5f);
                if (row % 3 == 0) pixel(column - 2 + zig * 3, row, 0xC04A20, 0.9f);
            }
        }
        for (int i = 0; i < 9; i++) {
            float out = hit / 0.7f;
            if (out > 0 && out < 1) pixel((int) (column + (rnd(i, turn(3)) - 0.5f) * 34 * ease(out)), (int) (3 - 7 * arc(out * 1.3f) * rnd(i, 5) + 9 * out * out), i % 2 == 0 ? 0xE8B090 : 0xA06048, 1 - out);
        }
    }

    // A gust bursts out of the middle and throws the letters up.
    private void windBurst() {
        float p = cycle(2.4f), hit = p - 0.5f;
        word(NONE, NONE, i -> {
            float up = (hit - Math.abs(middle(i) - width / 2f) / 130f) / 0.7f;
            return up <= 0 || up >= 1 ? 0 : -Math.round(4 * arc((float) Math.sqrt(up)));
        });
        for (int ring = 0; ring < 2; ring++) {
            float out = (hit - ring * 0.12f) / 0.55f;
            if (out <= 0 || out >= 1) continue;
            float wide = ease(out) * (width / 2f + 8), high = 2 + 3 * ease(out);
            for (int k = 0; k < 44; k++) {
                float way = k / 44f * Mth.TWO_PI;
                pixel((int) (width / 2f + Mth.cos(way) * wide), (int) (7 + Mth.sin(way) * high * 0.8f), k % 3 == 0 ? 0xFFFFFF : 0xB8E4F0, 0.9f * (1 - out));
            }
        }
    }

    // Pulls back and dashes forward so fast that it leaves copies behind.
    private void lunge() {
        float p = cycle(2.4f);
        int dash = p < 0.5f ? 0 : p < 1 ? -Math.round(2 * ramp(p, 0.5f, 0.9f)) : p < 1.3f ? Math.round(-2 + 8 * ease(ramp(p, 1, 1.12f))) : Math.round(6 * (1 - ramp(p, 1.3f, 1.6f)));
        float ghost = during(p, 1.02f, 1.5f) ? 1 - ramp(p, 1.05f, 1.5f) : 0;
        if (ghost > 0) for (int k = 3; k > 0; k--) for (int i = 0; i < count; i++) letter(i, dash - k * 3, 0, paint.apply(i)[2], ghost * (0.6f - k * 0.13f), false);
        word(i -> (int) (ghost * 70), i -> dash, NONE);
        if (ghost > 0) for (int i = 0; i < 4; i++) for (int k = 0; k < 12; k++) pixel((int) (rnd(i, turn(2.4f)) * width) + k, i * 3 - 1, 0xFFFFFF, ghost * k / 14f);
    }

    // ---- Tools ----

    // Orbs of experience fly in, and every letter they reach is like new.
    private void mending() {
        float period = 4.2f, p = cycle(period), each = 2.4f / count;
        IntUnaryOperator since = i -> (int) ((p - 0.7f - i * each) * 1000);
        paint = i -> since.applyAsInt(i) > 0 && p < 3.9f ? colors.shades() : WORN;
        word(i -> since.applyAsInt(i) > 0 ? Math.max(0, 100 - since.applyAsInt(i) / 4) : 0, NONE, i -> since.applyAsInt(i) > 0 && since.applyAsInt(i) < 130 ? -1 : 0);
        for (int i = 0; i < count; i++) {
            float fly = 1 + (p - 0.7f - i * each) / 0.6f;
            if (fly <= 0 || fly >= 1) continue;
            float far = 1 - fly * fly;
            int column = (int) (middle(i) + far * 24 * (rnd(i, 1) > 0.4f ? 1 : -1)), row = (int) (3 - 8 * arc(fly) + far * 3);
            boolean bright = (frame() + i) % 4 < 2;
            sprite(column - 1, row - 1, 1, ".a. aba .a.", bright ? 0xC8F050 : 0x7CD83C, 0xFFFFC0);
        }
    }

    // It takes hit after hit and cracks, but it never breaks.
    private void unbreaking() {
        float p = cycle(4);
        int hits = p < 0.5f ? 0 : p < 1 ? 1 : p < 1.5f ? 2 : p < 2.5f ? 3 : 0;
        float since = hits == 0 ? 1 : p - hits * 0.5f;
        int spot = (int) (rnd(hits, turn(4)) * width);
        float shine = (p - 2.5f) * 120;
        word(p > 2.4f ? near(shine, 14) : since < 0.08f ? i -> 60 : NONE, i -> since < 0.15f ? Math.floorMod(frame() + i, 2) : 0, NONE);
        if (p < 2.6f || p < 3.6f && shine < width) {
            int cracks = p >= 2.5f ? 3 : hits;
            for (int k = 0; k < cracks * width / 14; k++) {
                int from = (int) (Mth.frac(k * 0.618f + 0.1f) * (width - 2));
                if (p > 2.5f && from < shine) continue;
                for (int j = 0; j < 3; j++) pixel(from + (j + 1) / 2, (int) (rnd(k, 4) * 5) + j, 0x1A0E08, 0.9f);
            }
        }
        for (int i = 0; i < 6 && since < 0.35f; i++) {
            float way = i * 1.05f, far = 2 + since * 22;
            pixel((int) (spot + Mth.cos(way) * far), (int) (3 + Mth.sin(way) * far * 0.8f), i % 2 == 0 ? 0xFFFFFF : 0xFFC878, 1 - since / 0.35f);
        }
    }

    // A pickaxe rushes over the letters.
    private void efficiency() {
        float speed = 11;
        int at = Math.floorMod((int) (t * speed), count + 3);
        float hit = t * speed - (int) (t * speed);
        word(i -> i == at ? 100 : i == at - 1 ? 60 : i == at - 2 ? 25 : 0, NONE, i -> i == at ? 1 : 0);
        if (at >= count) return;
        int column = middle(at);
        for (int i = 0; i < 4; i++) pixel((int) (column + (i - 1.5f) * (1 + hit * 5)), (int) (-1 - 3 * arc(hit) * rnd(i, at)), i % 2 == 0 ? 0xFFF4B0 : 0xC09050, 1 - hit * 0.5f);
        if (hit < 0.5f) sprite(column - 5, -3, 1, "....a... .....a.. bbbbba.. .....a.. ....a...", 0x5CE8E0, 0x8A6238);
        else sprite(column - 5, -4, 1, "..aaa. ....ba ...b.a ..b... .b....", 0x5CE8E0, 0x8A6238);
    }

    // The letters roll through ores, and every find turns into three.
    private void fortune() {
        int roll = (int) (t * 5);
        paint = i -> ORES[Math.floorMod(i * 2 - roll / 2 + (int) (rnd(i, 1) * 5), ORES.length)];
        float period = 1.7f, p = cycle(period);
        int turn = turn(period), kind = Math.floorMod(turn, 4), from = middle((int) (rnd(turn, 2) * count));
        word(near(cycle(1.7f) * 75 - 12, 9), NONE, i -> Math.abs(middle(i) - from) < 4 && during(p, 0.3f, 0.45f) ? -2 : 0);
        if (during(p, 0.1f, 0.45f)) gem(from - 1, (int) (2 - 6 * ramp(p, 0.1f, 0.4f)), kind, 1);
        float fly = (p - 0.45f) / 0.9f;
        if (fly > 0 && fly < 1) for (int k = -1; k <= 1; k++) gem((int) (from - 1 + k * 15 * ease(fly)), (int) (-3 + 13 * fly * fly - (k == 0 ? 0 : arc(fly))), kind, fly > 0.75f ? 0.5f : 1);
    }

    private void gem(int column, int row, int kind, float alpha) {
        int[] ore = ORES[kind];
        sprite(column, row, alpha, kind == 1 ? "ab. bac .bc" : kind == 2 ? ".a. abc abc .c." : ".a. abc .c.", ore[0], ore[1], ore[3]);
    }

    // A thread of silk winds itself gently around the word.
    private void silkTouch() {
        thread(false);
        word(i -> (int) (45 + 45 * Mth.sin(t * 1.6f - i * 0.35f)), NONE, NONE);
        thread(true);
    }

    private void thread(boolean front) {
        int head = (int) (ease(ramp(cycle(5), 0.2f, 2.4f)) * (width + 10)), tail = (int) (ease(ramp(cycle(5), 3, 4.8f)) * (width + 10));
        for (int column = tail; column < head; column++) {
            float way = column * 0.32f;
            if (Mth.cos(way) > 0 != front) continue;
            pixel(column - 5, Math.round(3.5f + 5 * Mth.sin(way)), front ? 0xFFFFFF : 0xB8A8C0, front ? 0.95f : 0.7f);
        }
        if (front && head < width + 10 && head > 0) sprite(head - 6, Math.round(2.5f + 5 * Mth.sin(head * 0.32f)), 1, "a.a .b. a.a", 0xFFE8FF, 0xFFFFFF);
    }

    // ---- Bows and crossbows ----

    // Drawn back like a bow until it glows, then let go.
    private void power() {
        float p = cycle(2.6f), pull = p < 1.4f ? ramp(p, 0.3f, 1.3f) : 0, off = p - 1.4f;
        glow = off > 0 && off < 0.15f ? 0xFFFFFF : 0xFF3020;
        word(i -> off > 0 ? (int) (100 - off * 260) : (int) (pull * 85), i -> off > 0 && off < 0.4f ? Math.round(2.5f * (float) Math.exp(-7 * off) * Mth.cos(off * 24)) : -Math.round(pull * i * 0.32f)
                + (pull == 1 ? Math.floorMod(frame() + i, 2) : 0), NONE);
        if (pull > 0) arrow((int) (width - 4 - pull * count * 0.32f - pull * 3), 2, 1, pull);
        if (off > 0 && off < 0.4f) {
            int column = (int) (width - 4 + off * 220);
            arrow(column, 2, 1, 1);
            for (int k = 0; k < 14; k++) pixel(column - k, 3, 0xFF6040, 0.8f * (1 - k / 14f));
        }
    }

    // An arrow goes along the word and shoves every letter out of its way.
    private void punch() {
        float p = cycle(2.4f);
        int tip = (int) (ramp(p, 0.4f, 0.95f) * (width + 34)) - 14;
        IntUnaryOperator since = i -> p < 0.4f ? -1 : (int) ((p - 0.4f - (start(i) + 14) / (width + 34f) * 0.55f) * 1000);
        word(i -> since.applyAsInt(i) < 0 ? 0 : 100 - since.applyAsInt(i) / 3, i -> {
            float s = since.applyAsInt(i) / 1000f;
            return s < 0 || s > 0.7f ? 0 : Math.round(3 * (1 - s / 0.7f));
        }, i -> {
            float s = since.applyAsInt(i) / 1000f;
            return s < 0 || s > 0.7f ? 0 : Math.round((i % 2 == 0 ? -3 : 2) * arc(s / 0.7f));
        });
        if (during(p, 0.4f, 0.95f)) arrow(tip - 7, 2, 1, 1);
    }

    // A burning arrow flies past and sets the letters on fire. They burn down slowly.
    private void flame() {
        float p = cycle(3.4f);
        int tip = (int) (ramp(p, 0.3f, 1) * (width + 30)) - 10, frame = frame();
        IntUnaryOperator heat = i -> {
            float since = p - 0.3f - (start(i) + 10) / (width + 30f) * 0.7f;
            return since < 0 ? (int) (100 * Math.max(0, 1 - (p + 0.6f) / 0.8f)) : (int) (100 * Math.min(1, Math.max(0, 1.6f - since / 1.2f)));
        };
        for (int i = 0; i < count; i++) {
            int now = heat.applyAsInt(i);
            grow(i, true, column -> flame(column, frame, now / 100f), 0xE8501A, 0xC4300F, 0x8E1C0A);
        }
        paint = i -> heat.applyAsInt(i) > 15 ? HOT : EMBER;
        word(i -> Math.abs(middle(i) - tip) < 6 ? 80 : 0, NONE, NONE);
        if (!during(p, 0.3f, 1)) return;
        arrow(tip - 7, -4, 1, 1);
        for (int k = 0; k < 10; k++) pixel(tip - 3 - k, -4 + (int) (rnd(k, frame) * 3), k < 3 ? 0xFFF080 : k < 6 ? 0xFF8A20 : 0xC4300F, 1 - k / 11f);
    }

    // Two lights follow each other around the word on an endless loop.
    private void infinity() {
        loop(false);
        word(i -> (int) (30 + 30 * Mth.sin(t * 2.5f - i * 0.4f)), NONE, NONE);
        loop(true);
    }

    private void loop(boolean front) {
        for (int comet = 0; comet < 2; comet++) {
            for (int k = 60; k >= 0; k--) {
                float way = t * 2 + comet * Mth.PI - k * 0.028f;
                // One half of the loop passes in front of the letters and the other half behind them.
                if (Mth.sin(way) > 0 != front) continue;
                pixel((int) (width / 2f + Mth.cos(way) * (width / 2f + 4)), Math.round(3.5f + 5 * Mth.sin(way * 2)), k < 3 ? 0xFFFFFF : k < 20 ? 0xE0A0FF : 0x9048E0, (1 - k / 61f) * (front ? 1 : 0.6f));
            }
        }
    }

    // One shot turns into three, and so does the word.
    private void multishot() {
        float p = cycle(2.6f), out = ramp(p, 0.5f, 0.75f) - ramp(p, 1.5f, 1.75f);
        int apart = Math.round(3 * ease(Mth.clamp(out, 0, 1)));
        if (apart > 0) {
            for (int i = 0; i < count; i++) {
                letter(i, apart, -apart, paint.apply(i)[2], 0.4f, false);
                letter(i, apart, apart, paint.apply(i)[3], 0.4f, false);
            }
        }
        word(i -> during(p, 0.5f, 0.65f) ? 80 : 0, NONE, NONE);
        float fly = ramp(p, 0.55f, 1.25f);
        if (fly > 0 && fly < 1) for (int k = -1; k <= 1; k++) arrow((int) (fly * (width + 30)) - 12, 2 + Math.round(k * 5 * fly), 1, 1);
    }

    // An arrow goes straight through every letter, and the hole closes behind it.
    private void piercing() {
        float p = cycle(2.6f);
        int tip = (int) (ramp(p, 0.4f, 1.2f) * (width + 34)) - 12;
        IntUnaryOperator open = i -> {
            float since = p - 0.4f - (start(i) + 12) / (width + 34f) * 0.8f;
            return p < 0.4f || since < 0 || since > 0.75f ? 0 : since < 0.5f ? 2 : 1;
        };
        clip(-6, -6, width + 8, 4);
        word(near(tip, 10), NONE, i -> -open.applyAsInt(i));
        unclip();
        clip(-6, 4, width + 8, 14);
        word(near(tip, 10), NONE, i -> open.applyAsInt(i) == 0 ? 0 : 1);
        unclip();
        if (!during(p, 0.4f, 1.2f)) return;
        arrow(tip - 7, 2, 1, 1);
        for (int k = 0; k < 16; k++) pixel(tip - 9 - k, 3, 0xFFFFFF, 0.6f * (1 - k / 16f));
    }

    // Charges in no time, clicks, and starts over.
    private void quickCharge() {
        float p = cycle(1.5f), full = ramp(p, 0.1f, 0.85f);
        int bar = (int) (full * width);
        boolean click = during(p, 0.85f, 1.05f);
        word(i -> click ? 100 : middle(i) < bar ? 45 : 0, NONE, i -> click ? -1 : p < 0.85f && Math.abs(middle(i) - bar) < 4 && full > 0 ? -1 : 0);
        float left = 1 - ramp(p, 1.15f, 1.4f);
        for (int column = 0; column < width; column++) {
            pixel(column, 9, 0x3A2A18, 0.8f);
            if (column < bar) pixel(column, 9, click ? 0xFFFFFF : column > bar - 4 ? 0xFFFFD0 : 0xFFA030, left);
        }
        if (click) for (int side = 0; side < 2; side++) sprite(side == 0 ? -4 : width + 1, 7, 1, "a.a .a. a.a", 0xFFF0A0);
    }

    private void arrow(int column, int row, int side, float alpha) {
        sprite(column, row, alpha, side > 0 ? "cc...a.. .bbbbbba cc...a.." : "..a...cc abbbbbb. ..a...cc", 0xE0E4E8, 0x9A7040, 0xFFFFFF);
    }

    // ---- Tridents and fishing rods ----

    // A trident goes through the word and leaves bubbles.
    private void impaling() {
        float p = cycle(2.6f), fly = ramp(p, 0.4f, 1);
        int column = (int) (fly * (width + 40)) - 16;
        var near = fly > 0 && fly < 1 ? near(column + 9, 13) : NONE;
        if (fly > 0 && fly < 1) trident(column, 1);
        word(near, i -> near.applyAsInt(i) > 30 ? 2 : 0, i -> near.applyAsInt(i) > 55 ? i % 2 == 0 ? -2 : 2 : 0);
        for (int i = 0; i < width / 6; i++) {
            float up = (p - 0.45f - (i * 6 + 16) / (width + 40f) * 0.6f) / 0.9f;
            if (up > 0 && up < 1) pixel((int) (i * 6 + 2 * rnd(i, 1) + Mth.sin(up * 8 + i)), (int) (5 - up * 9), i % 2 == 0 ? 0xE8FEFF : 0x6CD8E8, 1 - up);
        }
    }

    // Thrown away, and it always comes back.
    private void loyalty() {
        float p = cycle(3), out = ramp(p, 0.4f, 1.1f), back = ramp(p, 1.4f, 2.1f);
        int way = width + 24;
        boolean flying = out > 0 && back < 1;
        int column = (int) ((ease(out) - back * back) * way) - 12;
        if (flying) trident(column, 1);
        var near = flying ? near(back > 0 ? column : column + 10, 12) : NONE;
        word(near, i -> back > 0.9f && back < 1 && i < 3 ? 1 : 0, i -> near.applyAsInt(i) > 40 ? -1 : 0);
        if (back > 0 && back < 1) for (int k = 0; k < 10; k++) pixel(column + 13 + k * 2, 3 + Math.round(1.5f * Mth.sin(k + t * 20)), k % 2 == 0 ? 0xFFFFFF : 0x58E0C8, 0.9f - k * 0.09f);
        float hold = (p - 2.1f) / 0.4f;
        if (hold > 0 && hold < 1) for (int i = 0; i < 5; i++) pixel((int) (-2 + 7 * ease(hold) * Mth.cos(i * 0.6f - 1.2f)), (int) (3 + 7 * ease(hold) * Mth.sin(i * 0.6f - 1.2f)), 0xA0FFE8, 1 - hold);
    }

    private void trident(int column, float alpha) {
        sprite(column, 1, alpha, "........aaaa ........a... cbcbcbcbaaab ........a... ........aaaa", 0x8CF0E0, 0x2E8A88, 0x1E5E64);
    }

    // Water spins around the word like a drill.
    private void riptide() {
        spin(false);
        word(i -> (int) (40 * Mth.sin(t * 7 - i * 0.7f)), NONE, i -> Math.round(1.4f * Mth.sin(t * 7 - i * 0.7f)));
        spin(true);
    }

    private void spin(boolean front) {
        for (int column = -5; column < width + 5; column++) {
            // One stream goes around the word, and the other one stays behind it, so the letters can still be read.
            for (int strand = 0; strand < 2; strand++) {
                float way = column * 0.17f - t * 7 + strand * Mth.PI;
                if ((strand == 0 && Mth.cos(way) > 0) != front) continue;
                int row = Math.round(3.5f + 5.4f * Mth.sin(way));
                boolean foam = Math.floorMod(column - (int) (t * 30), 7) < 2;
                pixel(column, row, foam ? 0xFFFFFF : front ? 0x5CC4FF : 0x2468C0, front ? 0.95f : 0.75f);
            }
        }
    }

    // Lightning strikes a letter and runs off along the word.
    private void channeling() {
        float period = 2.2f, p = cycle(period), hit = p - 0.4f;
        int struck = middle((int) (rnd(turn(period), 1) * count)), frame = (int) (t * 18);
        float run = hit * 130;
        word(hit < 0 ? NONE : i -> hit < 0.1f ? 100 : (int) (Mth.clamp(100 - Math.abs(Math.abs(middle(i) - struck) - run) * 6, 0, 100)), NONE,
                i -> hit > 0 && hit < 0.6f && Math.abs(Math.abs(middle(i) - struck) - run) < 6 ? rnd(i, frame) > 0.5f ? -1 : 1 : 0);
        if (hit > 0 && hit < 0.3f && frame % 3 != 2) {
            int column = struck;
            for (int row = 1; row >= -6; row--) {
                pixel(column, row, 0xFFFFFF, 1);
                pixel(column + 1, row, 0xB8A0FF, 0.8f);
                column += (int) (rnd(row, turn(period)) * 3) - 1;
            }
        }
        if (hit > 0 && hit < 0.8f) {
            for (int side = -1; side <= 1; side += 2) {
                for (int k = 0; k < 9; k++) {
                    int column = (int) (struck + side * (run - k));
                    if (column >= 0 && column < width && run > k) pixel(column, 3 + Math.round((rnd(column, frame) - 0.5f) * 8), k < 3 ? 0xFFFFFF : 0xC8B4FF, 1 - k / 10f);
                }
            }
        }
    }

    // The letters float on the waves, and luck glitters all over them.
    private void luckOfTheSea() {
        word(near(cycle(3) * 50 - 15, 12), NONE, i -> Math.round(1.4f * Mth.sin(t * 2.6f - i * 0.55f)));
        for (int column = -3; column < width + 3; column++) pixel(column, 9 + Math.round(0.9f * Mth.sin(t * 2.6f - column * 0.1f)), Math.floorMod(column + (int) (t * 6), 9) < 3 ? 0xC8F4FF : 0x2C88C8, 0.85f);
        for (int i = 0; i < 2; i++) {
            float life = t * 0.8f + i / 2f;
            int turn = Mth.floor(life);
            float q = life - turn;
            int column = (int) (rnd(turn, i + 2) * (width - 4)), row = (int) (rnd(turn, i + 7) * 2) - 4;
            // A four-leaf clover that opens and closes.
            if (q > 0.2f && q < 0.8f) sprite(column, row, 1, "ab.ab ba.ba ..c.. ab.ab ba.ba", 0x8CF070, 0x48B848, 0xE8FFB0);
            else sprite(column + 1, row + 1, 1, ".a. aba .a.", 0x48B848, 0xE8FFB0);
        }
    }

    // A hook comes down, and one of the letters bites.
    private void lure() {
        float period = 3, p = cycle(period);
        int caught = (int) (rnd(turn(period), 1) * count);
        while (caught > 0 && end(caught) - start(caught) < 5) caught--;
        int bite = caught, column = middle(bite);
        int pulled = during(p, 1.3f, 2.1f) ? -Math.round(3 * ease(ramp(p, 1.3f, 1.55f))) : 0;
        int jerk = during(p, 0.8f, 1.3f) ? Math.floorMod(frame(), 2) : during(p, 1.5f, 2.1f) ? Math.floorMod(frame() / 2, 2) : 0;
        word(i -> i == bite && during(p, 0.8f, 2.1f) ? 60 : 0, i -> i == bite ? jerk : 0, i -> i == bite ? pulled + (during(p, 0.8f, 1.3f) ? jerk : 0) : 0);
        int deep = p < 0.8f ? (int) (-8 + 8 * ramp(p, 0.2f, 0.7f)) : p < 2.1f ? pulled : (int) (-4 - 6 * ramp(p, 2.1f, 2.4f));
        for (int row = -6; row < deep - 1; row++) pixel(column + jerk, row, 0xE8E8E8, 0.9f);
        sprite(column + jerk - 1, deep - 2, 1, ".a. .b. b.b .bb", 0xFF4040, 0xE0E8F0);
        float splash = (p - 2.1f) / 0.5f;
        if (splash > 0 && splash < 1) for (int i = 0; i < 8; i++) pixel((int) (column + (i - 3.5f) * 3 * ease(splash)), (int) (7 - 7 * arc(splash) * (0.4f + 0.6f * rnd(i, 3))), i % 2 == 0 ? 0xFFFFFF : 0x5CBCF0, 1 - splash);
    }
}
