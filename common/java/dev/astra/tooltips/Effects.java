package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/** One small animated effect behind the name of each enchantment. */
final class Effects {

    private static float clipTop = -Float.MAX_VALUE;
    private static float clipBottom = Float.MAX_VALUE;

    private final Mesh mesh;
    private final float x;
    private final float y;
    private final float w;
    private final float t;
    private final float amount;

    private Effects(Mesh mesh, float x, float y, float w, float t, float amount) {
        this.mesh = mesh;
        this.x = x;
        this.y = y;
        this.w = w;
        this.t = t;
        this.amount = amount;
    }

    static void clip(float top, float bottom) {
        clipTop = top;
        clipBottom = bottom;
    }

    static void unclip() {
        clip(-Float.MAX_VALUE, Float.MAX_VALUE);
    }

    record Line(ClientTooltipComponent inner, String id) implements ClientTooltipComponent {

        @Override
        public int getHeight(Font font) {
            return inner.getHeight(font);
        }

        @Override
        public int getWidth(Font font) {
            return inner.getWidth(font);
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            draw(graphics, id, x, y, inner.getWidth(font));
            inner.extractText(graphics, font, x, y);
        }

        @Override
        public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
            inner.extractImage(font, x, y, width, height, graphics);
        }
    }

    private static void draw(GuiGraphicsExtractor graphics, String id, int x, int y, int width) {
        var config = Config.get();
        float alpha = (Tooltips.fade(0xFFFFFFFF) >>> 24) / 255f;
        if (config.amount <= 0 || alpha <= 0.02f) return;
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 8, y - 7, width + 22, 22), alpha);
        float time = config.animation ? (Util.getMillis() % 3_600_000) / 1000f : 0.6f;
        new Effects(mesh, x, y, width, time, config.amount).play(id);
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
        // Elements sharing a layer are reordered by render type, so the name needs a new one to stay on top.
        graphics.nextStratum();
    }

    // Positions below are relative to the top left corner of the text, which is 8 pixels tall.
    private void play(String id) {
        switch (id) {
            case "sharpness" -> {
                float p = cycle(1.8f, 0);
                if (p < 0.45f) {
                    float at = p / 0.45f * (w + 8) - 4;
                    line(at - 3, 10, at + 5, -2, 0xFFFFFF, 0.85f);
                    line(at - 6, 10, at + 2, -2, 0xC8D8FF, 0.35f);
                }
                twinkle(w + 3, 0, 0xFFFFFF, cycle(1.8f, 0.55f));
            }
            case "smite" -> {
                for (int i = 0; i < count(4); i++) {
                    float p = cycle(1.4f, rnd(i, 1));
                    float cx = rnd(i, (int) (t / 1.4f + rnd(i, 1))) * w;
                    float a = Mth.sin(p * Mth.PI);
                    rect(cx, -2, 1, 7, 0xFFE680, a * 0.9f);
                    rect(cx - 2, 0, 5, 1, 0xFFE680, a * 0.9f);
                }
            }
            case "bane_of_arthropods" -> {
                for (int i = 0; i < 3; i++) line(w + 9, -4, w + 1 + i * 3, 8 - i * 4, 0xD8D8E0, 0.3f);
                float drop = 1 + 4 * (0.5f + 0.5f * Mth.sin(t * 1.7f));
                rect(w + 4, -5, 0.5f, drop + 4, 0xE0E0E8, 0.55f);
                rect(w + 3, drop, 3, 3, 0x8A2030, 1);
                for (int leg = 0; leg < 3; leg++) {
                    rect(w + 2 - (leg == 1 ? 1 : 0), drop + leg, 1, 1, 0xC04050, 1);
                    rect(w + 6 + (leg == 1 ? 1 : 0), drop + leg, 1, 1, 0xC04050, 1);
                }
            }
            case "efficiency" -> {
                for (int i = 0; i < count(7); i++) {
                    float p = cycle(0.7f, rnd(i, 2));
                    float at = w + 6 - p * (w + 12);
                    for (int s = 0; s < 6; s++) rect(at + s, rnd(i, 3) * 9 - 1, 1, 1, 0xFFE060, (1 - s / 6f) * Mth.sin(p * Mth.PI) * 0.85f);
                }
            }
            case "silk_touch" -> {
                for (float s = -2; s < w + 4; s++) {
                    rect(s, 4 + 4 * Mth.sin(s * 0.14f + t * 1.6f), 1, 1, 0xFFFFFF, 0.45f);
                    rect(s, 4 + 4 * Mth.sin(s * 0.14f + t * 1.6f + 2.2f), 1, 1, 0xBFE8FF, 0.3f);
                }
            }
            case "fortune" -> {
                for (int i = 0; i < count(5); i++) {
                    float p = cycle(1.6f, rnd(i, 4));
                    float cx = rnd(i, 5) * w;
                    float cy = 9 - p * 12;
                    float a = Mth.sin(p * Mth.PI);
                    rect(cx, cy - 2, 1, 5, 0x40F090, a);
                    rect(cx - 1, cy - 1, 3, 3, 0x20C870, a);
                    rect(cx, cy - 1, 1, 1, 0xE0FFF0, a);
                }
            }
            case "unbreaking" -> {
                float pulse = 1.5f + 1.5f * Mth.sin(t * 2.4f);
                float glow = 0.55f + 0.25f * Mth.sin(t * 2.4f);
                bracket(-2 - pulse, -2, 1, 1, 0xA8C4E0, glow);
                bracket(w + 1 + pulse, -2, -1, 1, 0xA8C4E0, glow);
                bracket(-2 - pulse, 9, 1, -1, 0xA8C4E0, glow);
                bracket(w + 1 + pulse, 9, -1, -1, 0xA8C4E0, glow);
            }
            case "mending" -> {
                for (int i = 0; i < count(5); i++) {
                    float p = cycle(1.5f, i / 5f);
                    float ease = p * p;
                    float cx = Mth.lerp(ease, w + 12, w * rnd(i, 6));
                    float cy = Mth.lerp(ease, rnd(i, 7) * 16 - 6, 4) + Mth.sin(p * 9) * 1.5f;
                    float a = Math.min(1, p * 5) * (1 - ease * ease);
                    rect(cx - 1, cy, 3, 1, 0x80FF20, a);
                    rect(cx, cy - 1, 1, 3, 0x80FF20, a);
                    rect(cx, cy, 1, 1, 0xF0FF90, a);
                }
            }
            case "looting" -> {
                for (int i = 0; i < count(4); i++) {
                    float p = cycle(1.3f, rnd(i, 8));
                    float cx = rnd(i, 9) * w;
                    float cy = -4 + p * p * 13;
                    float half = 0.5f + 1.5f * Math.abs(Mth.cos(t * 7 + i));
                    float a = Math.min(1, (1 - p) * 4);
                    rect(cx - half, cy, half * 2, 3, 0xF5B820, a);
                    rect(cx - half, cy, half * 2, 1, 0xFFF0A0, a);
                }
            }
            case "fire_aspect" -> {
                for (float s = 0; s < w; s += 2) {
                    float h = 2 + 4 * Math.abs(Mth.sin(s * 0.7f + t * 7) * Mth.sin(s * 0.23f - t * 4.3f));
                    rect(s, 9 - h, 2, h, 0xFF6010, 0.4f);
                    rect(s, 9 - h / 2, 2, h / 2, 0xFFC830, 0.6f);
                }
            }
            case "flame" -> {
                float p = cycle(1.7f, 0);
                float head = p * (w + 30) - 8;
                for (int s = 0; s < 14; s++) {
                    float fade = 1 - s / 14f;
                    rect(head - s * 1.5f, 4 + Mth.sin(s * 1.3f + t * 18) * s * 0.18f, 2, 1 + fade * 2, s < 5 ? 0xFFD040 : 0xF05010, fade);
                }
                rect(head + 1, 3, 3, 3, 0xFFF4C0, 1);
                rise(count(3), 0xFF9020, 1.1f, 20);
            }
            case "knockback" -> {
                float p = cycle(1.1f, 0);
                for (int i = 0; i < 3; i++) {
                    float at = w - 8 + p * 14 + i * 4;
                    float a = (1 - p) * (1 - i * 0.25f);
                    line(at, 0, at + 3, 4, 0xF0F0F0, a);
                    line(at + 3, 4, at, 8, 0xF0F0F0, a);
                }
            }
            case "punch" -> {
                for (int i = 0; i < 2; i++) {
                    float p = cycle(1.2f, i * 0.5f);
                    ring(w + 3, 4, 1 + p * 8, 0xFFB070, (1 - p) * 0.9f);
                }
                rect(w + 2, 3, 3, 3, 0xFFF0E0, 1 - cycle(0.6f, 0));
            }
            case "sweeping_edge" -> {
                float p = cycle(1.5f, 0);
                if (p < 0.55f) {
                    float sweep = p / 0.55f;
                    for (int s = 0; s < 22; s++) {
                        float u = sweep - s * 0.018f;
                        if (u < 0 || u > 1) continue;
                        float a = 1 - s / 22f;
                        rect(u * (w + 6) - 3, 9 - Mth.sin(u * Mth.PI) * 11, 2, 1 + a * 2, 0xFFFFFF, a * 0.8f);
                    }
                }
            }
            case "power" -> {
                float p = cycle(1.6f, 0);
                if (p < 0.7f) {
                    float in = 1 - p / 0.7f;
                    for (int i = 0; i < 8; i++) {
                        float angle = i * Mth.TWO_PI / 8 + t;
                        rect(w + 4 + Mth.cos(angle) * in * 9, 4 + Mth.sin(angle) * in * 7, 1, 1, 0xFF70A0, 1 - in * 0.5f);
                    }
                    rect(w + 3, 3, 2, 2, 0xFFD0E0, 1 - in);
                } else {
                    float out = (p - 0.7f) / 0.3f;
                    line(w + 4 - out * (w + 6), 4, w + 4 - out * out * (w + 6), 4, 0xFF90B8, 1 - out);
                    ring(w + 4, 4, 1 + out * 6, 0xFFD0E0, 1 - out);
                }
            }
            case "infinity" -> {
                for (int i = 0; i < 26; i++) {
                    float angle = t * 3 - i * 0.14f;
                    float a = 1 - i / 26f;
                    float shrink = 1 + Mth.sin(angle) * Mth.sin(angle);
                    rect(w / 2 + Mth.cos(angle) * (w / 2 + 3) / shrink, 4 + Mth.sin(angle) * Mth.cos(angle) * 13 / shrink, 1, 1, 0xC090FF, a);
                }
            }
            case "multishot" -> {
                float p = cycle(1.3f, 0);
                for (int i = -1; i <= 1; i++) {
                    float at = -4 + p * (w + 10);
                    float cy = 4 + i * p * 7;
                    float a = Mth.sin(p * Mth.PI);
                    line(at - 6, cy - i * 1.5f, at, cy, 0xE8D0A0, a * 0.8f);
                    rect(at, cy - 1, 2, 2, 0xFFFFFF, a);
                }
            }
            case "piercing" -> {
                float p = cycle(1.4f, 0);
                float at = -8 + Math.min(1, p * 1.8f) * (w + 18);
                line(-4, 4, at, 4, 0x60E0E0, 0.5f * (1 - p));
                if (p < 0.56f) {
                    rect(at - 3, 3, 4, 3, 0xC0FFFF, 1);
                    rect(at + 1, 4, 2, 1, 0xFFFFFF, 1);
                }
                for (int i = 0; i < 3; i++) {
                    float hit = w * (0.2f + i * 0.3f);
                    float since = p - (hit + 8) / (w + 18) / 1.8f;
                    if (since > 0 && since < 0.3f) {
                        rect(hit, 4 - since * 22, 1, 2, 0x80F0F0, 1 - since / 0.3f);
                        rect(hit, 4 + since * 22, 1, 2, 0x80F0F0, 1 - since / 0.3f);
                    }
                }
            }
            case "quick_charge" -> {
                float p = cycle(0.9f, 0);
                float fill = Math.min(1, p * 1.4f);
                rect(0, 9, w, 1, 0x604020, 0.6f);
                rect(0, 9, w * fill, 1, 0xFFB830, 1);
                if (fill >= 1) rect(-1, -1, w + 2, 10, 0xFFE090, (1 - p) * 1.2f);
            }
            case "channeling" -> {
                float p = cycle(1.9f, 0);
                if (p < 0.3f) {
                    int strike = (int) (t / 1.9f);
                    float px = rnd(strike, 10) * w;
                    float py = -7;
                    float a = 1 - p / 0.3f;
                    for (int s = 1; s <= 4; s++) {
                        float nx = px + (rnd(strike * 7 + s, 11) - 0.5f) * 9;
                        float ny = -7 + s * 4;
                        line(px, py, nx, ny, 0xD0F0FF, a);
                        line(px + 1, py, nx + 1, ny, 0x50A0FF, a * 0.6f);
                        px = nx;
                        py = ny;
                    }
                    rect(-1, -1, w + 2, 10, 0x70B0FF, a * 0.18f);
                }
            }
            case "impaling" -> {
                float p = cycle(1.5f, 0);
                float up = p < 0.2f ? p / 0.2f : p < 0.5f ? 1 : Math.max(0, 1 - (p - 0.5f) / 0.3f);
                for (int i = 0; i < 3; i++) {
                    float cx = w * (0.18f + i * 0.32f);
                    float top = 11 - up * 9;
                    rect(cx, top, 1, 11 - top, 0x50C8B0, up);
                    rect(cx - 2, top + 2, 1, 9 - top, 0x50C8B0, up);
                    rect(cx + 2, top + 2, 1, 9 - top, 0x50C8B0, up);
                    rect(cx - 2, top + 4, 5, 1, 0xA0F0E0, up);
                }
            }
            case "loyalty" -> {
                for (int i = 0; i < 16; i++) {
                    float angle = t * 3.2f - i * 0.13f;
                    float a = 1 - i / 16f;
                    rect(w / 2 - Mth.cos(angle) * (w / 2 + 4), 4 + Mth.sin(angle) * 6, i == 0 ? 3 : 1.5f, i == 0 ? 2 : 1, i == 0 ? 0xE0FFF8 : 0x40C0B0, a);
                }
            }
            case "riptide" -> {
                for (float s = -3; s < w + 4; s += 1.5f) {
                    float angle = s * 0.22f - t * 8;
                    float depth = 0.55f + 0.45f * Mth.cos(angle);
                    rect(s, 4 + Mth.sin(angle) * 6, 2, 1, 0x40A8FF, depth);
                    rect(s, 4 - Mth.sin(angle) * 6, 1, 1, 0xC0E8FF, 1 - depth);
                }
            }
            case "respiration" -> {
                for (int i = 0; i < count(7); i++) {
                    float p = cycle(1.9f, rnd(i, 12));
                    float cx = rnd(i, 13) * w + Mth.sin(p * 12 + i) * 1.5f;
                    float cy = 10 - p * 15;
                    float size = i % 3 == 0 ? 2 : 1;
                    float a = Math.min(1, (1 - p) * 3);
                    ring(cx, cy, size, 0xB0E8FF, a);
                    rect(cx - 0.5f, cy - 0.5f, 1, 1, 0xFFFFFF, a * 0.6f);
                }
            }
            case "aqua_affinity" -> {
                for (float s = -2; s < w + 3; s++) {
                    float top = 6 + 1.8f * Mth.sin(s * 0.3f + t * 3);
                    rect(s, top, 1, 1, 0xA0E0FF, 0.9f);
                    rect(s, top + 1, 1, 10 - top, 0x2080E0, 0.35f);
                }
            }
            case "depth_strider" -> {
                int steps = Math.max(2, (int) (w / 9));
                float p = cycle(2.4f, 0) * (steps + 3);
                for (int i = 0; i < steps; i++) {
                    float age = p - i;
                    if (age < 0 || age > 3) continue;
                    float cx = i * w / steps + 2;
                    float cy = i % 2 == 0 ? 7 : 9;
                    float a = 1 - age / 3;
                    rect(cx, cy, 3, 2, 0x3090D0, a);
                    rect(cx + 4, cy, 1, 2, 0x3090D0, a);
                    ring(cx + 2, cy + 1, 1 + age * 2, 0x80D0FF, a * 0.6f);
                }
            }
            case "frost_walker" -> {
                float p = cycle(3f, 0);
                float reach = Math.min(1, p * 2) * (w + 4);
                float fade = p > 0.8f ? (1 - p) * 5 : 1;
                rect(-2, 8.5f, reach, 1.5f, 0xB0E0FF, 0.7f * fade);
                for (int i = 0; i * 6 < reach - 2; i++) {
                    float h = 2 + rnd(i, 14) * 5;
                    rect(i * 6, 9 - h, 1, h, 0xE8F8FF, 0.85f * fade);
                    rect(i * 6 - 1, 9 - h / 2, 3, 1, 0x90D0FF, 0.85f * fade);
                }
            }
            case "feather_falling" -> {
                for (int i = 0; i < count(4); i++) {
                    float p = cycle(2.6f, rnd(i, 15));
                    float swayed = Mth.sin(p * 9 + i);
                    float cx = rnd(i, 16) * w + swayed * 4;
                    float cy = -6 + p * 16;
                    float a = Mth.sin(p * Mth.PI);
                    line(cx - 2, cy + 1 + swayed, cx + 2, cy - 1 - swayed, 0xFFFFFF, a);
                    line(cx - 1, cy + 2 + swayed, cx + 2, cy - swayed, 0xD0D0E0, a * 0.7f);
                }
            }
            case "soul_speed" -> {
                for (int i = 0; i < count(5); i++) {
                    float p = cycle(1.5f, rnd(i, 17));
                    float base = rnd(i, 18) * w;
                    for (int s = 0; s < 6; s++) {
                        float q = p - s * 0.035f;
                        if (q < 0) break;
                        rect(base + Mth.sin(q * 14 + i) * 2, 10 - q * 16, s == 0 ? 2 : 1, s == 0 ? 2 : 1, s == 0 ? 0xC0FFFF : 0x30D0D0, (1 - s / 6f) * (1 - q));
                    }
                }
            }
            case "swift_sneak" -> {
                rect(-2, -1, w + 4, 11, 0x022428, 0.35f + 0.2f * Mth.sin(t * 1.3f));
                for (int i = 0; i < count(9); i++) {
                    float a = Math.max(0, Mth.sin(t * 2 + i * 2.3f));
                    float cx = rnd(i, 19) * w;
                    float cy = rnd(i, 20) * 9;
                    rect(cx, cy, 1, 1, 0x20E0D0, a);
                    rect(cx - 1, cy, 3, 1, 0x109890, a * a * 0.5f);
                }
            }
            case "thorns" -> {
                float grown = Math.min(1, cycle(3.2f, 0) * 2) * (w + 4);
                for (float s = 0; s < grown; s++) {
                    float vine = 8.5f + Mth.sin(s * 0.35f);
                    rect(s - 2, vine, 1, 1, 0x3C8828, 1);
                    if ((int) s % 7 == 3) {
                        int up = (int) s % 14 == 3 ? -1 : 1;
                        rect(s - 2, vine + up, 1, 1, 0x80C850, 1);
                        rect(s - 1, vine + up * 2, 1, 1, 0xE8F0C0, 1);
                    }
                }
            }
            case "protection" -> {
                for (int i = 0; i < 24; i++) {
                    float u = i / 23f;
                    float a = 0.25f + 0.75f * Math.max(0, 1 - Math.abs(u - cycle(1.6f, 0) * 1.4f + 0.2f) * 5);
                    rect(u * (w + 6) - 3, 1 - Mth.sin(u * Mth.PI) * 5, 2, 1, 0x80B0FF, a);
                }
                shield(w + 5, 1, 0.65f + 0.35f * Mth.sin(t * 2));
            }
            case "fire_protection" -> {
                rect(-2, -2, w + 4, 1, 0xFFD090, 0.55f);
                for (int i = 0; i < count(5); i++) {
                    float p = cycle(1.1f, rnd(i, 21));
                    float cx = rnd(i, 22) * w + (p > 0.5f ? (p - 0.5f) * 14 * (rnd(i, 23) - 0.5f) : 0);
                    float cy = -2 - Math.abs(p - 0.5f) * 11;
                    rect(cx, cy, 2, 2, p < 0.5f ? 0xFF7010 : 0x906050, 1 - p * 0.7f);
                    if (p > 0.47f && p < 0.6f) rect(cx - 2, -2, 6, 1, 0xFFF0C0, 1);
                }
            }
            case "blast_protection" -> {
                float p = cycle(1.5f, 0);
                rect(-3, -2, 1, 12, 0xC0C8D8, 0.8f);
                for (int i = 0; i < 9; i++) {
                    float angle = (i - 4) * 0.32f;
                    float reach = Math.min(1, p * 2) * (6 + rnd(i, 24) * 8);
                    rect(-4 - Mth.cos(angle) * reach, 4 + Mth.sin(angle) * reach, 2, 2, i % 2 == 0 ? 0xFF9030 : 0x909090, 1 - p);
                }
                ring(-4, 4, p * 7, 0xFFE0A0, 1 - p * 1.5f);
            }
            case "projectile_protection" -> {
                for (int i = 0; i < count(3); i++) {
                    float p = cycle(1.3f, i / 3f);
                    float cy = rnd(i, 25) * 8;
                    float side = w + 3;
                    if (p < 0.5f) {
                        float at = side + (0.5f - p) * 24;
                        line(at, cy, at + 5, cy, 0xD8C8A0, p * 2);
                        rect(at - 1, cy, 2, 1, 0xFFFFFF, p * 2);
                    } else {
                        float q = (p - 0.5f) * 2;
                        float at = side + q * 6;
                        line(at, cy + q * q * 8, at + 3, cy + q * q * 8 - 3, 0xD8C8A0, 1 - q);
                        if (q < 0.2f) rect(side - 1, cy - 2, 1, 5, 0xFFFFFF, 1);
                    }
                }
            }
            case "lure" -> {
                float bob = Mth.sin(t * 2.6f) * 1.5f + (cycle(2.8f, 0) < 0.12f ? 3 : 0);
                line(w - 4, -6, w + 5, 2 + bob, 0xE0E0E0, 0.6f);
                rect(w + 4, 2 + bob, 3, 2, 0xE83028, 1);
                rect(w + 4, 4 + bob, 3, 2, 0xF0F0F0, 1);
                ring(w + 5.5f, 6, 2 + cycle(1.4f, 0) * 5, 0x80C0FF, (1 - cycle(1.4f, 0)) * 0.6f);
            }
            case "luck_of_the_sea" -> {
                for (int i = 0; i < count(3); i++) {
                    float p = cycle(2.8f, i / 3f);
                    float cx = -6 + p * (w + 14);
                    float cy = 1 + i * 3 + Mth.sin(t * 3 + i * 2) * 1.5f;
                    int color = i == 1 ? 0xF0A050 : 0x50C0E0;
                    float a = Math.min(1, Mth.sin(p * Mth.PI) * 2);
                    rect(cx, cy, 4, 2, color, a);
                    rect(cx + 4, cy + 0.5f, 1, 1, color, a);
                    rect(cx - 1, cy - 1 + Mth.sin(t * 12 + i) * 0.5f, 1, 4, color, a * 0.8f);
                    rect(cx + 3, cy, 1, 1, 0x102030, a);
                }
            }
            case "density" -> {
                float p = cycle(1.5f, 0);
                float cx = w + 2;
                float fall = Math.min(1, p / 0.45f);
                rect(cx, -7 + fall * fall * 11, 6, 5, 0x707888, p > 0.85f ? (1 - p) / 0.15f : 1);
                rect(cx, -7 + fall * fall * 11, 6, 1, 0xB8C0D0, p > 0.85f ? (1 - p) / 0.15f : 1);
                if (p > 0.45f) {
                    float q = (p - 0.45f) / 0.55f;
                    for (int i = 1; i <= 4; i++) {
                        rect(cx - q * i * 7, 9 - Mth.sin(q * Mth.PI) * i, 2, 1, 0xC8B898, 1 - q);
                        rect(cx + 5 + q * i * 2, 9 - Mth.sin(q * Mth.PI) * i, 2, 1, 0xC8B898, 1 - q);
                    }
                }
            }
            case "breach" -> {
                float p = cycle(2.2f, 0);
                float spread = Math.min(1, p * 2.5f);
                float a = p > 0.7f ? (1 - p) / 0.3f : 1;
                for (int side = -1; side <= 1; side += 2) {
                    float px = w / 2;
                    float py = 4;
                    for (int s = 1; s <= 5 && s <= spread * 5 + 1; s++) {
                        float nx = w / 2 + side * s * (w / 2 + 3) / 5;
                        float ny = 4 + (rnd(s * side, 26) - 0.5f) * 11;
                        line(px, py, nx, ny, 0xFF9A50, a * 0.85f);
                        if (s % 2 == 0) line(px, py, px + side * 3, py + (s == 2 ? -5 : 5), 0xFF9A50, a * 0.6f);
                        px = nx;
                        py = ny;
                    }
                }
            }
            case "wind_burst" -> {
                for (int i = 0; i < count(3); i++) {
                    float p = cycle(1.4f, i / 3f);
                    float cx = -6 + p * (w + 8);
                    float cy = 1 + i * 3.5f;
                    float a = Mth.sin(p * Mth.PI);
                    line(cx - 8, cy, cx, cy, 0xD8F0F0, a * 0.6f);
                    for (int s = 0; s < 10; s++) {
                        float angle = Mth.HALF_PI - s * 0.5f;
                        float radius = 3 - s * 0.2f;
                        rect(cx + Mth.cos(angle) * radius, cy - 3 + Mth.sin(angle) * radius, 1, 1, 0xFFFFFF, a);
                    }
                }
            }
            case "lunge" -> {
                float p = cycle(1.2f, 0);
                float ease = 1 - (1 - p) * (1 - p) * (1 - p);
                for (int i = 0; i < 4; i++) {
                    float at = -6 + Math.max(0, ease - i * 0.09f) * (w + 12);
                    float a = (1 - p) * (1 - i * 0.24f);
                    line(at - 7, 4, at, 4, 0xF0D890, a);
                    rect(at, 3, 3, 3, 0xFFF8E0, a);
                    rect(at + 3, 4, 2, 1, 0xFFFFFF, a);
                }
            }
            case "binding_curse" -> {
                float shift = cycle(1.1f, 0) * 8;
                for (float s = -8 + shift; s < w + 2; s += 8) {
                    rect(s, 8, 5, 1, 0xD83038, 0.95f);
                    rect(s, 11, 5, 1, 0x801820, 0.95f);
                    rect(s, 9, 1, 2, 0xD83038, 0.95f);
                    rect(s + 4, 9, 1, 2, 0x801820, 0.95f);
                    rect(s + 4, 9.5f, 5, 1, 0xA82028, 0.95f);
                }
            }
            case "vanishing_curse" -> {
                for (int i = 0; i < count(16); i++) {
                    float p = cycle(1.7f, rnd(i, 27));
                    float size = 2.5f * (1 - p);
                    rect(rnd(i, 28) * w + p * 5, rnd(i, 29) * 9 - p * 6, size, size, i % 3 == 0 ? 0x200828 : 0xB040E0, Mth.sin(p * Mth.PI));
                }
            }
            // Enchantments added by other mods get sparks in a color of their own.
            default -> rise(count(6), Mth.hsvToRgb(Math.floorMod(id.hashCode(), 360) / 360f, 0.55f, 1), 1.6f, 30);
        }
    }

    private void rise(int sparks, int color, float period, int seed) {
        for (int i = 0; i < sparks; i++) {
            float p = cycle(period, rnd(i, seed));
            rect(rnd(i, seed + 1) * w, 9 - p * 14, 1, 1 + (1 - p), color, Mth.sin(p * Mth.PI));
        }
    }

    private void twinkle(float cx, float cy, int color, float p) {
        if (p > 0.4f) return;
        float size = Mth.sin(p / 0.4f * Mth.PI) * 3;
        rect(cx - size, cy, size * 2 + 1, 1, color, 1);
        rect(cx, cy - size, 1, size * 2 + 1, color, 1);
    }

    private void bracket(float cx, float cy, int dx, int dy, int color, float alpha) {
        rect(dx > 0 ? cx : cx - 3, cy, 4, 1, color, alpha);
        rect(cx, dy > 0 ? cy + 1 : cy - 2, 1, 2, color, alpha);
    }

    private void shield(float cx, float cy, float alpha) {
        rect(cx - 3, cy, 7, 3, 0x6090F0, alpha);
        rect(cx - 2, cy + 3, 5, 2, 0x4870D0, alpha);
        rect(cx - 1, cy + 5, 3, 1, 0x3858B0, alpha);
        rect(cx, cy + 1, 1, 4, 0xE0ECFF, alpha);
        rect(cx - 2, cy + 2, 5, 1, 0xE0ECFF, alpha);
    }

    private void ring(float cx, float cy, float radius, int color, float alpha) {
        int points = Math.clamp((int) (radius * 6), 4, 40);
        for (int i = 0; i < points; i++) {
            float angle = i * Mth.TWO_PI / points;
            rect(cx + Mth.cos(angle) * radius - 0.5f, cy + Mth.sin(angle) * radius - 0.5f, 1, 1, color, alpha);
        }
    }

    private void line(float x0, float y0, float x1, float y1, int color, float alpha) {
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0))));
        for (int i = 0; i <= steps; i++) {
            float u = i / (float) steps;
            rect(x0 + (x1 - x0) * u, y0 + (y1 - y0) * u, 1, 1, color, alpha);
        }
    }

    private void rect(float left, float top, float width, float height, int color, float alpha) {
        int a = (int) (Math.clamp(alpha, 0, 1) * 255);
        if (a <= 2) return;
        float y0 = Math.max(y + top, clipTop);
        float y1 = Math.min(y + top + height, clipBottom);
        mesh.rect(x + left, y0, x + left + width, y1, a << 24 | color & 0xFFFFFF);
    }

    private float cycle(float period, float offset) {
        float p = t / period + offset;
        return p - Mth.floor(p);
    }

    private int count(int base) {
        return Math.max(1, Math.round(base * amount));
    }

    private static float rnd(int i, int salt) {
        int v = i * 73856093 ^ salt * 19349663;
        v ^= v >>> 13;
        v *= 0x5bd1e995;
        v ^= v >>> 15;
        return (v & 0xFFFF) / 65536f;
    }
}
