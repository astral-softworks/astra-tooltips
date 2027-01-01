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
 * The Sigil theme: each item is set in a round seal that counts out its rank, a larger seal turns behind the text,
 * and a crest on the top edge tells what the item is made of.
 */
final class Sigil {

    /** The frame, the darker line inside it, the accent, and the card's back. */
    private enum Mood {
        COMMON(0xC4DAD6, 0x46585C, 0xE6D6A4, 0x131D21),
        UNCOMMON(0x9BE070, 0x2E5A3A, 0xE2F7A8, 0x10211A),
        RARE(0x92CAFF, 0x2B3C9C, 0xAEEBFF, 0x0F1B36),
        EPIC(0xB896FF, 0x55266E, 0xFFBCE2, 0x1A1230),
        ANCIENT(0xF2A880, 0x6C2739, 0xFFD38E, 0x2A1416),
        LEGENDARY(0xFFDD80, 0x8C4B17, 0xFFF1B4, 0x2A1D0D),
        CURSED(0xF2727A, 0x5A183A, 0xFFA2A6, 0x250C16),
        FROST(0xDCE8FF, 0x5268B0, 0xB9CBFF, 0x141D34),
        NATURE(0xA9D65E, 0x5E4522, 0xFFE28C, 0x17200D),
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

    private static final Set<ChatFormatting> PLAIN = Set.of(ChatFormatting.WHITE, ChatFormatting.GRAY, ChatFormatting.BLUE, ChatFormatting.DARK_GREEN, ChatFormatting.DARK_PURPLE);
    private static final Pattern STAT = Pattern.compile("\\s*[+-]?\\d[\\d.,]*%? .*");

    // Crests for the middle of the top edge, which runs through their fourth row. # frame, o accent, w light, u dark.
    private static final String[] GEM = {"....#....", "...#o#...", "..#owo#..", "###ooo###", "..#uou#..", "...#u#...", "....#...."};
    private static final String[] LEAF = {"......##.", "...#####.", "..##o###.", ".##o###..", ".#o###...", ".o##.....", "u........"};
    private static final String[] FLAME = {"....#....", "...##....", "...###.#.", "..##o###.", ".##ooo##.", ".##owo##.", "..#####.."};
    private static final String[] SNOW = {"....o....", "..#.o.#..", "...#o#...", ".ooowooo.", "...#o#...", "..#.o.#..", "....o...."};
    private static final String[] DROP = {"....#....", "....#....", "...###...", "..#w###..", ".#wo####.", ".#oo###u.", "..###uu.."};
    private static final String[] EYE = {".........", "..#####..", ".#uuuuu#.", "#uuowouu#", ".#uuuuu#.", "..#####..", "........."};

    private static final int CUT = 3;

    private Sigil() {
    }

    /** The color the card, and everything that borrows it, takes for an item. */
    static int color(ItemStack stack, Kind kind) {
        if (Config.get().theme != Theme.SIGIL) return Config.get().color(kind);
        var mood = Mood.of(Element.of(stack), kind);
        return mood.name().equals(kind.name()) ? Config.get().color(kind) : mood.frame;
    }

    // ---- The card ----

    static void card(Mesh mesh, Element element, Kind kind, int color, int x, int y, float width, float height, boolean plain, int panel, float time) {
        var mood = Mood.of(element, kind);
        int foot = mix(mood.back, 0x020305, 0.78f);
        // The corners are cut off in steps.
        for (int i = 0; i < CUT; i++) {
            mesh.rect(x + CUT - i, y + i, x + width - CUT + i, y + i + 1, argb(mood.back, panel));
            mesh.rect(x + CUT - i, y + height - 1 - i, x + width - CUT + i, y + height - i, argb(foot, panel));
        }
        mesh.vertical(x, y + CUT, x + width, y + height - CUT, argb(mood.back, panel), argb(foot, panel));
        if (!plain && width > 60 && height > 30) scene(mesh, mood, color, x + 2, y + 2, Math.round(width) - 4, Math.round(height) - 4, time);
        frame(mesh, x + 1, y + 1, width - 2, height - 2, argb(mood.under, 255));
        frame(mesh, x, y, width, height, argb(color, 255));
        if (width < 36) return;
        var crest = switch (mood) {
            case NATURE -> LEAF;
            case FROST -> SNOW;
            case FIRE -> FLAME;
            case WATER -> DROP;
            case CURSED -> EYE;
            default -> GEM;
        };
        // On a whole screen pixel, so that it glides with the sides while the card resizes.
        float middle = x + Tooltips.snap((width - 1) / 2);
        // The frame stops short of the crest on both sides.
        mesh.rect(middle - 7, y, middle + 8, y + 2, argb(mood.back, 255));
        art(mesh, crest, middle - 4, y - 3, color, mood.accent, mood.under);
        // A bracket inside each corner.
        int line = argb(mix(mood.under, color, 0.35f), 255);
        for (int side = 0; side < 4; side++) {
            boolean far = side % 2 == 1, low = side > 1;
            float bx = far ? x + width - 5 : x + 4, by = low ? y + height - 5 : y + 4;
            mesh.rect(far ? bx - 7 : bx + 2, by, far ? bx - 1 : bx + 8, by + 1, line);
            mesh.rect(bx, low ? by - 7 : by + 2, bx + 1, low ? by - 1 : by + 8, line);
            dot(mesh, bx, by, argb(mood.accent, 255));
        }
    }

    private static void scene(Mesh mesh, Mood mood, int color, int x, int y, int width, int height, float time) {
        switch (mood) {
            case COMMON -> motes(mesh, mood.accent, x, y, width, height, 7, 3, time, 90);
            case UNCOMMON -> {
                seal(mesh, color, x, y, width, height, 1, time);
                motes(mesh, mood.accent, x, y, width, height, 6, 5, time, 100);
            }
            case RARE -> constellation(mesh, color, x, y, width, height, time);
            case EPIC -> {
                seal(mesh, color, x, y, width, height, 2, time);
                motes(mesh, mood.accent, x, y, width, height, 8, 4, time, 130);
            }
            case LEGENDARY -> {
                seal(mesh, color, x, y, width, height, 3, time);
                motes(mesh, mood.accent, x, y, width, height, 10, 5, time, 150);
            }
            case ANCIENT, FIRE -> {
                if (mood == Mood.ANCIENT) seal(mesh, color, x, y, width, height, 2, time);
                int glow = mood == Mood.FIRE ? 0xFF6A1E : 0xB0402C;
                mesh.vertical(x, y + height * 0.55f, x + width, y + height, argb(glow, 0), argb(glow, 46 + (int) (8 * Mth.sin(time * 2.3f))));
                motes(mesh, mood.accent, x, y, width, height, width * height / 700 + 6, 11, time, 190);
            }
            case CURSED -> {
                mesh.vertical(x, y + height * 0.5f, x + width, y + height, argb(0x8A1030, 0), argb(0x8A1030, 60));
                motes(mesh, color, x, y, width, height, 9, 7, time, 120);
            }
            case FROST -> frost(mesh, x, y, width, height, time);
            case NATURE -> meadow(mesh, mood.accent, x, y, width, height, time);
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

    /** A great seal behind the text, half off the card's right side. Grander ranks have more squares turning in it. */
    private static void seal(Mesh mesh, int color, int x, int y, int width, int height, int squares, float time) {
        int radius = Mth.clamp(Math.round(height * 0.62f), 24, 56);
        seal(mesh, color, x + width - radius / 2, y + height / 2, radius, x, y, width, height, squares, time);
    }

    /** The same seal upright behind the 3D model, one square for each pair of ranks. */
    static void stage(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int width, int height, int color, float alpha) {
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 5, y - 5, width + 10, height + 10), alpha);
        int radius = Math.min(width / 2 + 3, height / 2 + 3);
        seal(mesh, color, x + width / 2, y + height / 2, radius, x - 5, y - 5, width + 10, height + 10, 1 + Math.min(2, Kind.of(stack).ordinal() / 2), time());
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static void seal(Mesh mesh, int color, int cx, int cy, int radius, int x, int y, int width, int height, int squares, float time) {
        for (int ring : new int[]{radius, radius - 3, radius * 2 / 3}) {
            int count = Math.round(ring * 5.66f);
            for (int i = 0; i < count; i++) {
                float angle = i * Mth.TWO_PI / count;
                // A light goes round the rim.
                float lit = Math.max(0, 1 - Mth.frac(angle / Mth.TWO_PI - time * 0.08f) * 4);
                inside(mesh, cx + Mth.cos(angle) * ring, cy + Mth.sin(angle) * ring, x, y, width, height, argb(color, (int) (30 + 60 * lit)));
            }
        }
        for (int i = 0; i < 24; i++) {
            float angle = i * Mth.TWO_PI / 24 + time * 0.05f;
            for (int d = radius * 2 / 3 + 2; d < radius * 2 / 3 + (i % 3 == 0 ? 7 : 4); d++) inside(mesh, cx + Mth.cos(angle) * d, cy + Mth.sin(angle) * d, x, y, width, height, argb(color, 48));
        }
        for (int i = 0; i < squares; i++) {
            float turn = i * Mth.HALF_PI / squares + time * (i % 2 == 0 ? 0.07f : -0.07f);
            int reach = radius * 2 / 3;
            for (int side = 0; side < 4; side++) {
                float a = turn + side * Mth.HALF_PI, b = a + Mth.HALF_PI;
                for (int step = 0; step < reach; step++) {
                    float along = step / (float) reach;
                    inside(mesh, cx + Mth.lerp(along, Mth.cos(a), Mth.cos(b)) * reach, cy + Mth.lerp(along, Mth.sin(a), Mth.sin(b)) * reach, x, y, width, height, argb(color, 42));
                }
            }
        }
    }

    private static void inside(Mesh mesh, float px, float py, int x, int y, int width, int height, int color) {
        int ix = Math.round(px), iy = Math.round(py);
        if (ix >= x && iy >= y && ix < x + width && iy < y + height) dot(mesh, ix, iy, color);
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
        int count = Mth.clamp(width * height / 420, 10, 40);
        for (int i = 0; i < count; i++) {
            // The near snow is larger, brighter and faster.
            int near = i % 3;
            float way = Mth.frac(noise(i, 18) + time * (3 + near * 3) / height);
            int px = x + 2 + (int) Mth.positiveModulo(noise(i, 19) * width + Mth.sin(time * 0.6f + i) * 4 + way * 14, width - 5), py = y + (int) (way * (height - 4));
            mesh.rect(px, py, px + (near == 2 ? 2 : 1), py + (near == 2 ? 2 : 1), argb(0xDCE8FF, (int) ((55 + near * 35) * ends(way))));
        }
        // It settles into drifts along the bottom.
        for (int column = 0; column < width; column++) {
            int deep = Math.round(3.5f + 1.8f * Mth.sin(column * 0.07f + 1) + 1.2f * Mth.sin(column * 0.19f));
            mesh.rect(x + column, y + height - deep, x + column + 1, y + height, argb(0x8FA6DC, 70));
            dot(mesh, x + column, y + height - deep, argb(0xE6EEFF, 120));
        }
    }

    /** A meadow along the bottom, leaning with the wind. */
    private static void meadow(Mesh mesh, int accent, int x, int y, int width, int height, float time) {
        for (int i = 0, at = 1; at < width - 2; i++) {
            int tall = 4 + (int) (noise(i, 20) * noise(i, 21) * Math.min(16, height * 0.35f));
            float wind = Mth.sin(time * 0.9f - at * 0.045f) * 0.5f + 0.5f;
            int px = at, shade = mix(0x3C6A24, 0x86B23C, noise(i, 22));
            for (int row = 0; row < tall; row++) {
                px = Mth.clamp(at + Math.round(row * row / (float) tall * 0.35f * wind), 0, width - 1);
                dot(mesh, x + px, y + height - 1 - row, argb(shade, 130));
            }
            if (tall > 10) cross(mesh, x + Mth.clamp(px, 1, width - 2), y + height - 1 - tall, 1, argb(accent, 125));
            at += 2 + (int) (noise(i, 23) * 3);
        }
        motes(mesh, accent, x, y, width, height, 7, 4, time, 130);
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

    // ---- The item's seal ----

    /** A round seal with six marks about it. As many are lit as the item's rank is high. */
    static void slot(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int color, float alpha) {
        var kind = Kind.of(stack);
        var mood = Mood.of(Element.of(stack), kind);
        float time = time();
        int cx = x + 12, cy = y + 12;
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 9, y - 9, 43, 43), alpha);
        for (int row = -12; row <= 12; row++) {
            int half = Math.round(Mth.sqrt(12.3f * 12.3f - row * row));
            mesh.rect(cx - half, cy + row, cx + half + 1, cy + row + 1, argb(color, 255));
        }
        for (int row = -11; row <= 11; row++) {
            int half = Math.round(Mth.sqrt(11.3f * 11.3f - row * row));
            mesh.rect(cx - half, cy + row, cx + half + 1, cy + row + 1, argb(mix(mood.back, color, 0.08f + (row + 11) * 0.005f), 255));
        }
        // The light that goes round between the marks.
        for (int i = 0; i < 22; i++) {
            float angle = time * 0.9f - i * 0.07f;
            dot(mesh, cx + Math.round(Mth.cos(angle) * 15), cy + Math.round(Mth.sin(angle) * 15), argb(color, 190 - i * 8));
        }
        int lit = kind == Kind.CURSED ? 0 : kind.ordinal() + 1;
        for (int i = 0; i < 6; i++) {
            float angle = i * Mth.TWO_PI / 6 - Mth.HALF_PI;
            int px = cx + Math.round(Mth.cos(angle) * 15), py = cy + Math.round(Mth.sin(angle) * 15);
            // The marks break the ring of light.
            cross(mesh, px, py, 1, argb(i < lit ? mood.accent : mood.under, 255));
            if (i < lit) dot(mesh, px, py, argb(0xFFFFFF, 255));
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    // ---- The text ----

    static void tag(GuiGraphicsExtractor graphics, Font font, ItemStack stack, Component label, int x, int y) {
        var mood = Mood.of(Element.of(stack), Kind.of(stack));
        int back = Tooltips.fade(0xFF000000 | mix(mood.back, mood.under, 0.6f)), end = x + font.width(label) + 7;
        graphics.fill(x, y, x + 1, y + 10, Tooltips.fade(0xFF000000 | mood.accent));
        graphics.fill(x + 1, y, end, y + 10, back);
        // A ribbon, with its end cut to a swallowtail.
        for (int row = 0; row < 10; row++) graphics.fill(end, y + row, end + (row < 5 ? 5 - row : row - 4), y + row + 1, back);
        graphics.text(font, label, x + 4, y + 1, Tooltips.fade(0xFF000000 | mood.accent));
    }

    /** A rule that starts from a small lozenge and fades away. Under a level of one it is the durability, and is as long as what is left. */
    static void rule(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int width, float level, int color, float alpha) {
        var mood = Mood.of(Element.of(stack), Kind.of(stack));
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y - 2, width, 5), alpha);
        int from = x + 7, line = mix(mood.back, color, 0.6f);
        if (level < 1) {
            mesh.rect(from, y, x + width, y + 1, argb(mix(mood.back, color, 0.2f), 255));
            mesh.rect(from, y, from + Math.max(1, Math.round((width - 7) * level)), y + 1, argb(level > 0.5f ? line : Mth.hsvToRgb(level / 3, 0.65f, 0.95f) & 0xFFFFFF, 255));
        } else mesh.horizontal(from, y, x + width, y + 1, argb(line, 255), argb(line, 0));
        cross(mesh, x + 2, y, 2, argb(line, 255));
        mesh.rect(x + 1, y - 1, x + 4, y + 2, argb(mood.accent, 255));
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

    private static void art(Mesh mesh, String[] rows, float x, float y, int color, int accent, int under) {
        for (int row = 0; row < rows.length; row++) {
            for (int i = 0; i < rows[row].length(); i++) {
                int ink = switch (rows[row].charAt(i)) {
                    case '#' -> color;
                    case 'o' -> accent;
                    case 'u' -> under;
                    case 'w' -> 0xFFFFFF;
                    default -> -1;
                };
                if (ink >= 0) dot(mesh, x + i, y + row, argb(ink, 255));
            }
        }
    }

    private static void dot(Mesh mesh, float x, float y, int color) {
        mesh.rect(x, y, x + 1, y + 1, color);
    }

    private static void cross(Mesh mesh, int x, int y, int arm, int color) {
        mesh.rect(x - arm, y, x + arm + 1, y + 1, color);
        mesh.rect(x, y - arm, x + 1, y, color);
        mesh.rect(x, y + 1, x + 1, y + arm + 1, color);
    }

    private static void frame(Mesh mesh, int x, int y, float width, float height, int color) {
        mesh.rect(x + CUT, y, x + width - CUT, y + 1, color);
        mesh.rect(x + CUT, y + height - 1, x + width - CUT, y + height, color);
        mesh.rect(x, y + CUT, x + 1, y + height - CUT, color);
        mesh.rect(x + width - 1, y + CUT, x + width, y + height - CUT, color);
        for (int i = 1; i < CUT; i++) {
            dot(mesh, x + i, y + CUT - i, color);
            dot(mesh, x + width - 1 - i, y + CUT - i, color);
            dot(mesh, x + i, y + height - 1 - CUT + i, color);
            dot(mesh, x + width - 1 - i, y + height - 1 - CUT + i, color);
        }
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
