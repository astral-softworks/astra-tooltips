package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.util.Mth;

/** The Cozy theme, drawn in whole pixels with stepped corners so it sits well next to the game's own art. */
final class CozyArt {

    /** How far in each row of a rounded corner starts. */
    private static final int[] ROUND = {5, 3, 2, 1, 1};
    private static final int[] SQUARE = {1};

    // K outline, B fur, L light fur, D shade, P blush, E eye
    private static final String[] CAT = {
            ".KK.........KK.",
            "KBBK.......KBBK",
            "KBPBKKKKKKKBPBK",
            "KBPBBBDBDBBBPBK",
            "KBBBBBDBDBBBBBK",
            "KBBEBBBBBBBEBBK",
            "KBPPBLLKLLBPPBK",
            "KBBBLLLLLLLBBBK",
            ".KKBBBBBBBBBKK.",
            "KLLLKKKKKKKLLLK",
            ".KKK.......KKK.",
    };
    private static final String[] BEAR = {
            ".KKK.......KKK.",
            "KBBBK.....KBBBK",
            "KBPBKKKKKKKBPBK",
            "KBBBBBBBBBBBBBK",
            ".KBBBBBBBBBBBK.",
            "KBBEBBBBBBBEBBK",
            "KBPPBLLKLLBPPBK",
            "KBBBLLLLLLLBBBK",
            ".KKBBLLLLLBBKK.",
            "KBBBKKKKKKKBBBK",
            ".KKK.......KKK.",
    };
    private static final String[] FROG = {
            "..KKK.....KKK..",
            ".KBBBK...KBBBK.",
            "KBLEBBK.KBLEBBK",
            "KBEEBBKKKBEEBBK",
            "KBBBBBBBBBBBBBK",
            "KBBBBBBBBBBBBBK",
            "KPPBDDDDDDDBPPK",
            "KBBBBBBBBBBBBBK",
            ".KKBBBBBBBBBKK.",
            "KBBBKKKKKKKBBBK",
            ".KKK.......KKK.",
    };

    private static final String[] HEART = {".#.#.", "#####", "#####", ".###.", "..#.."};
    private static final String[] STAR = {"..#..", "..#..", "#####", "..#..", "..#.."};
    private static final String[] LEAF = {"...##", ".####", "####.", "###..", "#...."};

    private CozyArt() {}

    static void panel(Mesh mesh, Config config, Kind kind, boolean foil, int color, int left, int top, int width, int height, boolean bare, long now) {
        int[] steps = config.cozyRound ? ROUND : SQUARE;
        int alpha = Mth.clamp((int) (255 * config.opacity), 0, 255);
        int solid = 0xFF;
        int outline = config.color(Cozy.Part.OUTLINE);
        int border = config.color(Cozy.Part.BORDER);
        int back = config.color(Cozy.Part.BACKGROUND);

        shape(mesh, steps, left + 1, top + 2, width, height, argb(0x000000, alpha * 2 / 7));
        // A one pixel ring in the rarity color.
        if (config.glow && kind != Kind.COMMON) {
            ring(mesh, steps, left - 1, top - 1, width + 2, height + 2, argb(color, alpha * 3 / 4));
        }
        ring(mesh, steps, left, top, width, height, argb(outline, solid * alpha / 255));
        ring(mesh, steps, left + 1, top + 1, width - 2, height - 2, argb(Painter.mix(border, 0xFFFFFF, 0.28f), alpha));
        ring(mesh, steps, left + 2, top + 2, width - 4, height - 4, argb(border, alpha));
        shape(mesh, steps, left + 3, top + 3, width - 6, height - 6, argb(back, alpha));

        floaties(mesh, config, left, top, width, height, now);
        if (foil && config.shimmer) shimmer(mesh, config, steps, left + 3, top + 3, width - 6, height - 6, now);
        if (config.cozyStitches) stitches(mesh, left + 4, top + 4, width - 8, height - 8, config.cozyRound ? 3 : 1, argb(config.color(Cozy.Part.STITCHES), alpha));

        // A heart button in the rarity color, pinned to the top left corner.
        if (width > 24) {
            picture(mesh, HEART, left + 4, top - 2, argb(outline, alpha), 1);
            picture(mesh, HEART, left + 4, top - 2, argb(color, alpha), 0);
        }
        if (!bare && width >= 40) buddy(mesh, config, left + width - 22, top - 9, now);
    }

    static void slot(GuiGraphicsExtractor graphics, int x, int y, int color, float alpha) {
        var config = Config.get();
        int[] steps = config.cozyRound ? ROUND : SQUARE;
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y, Card.BADGE, Card.BADGE), alpha);
        int back = Painter.mix(config.color(Cozy.Part.BACKGROUND), 0xFFFFFF, 0.09f);
        shape(mesh, steps, x, y, Card.BADGE, Card.BADGE, argb(config.color(Cozy.Part.OUTLINE), 255));
        shape(mesh, steps, x + 1, y + 1, Card.BADGE - 2, Card.BADGE - 2, argb(Painter.mix(color, config.color(Cozy.Part.BORDER), 0.35f), 255));
        shape(mesh, steps, x + 2, y + 2, Card.BADGE - 4, Card.BADGE - 4, argb(back, 255));
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    /** A sewn line. On items that wear out, the stitches also show how much is left. */
    static void divider(GuiGraphicsExtractor graphics, int x, int y, int width, float alpha) {
        var config = Config.get();
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y - 1, width, 3), alpha);
        int thread = config.color(Cozy.Part.STITCHES);
        boolean wears = Tooltips.swing() > 0.5f;
        int fill = config.color(Cozy.Part.BITS);
        int end = x + Math.round(width * Tooltips.level());
        for (int i = x; i < x + width; i += 5) {
            int stop = Math.min(i + 3, x + width);
            mesh.rect(i, y, stop, y + 1, argb(thread, 255));
            if (wears && i < end) mesh.rect(i, y - 1, Math.min(stop, end), y + 1, argb(fill, 255));
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static int inset(int[] steps, int row, int height) {
        int edge = Math.min(row, height - 1 - row);
        return edge < steps.length ? steps[edge] : 0;
    }

    private static void shape(Mesh mesh, int[] steps, int x, int y, int width, int height, int color) {
        for (int row = 0; row < height; row++) {
            int in = inset(steps, row, height);
            mesh.rect(x + in, y + row, x + width - in, y + row + 1, color);
        }
    }

    /** The one pixel edge of a shape, without anything inside it, so see-through colors don't stack up. */
    private static void ring(Mesh mesh, int[] steps, int x, int y, int width, int height, int color) {
        for (int row = 0; row < height; row++) {
            int in = inset(steps, row, height);
            if (row == 0 || row == height - 1) {
                mesh.rect(x + in, y + row, x + width - in, y + row + 1, color);
                continue;
            }
            int above = inset(steps, row - 1, height);
            int below = inset(steps, row + 1, height);
            int run = Math.max(1, Math.max(above, below) - in);
            mesh.rect(x + in, y + row, x + in + run, y + row + 1, color);
            mesh.rect(x + width - in - run, y + row, x + width - in, y + row + 1, color);
        }
    }

    private static void stitches(Mesh mesh, int x, int y, int width, int height, int corner, int color) {
        for (int i = corner; i < width - corner; i += 4) {
            int end = x + Math.min(i + 2, width - corner);
            mesh.rect(x + i, y, end, y + 1, color);
            mesh.rect(x + i, y + height - 1, end, y + height, color);
        }
        for (int i = corner + 1; i < height - corner - 1; i += 4) {
            int end = y + Math.min(i + 2, height - corner - 1);
            mesh.rect(x, y + i, x + 1, end, color);
            mesh.rect(x + width - 1, y + i, x + width, end, color);
        }
    }

    private static void floaties(Mesh mesh, Config config, int left, int top, int width, int height, long now) {
        var shape = switch (config.cozyBits) {
            case HEARTS -> HEART;
            case STARS -> STAR;
            case LEAVES -> LEAF;
            case NONE -> null;
        };
        if (shape == null || width < 24 || height < 20) return;
        int count = Math.round(Mth.clamp(width * height / 1600f, 2, 6) * config.amount);
        int color = argb(config.color(Cozy.Part.BITS), (int) (105 * config.opacity));
        int room = height - 14;
        for (int i = 0; i < count; i++) {
            float time = config.animation ? now % 1_000_000 / (4200f + i % 3 * 900) : 0;
            float rise = (time + i * 0.37f) % 1;
            float sway = Mth.sin(rise * Mth.TWO_PI + i) * 3;
            int x = left + 8 + Math.floorMod(i * 47 + 11, width - 20);
            picture(mesh, shape, Mth.clamp(x + Math.round(sway), left + 4, left + width - 9), top + 5 + Math.round((1 - rise) * room), color, 0);
        }
    }

    private static void shimmer(Mesh mesh, Config config, int[] steps, int x, int y, int width, int height, long now) {
        int color = argb(0xFFFFFF, (int) (28 * Math.min(config.amount, 2) * config.opacity));
        int sweep = (int) (now % 3600 / 1700f * (width + height / 2f + 40)) - 20;
        for (int row = 0; row < height; row++) {
            int in = inset(steps, row, height);
            int from = Math.max(x + in, x + sweep - row / 2);
            int to = Math.min(x + width - in, x + sweep - row / 2 + 9);
            if (to > from) mesh.rect(from, y + row, to, y + row + 1, color);
        }
    }

    /** Draws a small shape, or with grow 1 the outline around it. */
    private static void picture(Mesh mesh, String[] rows, int x, int y, int color, int grow) {
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                if (rows[row].charAt(column) != '#') continue;
                mesh.rect(x + column - grow, y + row, x + column + 1 + grow, y + row + 1, color);
                if (grow == 0) continue;
                mesh.rect(x + column, y + row - grow, x + column + 1, y + row, color);
                mesh.rect(x + column, y + row + 1, x + column + 1, y + row + 1 + grow, color);
            }
        }
    }

    private static void buddy(Mesh mesh, Config config, int x, int y, long now) {
        var rows = switch (config.cozyBuddy) {
            case CAT -> CAT;
            case BEAR -> BEAR;
            case FROG -> FROG;
            case NONE -> null;
        };
        if (rows == null) return;
        int fur = config.color(Cozy.Part.BUDDY);
        int outline = config.color(Cozy.Part.OUTLINE);
        // Blinks every few seconds.
        boolean blink = config.animation && now % 3800 < 150;
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                char pixel = rows[row].charAt(column);
                if (blink && pixel == 'E') pixel = row + 1 < rows.length && rows[row + 1].charAt(column) == 'E' ? 'B' : 'K';
                int color = switch (pixel) {
                    case 'K', 'E' -> outline;
                    case 'B' -> fur;
                    case 'L' -> Painter.mix(fur, 0xFFFFFF, 0.55f);
                    case 'D' -> Painter.mix(fur, outline, 0.3f);
                    case 'P' -> config.color(Cozy.Part.BLUSH);
                    default -> -1;
                };
                if (color >= 0) mesh.rect(x + column, y + row, x + column + 1, y + row + 1, argb(color, 255));
            }
        }
    }

    private static int argb(int rgb, int alpha) {
        return Mth.clamp(alpha, 0, 255) << 24 | rgb & 0xFFFFFF;
    }
}
