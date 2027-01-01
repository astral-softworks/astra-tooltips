package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

/** The Cozy theme, drawn in whole pixels with stepped corners so it sits well next to the game's own art. */
final class CozyArt {

    /** How far in each row of a rounded corner starts. */
    private static final int[] ROUND = {3, 2, 1};
    private static final int[] SQUARE = {1};
    private static final int[] SLOT = {2, 1};

    // K outline, B fur, L light fur, D shade, P blush and gills, E eye, W the glint in an eye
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
    private static final String[] PUPPY = {
            "....KKKKKKK....",
            "..KKBBBBBBBKK..",
            ".KDDKBBBBBKDDK.",
            "KDDDKBBBBBKDDDK",
            "KDDKBEBBBEBKDDK",
            "KDDKBBBBBBBKDDK",
            "KDDKBLLKLLBKDDK",
            ".KK.KLLPLLK.KK.",
            "...KKKKKKKKK...",
            "KLLLKBBBBBKLLLK",
            ".KKK.KKKKK.KKK.",
    };
    private static final String[] BUNNY = {
            "...KK.....KK...",
            "..KBBK...KBBK..",
            "..KBPK...KPBK..",
            "..KBPK...KPBK..",
            "..KBBKKKKKBBK..",
            ".KBBBBBBBBBBBK.",
            "KBBEBBBBBBBEBBK",
            "KBPPBLLKLLBPPBK",
            ".KKBBLLLLLBBKK.",
            "KLLLKKKKKKKLLLK",
            ".KKK.......KKK.",
    };
    private static final String[] CAPYBARA = {
            "...............",
            "..KK.......KK..",
            ".KDBK.....KBDK.",
            ".KBBKKKKKKKBBK.",
            "KBBBBBBBBBBBBBK",
            "KBEEBBBBBBBEEBK",
            "KBBBDDDDDDDBBBK",
            "KBPBDKDDDKDBPBK",
            ".KKBDDDDDDDBKK.",
            "KBBBKKKKKKKBBBK",
            ".KKK.......KKK.",
    };
    // The gills have soft pink tips ('g') and no dark outline, so they read as feathery.
    private static final String[] AXOLOTL = {
            ".................",
            ".g.............g.",
            "gPg..KKKKKKK..gPg",
            ".gPKKBBBBBBBKKPg.",
            "ggKBBBBBBBBBBBKgg",
            "PPKBWEBBBBBWEBKPP",
            "ggKBEEBKBKBEEBKgg",
            ".gKPPBBBKBBBPPKg.",
            "gPgKBBBBBBBBBKgPg",
            ".g..KKKKKKKKK..g.",
            "...KLLK...KLLK...",
            "....KK.....KK....",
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

    private static final String[] WING_UP = {
            "KK.......",
            "KLLK.....",
            "KLLLKK...",
            ".KMLLLKK.",
            ".KMMMLLLK",
            "..KDMMMMK",
            "...KKDMMK",
            ".....KKDK",
    };
    private static final String[] WING_DOWN = {
            ".........",
            ".........",
            "....KKKKK",
            "..KKLLLLK",
            ".KLLLMMMK",
            "KLMMMMMMK",
            "KMDKMDKDK",
            "KDK.KK.KK",
    };

    private static final String[] HELMET = {
            "..KKKKKKK..",
            ".KMLLMMMMK.",
            "KMLMMMMMMMK",
            "KDDDDDDDDDK",
            "K.........K",
    };
    private static final String[] SNORE = {"###", ".#.", "###"};
    private static final String[] STINK = {".#", "#.", ".#", "#."};
    // The "go" of a menacing standoff.
    private static final String[] MENACE = {
            ".......#..#.",
            "######..#..#",
            "######......",
            "....##......",
            "....##......",
            "....##......",
            "....##......",
            "######......",
            "######......",
    };
    private static final String[] BANG = {"##", "##", "##", "..", "##"};
    private static final String[] HEART = {".#.#.", "#####", "#####", ".###.", "..#.."};
    private static final String[] STAR = {"..#..", "..#..", "#####", "..#..", "..#.."};
    private static final String[] LEAF = {"...##", ".####", "####.", "###..", "#...."};

    private CozyArt() {}

    static void panel(Mesh mesh, Config config, Kind kind, int color, int left, int top, int width, int height, boolean bare, boolean winged, long now, Runnable lights) {
        int alpha = Mth.clamp((int) (255 * config.opacity()), 0, 255);
        int border = config.color(Cozy.Part.BORDER);
        int light = argb(Painter.mix(border, 0xFFFFFF, 0.3f), alpha);
        int shade = argb(Painter.mix(border, 0x000000, 0.25f), alpha);

        // Each layer is cut one pixel out of the one around it, so they always fit each other.
        var outer = Shape.of(left, top, width, height, config.cozyRound ? ROUND : SQUARE);
        var rim = outer.inner();
        var bevel = rim.inner();
        var back = bevel.inner();
        if (config.cozyShadow) Shape.of(left + 1, top + 2, width, height, config.cozyRound ? ROUND : SQUARE).fill(mesh, argb(0x000000, alpha * 2 / 7));
        if (config.cozyRing && kind != Kind.COMMON) outer.around(mesh, argb(color, alpha * 3 / 4));
        outer.edge(mesh, argb(config.color(Cozy.Part.OUTLINE), alpha));
        // Lit from the top, like the game's own windows.
        rim.edge(mesh, light, argb(border, alpha), shade);
        bevel.edge(mesh, argb(border, alpha));
        back.fill(mesh, argb(config.color(Cozy.Part.BACKGROUND), alpha));
        lights.run();

        floaties(mesh, config, left, top, width, height, now);
        if (config.cozyShine) back.shine(mesh, argb(0xFFFFFF, (int) (28 * config.opacity())), config.animation ? now : 1100);
        if (config.cozyStitched) back.inner().stitch(mesh, argb(config.color(Cozy.Part.STITCHES), alpha));
        // A button in the rarity color, pinned to the top left corner.
        if (config.cozyHeart && width > 24) {
            int outline = argb(config.color(Cozy.Part.OUTLINE), alpha);
            picture(mesh, HEART, left + 3, top - 2, outline);
            picture(mesh, HEART, left + 5, top - 2, outline);
            picture(mesh, HEART, left + 4, top - 3, outline);
            picture(mesh, HEART, left + 4, top - 1, outline);
            picture(mesh, HEART, left + 4, top - 2, argb(color, alpha));
        }
        if (!bare && width >= 40 && !Tooltips.quiet()) buddy(mesh, config, left + width - 22, top, winged, now);
    }

    static void slot(GuiGraphicsExtractor graphics, int x, int y, int color, float alpha) {
        var config = Config.get();
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y, Card.BADGE, Card.BADGE), alpha);
        int back = config.color(Cozy.Part.BACKGROUND);
        var outer = Shape.of(x, y, Card.BADGE, Card.BADGE, config.cozyRound ? SLOT : SQUARE);
        var rim = outer.inner();
        outer.edge(mesh, argb(config.color(Cozy.Part.OUTLINE), 255));
        // The rim takes the rarity color.
        rim.edge(mesh, argb(color, 255));
        rim.inner().fill(mesh, argb(Painter.mix(back, 0xFFFFFF, 0.08f), 255));
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    /** A sewn line, or a durability bar on items that wear out. */
    static void divider(GuiGraphicsExtractor graphics, int x, int y, int width, float alpha) {
        var config = Config.get();
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y - 2, width, 5), alpha);
        float level = Tooltips.level();
        if (Tooltips.swing() > 0.5f) {
            // Turns red as the item gets close to breaking.
            int color = Painter.mix(0xE8564A, config.color(Cozy.Part.DURABILITY), (level - 0.2f) * 2.5f);
            bar(mesh, x, y - 2, width, 5, x + 1 + Math.max(1, Math.round((width - 2) * level)), color);
        } else {
            mesh.rect(x, y, x + width, y + 1, argb(config.color(Cozy.Part.STITCHES), 255));
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    /** An outlined bar with a light top row, filled up to the end. */
    static void bar(Mesh mesh, int x, int y, int width, int height, int end, int color) {
        var config = Config.get();
        Shape.of(x, y, width, height, SQUARE).edge(mesh, argb(config.color(Cozy.Part.OUTLINE), 255));
        mesh.rect(x + 1, y + 1, x + width - 1, y + height - 1, argb(Painter.mix(config.color(Cozy.Part.BACKGROUND), 0x000000, 0.35f), 255));
        if (end <= x + 1) return;
        mesh.rect(x + 1, y + 1, end, y + 2, argb(Painter.mix(color, 0xFFFFFF, 0.35f), 255));
        mesh.rect(x + 1, y + 2, end, y + height - 1, argb(color, 255));
    }

    /** A small slot, rimmed in the border color, or in the rarity color when selected. */
    static void tile(Mesh mesh, Config config, int x, int y, int size, int color, boolean selected) {
        int back = config.color(Cozy.Part.BACKGROUND);
        var outer = Shape.of(x, y, size, size, config.cozyRound ? SLOT : SQUARE);
        var rim = outer.inner();
        outer.edge(mesh, argb(config.color(Cozy.Part.OUTLINE), 255));
        rim.edge(mesh, argb(selected ? color : Painter.mix(back, config.color(Cozy.Part.BORDER), 0.55f), 255));
        rim.inner().fill(mesh, argb(Painter.mix(back, 0xFFFFFF, selected ? 0.18f : 0.08f), 255));
    }

    /** A pixel shape that is a span in every row. */
    private record Shape(int x, int y, int[] from, int[] to) {

        static Shape of(int x, int y, int width, int height, int[] steps) {
            var from = new int[height];
            var to = new int[height];
            for (int row = 0; row < height; row++) {
                int edge = Math.min(row, height - 1 - row);
                int in = edge < steps.length ? steps[edge] : 0;
                from[row] = x + in;
                to[row] = x + width - in;
            }
            return new Shape(x, y, from, to);
        }

        /** This shape without its one pixel edge. */
        Shape inner() {
            int height = Math.max(0, from.length - 2);
            var left = new int[height];
            var right = new int[height];
            for (int row = 0; row < height; row++) {
                left[row] = Math.max(from[row + 1] + 1, Math.max(from[row], from[row + 2]));
                right[row] = Math.min(to[row + 1] - 1, Math.min(to[row], to[row + 2]));
            }
            return new Shape(x, y + 1, left, right);
        }

        void fill(Mesh mesh, int color) {
            for (int row = 0; row < from.length; row++) mesh.rect(from[row], y + row, to[row], y + row + 1, color);
        }

        void edge(Mesh mesh, int color) {
            edge(mesh, color, color, color);
        }

        /** Only the edge, so see-through colors don't stack up. */
        void edge(Mesh mesh, int top, int sides, int bottom) {
            var inner = inner();
            int height = from.length;
            for (int row = 0; row < height; row++) {
                if (row == 0 || row == height - 1) {
                    int color = row == 0 ? top : bottom;
                    mesh.rect(from[row], y + row, to[row], y + row + 1, color);
                    continue;
                }
                int left = inner.from[row - 1];
                int right = inner.to[row - 1];
                // Corner steps keep the side color, so the lit and shaded edges stay one clean line each.
                mesh.rect(from[row], y + row, left, y + row + 1, sides);
                mesh.rect(right, y + row, to[row], y + row + 1, sides);
            }
        }

        /** A one pixel ring just outside this shape, fitted to it row by row. */
        void around(Mesh mesh, int color) {
            int height = from.length;
            for (int row = -1; row <= height; row++) {
                int left = Integer.MAX_VALUE;
                int right = Integer.MIN_VALUE;
                for (int near = Math.max(0, row - 1); near <= Math.min(height - 1, row + 1); near++) {
                    int grow = near == row ? 1 : 0;
                    left = Math.min(left, from[near] - grow);
                    right = Math.max(right, to[near] + grow);
                }
                if (row < 0 || row == height) {
                    mesh.rect(left, y + row, right, y + row + 1, color);
                    continue;
                }
                mesh.rect(left, y + row, from[row], y + row + 1, color);
                mesh.rect(to[row], y + row, right, y + row + 1, color);
            }
        }

        /** A slanted band of light that crosses the shape every few seconds. */
        void shine(Mesh mesh, int color, long now) {
            if (from.length == 0) return;
            int width = to[from.length / 2] - x;
            int sweep = x + (int) (now % 3600 / 1700f * (width + from.length / 2f + 40)) - 20;
            for (int row = 0; row < from.length; row++) {
                int start = Math.max(from[row], sweep - row / 2);
                int end = Math.min(to[row], sweep - row / 2 + 9);
                if (end > start) mesh.rect(start, y + row, end, y + row + 1, color);
            }
        }

        /** The edge as a dashed thread that follows the corners. */
        void stitch(Mesh mesh, int color) {
            var inner = inner();
            int height = from.length;
            for (int row = 0; row < height; row++) {
                for (int column = from[row]; column < to[row]; column++) {
                    boolean flat = row == 0 || row == height - 1;
                    if (!flat && column >= inner.from[row - 1] && column < inner.to[row - 1]) continue;
                    int along = flat ? column - x : row;
                    if (along % 4 < 2) mesh.rect(column, y + row, column + 1, y + row + 1, color);
                }
            }
        }
    }

    private static void floaties(Mesh mesh, Config config, int left, int top, int width, int height, long now) {
        var shape = switch (config.cozyFloaties) {
            case HEARTS -> HEART;
            case STARS -> STAR;
            case LEAVES -> LEAF;
            case NONE -> null;
        };
        if (shape == null || width < 24 || height < 20) return;
        int count = Math.round(Mth.clamp(width * height / 1600f, 2, 6) * config.amount);
        int color = argb(config.color(Cozy.Part.BITS), (int) (105 * config.opacity()));
        // Clear of the frame, and of the stitches if there are any. Corner steps only reach the first and last three rows, so they stay out of this window too.
        int edge = config.cozyStitched ? 7 : 4;
        int right = left + width - edge;
        int bottom = top + height - edge;
        // Floaties slide in from behind the bottom edge and out behind the top one, so the path is the window plus the picture height.
        int travel = bottom - (top + edge) + 5;
        // The path is longer than it was, so the cycle gets longer too and the speed stays the same.
        float pace = travel / (travel - 10f);
        for (int i = 0; i < count; i++) {
            float time = config.animation ? now % 1_000_000 / ((4200f + i % 3 * 900) * pace) : 0;
            // The offset keeps the first floaty off the edge when the animation is off.
            float rise = (time + i * 0.37f + 0.2f) % 1;
            float sway = Mth.sin(rise * Mth.TWO_PI + i) * 3;
            int x = left + 8 + Math.floorMod(i * 47 + 11, width - 20);
            picture(mesh, shape, Mth.clamp(x + Math.round(sway), left + edge, left + width - edge - 5), bottom - Math.round(rise * travel), color,
                    left + edge, top + edge, right, bottom);
        }
    }

    private static void picture(Mesh mesh, String[] rows, int x, int y, int color) {
        picture(mesh, rows, x, y, color, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    /** Only the pixels inside the window, so a floaty is cut off row by row at its edges. */
    private static void picture(Mesh mesh, String[] rows, int x, int y, int color, int left, int top, int right, int bottom) {
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                int px = x + column;
                int py = y + row;
                if (rows[row].charAt(column) != '#' || px < left || px >= right || py < top || py >= bottom) continue;
                mesh.rect(px, py, px + 1, py + 1, color);
            }
        }
    }

    static final int DRAWING_WIDTH = 17;
    static final int DRAWING_HEIGHT = 12;
    /** Colors of their own for drawings, on top of the ones that follow the palette. */
    static final String PAINTS = "12345678";
    private static final int[] PAINT = {0xE5484D, 0xF28C28, 0xF7D154, 0x5DBB63, 0x4C8DF5, 0x9B6BDF, 0xFFFFFF, 0x1B1B1F};

    private static String[] rows(Cozy.Buddy buddy) {
        return switch (buddy) {
            case CAT -> CAT;
            case PUPPY -> PUPPY;
            case BUNNY -> BUNNY;
            case CAPYBARA -> CAPYBARA;
            case AXOLOTL -> AXOLOTL;
            case BEAR -> BEAR;
            case FROG -> FROG;
            case CUSTOM, NONE -> null;
        };
    }

    /** A ready-made buddy laid out on the drawing grid, to start from. */
    static java.util.List<String> template(Cozy.Buddy buddy) {
        var rows = rows(buddy);
        var result = new java.util.ArrayList<String>();
        int above = rows == null ? DRAWING_HEIGHT : DRAWING_HEIGHT - rows.length;
        for (int i = 0; i < above; i++) result.add(".".repeat(DRAWING_WIDTH));
        if (rows == null) return result;
        int side = (DRAWING_WIDTH - rows[0].length()) / 2;
        for (var row : rows) result.add(".".repeat(side) + row + ".".repeat(DRAWING_WIDTH - side - row.length()));
        return result;
    }

    /** The saved drawing, made to fit whatever the config file holds. Starts out as the cat. */
    static String[] drawing(Config config) {
        if (config.cozyDrawing == null) config.cozyDrawing = template(Cozy.Buddy.CAT);
        var rows = new String[DRAWING_HEIGHT];
        for (int i = 0; i < rows.length; i++) {
            var row = i < config.cozyDrawing.size() && config.cozyDrawing.get(i) != null ? config.cozyDrawing.get(i) : "";
            rows[i] = (row + ".".repeat(DRAWING_WIDTH)).substring(0, DRAWING_WIDTH);
        }
        return rows;
    }

    // Letters free to stand for colors picked in the editor.
    private static final String SLOTS = "abcdefhijklmnopqrstuvwxyzACFGHIJMNOQRSTUVXYZ90";

    private static int own(Config config, char pixel) {
        var hex = config.cozyPaints == null ? null : config.cozyPaints.get(String.valueOf(pixel));
        if (hex == null) return -1;
        try {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException broken) {
            return -1;
        }
    }

    /** The letter that stands for a picked color. Colors no longer in the drawing give theirs up. */
    static char letter(Config config, String[] drawing, int color) {
        if (config.cozyPaints == null) config.cozyPaints = new java.util.LinkedHashMap<>();
        var used = String.join("", drawing);
        char free = 0, nearest = 'B';
        int distance = Integer.MAX_VALUE;
        for (char slot : SLOTS.toCharArray()) {
            int held = own(config, slot);
            if (held == color) return slot;
            if (used.indexOf(slot) < 0) {
                if (free == 0 || held < 0 && own(config, free) >= 0) free = slot;
                continue;
            }
            if (held < 0) continue;
            int r = (held >> 16) - (color >> 16), g = (held >> 8 & 0xFF) - (color >> 8 & 0xFF), b = (held & 0xFF) - (color & 0xFF);
            int away = r * r + g * g + b * b;
            if (away < distance) {
                distance = away;
                nearest = slot;
            }
        }
        // More colors at once than there are letters: the closest one has to do.
        if (free == 0) return nearest;
        config.cozyPaints.put(String.valueOf(free), String.format(java.util.Locale.ROOT, "%06X", color));
        return free;
    }

    /** The color of a drawing's letter, or -1 for an empty pixel. */
    static int color(Config config, char pixel) {
        int fur = config.color(Cozy.Part.BUDDY);
        int outline = config.color(Cozy.Part.OUTLINE);
        return switch (pixel) {
            case 'K', 'E' -> outline;
            case 'B' -> fur;
            case 'L' -> Painter.mix(fur, 0xFFFFFF, 0.55f);
            case 'D' -> Painter.mix(fur, outline, 0.3f);
            case 'P' -> config.color(Cozy.Part.BLUSH);
            case 'g' -> Painter.mix(config.color(Cozy.Part.BLUSH), outline, 0.4f);
            case 'W' -> 0xFFFFFF;
            default -> PAINTS.indexOf(pixel) < 0 ? own(config, pixel) : PAINT[PAINTS.indexOf(pixel)];
        };
    }

    private static void buddy(Mesh mesh, Config config, int x, int top, boolean winged, long now) {
        var rows = config.cozyBuddy == Cozy.Buddy.CUSTOM ? drawing(config) : rows(config.cozyBuddy);
        if (rows == null) return;
        // The last two rows are the paws, which hang over the rim. Wider buddies stay centred on the same spot.
        int y = top - (rows.length - 2);
        int middle = x;
        x -= (rows[0].length() - 15) / 2;
        var feeling = Reactions.feeling();
        var mood = feeling.mood();
        long beat = config.animation ? now : 0;
        // Eyes stay shut while asleep or crying, and otherwise blink every few seconds.
        boolean blink = feeling.asleep() || mood == Reactions.Mood.CRY || mood == Reactions.Mood.YUCK || config.animation && now % 3800 < 150;
        int eyes = eyes(rows);
        int duck = 0;
        if (mood == Reactions.Mood.HIDE) {
            // Ducks until only its ears and eyes show over the rim, and shivers there.
            duck = Math.round(Math.max(0, rows.length - 4 - eyes) * (config.animation ? Mth.clamp(feeling.age() / 220f, 0, 1) : 1));
            if (beat / 90 % 2 == 1) x++;
        }
        // Food gone bad: eyes shut, and a shake of the head now and then.
        if (mood == Reactions.Mood.YUCK && beat % 1600 < 560) x += beat % 1600 / 140 % 2 == 0 ? -1 : 1;
        // Sniffing is a quick double bob.
        if (mood == Reactions.Mood.SNIFF && !feeling.asleep() && beat % 1300 < 600 && beat % 300 < 150) y++;
        // Behind the buddy, so only what sticks out past it shows. Asleep, they rest.
        if (winged) {
            boolean down = feeling.asleep() || beat % 700 >= 350;
            wings(mesh, config, down ? WING_DOWN : WING_UP, middle, y + 1 + duck, top);
        }
        for (int row = 0; row < rows.length; row++) {
            boolean paws = row >= rows.length - 2;
            int py = y + row + (paws ? 0 : duck);
            if (!paws && duck > 0 && py >= top) continue;
            for (int column = 0; column < rows[row].length(); column++) {
                char pixel = rows[row].charAt(column);
                // Tall eyes shut to their lower line, one pixel eyes turn into a soft crease.
                if (blink && (pixel == 'E' || pixel == 'W')) {
                    boolean above = row > 0 && "EW".indexOf(rows[row - 1].charAt(column)) >= 0;
                    boolean below = row + 1 < rows.length && rows[row + 1].charAt(column) == 'E';
                    pixel = below ? 'B' : above ? 'K' : 'D';
                }
                int color = color(config, pixel);
                if (color >= 0) mesh.rect(x + column, py, x + column + 1, py + 1, argb(color, 255));
            }
        }
        // Its bubble, should it stop time, sits around its head and paws.
        mesh.anchor(x + rows[0].length() / 2f, top - 4);
        // Wings are its dress-up for an elytra, with its face left showing.
        if (feeling.helmet() >= 0 && !winged) helmet(mesh, config, x + (rows[0].length() - HELMET[0].length()) / 2, y + duck + crown(config.cozyBuddy, rows) - 1, feeling.helmet());
        if (config.jojo && scary(Tooltips.stack())) menace(mesh, x, top, rows[0].length(), beat);
        if (mood == Reactions.Mood.CRY) tears(mesh, rows, x, y, beat);
        if (mood == Reactions.Mood.HIDE) picture(mesh, BANG, x - 4, top - 9, argb(0xFF6B5E, 255));
        if (feeling.asleep()) {
            for (int i = 0; i < 2; i++) {
                float rise = (beat % 2400 / 2400f + i * 0.5f) % 1;
                picture(mesh, SNORE, x - 3 - Math.round(rise * 5), y + 3 - Math.round(rise * 9), argb(config.color(Cozy.Part.TITLE), (int) (255 * (1 - rise * rise))));
            }
        } else if (mood == Reactions.Mood.YUCK) {
            // A green whiff drifting off where a happy buddy would have a heart.
            for (int i = 0; i < 2; i++) {
                float rise = (beat % 1800 / 1800f + i * 0.5f) % 1;
                picture(mesh, STINK, x - 4 - i * 3, top - 5 - Math.round(rise * 8), argb(0x8DBB4A, (int) (255 * (1 - rise * rise))));
            }
        } else if (mood == Reactions.Mood.SNIFF) {
            float rise = beat % 1600 / 1600f;
            picture(mesh, HEART, x - 6, top - 7 - Math.round(rise * 6), argb(config.color(Cozy.Part.BLUSH), (int) (255 * (1 - rise * rise))));
        }
    }

    /** A pair to go with an elytra: the left one as drawn, the right one mirrored. */
    private static void wings(Mesh mesh, Config config, String[] rows, int x, int y, int top) {
        for (int row = 0; row < rows.length && y + row < top; row++) {
            int width = rows[row].length();
            for (int column = 0; column < width; column++) {
                int color = switch (rows[row].charAt(column)) {
                    case 'K' -> config.color(Cozy.Part.OUTLINE);
                    case 'L' -> 0xC9C6E8;
                    case 'M' -> 0x9C98C4;
                    case 'D' -> 0x6E6A98;
                    default -> -1;
                };
                if (color < 0) continue;
                int left = x + 3 - width + column, right = x + 12 + width - 1 - column;
                mesh.rect(left, y + row, left + 1, y + row + 1, argb(color, 255));
                mesh.rect(right, y + row, right + 1, y + row + 1, argb(color, 255));
            }
        }
    }

    private static boolean scary(ItemStack stack) {
        return stack.is(Items.NETHERITE_SWORD) || stack.is(Items.NETHERITE_AXE) || stack.is(Items.MACE) || stack.is(Items.TRIDENT);
    }

    /** Three letters that shudder and drift up around the buddy. */
    private static void menace(Mesh mesh, int x, int top, int width, long beat) {
        int[][] spots = {{-14, -8}, {width + 1, -12}, {-5, -22}};
        for (int i = 0; i < spots.length; i++) {
            float age = (beat / 1600f + i / 3f) % 1;
            int shake = (int) (beat / 110 + i) % 2;
            int px = x + spots[i][0] + shake;
            int py = top + spots[i][1] - Math.round(age * 6);
            // In quickly, out slowly.
            int alpha = (int) (255 * Mth.clamp(Math.min(age * 10, (1 - age) * 5), 0, 1));
            if (alpha < 8) continue;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) picture(mesh, MENACE, px + dx, py + dy, argb(0x1D0F2E, alpha));
            }
            picture(mesh, MENACE, px, py, argb(0xB77BFF, alpha));
        }
    }

    /** The lowest row with an eye in it. */
    private static int eyes(String[] rows) {
        for (int row = rows.length - 1; row > 0; row--) {
            if (rows[row].indexOf('E') >= 0) return row;
        }
        return rows.length / 2;
    }

    /** The row where the top of the head is, under the ears. */
    private static int crown(Cozy.Buddy buddy, String[] rows) {
        if (buddy == Cozy.Buddy.CUSTOM) {
            // The first row wide enough to be a head rather than ears.
            for (int row = 0; row < rows.length; row++) {
                if (rows[row].chars().filter(v -> v != '.').count() >= 7) return row;
            }
            return 2;
        }
        return switch (buddy) {
            case BUNNY -> 4;
            case CAPYBARA -> 3;
            case PUPPY, FROG -> 1;
            default -> 2;
        };
    }

    private static void helmet(Mesh mesh, Config config, int x, int y, int metal) {
        for (int row = 0; row < HELMET.length; row++) {
            for (int column = 0; column < HELMET[row].length(); column++) {
                int color = switch (HELMET[row].charAt(column)) {
                    case 'K' -> config.color(Cozy.Part.OUTLINE);
                    case 'M' -> metal;
                    case 'L' -> Painter.mix(metal, 0xFFFFFF, 0.55f);
                    case 'D' -> Painter.mix(metal, 0x000000, 0.25f);
                    default -> -1;
                };
                if (color >= 0) mesh.rect(x + column, y + row, x + column + 1, y + row + 1, argb(color, 255));
            }
        }
    }

    private static void tears(Mesh mesh, String[] rows, int x, int y, long beat) {
        int eyes = eyes(rows);
        int first = rows[eyes].indexOf('E'), last = rows[eyes].lastIndexOf('E');
        if (first < 0) return;
        for (int column : new int[]{first, last}) {
            int fall = (int) (beat / 130 % 4) + (column == first ? 0 : 2);
            int drop = y + eyes + 1 + fall % 4;
            mesh.rect(x + column, y + eyes + 1, x + column + 1, y + eyes + 2, argb(0x9BD8FF, 255));
            mesh.rect(x + column, drop, x + column + 1, drop + 2, argb(0x6FC3FF, 255));
        }
    }

    private static int argb(int rgb, int alpha) {
        return Mth.clamp(alpha, 0, 255) << 24 | rgb & 0xFFFFFF;
    }
}
