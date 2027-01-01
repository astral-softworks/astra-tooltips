package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import dev.astra.tooltips.mixin.TextTooltipAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The Sigil theme: an illuminated card. Two metals in the frame with studs hanging from it, the item in a diamond with
 * something turning round it, airy text between rules, and a scene behind it all that tells what the item is.
 */
final class Sigil {

    /** The frame, the second metal under it, the accent of the tag and the studs, and the card's back. */
    private enum Mood {
        COMMON(0xC4DAD6, 0x46585C, 0xE6D6A4, 0x131D21),
        UNCOMMON(0xB8FFE2, 0x7C5619, 0xF6D47C, 0x0E2626),
        RARE(0x92CAFF, 0x2B3C9C, 0xAEEBFF, 0x0F1B36),
        EPIC(0xE8A4EE, 0x2D2D80, 0xF0AAF2, 0x1D122F),
        ANCIENT(0xF2A880, 0x6C2739, 0xFFD38E, 0x2A1416),
        LEGENDARY(0xFFDD80, 0x8C4B17, 0xFFF1B4, 0x2A1D0D),
        CURSED(0xF2727A, 0x5A183A, 0xFFA2A6, 0x250C16),
        FROST(0xC6F3FF, 0x2A70A6, 0x92E2FF, 0x102330),
        NATURE(0x70DA72, 0x245C23, 0xF2717D, 0x0E2415),
        FIRE(0xFFB762, 0x8C2F13, 0xFFDE78, 0x2D140C),
        WATER(0x88DEEC, 0x1F4E94, 0xA8F4D6, 0x0C2136);

        final int frame, under, accent, back;

        Mood(int frame, int under, int accent, int back) {
            this.frame = frame;
            this.under = under;
            this.accent = accent;
            this.back = back;
        }

        static Mood of(Element element, Kind kind) {
            // The grand ranks keep their own look, whatever the item is made of.
            return kind.ordinal() >= Kind.EPIC.ordinal() ? valueOf(kind.name()) : switch (element) {
                case FROST -> FROST;
                case NATURE -> NATURE;
                case FIRE -> FIRE;
                case WATER -> WATER;
                default -> valueOf(kind.name());
            };
        }
    }

    private static final int[][] CORNERS = {{-11, -9}, {-9, 10}, {11, 8}};
    private static final Set<ChatFormatting> PLAIN = Set.of(ChatFormatting.WHITE, ChatFormatting.GRAY, ChatFormatting.BLUE, ChatFormatting.DARK_GREEN, ChatFormatting.DARK_PURPLE);
    private static final Pattern STAT = Pattern.compile("\\s*[+-]?\\d[\\d.,]*%? .*");

    // # the metal, o the accent, drawn hanging from the top edge and flipped for the bottom one.
    private static final String[] PLUS = {"...o...", "...o...", "###o###", "...o...", "...o..."};
    private static final String[] SPRIG = {"...o...", ".#.o...", "###o.#.", "..#o###", "...o#..", "...o..."};
    private static final String[] ICICLE = {".#ooo#.", "..#o#..", "..#o#..", "...o...", "...o..."};
    private static final String[] TONGUE = {"..ooo..", ".#ooo..", "..#oo..", "..#o...", "...o...", "...#..."};
    private static final String[] DROP = {"...#...", "...o...", "..#o#..", ".#ooo#.", "..#o#.."};

    private static final String[] FLAKE = {"...#...", ".#.#.#.", "..#.#..", "##.o.##", "..#.#..", ".#.#.#.", "...#..."};
    private static final String[] BUD = {".oo.", "o##o", "o##o", ".oo."};

    private Sigil() {
    }

    /** The color the card, and everything that borrows it, takes for an item. */
    static int color(ItemStack stack, Kind kind) {
        var mood = Mood.of(Element.of(stack), kind);
        return mood.name().equals(kind.name()) ? Config.get().color(kind) : mood.frame;
    }

    private static int accent(ItemStack stack) {
        return Mood.of(Element.of(stack), Kind.of(stack)).accent;
    }

    // ---- The card ----

    static void card(Mesh mesh, Element element, Kind kind, int color, int x, int y, int width, int height, boolean plain, int panel, float time) {
        var mood = Mood.of(element, kind);
        mesh.vertical(x, y, x + width, y + height, argb(mood.back, panel), argb(mix(mood.back, 0x020305, 0.78f), panel));
        if (!plain && width > 60 && height > 30) scene(mesh, mood, color, x + 2, y + 2, width - 4, height - 4, time);
        frame(mesh, x + 1, y + 1, width - 2, height - 2, argb(mood.under, 255));
        frame(mesh, x, y, width, height, argb(color, 255));
        if (width < 50) return;
        var stud = switch (mood) {
            case NATURE -> SPRIG;
            case FROST -> ICICLE;
            case FIRE -> TONGUE;
            case WATER -> DROP;
            default -> PLUS;
        };
        // An even number, so that one always hangs in the middle.
        int spans = Math.max(1, Math.round((width - 25) / 76f)) * 2;
        for (int i = 0; i <= spans; i++) {
            int at = x + 12 + Math.round((width - 25) * i / (float) spans) - 3;
            for (boolean flip : new boolean[]{false, true}) {
                int top = flip ? y + height - 1 - stud.length : y + 1;
                art(mesh, stud, at + 1, top + (flip ? -1 : 1), argb(mood.under, 255), argb(mood.under, 255), flip);
                art(mesh, stud, at, top, argb(color, 255), argb(mood == Mood.NATURE ? mood.accent : mix(color, 0xFFFFFF, 0.6f), 255), flip);
            }
        }
        // Notches beside the corners.
        for (int at : new int[]{x + 6, x + width - 7}) {
            mesh.rect(at, y - 1, at + 1, y, argb(color, 255));
            mesh.rect(at, y + height, at + 1, y + height + 1, argb(color, 255));
        }
    }

    private static void scene(Mesh mesh, Mood mood, int color, int x, int y, int width, int height, float time) {
        switch (mood) {
            case COMMON -> motes(mesh, mood.accent, x, y, width, height, 7, 3, time, 90);
            case UNCOMMON -> {
                triangles(mesh, color, mood.accent, x, y, width, height, time);
                motes(mesh, mood.accent, x, y, width, height, 6, 5, time, 100);
            }
            case RARE -> constellation(mesh, color, x, y, width, height, time);
            case EPIC -> {
                threads(mesh, color, 0x5FA8C8, x, y, width, height, time);
                stars(mesh, 0x6FC4E0, x, y, width, height, time);
            }
            case LEGENDARY -> {
                threads(mesh, color, 0xFF9A3C, x, y, width, height, time);
                motes(mesh, mood.accent, x, y, width, height, 10, 5, time, 150);
            }
            case ANCIENT, FIRE -> {
                int glow = mood == Mood.FIRE ? 0xFF6A1E : 0xB0402C;
                mesh.vertical(x, y + height * 0.55f, x + width, y + height, argb(glow, 0), argb(glow, 46 + (int) (8 * Mth.sin(time * 2.3f))));
                motes(mesh, mood.accent, x, y, width, height, width * height / 700 + 6, 11, time, 190);
            }
            case CURSED -> {
                mesh.vertical(x, y + height * 0.5f, x + width, y + height, argb(0x8A1030, 0), argb(0x8A1030, 60));
                motes(mesh, color, x, y, width, height, 9, 7, time, 120);
            }
            case FROST -> frost(mesh, x, y, width, height, time);
            case NATURE -> vines(mesh, x, y, width, height, time);
            case WATER -> water(mesh, x, y, width, height, time);
        }
    }

    /** Specks adrift, rising at their own pace. */
    private static void motes(Mesh mesh, int color, int x, int y, int width, int height, int count, float speed, float time, int alpha) {
        for (int i = 0; i < count; i++) {
            float way = Mth.frac(noise(i, 1) + time * speed * (0.5f + noise(i, 2)) / height);
            int px = x + 3 + (int) (noise(i, 3) * (width - 6) + Mth.sin(time * (0.5f + noise(i, 4)) + i) * 3);
            int py = y + height - 3 - (int) (way * (height - 6));
            mesh.rect(px, py, px + 1, py + (i % 3 == 0 ? 1 : 2), argb(color, (int) (alpha * ends(way) * (0.55f + 0.45f * Mth.sin(time * 3 + i * 2)))));
        }
    }

    private static void triangles(Mesh mesh, int color, int accent, int x, int y, int width, int height, float time) {
        int count = Mth.clamp(width * height / 2200, 3, 8);
        for (int i = 0; i < count; i++) {
            float way = Mth.frac(noise(i, 5) + time * (2 + noise(i, 6) * 2) / height);
            int size = 3 + i % 2;
            int px = x + 7 + (int) (Mth.frac(i * 0.618f + 0.35f) * (width - 14)), py = y + height - 4 - (int) (way * (height - 14));
            int shade = argb(i % 2 == 0 ? accent : color, (int) (85 * ends(way)));
            // Two rows to each step, for the tall pixel slope.
            for (int row = 0; row < size; row++) {
                int top = py - 2 * size + row * 2;
                mesh.rect(px - row, top, px - row + 1, top + 2, shade);
                if (row > 0) mesh.rect(px + row, top, px + row + 1, top + 2, shade);
            }
            mesh.rect(px - size, py, px + size + 1, py + 1, shade);
        }
    }

    /** Lines strung out from a point, with light running along them. */
    private static void threads(Mesh mesh, int near, int far, int x, int y, int width, int height, float time) {
        // On a short card the name and the item take up the left.
        float cx = x + width * (height < 70 ? 0.72f : 0.27f), cy = y + height * 0.48f;
        for (int i = 0; i < 13; i++) {
            float angle = (i + noise(i, 7) * 0.7f) * Mth.TWO_PI / 13 + time * 0.02f;
            float dx = Mth.cos(angle), dy = Mth.sin(angle);
            // One pixel for each step along the longer side, so that the line stays one pixel thick.
            float step = 1 / Math.max(Math.abs(dx), Math.abs(dy));
            float length = width * (0.45f + noise(i, 8) * 0.4f);
            float pulse = Mth.frac(time * 0.16f + noise(i, 9)) * 1.6f;
            int shade = i % 3 == 0 ? far : near;
            for (float d = 5; d < length; d += step) {
                int px = Math.round(cx + dx * d), py = Math.round(cy + dy * d);
                if (px < x || py < y || px >= x + width || py >= y + height) break;
                float along = d / length, lit = Math.max(0, 1 - Math.abs(along - pulse) * 5);
                mesh.rect(px, py, px + 1, py + 1, argb(shade, (int) ((1 - along) * (34 + 110 * lit))));
            }
        }
    }

    private static void stars(Mesh mesh, int color, int x, int y, int width, int height, float time) {
        for (int i = 0; i < 6; i++) {
            float beat = time * 0.22f + noise(i, 10);
            int turn = Mth.floor(beat);
            // Each star comes back somewhere else.
            int px = x + 6 + (int) (noise(i + turn * 31, 11) * (width - 12)), py = y + 8 + (int) (noise(i + turn * 31, 12) * (height - 16));
            star(mesh, px, py, color, Mth.sin(Mth.frac(beat) * Mth.PI));
        }
    }

    private static void star(Mesh mesh, int x, int y, int color, float open) {
        int arm = open > 0.6f ? 2 : open > 0.25f ? 1 : 0;
        cross(mesh, x, y, arm, argb(color, (int) (110 * open)));
        mesh.rect(x, y, x + 1, y + 1, argb(mix(color, 0xFFFFFF, 0.5f), (int) (150 * open)));
    }

    /** Stars joined up one after another across the card. */
    private static void constellation(Mesh mesh, int color, int x, int y, int width, int height, float time) {
        int count = Mth.clamp(width / 22, 4, 9), px = 0, py = 0;
        for (int i = 0; i < count; i++) {
            int nx = x + 8 + Math.round((width - 16) * (i + 0.6f * noise(i, 13)) / count) + Math.round(Mth.sin(time * 0.3f + i) * 2);
            int ny = y + 8 + Math.round((height - 16) * noise(i, 14)) + Math.round(Mth.cos(time * 0.25f + i * 2) * 2);
            if (i > 0) {
                int steps = Math.max(Math.abs(nx - px), Math.abs(ny - py));
                float run = Mth.frac(time * 0.12f) * (count + 1) - i;
                for (int s = 4; s < steps - 3; s++) {
                    float along = s / (float) steps, lit = Math.max(0, 1 - Math.abs(along - run) * 3);
                    int lx = Math.round(Mth.lerp(along, px, nx)), ly = Math.round(Mth.lerp(along, py, ny));
                    mesh.rect(lx, ly, lx + 1, ly + 1, argb(color, (int) (36 + 90 * lit)));
                }
            }
            star(mesh, nx, ny, color, 0.7f + 0.3f * Mth.sin(time * 1.6f + i * 1.9f));
            px = nx;
            py = ny;
        }
    }

    private static void frost(Mesh mesh, int x, int y, int width, int height, float time) {
        // Rime along the edges, in broken runs.
        for (int at = 0, i = 0; at < width; i++) {
            int run = 5 + (int) (noise(i, 15) * 11), deep = 1 + (int) (noise(i, 16) * 3);
            mesh.rect(x + at, y, x + Math.min(width, at + run), y + deep, argb(0x9FD4E8, 62));
            mesh.rect(x + at, y + height - 4 + deep, x + Math.min(width, at + run), y + height, argb(0x9FD4E8, 40));
            at += run;
        }
        for (int at = 0, i = 40; at < height; i++) {
            int run = 5 + (int) (noise(i, 15) * 9), deep = 1 + (int) (noise(i, 16) * 2);
            mesh.rect(x, y + at, x + deep, y + Math.min(height, at + run), argb(0x9FD4E8, 48));
            mesh.rect(x + width - 3 + deep, y + at, x + width, y + Math.min(height, at + run), argb(0x9FD4E8, 48));
            at += run;
        }
        // Meltwater creeping down from the top edge.
        for (int at = 14, i = 0; at < width - 8; i++) {
            float length = 4 + 9 * Math.max(0, Mth.sin(time * 0.5f + i * 2.1f));
            mesh.vertical(x + at, y + 2, x + at + 1, y + 2 + Math.round(length), argb(0x5FB4DC, 150), argb(0x5FB4DC, 20));
            at += 15 + (int) (noise(i, 17) * 14);
        }
        int count = Mth.clamp(width * height / 1500, 4, 12);
        for (int i = 0; i < count; i++) {
            float way = Mth.frac(noise(i, 18) + time * (4 + noise(i, 19) * 4) / height);
            int px = x + 2 + (int) (Mth.frac(i * 0.618f + 0.2f) * (width - 12) + Mth.sin(time * 0.7f + i) * 3);
            art(mesh, FLAKE, px, y + (int) (way * (height - 8)), argb(0x3E94BC, (int) (135 * ends(way))), argb(0xA8E6FF, (int) (190 * ends(way))), false);
        }
    }

    private static void vines(Mesh mesh, int x, int y, int width, int height, float time) {
        int count = Mth.clamp(width / 45, 2, 5);
        for (int i = 0; i < count; i++) {
            int base = x + Math.round(width * (i + 0.75f + 0.3f * noise(i, 20)) / (count + 0.4f));
            // They creep down and draw back a little, never in step.
            int reach = Math.round(height * (0.6f + 0.35f * noise(i, 21)) * (0.85f + 0.15f * Mth.sin(time * 0.35f + i * 2)));
            for (int row = 0; row < reach; row++) {
                int px = base + Math.round(Mth.sin(row * 0.075f + i * 2.2f) * 2.4f + Mth.sin(time * 0.8f + row * 0.03f + i) * row / reach * 2.2f);
                float fade = 1 - row / (float) reach;
                int stem = argb(0x37A53F, (int) (30 + 125 * fade)), leaf = argb(0x2C8C38, (int) (24 + 130 * fade));
                mesh.rect(px, y + row, px + 1, y + row + 1, stem);
                int joint = (row + i * 5) % 11;
                int side = (row + i * 5) / 11 % 2 == 0 ? 1 : -1;
                // A leaf widens as it nears its joint.
                int wide = joint == 5 ? 1 : joint == 6 ? 2 : joint == 7 ? 4 : joint == 8 ? 2 : 0;
                if (wide > 0) mesh.rect(side > 0 ? px + 1 : px - wide, y + row, side > 0 ? px + 1 + wide : px, y + row + 1, leaf);
            }
        }
    }

    private static void water(Mesh mesh, int x, int y, int width, int height, float time) {
        // Light from above, folding over itself.
        for (int band = 0; band < 3; band++) {
            for (int column = 0; column < width; column++) {
                float wave = Mth.sin(column * 0.09f + time * (0.8f + band * 0.3f) + band * 2) + Mth.sin(column * 0.043f - time * 0.6f + band);
                int py = y + 5 + band * 7 + Math.round(wave * 1.6f);
                if (py < y + height) mesh.rect(x + column, py, x + column + 1, py + 1, argb(0x6FC8E8, 62 - band * 17));
            }
        }
        int count = Mth.clamp(width * height / 1500, 4, 12);
        for (int i = 0; i < count; i++) {
            float way = Mth.frac(noise(i, 22) + time * (6 + noise(i, 23) * 7) / height);
            int size = 2 + i % 3, px = x + 4 + (int) (Mth.frac(i * 0.618f + 0.1f) * (width - 12) + Mth.sin(time * 1.3f + i) * 2), py = y + height - 6 - (int) (way * (height - 10));
            int ring = argb(0x7FD4F0, (int) (125 * ends(way)));
            mesh.rect(px + 1, py, px + size, py + 1, ring);
            mesh.rect(px + 1, py + size, px + size, py + size + 1, ring);
            mesh.rect(px, py + 1, px + 1, py + size, ring);
            mesh.rect(px + size, py + 1, px + size + 1, py + size, ring);
        }
    }

    /** The game's own enchanting letters and souls, which need the graphics rather than the mesh. */
    static void letters(GuiGraphicsExtractor graphics, Element element, Kind kind, float left, float top, float right, float bottom, float alpha, float time) {
        var mood = Mood.of(element, kind);
        if (mood != Mood.ANCIENT && mood != Mood.CURSED) return;
        float width = right - left - 24, height = bottom - top - 20;
        int count = Mth.clamp((int) (width * height / 1900), 3, 9);
        for (int i = 0; i < count; i++) {
            float way = Mth.frac(noise(i, 24) + time * (3 + noise(i, 25) * 3) / height);
            var name = mood == Mood.ANCIENT ? "sga_" + (char) ('a' + (int) (noise(i, 26) * 26)) : "soul_" + (int) (way * 10);
            graphics.blit(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("textures/particle/" + name + ".png"),
                    Math.round(left + 8 + Mth.frac(i * 0.618f + 0.4f) * width), Math.round(bottom - 12 - way * height), 0, 0, 8, 8, 8, 8,
                    argb(mood == Mood.ANCIENT ? mood.frame : 0xFF8A94, (int) (100 * ends(way) * alpha)));
        }
    }

    // ---- The item's diamond ----

    static void slot(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int color, float alpha) {
        var mood = Mood.of(Element.of(stack), Kind.of(stack));
        float time = time();
        int cx = x + 12, cy = y + 12;
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 9, y - 9, 43, 43), alpha);
        for (int row = -11; row <= 11; row++) {
            int half = 11 - Math.abs(row);
            mesh.rect(cx - half, cy + row, cx + half + 1, cy + row + 1, argb(mix(mood.back, color, 0.1f), 220));
        }
        int line = mood == Mood.UNCOMMON || mood == Mood.COMMON ? mood.accent : color;
        switch (mood) {
            case UNCOMMON -> {
                turning(mesh, cx, cy, 3, 16, time * 0.5f - Mth.HALF_PI, argb(color, 105));
                turning(mesh, cx, cy, 3, 16, Mth.HALF_PI - time * 0.5f, argb(mood.accent, 90));
            }
            case EPIC -> {
                ring(mesh, cx, cy, 13, 26, time * 0.5f, color, 150);
                ring(mesh, cx, cy, 16, 32, -time * 0.35f, color, 95);
                for (int i = 0; i < 3; i++) orbit(mesh, cx, cy, 15, time * 0.9f + i * Mth.TWO_PI / 3, 0xFFFFFF);
            }
            case RARE -> {
                ring(mesh, cx, cy, 15, 30, time * 0.3f, color, 100);
                for (int i = 0; i < 2; i++) {
                    float angle = time * 0.8f + i * Mth.PI;
                    cross(mesh, cx + Math.round(Mth.cos(angle) * 15), cy + Math.round(Mth.sin(angle) * 15), 1, argb(mix(color, 0xFFFFFF, 0.5f), 230));
                }
            }
            case LEGENDARY -> {
                for (int i = 0; i < 16; i++) {
                    float angle = i * Mth.TWO_PI / 16 + time * 0.25f;
                    int reach = i % 2 == 0 ? 17 : 14;
                    for (int d = 10; d <= reach; d++) dot(mesh, cx + Math.round(Mth.cos(angle) * d), cy + Math.round(Mth.sin(angle) * d), argb(color, 150 - (d - 10) * 12));
                }
            }
            case ANCIENT -> {
                turning(mesh, cx, cy, 4, 16, time * 0.4f, argb(color, 110));
                turning(mesh, cx, cy, 4, 16, -time * 0.4f, argb(mood.accent, 75));
            }
            case FIRE -> {
                for (int i = 0; i < 12; i++) {
                    float way = Mth.frac(time * (0.5f + noise(i, 30) * 0.5f) + noise(i, 31));
                    int side = Math.round((noise(i, 32) * 2 - 1) * 11);
                    dot(mesh, cx + side + Math.round(Mth.sin(time * 3 + i)), cy - (12 - Math.abs(side)) - Math.round(way * 7), argb(mix(0xFFE08A, 0xE0401A, way), (int) (230 * (1 - way))));
                }
            }
            case WATER -> {
                for (int i = 0; i < 2; i++) {
                    float way = Mth.frac(time * 0.45f + i * 0.5f);
                    diamond(mesh, cx, cy, 12 + Math.round(way * 5), argb(color, (int) (150 * (1 - way))));
                }
            }
            case CURSED -> {
                int jolt = Math.floorMod((int) (time * 9), 7) < 2 ? 2 : 1;
                diamond(mesh, cx - jolt, cy, 12, argb(0xC01040, 120));
                diamond(mesh, cx + jolt, cy, 12, argb(0x6A4CE0, 100));
            }
            default -> {
            }
        }
        diamond(mesh, cx, cy, 12, argb(line, 255));
        // A gleam running round the outline.
        for (int i = 0; i < 5; i++) {
            int[] at = along(Math.floorMod((int) (time * 14) - i, 96));
            dot(mesh, cx + at[0], cy + at[1], argb(0xFFFFFF, 210 - i * 40));
        }
        if (mood == Mood.FROST) {
            for (int i = 0; i < 3; i++) {
                float open = Mth.sin(Mth.frac(time * 0.3f + i / 3f) * Mth.PI);
                int gx = cx + CORNERS[i][0], gy = cy + CORNERS[i][1], arm = Math.round(open * 5);
                art(mesh, FLAKE, gx - 3, gy - 3, argb(0x8FC8DC, (int) (130 * open)), argb(0xFFFFFF, (int) (255 * open)), false);
                cross(mesh, gx, gy, arm, argb(0x7FD8FF, (int) (255 * open)));
            }
        } else if (mood == Mood.NATURE) {
            creeper(mesh, cx, cy, time);
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    /** A tendril that grows round the diamond from its top, blooms, and lets go. */
    private static void creeper(Mesh mesh, int cx, int cy, float time) {
        float beat = Mth.frac(time / 9);
        int length = Math.round(Math.min(1, beat / 0.6f) * 62);
        int alpha = (int) (255 * Mth.clamp((1 - beat) * 8, 0, 1));
        for (int i = 0; i < length; i++) {
            int[] at = along(i);
            // It weaves over and under the line.
            int out = Math.round(Mth.sin(i * 0.5f) * 1.6f) + 1;
            int px = cx + at[0] + Integer.signum(at[0]) * out, py = cy + at[1];
            dot(mesh, px, py, argb(0x3DBB45, alpha));
            if (i % 8 == 4) {
                dot(mesh, px + 1, py - 1, argb(0x7BE87C, alpha));
                dot(mesh, px + 2, py - 1, argb(0x4FD058, alpha));
            }
        }
        if (beat > 0.6f) art(mesh, BUD, cx - 2, cy - 15, argb(0xFFE08A, alpha), argb(0xF2717D, alpha), false);
    }

    /** A point on the outline of the diamond, counted clockwise from its top. */
    private static int[] along(int step) {
        int side = step / 24 % 4;
        float d = step % 24 / 2f;
        int a = (int) d, b = 12 - a;
        return switch (side) {
            case 0 -> new int[]{a, -b};
            case 1 -> new int[]{b, a};
            case 2 -> new int[]{-a, b};
            default -> new int[]{-b, -a};
        };
    }

    private static void diamond(Mesh mesh, int x, int y, int radius, int color) {
        for (int d = 0; d < radius; d++) {
            dot(mesh, x + d, y - radius + d, color);
            dot(mesh, x + radius - d, y + d, color);
            dot(mesh, x - d, y + radius - d, color);
            dot(mesh, x - radius + d, y - d, color);
        }
    }

    /** The outline of a turning shape, pixel by pixel. */
    private static void turning(Mesh mesh, int x, int y, int sides, int radius, float angle, int color) {
        for (int side = 0; side < sides; side++) {
            float a = angle + side * Mth.TWO_PI / sides, b = angle + (side + 1) * Mth.TWO_PI / sides;
            int ax = Math.round(Mth.cos(a) * radius), ay = Math.round(Mth.sin(a) * radius), bx = Math.round(Mth.cos(b) * radius), by = Math.round(Mth.sin(b) * radius);
            int steps = Math.max(Math.abs(bx - ax), Math.abs(by - ay));
            for (int i = 0; i < steps; i++) dot(mesh, x + Math.round(Mth.lerp(i / (float) steps, ax, bx)), y + Math.round(Mth.lerp(i / (float) steps, ay, by)), color);
        }
    }

    private static void ring(Mesh mesh, int x, int y, int radius, int count, float turn, int color, int alpha) {
        for (int i = 0; i < count; i++) {
            float angle = turn + i * Mth.TWO_PI / count;
            dot(mesh, x + Math.round(Mth.cos(angle) * radius), y + Math.round(Mth.sin(angle) * radius), argb(color, i % 4 == 0 ? alpha : alpha / 2));
        }
    }

    private static void orbit(Mesh mesh, int x, int y, int radius, float angle, int color) {
        for (int i = 0; i < 6; i++) {
            float back = angle - i * 0.09f;
            dot(mesh, x + Math.round(Mth.cos(back) * radius), y + Math.round(Mth.sin(back) * radius), argb(color, 230 - i * 38));
        }
    }

    // ---- The text ----

    static void tag(GuiGraphicsExtractor graphics, Font font, ItemStack stack, Component label, int x, int y) {
        var mood = Mood.of(Element.of(stack), Kind.of(stack));
        graphics.fill(x, y, x + font.width(label) + 7, y + 10, Tooltips.fade(0xD0000000 | mix(mood.back, mood.under, 0.42f)));
        graphics.text(font, label, x + 3, y + 1, Tooltips.fade(0xFF000000 | mood.accent));
    }

    /** A rule broken by a small star. A level under one leaves the worn part of it dark, for the durability. */
    static void rule(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int width, float level, int color, float alpha) {
        var mood = Mood.of(Element.of(stack), Kind.of(stack));
        int lit = argb(level > 0.5f ? mix(mood.back, color, 0.55f) : Mth.hsvToRgb(level / 3, 0.65f, 0.95f) & 0xFFFFFF, 255), dark = argb(mix(mood.back, color, 0.16f), 255);
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y - 2, width, 5), alpha);
        int middle = x + width / 2, end = x + 4 + Math.round((width - 8) * level);
        mesh.rect(x + 4, y, middle - 5, y + 1, dark);
        mesh.rect(middle + 6, y, x + width - 4, y + 1, dark);
        mesh.rect(x + 4, y, Math.min(end, middle - 5), y + 1, lit);
        mesh.rect(middle + 6, y, Math.min(end, x + width - 4), y + 1, lit);
        cross(mesh, middle, y, 1, argb(mix(color, 0xFFFFFF, 0.35f), 255));
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    /** Three small stars at the foot of the card, lighting up in turn. */
    static void foot(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, float alpha) {
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 12, y - 3, 25, 7), alpha);
        for (int i = 0; i < 3; i++) {
            float lit = Math.max(0, Mth.sin(time() * 1.8f - i * 0.9f));
            cross(mesh, x + (i - 1) * 8, y, 1, argb(accent(stack), 170 + (int) (85 * lit)));
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    /** Sets the body for this theme: numbers in the card's color, rules for the empty lines, and room between the rest. */
    static List<ClientTooltipComponent> body(List<ClientTooltipComponent> lines, ItemStack stack, Font font) {
        int shade = color(stack, Kind.of(stack));
        var result = new ArrayList<ClientTooltipComponent>();
        for (int i = 0; i < lines.size(); i++) {
            var line = lines.get(i);
            if (!(line instanceof ClientTextTooltip text)) result.add(line);
            else if (line.getWidth(font) > 0) result.add(new Line(inked(text, shade)));
            else if (!result.isEmpty() && i < lines.size() - 1 && !(result.getLast() instanceof Rule)) result.add(new Rule());
        }
        return result;
    }

    private static ClientTooltipComponent inked(ClientTextTooltip line, int shade) {
        boolean stat = STAT.matcher(Tags.read(line)).matches();
        int number = mix(shade, 0xFFFFFF, 0.25f);
        var text = Component.empty();
        // Only the first number is the stat's own.
        boolean[] past = {false};
        ((TextTooltipAccessor) line).astra$text().accept((index, style, point) -> {
            var color = style.getColor();
            boolean plain = color == null || PLAIN.stream().anyMatch(v -> v.getColor() == color.getValue());
            boolean digit = Character.isDigit(point) || point == '.' || point == ',';
            if (point == ' ' && index > 0) past[0] = true;
            // Colors that mean something, such as the red of a penalty, stay.
            var ink = !plain ? style : style.withItalic(false).withColor(stat && digit && !past[0] ? number : 0xE2EAE8);
            text.append(Component.literal(Character.toString(point)).withStyle(ink));
            return true;
        });
        return ClientTooltipComponent.create(text.getVisualOrderText());
    }

    private record Line(ClientTooltipComponent text) implements ClientTooltipComponent {
        @Override
        public int getHeight(Font font) {
            return text.getHeight(font) + 2;
        }

        @Override
        public int getWidth(Font font) {
            return text.getWidth(font);
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            text.extractText(graphics, font, x, y);
        }
    }

    record Rule() implements ClientTooltipComponent {
        @Override
        public int getHeight(Font font) {
            return 11;
        }

        @Override
        public int getWidth(Font font) {
            return 0;
        }
    }

    // ---- Pixels ----

    private static void art(Mesh mesh, String[] rows, int x, int y, int main, int second, boolean flip) {
        for (int row = 0; row < rows.length; row++) {
            var line = rows[flip ? rows.length - 1 - row : row];
            for (int i = 0; i < line.length(); i++) if (line.charAt(i) != '.') dot(mesh, x + i, y + row, line.charAt(i) == 'o' ? second : main);
        }
    }

    private static void dot(Mesh mesh, int x, int y, int color) {
        mesh.rect(x, y, x + 1, y + 1, color);
    }

    private static void cross(Mesh mesh, int x, int y, int arm, int color) {
        mesh.rect(x - arm, y, x + arm + 1, y + 1, color);
        mesh.rect(x, y - arm, x + 1, y, color);
        mesh.rect(x, y + 1, x + 1, y + arm + 1, color);
    }

    private static void frame(Mesh mesh, int x, int y, int width, int height, int color) {
        mesh.rect(x, y, x + width, y + 1, color);
        mesh.rect(x, y + height - 1, x + width, y + height, color);
        mesh.rect(x, y + 1, x + 1, y + height - 1, color);
        mesh.rect(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    private static float time() {
        return Config.get().animation ? Tooltips.now() % 6283185 / 1000f : 0;
    }

    /** Nothing pops in or out: it fades at both ends of its way. */
    private static float ends(float way) {
        return Math.min(1, Math.min(way, 1 - way) * 6);
    }

    private static float noise(int seed, int salt) {
        return Mth.frac(Mth.sin(seed * 12.9898f + salt * 78.233f) * 43758.547f);
    }

    private static int argb(int rgb, int alpha) {
        return Painter.argb(rgb, Mth.clamp(alpha, 0, 255));
    }

    private static int mix(int from, int to, float delta) {
        return Painter.mix(from, to, delta);
    }
}
