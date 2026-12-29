package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Comparator;
import java.util.List;

/**
 * An animation for each of up to three enchantments, layered over the tooltip panel.
 * Everything is drawn through {@link #piece}, which cuts it off at the panel's outline.
 */
final class Effects {

    private static final int MOST = 3;

    private final Mesh mesh;
    private final float left;
    private final float top;
    private final float w;
    private final float h;
    private final float radius;
    private final float t;
    private final float amount;

    private Effects(Mesh mesh, float left, float top, float w, float h, float radius, float t, float amount) {
        this.mesh = mesh;
        this.left = left;
        this.top = top;
        this.w = w;
        this.h = h;
        this.radius = radius;
        this.t = t;
        this.amount = amount;
    }

    /** The enchantments to show, highest level first. */
    static List<String> of(ItemStack stack) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet().stream()
                .map(entry -> new Found(entry.getKey().unwrapKey().map(key -> key.identifier().getPath()).orElse(""), entry.getIntValue()))
                .sorted(Comparator.comparingInt(Found::level).reversed().thenComparing(Found::id))
                .limit(MOST)
                .map(Found::id)
                .toList();
    }

    private record Found(String id, int level) {
    }

    static void draw(GuiGraphicsExtractor graphics, List<String> ids, float x, float y, float width, float height, int head, float alpha, long age, long now) {
        var config = Config.get();
        if (ids.isEmpty() || config.amount <= 0) return;
        if (config.animation) {
            float shown = Mth.clamp(age / 400f, 0, 1);
            alpha *= shown * shown * (3 - 2 * shown);
        }
        alpha *= Math.min(config.amount, 1.3f) * (ids.size() == MOST ? 0.85f : 1);
        if (alpha <= 0.02f) return;

        // The area inside each theme's border.
        boolean astra = config.theme == Theme.ASTRA;
        float inset = astra ? 1 : 2;
        float padX = astra || config.theme == Theme.VANILLA ? 7 : 4;
        float padY = astra ? 6 : 4;
        float left = x - padX + inset;
        float right = x + width + padX - inset;
        float top = y - padY + inset;
        float bottom = y + height + padY - inset;
        if (config.theme == Theme.VANILLA) top = (head > 0 ? y + head - 6 : y - 7) + inset;
        float radius = astra ? Math.min(9, (bottom - top) / 2) : 1;

        var area = new ScreenRectangle((int) left - 1, (int) top - 1, (int) (right - left) + 3, (int) (bottom - top) + 3);
        var mesh = new Mesh(graphics.pose(), area, Math.min(alpha, 1));
        float time = config.animation ? (now % 3_600_000) / 1000f : 0.6f;
        var effects = new Effects(mesh, left, top, right - left, bottom - top, radius, time, config.amount);
        for (var id : ids) effects.play(id);
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
        // Elements sharing a layer are reordered by render type, so the text needs a new one to stay on top.
        graphics.nextStratum();
    }

    // Positions are relative to the top left corner of the panel, which is w wide and h tall.
    private void play(String id) {
        switch (id) {
            case "sharpness" -> {
                float p = cycle(2.2f, 0);
                if (p < 0.35f) {
                    float u = p / 0.35f;
                    float fade = Mth.sin(u * Mth.PI);
                    for (int s = -1; s <= 1; s++) {
                        float lead = Math.min(1, u * 1.5f);
                        float tail = Math.max(0, u * 1.5f - 0.5f);
                        line(w - tail * w + s * 9, tail * h, w - lead * w + s * 9, lead * h, s == 0 ? 0xFFFFFF : 0xC8D8FF, fade * (s == 0 ? 0.9f : 0.4f));
                    }
                }
                twinkle(w - 3, 2, 0xFFFFFF, cycle(2.2f, 0.6f));
                twinkle(3, h - 3, 0xFFFFFF, cycle(2.2f, 0.2f));
            }
            case "smite" -> {
                glowTop(14, 0xFFE070, 0.16f + 0.08f * Mth.sin(t * 2));
                for (int i = 0; i < count(5); i++) {
                    float p = cycle(1.8f, rnd(i, 1));
                    int turn = (int) (t / 1.8f + rnd(i, 1));
                    float cx = rnd(i * 31 + turn, 2) * w;
                    float cy = rnd(i * 31 + turn, 3) * h;
                    float a = Mth.sin(p * Mth.PI) * 0.8f;
                    rect(cx, cy - 4, 1, 11, 0xFFE680, a);
                    rect(cx - 3, cy - 1, 7, 1, 0xFFE680, a);
                }
            }
            case "bane_of_arthropods" -> {
                for (int i = 0; i <= 4; i++) {
                    line(0, 0, 30 * Mth.cos(i * 0.39f), 30 * Mth.sin(i * 0.39f), 0xE0E0E8, 0.3f);
                }
                for (int r = 1; r <= 3; r++) {
                    for (int i = 0; i < 4; i++) {
                        float a = r * 8, from = i * 0.39f, to = from + 0.39f;
                        line(a * Mth.cos(from), a * Mth.sin(from), a * Mth.cos(to), a * Mth.sin(to), 0xE0E0E8, 0.3f);
                    }
                }
                float drop = h * (0.3f + 0.25f * Mth.sin(t * 0.9f));
                rect(w - 9, 0, 0.5f, drop, 0xE0E0E8, 0.5f);
                rect(w - 11, drop, 5, 4, 0x8A2030, 1);
                for (int leg = 0; leg < 3; leg++) {
                    float wiggle = Mth.sin(t * 8 + leg * 2) * 0.5f;
                    rect(w - 13 - wiggle, drop - 1 + leg * 2, 2, 1, 0xC04050, 1);
                    rect(w - 6 + wiggle, drop - 1 + leg * 2, 2, 1, 0xC04050, 1);
                }
            }
            case "efficiency" -> {
                for (int i = 0; i < count(10); i++) {
                    float p = cycle(0.9f, rnd(i, 4));
                    float at = w - p * (w + 30);
                    float cy = rnd(i, 5) * h;
                    for (int s = 0; s < 8; s++) rect(at + s * 3, cy, 3, 1, 0xFFE060, (1 - s / 8f) * 0.85f);
                }
            }
            case "silk_touch" -> {
                for (int strand = 0; strand < 3; strand++) {
                    float base = h * (0.2f + strand * 0.3f);
                    for (float s = 0; s < w; s++) {
                        rect(s, base + Mth.sin(s * 0.05f + t * 1.2f + strand * 2) * 9, 1, 1, 0xFFFFFF, 0.3f);
                        rect(s, base + Mth.sin(s * 0.08f - t * 0.9f + strand) * 6, 1, 1, 0xBFE8FF, 0.22f);
                    }
                }
            }
            case "fortune" -> {
                for (int i = 0; i < count(8); i++) {
                    float p = cycle(2.6f, rnd(i, 6));
                    float cx = rnd(i, 7) * w;
                    float cy = h + 4 - p * (h * 0.7f);
                    float a = Mth.sin(p * Mth.PI) * 0.9f;
                    rect(cx, cy - 3, 1, 7, 0x40F090, a);
                    rect(cx - 1, cy - 2, 3, 5, 0x20C870, a);
                    rect(cx - 2, cy - 1, 5, 3, 0x18A860, a);
                    rect(cx - 1, cy - 1, 1, 2, 0xE0FFF0, a);
                }
            }
            case "unbreaking" -> {
                float pulse = 1 + 1.5f * Mth.sin(t * 2.2f);
                float a = 0.7f + 0.2f * Mth.sin(t * 2.2f);
                for (int corner = 0; corner < 4; corner++) {
                    float dx = corner % 2 == 0 ? 1 : -1;
                    float dy = corner < 2 ? 1 : -1;
                    float cx = dx > 0 ? 2 + pulse : w - 2 - pulse;
                    float cy = dy > 0 ? 2 + pulse : h - 2 - pulse;
                    rect(dx > 0 ? cx : cx - 11, cy, 12, 2, 0xA8C4E0, a);
                    rect(dx > 0 ? cx : cx - 2, dy > 0 ? cy : cy - 9, 2, 11, 0xA8C4E0, a);
                    rect(cx + dx * 4 - 0.5f, cy + dy * 4 - 0.5f, 2, 2, 0xE8F4FF, a);
                }
            }
            case "mending" -> {
                for (int i = 0; i < count(9); i++) {
                    float p = cycle(2f, i / 9f);
                    float ease = p * p;
                    boolean side = rnd(i, 8) < 0.5f;
                    float sx = side ? (i % 2 == 0 ? -9 : w + 9) : rnd(i, 9) * w;
                    float sy = side ? rnd(i, 10) * h : (i % 2 == 0 ? -9 : h + 9);
                    float cx = Mth.lerp(ease, sx, w / 2) + Mth.sin(p * 9 + i) * 3;
                    float cy = Mth.lerp(ease, sy, h / 2);
                    float a = Math.min(1, p * 5) * (1 - ease * ease);
                    orb(cx, cy, 0x80FF20, 0xF0FF90, a);
                }
            }
            case "looting" -> {
                for (int i = 0; i < count(8); i++) {
                    float p = cycle(2.2f, rnd(i, 11));
                    float cx = rnd(i, 12) * w;
                    float cy = -5 + p * p * (h + 6);
                    float half = 0.5f + 2 * Math.abs(Mth.cos(t * 5 + i));
                    float a = Math.min(1, (1 - p) * 4) * 0.9f;
                    rect(cx - half, cy, half * 2, 5, 0xF5B820, a);
                    rect(cx - half, cy, half * 2, 1, 0xFFF0A0, a);
                    rect(cx - half, cy + 4, half * 2, 1, 0xB07808, a);
                }
            }
            case "fire_aspect" -> {
                for (float s = 0; s < w; s += 2) {
                    float flame = 5 + 14 * Math.abs(Mth.sin(s * 0.17f + t * 5) * Mth.sin(s * 0.061f - t * 3.1f));
                    fade(s, h - flame, 2, flame, 0xFF5008, 0, 0.75f);
                    fade(s, h - flame / 2, 2, flame / 2, 0xFFC830, 0, 0.8f);
                }
                rise(count(10), 0xFF9020, 1.8f, 13);
            }
            case "flame" -> {
                for (int i = 0; i < 2; i++) {
                    float p = cycle(2.4f, i * 0.5f);
                    float at = i == 0 ? p * (w + 50) - 25 : w - p * (w + 50) + 25;
                    float cy = i == 0 ? 3 : h - 4;
                    float back = i == 0 ? -1 : 1;
                    for (int s = 0; s < 20; s++) {
                        float a = 1 - s / 20f;
                        rect(at + back * s * 2, cy + Mth.sin(s * 1.3f + t * 18) * s * 0.2f, 2, 1 + a * 3, s < 7 ? 0xFFD040 : 0xF05010, a);
                    }
                    rect(at - 1, cy - 1, 4, 4, 0xFFF4C0, 1);
                }
            }
            case "knockback" -> {
                float p = cycle(1.6f, 0);
                for (int i = 0; i < 3; i++) {
                    float shift = p * 26 + i * 7;
                    float a = (1 - p) * (1 - i * 0.25f) * 0.85f;
                    for (int side = -1; side <= 1; side += 2) {
                        float at = w / 2 + side * (w / 2 - 14 + shift);
                        line(at, h / 2 - 9, at + side * 6, h / 2, 0xF0F0F0, a);
                        line(at + side * 6, h / 2, at, h / 2 + 9, 0xF0F0F0, a);
                    }
                }
            }
            case "punch" -> {
                float reach = Math.max(w, h) * 0.6f;
                for (int i = 0; i < 2; i++) {
                    float p = cycle(1.8f, i * 0.18f);
                    if (p < 0.6f) ring(w / 2, h / 2, p / 0.6f * reach, 0xFFB070, (1 - p / 0.6f) * 0.65f);
                }
            }
            case "sweeping_edge" -> {
                float p = cycle(1.9f, 0);
                if (p < 0.5f) {
                    float sweep = p / 0.5f;
                    for (int s = 0; s < 40; s++) {
                        float u = sweep - s * 0.012f;
                        if (u < 0 || u > 1) continue;
                        float a = 1 - s / 40f;
                        float cx = u * (w + 16) - 8;
                        float cy = h * 0.85f - Mth.sin(u * Mth.PI) * h * 0.65f;
                        rect(cx, cy, 3, 1 + a * 5, 0xFFFFFF, a * 0.55f);
                        rect(cx, cy, 3, 1, 0xFFFFFF, a);
                    }
                }
            }
            case "power" -> {
                float p = cycle(2f, 0);
                if (p < 0.7f) {
                    float in = 1 - p / 0.7f;
                    for (int i = 0; i < 18; i++) {
                        float angle = i * Mth.TWO_PI / 18 + t * 0.6f;
                        float cx = w / 2 + Mth.cos(angle) * (w / 2 + 8) * (0.45f + 0.55f * in);
                        float cy = h / 2 + Mth.sin(angle) * (h / 2 + 8) * (0.45f + 0.55f * in);
                        line(cx, cy, cx + Mth.cos(angle) * 4, cy + Mth.sin(angle) * 4, 0xFF70A0, (1 - in) * 0.8f);
                    }
                } else {
                    float out = (p - 0.7f) / 0.3f;
                    frame((1 - out) * 6, 0xFF90B8, 1 - out);
                }
            }
            case "infinity" -> {
                for (int i = 0; i < 70; i++) {
                    float angle = t * 1.8f - i * 0.045f;
                    float a = 1 - i / 70f;
                    float shrink = 1 + Mth.sin(angle) * Mth.sin(angle);
                    rect(w / 2 + Mth.cos(angle) * (w / 2) / shrink, h / 2 + Mth.sin(angle) * Mth.cos(angle) * h * 0.8f / shrink, i < 4 ? 3 : 2, i < 4 ? 3 : 1, 0xC090FF, a * 0.85f);
                }
            }
            case "multishot" -> {
                float p = cycle(1.8f, 0);
                for (int i = -1; i <= 1; i++) {
                    float at = -12 + p * (w + 24);
                    float cy = h / 2 + i * p * h * 0.45f;
                    float a = Mth.sin(p * Mth.PI) * 0.85f;
                    float slope = i * h * 0.45f / (w + 24);
                    arrow(at, cy, at - 14, cy - slope * 14, 0xE8D0A0, a);
                }
            }
            case "piercing" -> {
                float p = cycle(1.8f, 0);
                float at = -16 + Math.min(1, p * 2) * (w + 40);
                float cy = h * 0.5f;
                line(0, cy, Math.min(w, at), cy, 0x60E0E0, 0.45f * (1 - p));
                if (p < 0.5f) arrow(at, cy, at - 16, cy, 0xC0FFFF, 1);
                if (p > 0.2f) {
                    for (int i = 0; i < count(10); i++) {
                        float q = (p - 0.2f) / 0.8f;
                        float side = i % 2 == 0 ? -1 : 1;
                        rect(rnd(i, 14) * w, cy + side * q * (6 + rnd(i, 15) * 16), 1, 3, 0x80F0F0, (1 - q) * 0.8f);
                    }
                }
            }
            case "quick_charge" -> {
                // Two bars charge along the edges, from the middle of the bottom up both sides.
                float p = cycle(1.2f, 0);
                float reach = Math.min(1, p * 1.3f) * (w / 2 + h);
                float along = Math.min(reach, w / 2);
                float up = Math.max(0, reach - w / 2);
                rect(w / 2 - along, h - 2, along * 2, 2, 0xFFB830, 0.9f);
                rect(0, h - up, 2, up, 0xFFB830, 0.9f);
                rect(w - 2, h - up, 2, up, 0xFFB830, 0.9f);
                if (p > 0.77f) frame(0, 0xFFE090, (1 - p) * 4);
            }
            case "channeling" -> {
                float p = cycle(2.4f, 0);
                if (p < 0.25f) {
                    int strike = (int) (t / 2.4f);
                    float a = 1 - p / 0.25f;
                    for (int bolt = 0; bolt < 2; bolt++) {
                        float px = rnd(strike * 3 + bolt, 16) * w;
                        float py = -8;
                        int parts = 7;
                        for (int s = 1; s <= parts; s++) {
                            float nx = px + (rnd(strike * 13 + s + bolt * 50, 17) - 0.5f) * 22;
                            float ny = -8 + s * (h * 0.85f) / parts;
                            line(px, py, nx, ny, 0xE0F8FF, a);
                            line(px + 1, py, nx + 1, ny, 0x50A0FF, a * 0.6f);
                            px = nx;
                            py = ny;
                        }
                    }
                    rect(0, 0, w, h, 0x70B0FF, a * 0.14f);
                }
            }
            case "impaling" -> {
                float p = cycle(2f, 0);
                float up = p < 0.15f ? p / 0.15f : p < 0.5f ? 1 : Math.max(0, 1 - (p - 0.5f) / 0.3f);
                for (int i = 0; i < 5; i++) {
                    float cx = w * (0.1f + i * 0.2f);
                    float tip = h + 2 - up * (10 + (i % 2) * 9);
                    rect(cx, tip, 2, h - tip + 2, 0x50C8B0, up * 0.85f);
                    rect(cx - 4, tip + 5, 1, h - tip - 3, 0x50C8B0, up * 0.85f);
                    rect(cx + 5, tip + 5, 1, h - tip - 3, 0x50C8B0, up * 0.85f);
                    rect(cx - 4, tip + 9, 10, 1, 0xA0F0E0, up * 0.85f);
                }
            }
            case "loyalty" -> {
                for (int i = 0; i < 40; i++) {
                    float angle = t * 2.4f - i * 0.05f;
                    float a = 1 - i / 40f;
                    float cx = w / 2 - Mth.cos(angle) * (w / 2 - 4);
                    float cy = h / 2 + Mth.sin(angle) * (h / 2 - 4);
                    if (i == 0) orb(cx, cy, 0x60E0D0, 0xE0FFF8, 1);
                    else rect(cx, cy, 2, 2, 0x40C0B0, a * 0.8f);
                }
            }
            case "riptide" -> {
                for (float s = 0; s < h; s += 1.5f) {
                    float angle = s * 0.16f - t * 7;
                    float depth = 0.5f + 0.4f * Mth.cos(angle);
                    for (int side = 0; side < 2; side++) {
                        float cx = side == 0 ? 2 : w - 3;
                        rect(cx + Mth.sin(angle) * 7, s, 2, 2, 0x40A8FF, depth);
                        rect(cx - Mth.sin(angle) * 7, s, 1, 1, 0xC0E8FF, 0.9f - depth);
                    }
                }
            }
            case "respiration" -> {
                for (int i = 0; i < count(12); i++) {
                    float p = cycle(3f, rnd(i, 18));
                    float cx = rnd(i, 19) * w + Mth.sin(p * 14 + i) * 3;
                    float cy = h + 4 - p * (h + 8);
                    float size = 1.5f + rnd(i, 20) * 2.5f;
                    float a = Math.min(1, (1 - p) * 3) * 0.75f;
                    ring(cx, cy, size, 0xB0E8FF, a);
                    rect(cx - size / 2, cy - size / 2, 1, 1, 0xFFFFFF, a);
                }
            }
            case "aqua_affinity" -> {
                for (float s = 0; s < w; s += 2) {
                    float surface = h * 0.72f + 3 * Mth.sin(s * 0.09f + t * 2.4f) + 1.5f * Mth.sin(s * 0.21f - t * 3.3f);
                    rect(s, surface, 2, 1, 0xA0E0FF, 0.8f);
                    fade(s, surface + 1, 2, h - surface - 1, 0x2080E0, 0.3f, 0.45f);
                }
            }
            case "depth_strider" -> {
                for (int i = 0; i < 3; i++) {
                    float base = h - 4 - i * 6;
                    for (float s = 0; s < w; s++) {
                        rect(s, base + Mth.sin(s * 0.11f - t * (3 - i * 0.6f) + i * 2) * 2.5f, 1, 1, 0x50B0E8, 0.7f - i * 0.2f);
                    }
                }
                for (int i = 0; i < count(8); i++) {
                    float p = cycle(1.6f, rnd(i, 21));
                    rect(p * (w + 8) - 4, h - 3 - rnd(i, 22) * 18, 3, 1, 0xD0F0FF, Mth.sin(p * Mth.PI) * 0.8f);
                }
            }
            case "frost_walker" -> {
                float breathe = 0.75f + 0.25f * Mth.sin(t * 1.5f);
                for (int i = 0; i < count(26); i++) {
                    float along = rnd(i, 23);
                    float length = (3 + rnd(i, 24) * 9) * breathe;
                    if (i % 3 == 0) {
                        boolean far = i % 2 == 0;
                        rect(far ? w - length : 0, along * h, length, 1, 0xC8ECFF, 0.75f);
                        rect(far ? w - length / 2 : length / 2, along * h - 2, 1, 5, 0x90D0FF, 0.7f);
                    } else {
                        rect(along * w, h - length, 1, length, 0xE8F8FF, 0.85f);
                        rect(along * w - 2, h - length / 2, 5, 1, 0x90D0FF, 0.75f);
                    }
                }
                fade(0, h - 7, w, 7, 0xB0E0FF, 0, 0.35f);
                snow(count(9), 4f);
            }
            case "feather_falling" -> {
                for (int i = 0; i < count(6); i++) {
                    float p = cycle(4f, rnd(i, 25));
                    float swayed = Mth.sin(p * 11 + i);
                    float cx = rnd(i, 26) * w + swayed * 9;
                    float cy = -8 + p * (h + 14);
                    float a = Math.min(1, Mth.sin(p * Mth.PI) * 2) * 0.85f;
                    float tilt = swayed * 3;
                    line(cx - 5, cy + tilt, cx + 5, cy - tilt, 0xFFFFFF, a);
                    line(cx - 3, cy + tilt + 1.5f, cx + 4, cy - tilt + 0.5f, 0xD0D0E0, a * 0.7f);
                    line(cx - 3, cy + tilt - 1.5f, cx + 3, cy - tilt - 1.5f, 0xE8E8F0, a * 0.5f);
                }
            }
            case "soul_speed" -> {
                fade(0, h - 16, w, 16, 0x10A0A8, 0, 0.3f);
                for (int i = 0; i < count(7); i++) {
                    float p = cycle(2.2f, rnd(i, 27));
                    float base = rnd(i, 28) * w;
                    for (int s = 0; s < 12; s++) {
                        float q = p - s * 0.022f;
                        if (q < 0) break;
                        float size = s == 0 ? 4 : s < 5 ? 2 : 1;
                        rect(base + Mth.sin(q * 16 + i) * 4 - size / 2, h + 3 - q * h * 0.85f, size, size, s == 0 ? 0xC0FFFF : 0x30D0D0, (1 - s / 12f) * (1 - q));
                    }
                }
            }
            case "swift_sneak" -> {
                float dim = 0.4f + 0.2f * Mth.sin(t * 1.3f);
                fade(0, 0, w, 16, 0x021418, dim, 0);
                fade(0, h - 20, w, 20, 0x022428, 0, dim + 0.15f);
                for (int i = 0; i < count(16); i++) {
                    float a = Math.max(0, Mth.sin(t * 1.8f + i * 2.3f));
                    float cx = rnd(i, 29) * w;
                    float cy = i % 3 == 0 ? rnd(i, 30) * h : h - rnd(i, 30) * 16;
                    rect(cx, cy, 2, 2, 0x20E0D0, a * 0.9f);
                    rect(cx - 2, cy, 6, 2, 0x109890, a * a * 0.4f);
                }
            }
            case "thorns" -> {
                float around = (w + h) * 2;
                for (float s = 0; s < around; s++) {
                    float wave = 3.5f + Mth.sin(s * 0.22f + t * 1.5f) * 1.6f;
                    boolean flip = (int) s % 22 < 11;
                    float cx, cy, ox = 0, oy = 0;
                    if (s < w) {
                        cx = s;
                        cy = wave;
                        oy = flip ? 1 : -1;
                    } else if (s < w + h) {
                        cx = w - 1.5f - wave;
                        cy = s - w;
                        ox = flip ? 1 : -1;
                    } else if (s < w * 2 + h) {
                        cx = w - (s - w - h);
                        cy = h - 1.5f - wave;
                        oy = flip ? 1 : -1;
                    } else {
                        cx = wave;
                        cy = h - (s - w * 2 - h);
                        ox = flip ? 1 : -1;
                    }
                    rect(cx, cy, 1.5f, 1.5f, 0x3C8828, 0.95f);
                    if ((int) s % 11 == 5) {
                        rect(cx + ox * 1.5f, cy + oy * 1.5f, 1.5f, 1.5f, 0x80C850, 1);
                        rect(cx + ox * 3, cy + oy * 3, 1, 1, 0xE8F0C0, 1);
                    }
                }
            }
            case "protection" -> {
                float glint = cycle(2.4f, 0) * (w + h + 60) - 30;
                frame(1, 0x80B0FF, 0.45f);
                for (float s = 0; s < w; s += 2) {
                    float a = Math.max(0, 1 - Math.abs(s - glint) / 24);
                    rect(s, 1, 2, 2, 0xE0ECFF, a);
                    rect(w - s - 2, h - 3, 2, 2, 0xE0ECFF, a);
                }
                for (float s = 0; s < h; s += 2) {
                    float a = Math.max(0, 1 - Math.abs(s + w - glint) / 24);
                    rect(w - 3, s, 2, 2, 0xE0ECFF, a);
                    rect(1, h - s - 2, 2, 2, 0xE0ECFF, a);
                }
            }
            case "fire_protection" -> {
                fade(0, 0, w, 7, 0xFFB060, 0.65f, 0.1f);
                for (int i = 0; i < count(10); i++) {
                    float p = cycle(1.6f, rnd(i, 31));
                    float cx = rnd(i, 32) * w + (p > 0.5f ? (p - 0.5f) * 30 * (rnd(i, 33) - 0.5f) : 0);
                    float cy = 6 + Math.abs(p - 0.5f) * 30;
                    rect(cx, cy, 2, 3, p < 0.5f ? 0xFF7010 : 0x906050, 1 - p * 0.7f);
                    if (p > 0.47f && p < 0.6f) rect(cx - 4, 5, 10, 1, 0xFFF0C0, 1);
                }
            }
            case "blast_protection" -> {
                float p = cycle(2f, 0);
                int turn = (int) (t / 2f);
                boolean far = turn % 2 == 0;
                float wall = far ? w + 1 : -1;
                float out = far ? 1 : -1;
                rect(wall - 1, 2, 2, h - 4, 0xC0C8D8, 0.4f + 0.6f * Math.max(0, 1 - p * 4));
                float cy = h * (0.25f + 0.5f * rnd(turn, 34));
                for (int i = 0; i < 16; i++) {
                    float angle = (i - 7.5f) * 0.19f;
                    float reach = Math.min(1, p * 1.8f) * (8 + rnd(i, 35) * 16);
                    rect(wall + out * Mth.cos(angle) * reach, cy + Mth.sin(angle) * reach, 3, 3, i % 2 == 0 ? 0xFF9030 : 0xA0A0A0, 1 - p);
                }
                ring(wall, cy, p * 18, 0xFFE0A0, 1 - p * 1.4f);
            }
            case "projectile_protection" -> {
                for (int i = 0; i < count(4); i++) {
                    float p = cycle(1.8f, i / 4f);
                    float cy = rnd(i, 36) * h;
                    float side = i % 2 == 0 ? w : 0;
                    float out = i % 2 == 0 ? 1 : -1;
                    if (p < 0.45f) {
                        float at = side + out * (0.45f - p) * 50;
                        arrow(at, cy, at + out * 10, cy, 0xD8C8A0, Math.min(1, p * 4));
                    } else {
                        float q = (p - 0.45f) / 0.55f;
                        float at = side + out * q * 12;
                        line(at, cy + q * q * 18, at + out * 6, cy + q * q * 18 - 6 * (1 - q), 0xD8C8A0, 1 - q);
                        if (q < 0.25f) rect(side - 1, cy - 5, 2, 11, 0xFFFFFF, 1 - q * 4);
                    }
                }
            }
            case "lure" -> {
                float bob = Mth.sin(t * 2.4f) * 2 + (cycle(3.2f, 0) < 0.1f ? 4 : 0);
                float cx = w - 12;
                float water = h - 9;
                line(w - 1, 1, cx + 2, water - 6 + bob, 0xE0E0E0, 0.6f);
                rect(cx, water - 6 + bob, 5, 3, 0xE83028, 1);
                rect(cx, water - 3 + bob, 5, 3, 0xF0F0F0, 1);
                for (float s = 0; s < w; s += 2) rect(s, water + Mth.sin(s * 0.1f + t * 2), 2, 1, 0x80C0FF, 0.45f);
                for (int i = 0; i < 2; i++) {
                    float p = cycle(1.8f, i * 0.5f);
                    ring(cx + 2, water, 3 + p * 14, 0x80C0FF, (1 - p) * 0.6f);
                }
            }
            case "luck_of_the_sea" -> {
                for (int i = 0; i < count(5); i++) {
                    float p = cycle(5f, i / 5f);
                    boolean right = i % 2 == 0;
                    float cx = right ? -12 + p * (w + 24) : w + 12 - p * (w + 24);
                    float cy = h * (0.2f + 0.72f * rnd(i, 37)) + Mth.sin(t * 2 + i * 2) * 3;
                    int color = i % 3 == 1 ? 0xF0A050 : i % 3 == 2 ? 0xE0D050 : 0x50C0E0;
                    float a = Math.min(1, Mth.sin(p * Mth.PI) * 2) * 0.85f;
                    float flap = Mth.sin(t * 11 + i);
                    rect(cx, cy, 7, 4, color, a);
                    rect(cx + 1, cy - 1, 5, 6, color, a * 0.6f);
                    rect(right ? cx - 2 : cx + 7, cy + 1, 2, 2, color, a);
                    rect(right ? cx - 3 : cx + 9, cy - 1 + flap, 1, 6, color, a);
                    rect(right ? cx + 5 : cx + 1, cy + 1, 1, 1, 0x102030, a);
                }
            }
            case "density" -> {
                float p = cycle(2f, 0);
                float fall = Math.min(1, p / 0.3f);
                float a = p > 0.8f ? (1 - p) / 0.2f : 1;
                float cy = -18 + fall * fall * (h + 6);
                rect(w - 18, cy, 14, 12, 0x707888, a * 0.9f);
                rect(w - 18, cy, 14, 2, 0xB8C0D0, a);
                if (p > 0.3f) {
                    float q = (p - 0.3f) / 0.7f;
                    for (int i = 0; i < 16; i++) {
                        float cx = w - 11 - q * rnd(i, 38) * w;
                        rect(cx, h - 2 - Mth.sin(q * Mth.PI) * rnd(i, 39) * 14, 3, 2, 0xC8B898, (1 - q) * 0.9f);
                    }
                    if (q < 0.2f) rect(0, h - 1, w, 2, 0xFFF0D0, 1 - q * 5);
                }
            }
            case "breach" -> {
                float p = cycle(3f, 0);
                float spread = Math.min(1, p * 3);
                float a = p > 0.7f ? (1 - p) / 0.3f : 0.85f;
                for (int crack = 0; crack < 4; crack++) {
                    float px = crack % 2 == 0 ? 0 : w;
                    float py = crack < 2 ? 0 : h;
                    float dx = (crack % 2 == 0 ? 1 : -1) * w / 13;
                    float dy = (crack < 2 ? 1 : -1) * h / 13;
                    for (int s = 1; s <= spread * 5; s++) {
                        float nx = px + dx * (0.4f + rnd(crack * 9 + s, 40) * 1.2f);
                        float ny = py + dy * (0.4f + rnd(crack * 9 + s, 41) * 1.2f);
                        line(px, py, nx, ny, 0xFF9A50, a);
                        if (s % 2 == 0) line(px, py, px + dx, py - dy * 0.4f, 0xFF9A50, a * 0.6f);
                        px = nx;
                        py = ny;
                    }
                }
            }
            case "wind_burst" -> {
                for (int i = 0; i < count(4); i++) {
                    float p = cycle(1.9f, i / 4f);
                    float cx = -24 + p * (w + 36);
                    float cy = h * (0.15f + 0.23f * i);
                    float a = Mth.sin(p * Mth.PI) * 0.8f;
                    line(cx - 20, cy, cx, cy, 0xD8F0F0, a * 0.6f);
                    for (int s = 0; s < 22; s++) {
                        float angle = Mth.HALF_PI - s * 0.27f;
                        float radius = 7 - s * 0.24f;
                        rect(cx + Mth.cos(angle) * radius, cy - 7 + Mth.sin(angle) * radius, 1, 1, 0xFFFFFF, a);
                    }
                }
            }
            case "lunge" -> {
                float p = cycle(1.7f, 0);
                float ease = 1 - (1 - p) * (1 - p) * (1 - p);
                float a = 1 - p;
                for (int i = 0; i < 4; i++) {
                    float at = -10 + Math.max(0, ease - i * 0.07f) * (w + 18);
                    float shade = a * (1 - i * 0.24f);
                    line(at - 26, h * 0.6f, at, h * 0.6f, 0xF0D890, shade * 0.8f);
                    rect(at, h * 0.6f - 2, 4, 5, 0xFFF8E0, shade);
                    rect(at + 4, h * 0.6f - 1, 3, 3, 0xFFFFFF, shade);
                    rect(at + 7, h * 0.6f, 2, 1, 0xFFFFFF, shade);
                }
            }
            case "binding_curse" -> {
                float shift = cycle(1.6f, 0) * 10;
                for (int chain = 0; chain < 2; chain++) {
                    for (float s = -10 + shift; s < w; s += 10) {
                        float u = chain == 0 ? s : w - s - 7;
                        float cy = (chain == 0 ? 0.12f : 0.66f) * h + u / w * h * 0.22f;
                        rect(u + 1, cy, 5, 1, 0xD83038, 0.7f);
                        rect(u + 1, cy + 4, 5, 1, 0x801820, 0.7f);
                        rect(u, cy + 1, 1, 3, 0xD83038, 0.7f);
                        rect(u + 6, cy + 1, 1, 3, 0x801820, 0.7f);
                        rect(u + 6, cy + 2, 5, 1, 0xA82028, 0.7f);
                    }
                }
            }
            case "vanishing_curse" -> {
                for (int i = 0; i < count(30); i++) {
                    float p = cycle(2.4f, rnd(i, 42));
                    float size = 4.5f * (1 - p);
                    float cx = i % 2 != 0 ? rnd(i, 43) * w : i % 4 == 0 ? w - 3 - rnd(i, 43) * 12 : rnd(i, 43) * 12;
                    rect(cx + p * 8, rnd(i, 44) * h - p * 12, size, size, i % 3 == 0 ? 0x180620 : 0xB040E0, Mth.sin(p * Mth.PI) * 0.85f);
                }
            }
            // Enchantments added by other mods get sparks in a color of their own.
            default -> rise(count(14), Mth.hsvToRgb(Math.floorMod(id.hashCode(), 360) / 360f, 0.55f, 1), 2.4f, 45);
        }
    }

    private void rise(int sparks, int color, float period, int seed) {
        for (int i = 0; i < sparks; i++) {
            float p = cycle(period, rnd(i, seed));
            rect(rnd(i, seed + 1) * w, h - p * h * 0.8f, 1, 1 + 2 * (1 - p), color, Mth.sin(p * Mth.PI));
        }
    }

    private void snow(int flakes, float period) {
        for (int i = 0; i < flakes; i++) {
            float p = cycle(period, rnd(i, 46));
            rect(rnd(i, 47) * w + Mth.sin(p * 8 + i) * 4, p * h, 2, 2, 0xFFFFFF, Mth.sin(p * Mth.PI) * 0.8f);
        }
    }

    private void orb(float cx, float cy, int color, int heart, float alpha) {
        rect(cx - 2, cy - 1, 5, 3, color, alpha);
        rect(cx - 1, cy - 2, 3, 5, color, alpha);
        rect(cx, cy, 1, 1, heart, alpha);
    }

    private void arrow(float tipX, float tipY, float tailX, float tailY, int color, float alpha) {
        line(tailX, tailY, tipX, tipY, color, alpha);
        float back = Math.signum(tailX - tipX);
        line(tipX, tipY, tipX + back * 3, tipY - 3, 0xFFFFFF, alpha);
        line(tipX, tipY, tipX + back * 3, tipY + 3, 0xFFFFFF, alpha);
        line(tailX, tailY, tailX + back * 3, tailY - 2, color, alpha * 0.7f);
        line(tailX, tailY, tailX + back * 3, tailY + 2, color, alpha * 0.7f);
    }

    private void frame(float inset, int color, float alpha) {
        rect(inset, inset, w - inset * 2, 1, color, alpha);
        rect(inset, h - inset - 1, w - inset * 2, 1, color, alpha);
        rect(inset, inset + 1, 1, h - inset * 2 - 2, color, alpha);
        rect(w - inset - 1, inset + 1, 1, h - inset * 2 - 2, color, alpha);
    }

    private void glowTop(float depth, int color, float alpha) {
        fade(0, 0, w, depth, color, alpha, 0);
    }

    private void fade(float x, float y, float width, float height, int color, float from, float to) {
        cut(x, y, width, height, color, from, to);
    }

    private void rect(float x, float y, float width, float height, int color, float alpha) {
        cut(x, y, width, height, color, alpha, alpha);
    }

    // Cuts a rectangle to the outline, column by column where the corners are round.
    private void cut(float x, float y, float width, float height, int color, float from, float to) {
        if (from <= 0.01f && to <= 0.01f || height <= 0) return;
        float x0 = Math.max(x, 0);
        float x1 = Math.min(x + width, w);
        while (x0 < x1) {
            float next = x1;
            if (x0 < radius) next = Math.min(x1, x0 + 0.5f);
            else if (x0 < w - radius) next = Math.min(x1, w - radius);
            else next = Math.min(x1, x0 + 0.5f);
            float middle = (x0 + next) / 2;
            float corner = Math.max(0, radius - Math.min(middle, w - middle));
            float inset = radius - Mth.sqrt(Math.max(0, radius * radius - corner * corner));
            piece(x0, next, y, height, Math.max(y, inset), Math.min(y + height, h - inset), color, from, to);
            x0 = next;
        }
    }

    private void piece(float x0, float x1, float y, float height, float y0, float y1, int color, float from, float to) {
        if (y1 <= y0) return;
        int upper = argb(color, Mth.lerp((y0 - y) / height, from, to));
        int lower = argb(color, Mth.lerp((y1 - y) / height, from, to));
        mesh.vertical(left + x0, top + y0, left + x1, top + y1, upper, lower);
    }

    private void twinkle(float cx, float cy, int color, float p) {
        if (p > 0.4f) return;
        float size = Mth.sin(p / 0.4f * Mth.PI) * 5;
        rect(cx - size, cy, size * 2 + 1, 1, color, 1);
        rect(cx, cy - size, 1, size * 2 + 1, color, 1);
    }

    private void ring(float cx, float cy, float radius, int color, float alpha) {
        int points = Math.clamp((int) (radius * 6), 6, 220);
        for (int i = 0; i < points; i++) {
            float angle = i * Mth.TWO_PI / points;
            float px = cx + Mth.cos(angle) * radius;
            float py = cy + Mth.sin(angle) * radius;
            if (radius > 12 && (px < -4 || px > w + 4 || py < -4 || py > h + 4)) continue;
            rect(px - 0.5f, py - 0.5f, 1, 1, color, alpha);
        }
    }

    private void line(float x0, float y0, float x1, float y1, int color, float alpha) {
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0))));
        for (int i = 0; i <= steps; i++) {
            float u = i / (float) steps;
            rect(x0 + (x1 - x0) * u, y0 + (y1 - y0) * u, 1, 1, color, alpha);
        }
    }

    private static int argb(int color, float alpha) {
        return (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | color & 0xFFFFFF;
    }

    private float cycle(float period, float offset) {
        float p = t / period + offset;
        return p - Mth.floor(p);
    }

    // Bigger panels get more particles, so they look as busy as small ones.
    private int count(int base) {
        float size = Mth.clamp(Mth.sqrt(w * h) / 100, 0.8f, 1.8f);
        return Math.max(1, Math.round(base * size * amount));
    }

    private static float rnd(int i, int salt) {
        int v = i * 73856093 ^ salt * 19349663;
        v ^= v >>> 13;
        v *= 0x5bd1e995;
        v ^= v >>> 15;
        return (v & 0xFFFF) / 65536f;
    }
}
