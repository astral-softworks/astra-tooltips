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
 * Soft light effects for up to three enchantments, layered over the tooltip panel.
 * Every vertex goes through {@link #quad}, which keeps it inside the panel's outline.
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

    private void play(String id) {
        switch (id) {
            case "sharpness" -> crits(0xF0FAFF, 0x90C8FF);
            case "smite" -> {
                topGlow(0xFFD860, 0.22f + 0.08f * Mth.sin(t * 1.7f), 0.5f);
                drift(7, 3.2f, -1, 0, 0xFFE890, 2.2f, 0.75f, 1);
            }
            case "bane_of_arthropods" -> {
                edge(4, 0.05f, 0.09f, 0xC0486C, 0.6f, 7);
                drift(8, 4.5f, 0, 7, 0xC86080, 1.6f, 0.7f, 2);
            }
            case "efficiency" -> streaks(8, 1.3f, -1, 26, 0xFFE070, 0.55f, 3);
            case "silk_touch" -> {
                ribbon(0.3f, 7, 0.045f, 0.9f, 2, 0xFFFFFF, 0.3f);
                ribbon(0.68f, 6, 0.06f, -0.7f, 2, 0xC8E8FF, 0.26f);
            }
            case "fortune" -> {
                bottomGlow(0x30E890, 0.16f, 0.35f);
                drift(9, 3f, -1, 2, 0x60FFA8, 2.2f, 0.75f, 4);
            }
            case "unbreaking" -> forge();
            case "mending" -> gather(14, 2.4f, 0.5f, 0.5f, 0x90FF50, 2f, 0.8f);
            case "looting" -> drift(10, 3f, 1, 2, 0xFFC830, 2.1f, 0.75f, 5);
            case "fire_aspect" -> {
                bottomGlow(0xFF5810, 0.42f + 0.08f * Mth.sin(t * 5) * Mth.sin(t * 2.3f), 0.45f);
                drift(14, 2.2f, -1, 4, 0xFFA030, 1.6f, 0.85f, 6);
            }
            case "flame" -> {
                bottomGlow(0xFF8020, 0.3f, 0.3f);
                drift(12, 1.6f, -1, 9, 0xFFD050, 1.4f, 0.85f, 7);
            }
            case "knockback" -> {
                for (int i = 0; i < 2; i++) {
                    float p = cycle(2.2f, i * 0.12f);
                    ring(0, h / 2, ease(p) * w * 1.1f, 9, 0xF0F4FF, (1 - p) * (1 - p) * 0.45f);
                }
            }
            case "punch" -> {
                float p = cycle(2f, 0);
                ring(w / 2, h / 2, ease(p) * Math.max(w, h) * 0.65f, 11, 0xFFB070, (1 - p) * (1 - p) * 0.5f);
                mote(w / 2, h / 2, 24, 0xFFB070, 0.2f * Math.max(0, 1 - p * 3));
            }
            case "sweeping_edge" -> sweep(2.4f, 0, 34, 0xFFFFFF, 0.3f);
            case "power" -> {
                float p = cycle(2.4f, 0);
                if (p < 0.65f) gather(12, 2.4f * 0.65f, 0.82f, 0.5f, 0xFF80B0, 1.8f, 0.75f);
                else {
                    float out = (p - 0.65f) / 0.35f;
                    ring(w * 0.82f, h / 2, ease(out) * w * 0.7f, 10, 0xFF90C0, (1 - out) * (1 - out) * 0.55f);
                }
            }
            case "infinity" -> edge(1, 0.16f, 0.45f, 0xC8A0FF, 0.85f, 7);
            case "multishot" -> {
                float p = cycle(2f, 0);
                for (int i = -1; i <= 1; i++) {
                    float head = ease(p) * (w + 40) - 8;
                    float cy = h / 2 + i * ease(p) * h * 0.38f;
                    streak(head - 28, h / 2 + i * ease(Math.max(0, p - 0.12f)) * h * 0.38f, head, cy, 1.6f, 0xFFE0B0, (1 - p) * 0.7f);
                }
            }
            case "piercing" -> {
                float p = cycle(2.2f, 0);
                if (p < 0.5f) {
                    float head = p / 0.5f * (w + 90) - 10;
                    streak(head - 70, h * 0.5f, head, h * 0.5f, 3.5f, 0x80F8F8, 0.45f);
                    streak(head - 36, h * 0.5f, head, h * 0.5f, 1.2f, 0xFFFFFF, 0.7f);
                }
            }
            case "quick_charge" -> {
                float p = cycle(1.6f, 0);
                float glow = Mth.sin(p * Mth.PI) * 0.85f;
                light(0.625f + p * 0.3f, 0.12f, 0xFFC040, glow, 6);
                light(0.625f - p * 0.3f, 0.12f, 0xFFC040, glow, 6);
            }
            case "channeling" -> {
                float p = cycle(2.8f, 0);
                if (p < 0.22f) {
                    float fade = 1 - p / 0.22f;
                    float a = fade * fade;
                    topGlow(0x80B8FF, a * 0.5f, 0.9f);
                    int strike = (int) (t / 2.8f);
                    float px = w * (0.25f + 0.5f * rnd(strike, 16));
                    float py = 0;
                    for (int s = 1; s <= 6; s++) {
                        float nx = px + (rnd(strike * 13 + s, 17) - 0.5f) * 18;
                        float ny = s * h * 0.12f;
                        streak(px, py, nx, ny, 3, 0x60A8FF, a * 0.55f, a * 0.55f);
                        streak(px, py, nx, ny, 0.8f, 0xF0FAFF, a * 0.9f, a * 0.9f);
                        px = nx;
                        py = ny;
                    }
                }
            }
            case "impaling" -> {
                bottomGlow(0x30C8B0, 0.2f, 0.3f);
                for (int i = 0; i < count(6); i++) {
                    float p = cycle(1.9f, rnd(i, 20));
                    float cx = (i + 0.5f) * w / count(6);
                    float head = h - ease(p) * h * 0.45f;
                    streak(cx, head + 22, cx, head, 2.2f, 0x70F0D8, Mth.sin(p * Mth.PI) * 0.6f);
                }
            }
            case "loyalty" -> {
                float swing = 0.5f - 0.5f * Mth.cos(t * 1.5f);
                light(0.1f + swing * 0.55f, 0.18f, 0x60F0E0, 0.8f, 7);
                light(0.1f - swing * 0.35f, 0.18f, 0x60F0E0, 0.8f, 7);
            }
            case "riptide" -> {
                for (float side : new float[]{5, w - 5}) {
                    column(side, 4.5f, 0.11f, -4.5f, 3.5f, 0x50B0FF, 0.45f);
                    column(side, 3, 0.16f, -6, 1.5f, 0xD0F0FF, 0.45f);
                }
            }
            case "respiration" -> {
                for (int i = 0; i < count(9); i++) {
                    float p = cycle(3.6f, rnd(i, 18));
                    float cx = rnd(i, 19) * w + Mth.sin(p * 9 + i) * 3;
                    float cy = h - p * h;
                    float size = 2 + rnd(i, 21) * 2.5f;
                    ring(cx, cy, size, 1.2f, 0xC0ECFF, Mth.sin(p * Mth.PI) * 0.6f);
                    mote(cx - size * 0.35f, cy - size * 0.35f, 1.2f, 0xFFFFFF, Mth.sin(p * Mth.PI) * 0.6f);
                }
            }
            case "aqua_affinity" -> {
                bottomGlow(0x2890F0, 0.3f, 0.35f);
                ribbon(0.82f, 3, 0.07f, 2, 2.5f, 0x90D8FF, 0.45f);
                ribbon(0.9f, 2.5f, 0.1f, -2.6f, 2, 0x60B8FF, 0.35f);
            }
            case "depth_strider" -> {
                for (int i = 0; i < 3; i++) ribbon(0.93f - i * 0.11f, 2, 0.085f, 3.4f - i * 0.8f, 2, 0x48B0E8, 0.45f - i * 0.11f);
            }
            case "frost_walker" -> {
                bottomGlow(0xA8E0FF, 0.34f, 0.28f);
                edge(6, 0.015f, 0.05f, 0xE8F8FF, 0.6f, 5);
                drift(14, 4.5f, 1, 5, 0xF0FAFF, 1.5f, 0.8f, 8);
            }
            case "feather_falling" -> {
                for (int i = 0; i < count(6); i++) {
                    float p = cycle(5f, rnd(i, 25));
                    float sway = Mth.sin(p * 10 + i);
                    float cx = rnd(i, 26) * w + sway * 9;
                    float cy = p * (h + 8) - 4;
                    float a = Mth.sin(p * Mth.PI) * 0.6f;
                    streak(cx, cy, cx - 5, cy + sway * 3, 1.8f, 0xFFFFFF, a, 0);
                    streak(cx, cy, cx + 5, cy - sway * 3, 1.8f, 0xFFFFFF, a, 0);
                }
            }
            case "soul_speed" -> {
                bottomGlow(0x20C0C8, 0.24f, 0.3f);
                for (int i = 0; i < count(7); i++) {
                    float p = cycle(2.6f, rnd(i, 27));
                    float base = rnd(i, 28) * w;
                    for (int s = 0; s < 7; s++) {
                        float q = p - s * 0.028f;
                        if (q < 0) break;
                        mote(base + Mth.sin(q * 12 + i) * 4, h - q * h * 0.75f, 3 - s * 0.3f, 0x70F0F0, Mth.sin(p * Mth.PI) * (1 - s / 7f) * 0.4f);
                    }
                }
            }
            case "swift_sneak" -> {
                edge(1, 0, 1, 0x010A0C, 0.6f + 0.15f * Mth.sin(t * 1.2f), 16);
                drift(8, 4f, 0, 3, 0x30E8D8, 1.8f, 0.65f, 9);
            }
            case "thorns" -> {
                edge(5, 0.035f, 0.07f, 0x70E050, 0.6f, 5);
                edge(1, 0, 1, 0x388028, 0.3f, 4);
            }
            case "protection" -> ward();
            case "fire_protection" -> {
                topGlow(0xFFA850, 0.3f + 0.06f * Mth.sin(t * 2), 0.3f);
                drift(10, 2.8f, 1, 5, 0xFF9840, 1.5f, 0.7f, 10);
            }
            case "blast_protection" -> {
                edge(1, 0, 1, 0xC8B8A8, 0.22f, 5);
                float p = cycle(2.6f, 0);
                boolean far = (int) (t / 2.6f) % 2 == 0;
                ring(far ? w : 0, h / 2, ease(p) * w * 0.55f, 9, 0xFFB060, (1 - p) * (1 - p) * 0.55f);
            }
            case "projectile_protection" -> {
                for (int i = 0; i < count(6); i++) {
                    float p = cycle(1.8f, i / 6f);
                    boolean far = i % 2 == 0;
                    float out = far ? 1 : -1;
                    float cy = h * (0.12f + 0.76f * rnd(i, 36));
                    float head = (far ? w : 0) - out * ease(p) * w * 0.22f;
                    streak(head + out * 16, cy, head, cy, 1.4f, 0xE8D8B0, Mth.sin(p * Mth.PI) * 0.65f);
                }
            }
            case "lure" -> {
                for (int i = 0; i < 3; i++) {
                    float p = cycle(2.7f, i / 3f);
                    ring(w * 0.8f, h * 0.82f, p * 26, 1.6f, 0xA0D8FF, (1 - p) * 0.55f);
                }
                mote(w * 0.8f, h * 0.82f + Mth.sin(t * 2.4f) * 2, 3, 0xFF6050, 0.85f);
            }
            case "luck_of_the_sea" -> {
                ribbon(0.86f, 3, 0.06f, 1.4f, 2.5f, 0x50D0C0, 0.4f);
                for (int i = 0; i < count(6); i++) {
                    float p = cycle(4.5f, i / 6f);
                    float way = i % 2 == 0 ? 1 : -1;
                    float cx = way > 0 ? p * (w + 24) - 12 : w + 12 - p * (w + 24);
                    float cy = h * (0.25f + 0.68f * rnd(i, 37)) + Mth.sin(t * 2 + i * 2) * 3;
                    int color = i % 3 == 1 ? 0xFFC070 : 0x70E8E0;
                    streak(cx - way * 12, cy, cx, cy, 2.2f, color, Mth.sin(p * Mth.PI) * 0.65f);
                    mote(cx, cy, 2.4f, color, Mth.sin(p * Mth.PI) * 0.75f);
                }
            }
            case "density" -> {
                float p = cycle(2.2f, 0);
                float fall = Math.min(1, p / 0.35f);
                if (p < 0.35f) streak(w * 0.8f, fall * fall * h - 30, w * 0.8f, fall * fall * h, 5, 0xB0A8D0, 0.65f);
                else {
                    float q = (p - 0.35f) / 0.65f;
                    ring(w * 0.8f, h, ease(q) * w * 0.8f, 10, 0xC8C0E8, (1 - q) * (1 - q) * 0.55f);
                    bottomGlow(0xA898D0, (1 - q) * (1 - q) * 0.4f, 0.4f);
                }
            }
            case "breach" -> {
                float p = cycle(2.6f, 0);
                float a = (1 - p) * (1 - p) * 0.5f;
                ring(0, 0, ease(p) * w * 0.7f, 8, 0xFFA060, a);
                ring(w, h, ease(p) * w * 0.7f, 8, 0xFFA060, a);
            }
            case "wind_burst" -> {
                for (int i = 0; i < count(5); i++) {
                    float p = cycle(1.8f, i / 5f);
                    float head = ease(p) * (w + 60) - 20;
                    float cy = h * (0.14f + 0.18f * i);
                    float a = Mth.sin(p * Mth.PI) * 0.5f;
                    for (int s = 0; s < 8; s++) {
                        float from = head - 40 + s * 5;
                        float to = from + 5;
                        streak(from, cy + Mth.sin(from * 0.07f + i) * 3, to, cy + Mth.sin(to * 0.07f + i) * 3, 1.6f, 0xE8FFFF, a * s / 8, a * (s + 1) / 8);
                    }
                }
            }
            case "lunge" -> {
                float p = cycle(2f, 0);
                float head = ease(Math.min(1, p * 1.6f)) * (w + 20) - 10;
                float a = (1 - p) * (1 - p);
                for (int i = -1; i <= 1; i++) streak(head - 46 + Math.abs(i) * 14, h * 0.6f + i * 5, head - Math.abs(i) * 8, h * 0.6f + i * 5, i == 0 ? 2.4f : 1.2f, 0xFFE8A8, a * (i == 0 ? 0.85f : 0.5f));
                mote(head, h * 0.6f, 6, 0xFFF0C0, a * 0.6f);
            }
            case "binding_curse" -> bind(0xE8283C);
            case "vanishing_curse" -> {
                drift(12, 3f, -1, 5, 0xB858F0, 3.2f, 0.55f, 11);
                drift(8, 2.4f, -1, 3, 0x100418, 4, 0.7f, 12);
            }
            // Enchantments added by other mods get lights in a color of their own.
            default -> drift(10, 3.4f, -1, 4, Mth.hsvToRgb(Math.floorMod(id.hashCode(), 360) / 360f, 0.5f, 1), 2, 0.7f, 13);
        }
    }

    private static final String[] SHIELD = {
            "ooooooooooo",
            "oLLLLwmmmmo",
            "oLLLLwmmmmo",
            "oLLLLwmmmmo",
            "owwwwwwwwwo",
            "ommmmwddddo",
            "ommmmwddddo",
            "ommmmwddddo",
            ".ommmwdddo.",
            ".ommmwdddo.",
            "..ommwddo..",
            "...omwdo...",
            "....ooo....",
    };
    private static final String[] ANVIL = {
            "..ooooooooooo",
            "oooLLLLLLLLLo",
            ".oommmmmmmmmo",
            "...ooommmoooo",
            ".....ommmo...",
            "....ommmmmo..",
            "...oddddddddo",
            "...oooooooooo",
    };

    // A shield on the right that takes a hit every so often and sends a flash round the border.
    private void ward() {
        float p = cycle(2.2f, 0);
        float hit = Math.max(0, 1 - p / 0.35f);
        float scale = Mth.clamp(h / 34, 1.5f, 3.5f) * (1 + 0.12f * hit * hit);
        float x = w - 6 - SHIELD[0].length() * scale / 2;
        float y = h / 2;
        edge(1, 0, 1, 0x60A0FF, 0.45f + 0.45f * hit, 11);
        disc(x, y, scale * 11, 0x70B0FF, 0.2f + 0.35f * hit);
        art(SHIELD, x, y, scale, 0.6f + 0.35f * hit);
        if (p < 0.6f) {
            float out = p / 0.6f;
            ring(x, y, scale * 5 + ease(out) * w * 0.8f, 9, 0xB0D8FF, (1 - out) * (1 - out) * 0.8f);
        }
    }

    // An anvil in the bottom corner, struck again and again with showers of sparks.
    private void forge() {
        float beat = 1.5f;
        float p = cycle(beat, 0);
        int strike = Mth.floor(t / beat);
        float hit = Math.max(0, 1 - p / 0.25f);
        float scale = Mth.clamp(h / 50, 1.3f, 2.5f);
        float x = w - 6 - ANVIL[0].length() * scale / 2;
        float y = h - 3 - ANVIL.length * scale / 2 + hit * hit * scale;
        float top = y - ANVIL.length * scale / 2;
        bottomGlow(0xFF9030, 0.12f + 0.3f * hit, 0.35f);
        art(ANVIL, x, y, scale, 0.9f);
        mote(x, top, 4 + 4 * hit, 0xFFD070, hit);
        if (p < 0.75f) {
            float age = p / 0.75f;
            for (int i = 0; i < count(14); i++) {
                float angle = Mth.PI * (1.05f + 0.9f * rnd(strike * 31 + i, 80));
                float speed = 14 + 26 * rnd(strike * 31 + i, 81);
                float px = x + Mth.cos(angle) * speed * age;
                float py = top + Mth.sin(angle) * speed * age + 28 * age * age;
                float size = age < 0.45f ? 2 : 1;
                pixels(Mth.floor(px), Mth.floor(py), size, size, Painter.mix(0xFFF4C0, 0xFF6010, age), 1 - age * age);
            }
        }
    }

    // Pixel art from rows of letters: outline, light, middle, dark and white.
    private void art(String[] rows, float cx, float cy, float scale, float alpha) {
        boolean shield = rows == SHIELD;
        float left = cx - rows[0].length() * scale / 2, top = cy - rows.length * scale / 2;
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                int color = switch (rows[row].charAt(column)) {
                    case 'o' -> shield ? 0x102040 : 0x101014;
                    case 'L' -> shield ? 0x8CC4FF : 0xB8BCC8;
                    case 'm' -> shield ? 0x4C84E0 : 0x70747F;
                    case 'd' -> shield ? 0x2C58A8 : 0x484C55;
                    case 'w' -> 0xE8F4FF;
                    default -> -1;
                };
                if (color >= 0) pixels(left + column * scale, top + row * scale, scale, scale, color, alpha);
            }
        }
    }

    // Critical hit stars that pop up one after another.
    private void crits(int color, int tip) {
        for (int i = 0; i < count(7); i++) {
            float turns = t / 1.3f + rnd(i, 70);
            float p = turns - Mth.floor(turns);
            if (p > 0.55f) continue;
            int turn = Mth.floor(turns);
            float x = Mth.floor(5 + rnd(i * 31 + turn, 71) * (w - 10));
            float y = Mth.floor(5 + rnd(i * 31 + turn, 72) * (h - 10) - p * 6);
            float alpha = p < 0.35f ? 0.9f : (0.55f - p) / 0.2f * 0.9f;
            int size = p < 0.08f ? 1 : p < 0.3f ? 3 : 2;
            pixels(x, y, 1, 1, 0xFFFFFF, alpha);
            for (int step = 1; step <= size; step++) {
                int shade = step == size ? tip : color;
                if ((i & 1) == 0) {
                    pixels(x - step, y, 1, 1, shade, alpha);
                    pixels(x + step, y, 1, 1, shade, alpha);
                    pixels(x, y - step, 1, 1, shade, alpha);
                    pixels(x, y + step, 1, 1, shade, alpha);
                } else {
                    pixels(x - step, y - step, 1, 1, shade, alpha);
                    pixels(x + step, y - step, 1, 1, shade, alpha);
                    pixels(x - step, y + step, 1, 1, shade, alpha);
                    pixels(x + step, y + step, 1, 1, shade, alpha);
                }
            }
        }
    }

    // A hard edged square, cut to the outline.
    private void pixels(float x, float y, float width, float height, int color, float alpha) {
        if (alpha <= 0.01f) return;
        int shade = argb(color, alpha);
        edgeQuad(x, y, shade, x, y + height, shade, x + width, y + height, shade, x + width, y, shade);
    }

    // Two glowing chains across the panel that draw tight with a double pulse.
    private void bind(int color) {
        float beat = cycle(2.4f, 0);
        float pulse = Math.min(1, (float) (Math.exp(-Mth.square((beat - 0.12f) / 0.07f)) + 0.7 * Math.exp(-Mth.square((beat - 0.34f) / 0.08f))));
        float sag = 6 * (1 - pulse);
        for (int chain = 0; chain < 2; chain++) {
            float from = chain == 0 ? h * 0.18f : h * 0.82f;
            float to = h - from;
            float length = Mth.length(w, to - from);
            int links = Math.max(4, (int) (length / 8));
            float slide = cycle(5, chain * 0.5f) * 2;
            for (int i = -2; i < links + 2; i++) {
                float u = (i + slide) / links;
                float bend = chain == 0 ? sag : -sag;
                float x = u * w;
                float y = Mth.lerp(u, from, to) + Mth.sin(Mth.clamp(u, 0, 1) * Mth.PI) * bend;
                float dx = w / length, dy = (to - from + Mth.cos(Mth.clamp(u, 0, 1) * Mth.PI) * Mth.PI * bend) / length;
                float norm = Mth.length(dx, dy);
                dx /= norm;
                dy /= norm;
                float light = 0.4f + 0.35f * pulse;
                disc(x, y, 7, color, 0.12f + 0.16f * pulse);
                if ((i & 1) == 0) link(x, y, dx, dy, 6, 3.2f, 0xFF6A70, light);
                else streak(x - dx * 4.5f, y - dy * 4.5f, x + dx * 4.5f, y + dy * 4.5f, 1.3f, 0xFFA0A4, light, light);
            }
        }
        edge(1, 0, 1, 0x70000C, 0.18f + 0.28f * pulse, 10);
    }

    // One oval chain link lying along a direction.
    private void link(float cx, float cy, float dx, float dy, float length, float width, int color, float alpha) {
        float lastX = cx + dx * length, lastY = cy + dy * length;
        for (int i = 1; i <= 14; i++) {
            float angle = i * Mth.TWO_PI / 14;
            float along = Mth.cos(angle) * length, across = Mth.sin(angle) * width;
            float x = cx + dx * along - dy * across, y = cy + dy * along + dx * across;
            streak(lastX, lastY, x, y, 1.2f, color, alpha, alpha);
            lastX = x;
            lastY = y;
        }
    }

    // Small lights that cross the panel downwards (way 1), upwards (way -1) or stay around (way 0).
    private void drift(int base, float period, int way, float sway, int color, float size, float alpha, int seed) {
        for (int i = 0; i < count(base); i++) {
            float turns = t / period + rnd(i, seed);
            float p = turns - Mth.floor(turns);
            int turn = Mth.floor(turns);
            float cx = rnd(i * 31 + turn, seed + 40) * w + Mth.sin(p * 7 + i) * sway;
            float cy = way > 0 ? p * h : way < 0 ? h - p * h * (0.45f + 0.5f * rnd(i, seed + 80)) : rnd(i * 31 + turn, seed + 80) * h + Mth.sin(p * 5 + i * 2) * sway * 0.6f;
            float fade = Mth.sin(p * Mth.PI);
            mote(cx, cy, size * (0.7f + 0.6f * rnd(i, seed + 120)), color, fade * alpha);
        }
    }

    // Small lights that are drawn in towards one point.
    private void gather(int base, float period, float atX, float atY, int color, float size, float alpha) {
        for (int i = 0; i < count(base); i++) {
            float p = cycle(period, i / (float) count(base));
            float angle = rnd(i, 60) * Mth.TWO_PI;
            float reach = (1 - p * p) * (0.35f + 0.4f * rnd(i, 61));
            float cx = w * atX + Mth.cos(angle) * w * reach;
            float cy = h * atY + Mth.sin(angle) * h * reach;
            mote(cx, cy, size, color, Mth.sin(p * Mth.PI) * alpha);
        }
    }

    private void streaks(int base, float period, int way, float length, int color, float alpha, int seed) {
        for (int i = 0; i < count(base); i++) {
            float turns = t / period + rnd(i, seed);
            float p = turns - Mth.floor(turns);
            float cy = 3 + rnd(i * 31 + Mth.floor(turns), seed + 40) * (h - 6);
            float head = way > 0 ? p * (w + length) : w - p * (w + length);
            streak(head - way * length, cy, head, cy, 1.3f, color, Mth.sin(p * Mth.PI) * alpha);
        }
    }

    // A slanted band of light that passes over the panel, then rests.
    private void sweep(float period, float delay, float width, int color, float alpha) {
        float p = cycle(period, -delay);
        if (p > 0.45f) return;
        float slant = h * 0.45f;
        float center = ease(p / 0.45f) * (w + slant + width * 2) - width;
        int rows = Math.max(2, (int) (h / 4));
        int core = argb(color, alpha);
        for (int i = 0; i < rows; i++) {
            float y0 = h * i / rows;
            float y1 = h * (i + 1) / rows;
            float x0 = center - slant * i / rows;
            float x1 = center - slant * (i + 1) / rows;
            for (int side = -1; side <= 1; side += 2) {
                for (int part = 0; part < 3; part++) {
                    float from = side * width / 2 * part / 3;
                    float to = side * width / 2 * (part + 1) / 3;
                    int near = argb(color, alpha * (1 - part / 3f));
                    int far = part == 2 ? core & 0xFFFFFF : argb(color, alpha * (1 - (part + 1) / 3f));
                    quad(x0 + from, y0, near, x1 + from, y1, near, x1 + to, y1, far, x0 + to, y0, far);
                }
            }
        }
    }

    // A wavy ribbon across the panel, fading out at both ends.
    private void ribbon(float at, float swell, float frequency, float speed, float thick, int color, float alpha) {
        int parts = Math.max(8, (int) (w / 4));
        float lastX = 0, lastY = 0, lastLight = 0;
        for (int i = 0; i <= parts; i++) {
            float u = i / (float) parts;
            float x = u * w;
            float y = h * at + Mth.sin(x * frequency + t * speed) * swell;
            float light = alpha * Math.min(1, Math.min(u, 1 - u) * 5);
            if (i > 0) {
                for (int side = -1; side <= 1; side += 2) {
                    quad(lastX, lastY, argb(color, lastLight), x, y, argb(color, light), x, y + side * thick, argb(color, 0), lastX, lastY + side * thick, argb(color, 0));
                }
            }
            lastX = x;
            lastY = y;
            lastLight = light;
        }
    }

    private void column(float at, float swell, float frequency, float speed, float thick, int color, float alpha) {
        int parts = Math.max(8, (int) (h / 4));
        float lastX = 0, lastY = 0, lastLight = 0;
        for (int i = 0; i <= parts; i++) {
            float u = i / (float) parts;
            float y = u * h;
            float x = at + Mth.sin(y * frequency + t * speed) * swell;
            float light = alpha * Math.min(1, Math.min(u, 1 - u) * 5);
            if (i > 0) {
                for (int side = -1; side <= 1; side += 2) {
                    quad(lastX, lastY, argb(color, lastLight), x, y, argb(color, light), x + side * thick, y, argb(color, 0), lastX + side * thick, lastY, argb(color, 0));
                }
            }
            lastX = x;
            lastY = y;
            lastLight = light;
        }
    }

    private void bottomGlow(int color, float alpha, float reach) {
        rise(h, h - Math.min(h, Math.max(16, h * reach)), color, alpha);
    }

    private void topGlow(int color, float alpha, float reach) {
        rise(0, Math.min(h, Math.max(16, h * reach)), color, alpha);
    }

    private void rise(float from, float to, int color, float alpha) {
        int columns = Math.max(4, (int) (w / 1.5f));
        int rows = 5;
        for (int row = 0; row < rows; row++) {
            float y0 = Mth.lerp(row / (float) rows, from, to);
            float y1 = Mth.lerp((row + 1) / (float) rows, from, to);
            int near = argb(color, alpha * Mth.square(1 - row / (float) rows));
            int far = argb(color, alpha * Mth.square(1 - (row + 1) / (float) rows));
            for (int i = 0; i < columns; i++) {
                float x0 = w * i / columns;
                float x1 = w * (i + 1) / columns;
                edgeQuad(x0, y0, near, x0, y1, far, x1, y1, far, x1, y0, near);
            }
        }
    }

    // Glows running around the inside of the border. A length of 1 lights the whole way round.
    private void edge(int heads, float speed, float length, int color, float alpha, float depth) {
        float[] at = new float[heads];
        for (int i = 0; i < heads; i++) at[i] = t * speed + i / (float) heads;
        halo(at, length, color, alpha, depth);
    }

    // One glow, placed by how far round the border it is, clockwise from the top left.
    private void light(float at, float length, int color, float alpha, float depth) {
        halo(new float[]{at}, length, color, alpha, depth);
    }

    private void halo(float[] heads, float length, int color, float alpha, float depth) {
        if (alpha <= 0.01f) return;
        float reach = depth * 1.6f;
        int columns = Math.max(2, (int) Math.ceil(w / 3));
        int rows = Math.max(2, (int) Math.ceil(h / 3));
        int[] above = new int[columns + 1];
        int[] below = new int[columns + 1];
        for (int row = 0; row <= rows; row++) {
            float y = h * row / rows;
            for (int i = 0; i <= columns; i++) below[i] = argb(color, alpha * shade(w * i / columns, y, heads, length, reach));
            for (int i = 0; row > 0 && i < columns; i++) {
                if ((above[i] | above[i + 1] | below[i] | below[i + 1]) >>> 24 == 0) continue;
                float x0 = w * i / columns, x1 = w * (i + 1) / columns, y0 = h * (row - 1) / rows;
                edgeQuad(x0, y0, above[i], x0, y, below[i], x1, y, below[i + 1], x1, y0, above[i + 1]);
            }
            int[] swap = above;
            above = below;
            below = swap;
        }
    }

    private float shade(float x, float y, float[] heads, float length, float reach) {
        // Rounder than the outline itself, so the glow has no corners inside it.
        float round = Math.min(Math.max(radius, reach), Math.min(w, h) / 2);
        float qx = Math.abs(x - w / 2) - (w / 2 - round), qy = Math.abs(y - h / 2) - (h / 2 - round);
        float inside = -(Mth.length(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - round);
        float near = Mth.square(1 - Mth.clamp(inside / reach, 0, 1));
        if (near <= 0 || length >= 1) return near;
        float around = (float) (Mth.atan2((y - h / 2) / h, (x - w / 2) / w) / Mth.TWO_PI) + 0.375f;
        float best = 0;
        for (float head : heads) {
            float away = around - head;
            away = Math.abs(away - Math.round(away));
            if (away < length / 2) best = Math.max(best, Mth.square(Mth.cos(away / length * Mth.PI)));
        }
        return near * best;
    }

    // A round, soft light with a brighter heart.
    private void mote(float cx, float cy, float size, int color, float alpha) {
        if (alpha <= 0.01f) return;
        disc(cx, cy, size * 2.2f, color, alpha * 0.55f);
        disc(cx, cy, size * 0.8f, Painter.mix(color, 0xFFFFFF, 0.35f), alpha);
    }

    private void disc(float cx, float cy, float size, int color, float alpha) {
        int core = argb(color, alpha);
        int none = argb(color, 0);
        int sides = size > 10 ? 32 : 12;
        for (int i = 0; i < sides; i++) {
            float a = i * Mth.TWO_PI / sides;
            float b = (i + 1) * Mth.TWO_PI / sides;
            quad(cx, cy, core, cx + Mth.cos(a) * size, cy + Mth.sin(a) * size, none,
                    cx + Mth.cos(b) * size, cy + Mth.sin(b) * size, none, cx, cy, core);
        }
    }

    private void ring(float cx, float cy, float size, float thick, int color, float alpha) {
        if (alpha <= 0.01f) return;
        int sides = Math.clamp((int) (size * 1.5f), 16, 96);
        int core = argb(color, alpha);
        int none = argb(color, 0);
        float inner = Math.max(0, size - thick);
        float outer = size + thick * 0.4f;
        for (int i = 0; i < sides; i++) {
            float a = i * Mth.TWO_PI / sides;
            float b = (i + 1) * Mth.TWO_PI / sides;
            float ax = Mth.cos(a), ay = Mth.sin(a), bx = Mth.cos(b), by = Mth.sin(b);
            quad(cx + ax * inner, cy + ay * inner, none, cx + ax * size, cy + ay * size, core,
                    cx + bx * size, cy + by * size, core, cx + bx * inner, cy + by * inner, none);
            quad(cx + ax * size, cy + ay * size, core, cx + ax * outer, cy + ay * outer, none,
                    cx + bx * outer, cy + by * outer, none, cx + bx * size, cy + by * size, core);
        }
    }

    private void streak(float x0, float y0, float x1, float y1, float thick, int color, float alpha) {
        streak(x0, y0, x1, y1, thick, color, 0, alpha);
    }

    // A feathered line whose brightness goes from one end to the other.
    private void streak(float x0, float y0, float x1, float y1, float thick, int color, float from, float to) {
        float dx = x1 - x0, dy = y1 - y0;
        float length = Mth.sqrt(dx * dx + dy * dy);
        if (length < 0.01f || Math.max(from, to) <= 0.01f) return;
        float nx = -dy / length * thick, ny = dx / length * thick;
        int parts = Math.max(1, (int) (length / 4));
        for (int i = 0; i < parts; i++) {
            float u = i / (float) parts, v = (i + 1) / (float) parts;
            float ax = x0 + dx * u, ay = y0 + dy * u, bx = x0 + dx * v, by = y0 + dy * v;
            int a = argb(color, Mth.lerp(u, from, to));
            int b = argb(color, Mth.lerp(v, from, to));
            for (int side = -1; side <= 1; side += 2) {
                quad(ax, ay, a, bx, by, b, bx + nx * side, by + ny * side, argb(color, 0), ax + nx * side, ay + ny * side, argb(color, 0));
            }
        }
        if (from < to * 0.5f) disc(x1, y1, thick, color, to * 0.8f);
    }

    // Anything outside the outline is pulled onto it and made invisible, so effects fade out at the border.
    private void quad(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
        float[] a = inside(x0, y0, c0), b = inside(x1, y1, c1), c = inside(x2, y2, c2), d = inside(x3, y3, c3);
        put(a, b, c, d);
    }

    // For shapes that lie on the border itself: pulled inside, but keeping their brightness.
    private void edgeQuad(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
        float[] a = inside(x0, y0, c0), b = inside(x1, y1, c1), c = inside(x2, y2, c2), d = inside(x3, y3, c3);
        a[2] = Float.intBitsToFloat(c0);
        b[2] = Float.intBitsToFloat(c1);
        c[2] = Float.intBitsToFloat(c2);
        d[2] = Float.intBitsToFloat(c3);
        put(a, b, c, d);
    }

    private void put(float[] a, float[] b, float[] c, float[] d) {
        mesh.quad(left + a[0], top + a[1], Float.floatToRawIntBits(a[2]), left + b[0], top + b[1], Float.floatToRawIntBits(b[2]),
                left + c[0], top + c[1], Float.floatToRawIntBits(c[2]), left + d[0], top + d[1], Float.floatToRawIntBits(d[2]));
    }

    private float[] inside(float x, float y, int color) {
        float px = Mth.clamp(x, 0, w);
        float py = Mth.clamp(y, 0, h);
        float cx = Mth.clamp(px, radius, Math.max(radius, w - radius));
        float cy = Mth.clamp(py, radius, Math.max(radius, h - radius));
        float dx = px - cx, dy = py - cy;
        float away = Mth.sqrt(dx * dx + dy * dy);
        if (away > radius) {
            px = cx + dx / away * radius;
            py = cy + dy / away * radius;
        }
        // How far inside the outline the point is, which also dims it near the walls.
        float qx = Math.abs(x - w / 2) - (w / 2 - radius), qy = Math.abs(y - h / 2) - (h / 2 - radius);
        float outside = Mth.length(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - radius;
        int shade = (int) ((color >>> 24) * Mth.clamp(-outside / 7, 0, 1));
        return new float[]{px, py, Float.intBitsToFloat(shade << 24 | color & 0xFFFFFF)};
    }

    private static int argb(int color, float alpha) {
        return (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | color & 0xFFFFFF;
    }

    private static float ease(float p) {
        return 1 - (1 - p) * (1 - p);
    }

    private float cycle(float period, float offset) {
        float p = t / period + offset;
        return p - Mth.floor(p);
    }

    // Bigger panels get more lights, so they look as busy as small ones.
    private int count(int base) {
        float size = Mth.clamp(Mth.sqrt(w * h) / 100, 0.6f, 1.6f);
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
