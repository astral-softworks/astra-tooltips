package dev.astra.tooltips;

import dev.astra.tooltips.mixin.gui.GuiGraphicsExtractorAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

final class CozyRenderer {

    private static final int[] ROUND = {3, 2, 1};
    private static final int[] SQUARE = {1};
    private static final int[] SLOT = {2, 1};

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
    private static final String[] MENACE = {
            "......#..#.",
            "#####..#..#",
            "#####......",
            "...##......",
            "...##......",
            "...##......",
            "#####......",
            "#####......",
    };
    private static final String[] BANG = {"##", "##", "##", "..", "##"};
    private static final String[] HEART = {".#.#.", "#####", "#####", ".###.", "..#.."};
    private static final String[] STAR = {"..#..", "..#..", "#####", "..#..", "..#.."};
    private static final String[] LEAF = {"...##", ".####", "####.", "###..", "#...."};

    private CozyRenderer() {}

    static void drawPanel(GuiMesh mesh, Config config, Tier tier, int color, int left, int top, int width, int height, boolean bare,
            boolean winged, long now, Runnable lights) {
        int alpha = Mth.clamp((int) (255 * config.opacity()), 0, 255);
        int border = config.color(Cozy.Part.BORDER);
        int light = argb(TooltipRenderer.mix(border, 0xFFFFFF, 0.3f), alpha);
        int shade = argb(TooltipRenderer.mix(border, 0x000000, 0.25f), alpha);

        var outer = Shape.of(left, top, width, height, config.cozyRound ? ROUND : SQUARE);
        var rim = outer.inner();
        var bevel = rim.inner();
        var back = bevel.inner();
        if (config.cozyShadow) Shape.of(left + 1, top + 2, width, height, config.cozyRound ? ROUND : SQUARE).fill(mesh,
                argb(0x000000, alpha * 2 / 7));
        if (config.cozyRing && tier != Tier.COMMON) outer.around(mesh, argb(color, alpha * 3 / 4));
        outer.edge(mesh, argb(config.color(Cozy.Part.OUTLINE), alpha));
        rim.edge(mesh, light, argb(border, alpha), shade);
        bevel.edge(mesh, argb(border, alpha));
        back.fill(mesh, argb(config.color(Cozy.Part.BACKGROUND), alpha));
        lights.run();

        drawFloaties(mesh, config, left, top, width, height, now);
        if (config.cozyShine) back.shine(mesh, argb(0xFFFFFF, (int) (28 * config.opacity())), config.animation ? now : 1100);
        if (config.cozyStitched) back.inner().stitch(mesh, argb(config.color(Cozy.Part.STITCHES), alpha));
        if (config.cozyHeart && width > 24) {
            int outline = argb(config.color(Cozy.Part.OUTLINE), alpha);
            drawPixelArt(mesh, HEART, left + 3, top - 2, outline);
            drawPixelArt(mesh, HEART, left + 5, top - 2, outline);
            drawPixelArt(mesh, HEART, left + 4, top - 3, outline);
            drawPixelArt(mesh, HEART, left + 4, top - 1, outline);
            drawPixelArt(mesh, HEART, left + 4, top - 2, argb(color, alpha));
        }
        if (!bare && width >= 40 && !TooltipManager.isSecondary()) drawBuddy(mesh, config, left + width - 22, top, winged, now);
    }

    static void drawSlot(GuiGraphicsExtractor graphics, int x, int y, int color, float alpha) {
        var config = Config.get();
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x, y, TooltipCard.ICON_SIZE, TooltipCard.ICON_SIZE), alpha);
        int back = config.color(Cozy.Part.BACKGROUND);
        var outer = Shape.of(x, y, TooltipCard.ICON_SIZE, TooltipCard.ICON_SIZE, config.cozyRound ? SLOT : SQUARE);
        var rim = outer.inner();
        outer.edge(mesh, argb(config.color(Cozy.Part.OUTLINE), 255));
        rim.edge(mesh, argb(color, 255));
        rim.inner().fill(mesh, argb(TooltipRenderer.mix(back, 0xFFFFFF, 0.08f), 255));
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    static void drawDivider(GuiGraphicsExtractor graphics, int x, int y, int width, float alpha) {
        var config = Config.get();
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x, y - 2, width, 5), alpha);
        float level = TooltipManager.getDurability();
        if (TooltipManager.getDurabilityVisibility() > 0.5f) {
            int color = TooltipRenderer.mix(0xE8564A, config.color(Cozy.Part.DURABILITY), (level - 0.2f) * 2.5f);
            drawBar(mesh, x, y - 2, width, 5, x + 1 + Math.max(1, Math.round((width - 2) * level)), color);
        } else {
            mesh.fillRect(x, y, x + width, y + 1, argb(config.color(Cozy.Part.STITCHES), 255));
        }
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    static void drawBar(GuiMesh mesh, int x, int y, int width, int height, int end, int color) {
        var config = Config.get();
        Shape.of(x, y, width, height, SQUARE).edge(mesh, argb(config.color(Cozy.Part.OUTLINE), 255));
        mesh.fillRect(x + 1, y + 1, x + width - 1, y + height - 1,
                argb(TooltipRenderer.mix(config.color(Cozy.Part.BACKGROUND), 0x000000, 0.35f), 255));
        if (end <= x + 1) return;
        mesh.fillRect(x + 1, y + 1, end, y + 2, argb(TooltipRenderer.mix(color, 0xFFFFFF, 0.35f), 255));
        mesh.fillRect(x + 1, y + 2, end, y + height - 1, argb(color, 255));
    }

    static void drawTile(GuiMesh mesh, Config config, int x, int y, int size, int color, boolean selected) {
        int back = config.color(Cozy.Part.BACKGROUND);
        var outer = Shape.of(x, y, size, size, config.cozyRound ? SLOT : SQUARE);
        var rim = outer.inner();
        outer.edge(mesh, argb(config.color(Cozy.Part.OUTLINE), 255));
        rim.edge(mesh, argb(selected ? color : TooltipRenderer.mix(back, config.color(Cozy.Part.BORDER), 0.55f), 255));
        rim.inner().fill(mesh, argb(TooltipRenderer.mix(back, 0xFFFFFF, selected ? 0.18f : 0.08f), 255));
    }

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

        void fill(GuiMesh mesh, int color) {
            for (int row = 0; row < from.length; row++) mesh.fillRect(from[row], y + row, to[row], y + row + 1, color);
        }

        void edge(GuiMesh mesh, int color) {
            edge(mesh, color, color, color);
        }

        void edge(GuiMesh mesh, int top, int sides, int bottom) {
            var inner = inner();
            int height = from.length;
            for (int row = 0; row < height; row++) {
                if (row == 0 || row == height - 1) {
                    int color = row == 0 ? top : bottom;
                    mesh.fillRect(from[row], y + row, to[row], y + row + 1, color);
                    continue;
                }
                int left = inner.from[row - 1];
                int right = inner.to[row - 1];
                mesh.fillRect(from[row], y + row, left, y + row + 1, sides);
                mesh.fillRect(right, y + row, to[row], y + row + 1, sides);
            }
        }

        void around(GuiMesh mesh, int color) {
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
                    mesh.fillRect(left, y + row, right, y + row + 1, color);
                    continue;
                }
                mesh.fillRect(left, y + row, from[row], y + row + 1, color);
                mesh.fillRect(to[row], y + row, right, y + row + 1, color);
            }
        }

        void shine(GuiMesh mesh, int color, long now) {
            if (from.length == 0) return;
            int width = to[from.length / 2] - x;
            int sweep = x + (int) (now % 3600 / 1700f * (width + from.length / 2f + 40)) - 20;
            for (int row = 0; row < from.length; row++) {
                int start = Math.max(from[row], sweep - row / 2);
                int end = Math.min(to[row], sweep - row / 2 + 9);
                if (end > start) mesh.fillRect(start, y + row, end, y + row + 1, color);
            }
        }

        void stitch(GuiMesh mesh, int color) {
            var inner = inner();
            int height = from.length;
            for (int row = 0; row < height; row++) {
                for (int column = from[row]; column < to[row]; column++) {
                    boolean flat = row == 0 || row == height - 1;
                    if (!flat && column >= inner.from[row - 1] && column < inner.to[row - 1]) continue;
                    int along = flat ? column - x : row;
                    if (along % 4 < 2) mesh.fillRect(column, y + row, column + 1, y + row + 1, color);
                }
            }
        }
    }

    private static void drawFloaties(GuiMesh mesh, Config config, int left, int top, int width, int height, long now) {
        var shape = switch (config.cozyFloaties) {
            case HEARTS -> HEART;
            case STARS -> STAR;
            case LEAVES -> LEAF;
            case NONE -> null;
        };
        if (shape == null || width < 24 || height < 20 || config.amount <= 0) return;
        float shown = 105 * config.opacity();
        int edge = config.cozyStitched ? 7 : 4;
        int right = left + width - edge;
        int bottom = top + height - edge;
        float time = config.animation ? now % 6283185 / 1000f : 0;
        ElementEffects.drawDrifting(Math.round(1900 / config.amount), 14, false, -12, time, width - 12, height + 12, (i, x, y, fade) ->
                drawPixelArt(mesh, shape, Mth.clamp(left + 6 + x + Math.round(Mth.sin(time * 1.3f + i) * 3), left + edge,
                        left + width - edge - 5), top - 6 + y,
                        argb(config.color(Cozy.Part.BITS), (int) (shown * Math.min(1, (width - 12 - x) / 6f))),
                        left + edge, top + edge, right, bottom));
    }

    private static void drawPixelArt(GuiMesh mesh, String[] rows, int x, int y, int color) {
        drawPixelArt(mesh, rows, x, y, color, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    private static void drawPixelArt(GuiMesh mesh, String[] rows, int x, int y, int color, int left, int top, int right, int bottom) {
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                int px = x + column;
                int py = y + row;
                if (rows[row].charAt(column) != '#' || px < left || px >= right || py < top || py >= bottom) continue;
                mesh.fillRect(px, py, px + 1, py + 1, color);
            }
        }
    }

    static final int DRAWING_WIDTH = 17;
    static final int DRAWING_HEIGHT = 12;
    static final String PAINTS = "12345678";
    private static final int[] PAINT = {0xE5484D, 0xF28C28, 0xF7D154, 0x5DBB63, 0x4C8DF5, 0x9B6BDF, 0xFFFFFF, 0x1B1B1F};

    private static String[] getArt(Cozy.Buddy buddy) {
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

    static List<String> getTemplate(Cozy.Buddy buddy) {
        var rows = getArt(buddy);
        var result = new ArrayList<String>();
        int above = rows == null ? DRAWING_HEIGHT : DRAWING_HEIGHT - rows.length;
        for (int i = 0; i < above; i++) result.add(".".repeat(DRAWING_WIDTH));
        if (rows == null) return result;
        int side = (DRAWING_WIDTH - rows[0].length()) / 2;
        for (var row : rows) result.add(".".repeat(side) + row + ".".repeat(DRAWING_WIDTH - side - row.length()));
        return result;
    }

    static String[] getDrawing(Config config) {
        if (config.cozyDrawing == null) config.cozyDrawing = getTemplate(Cozy.Buddy.CAT);
        var rows = new String[DRAWING_HEIGHT];
        for (int i = 0; i < rows.length; i++) {
            var row = i < config.cozyDrawing.size() && config.cozyDrawing.get(i) != null ? config.cozyDrawing.get(i) : "";
            rows[i] = (row + ".".repeat(DRAWING_WIDTH)).substring(0, DRAWING_WIDTH);
        }
        return rows;
    }

    private static final String SLOTS = "abcdefhijklmnopqrstuvwxyzACFGHIJMNOQRSTUVXYZ90";

    private static int getCustomColor(Config config, char pixel) {
        var hex = config.cozyPaints == null ? null : config.cozyPaints.get(String.valueOf(pixel));
        if (hex == null) return -1;
        try {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException broken) {
            return -1;
        }
    }

    static char getPaintKey(Config config, String[] drawing, int color) {
        if (config.cozyPaints == null) config.cozyPaints = new LinkedHashMap<>();
        var used = String.join("", drawing);
        char free = 0, nearest = 'B';
        int distance = Integer.MAX_VALUE;
        for (char slot : SLOTS.toCharArray()) {
            int held = getCustomColor(config, slot);
            if (held == color) return slot;
            if (used.indexOf(slot) < 0) {
                if (free == 0 || held < 0 && getCustomColor(config, free) >= 0) free = slot;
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
        if (free == 0) return nearest;
        config.cozyPaints.put(String.valueOf(free), String.format(Locale.ROOT, "%06X", color));
        return free;
    }

    static int getPaintColor(Config config, char pixel) {
        int fur = config.color(Cozy.Part.BUDDY);
        int outline = config.color(Cozy.Part.OUTLINE);
        return switch (pixel) {
            case 'K', 'E' -> outline;
            case 'B' -> fur;
            case 'L' -> TooltipRenderer.mix(fur, 0xFFFFFF, 0.55f);
            case 'D' -> TooltipRenderer.mix(fur, outline, 0.3f);
            case 'P' -> config.color(Cozy.Part.BLUSH);
            case 'g' -> TooltipRenderer.mix(config.color(Cozy.Part.BLUSH), outline, 0.4f);
            case 'W' -> 0xFFFFFF;
            default -> PAINTS.indexOf(pixel) < 0 ? getCustomColor(config, pixel) : PAINT[PAINTS.indexOf(pixel)];
        };
    }

    private static void drawBuddy(GuiMesh mesh, Config config, int x, int top, boolean winged, long now) {
        var rows = config.cozyBuddy == Cozy.Buddy.CUSTOM ? getDrawing(config) : getArt(config.cozyBuddy);
        if (rows == null) return;
        int y = top - (rows.length - 2);
        int middle = x;
        x -= (rows[0].length() - 15) / 2;
        var feeling = BuddyReactions.getState();
        var mood = feeling.mood();
        long beat = config.animation ? now : 0;
        boolean blink = feeling.asleep() || mood == BuddyReactions.Mood.CRY || mood == BuddyReactions.Mood.YUCK || config.animation
                && now % 3800 < 150;
        int eyes = findEyeRow(rows);
        int duck = 0;
        if (mood == BuddyReactions.Mood.HIDE) {
            duck = Math.round(Math.max(0, rows.length - 4 - eyes) * (config.animation ? Mth.clamp(feeling.age() / 220f, 0, 1) : 1));
            if (beat / 90 % 2 == 1) x++;
        }
        if (mood == BuddyReactions.Mood.YUCK && beat % 1600 < 560) x += beat % 1600 / 140 % 2 == 0 ? -1 : 1;
        if (mood == BuddyReactions.Mood.SNIFF && !feeling.asleep() && beat % 1300 < 600 && beat % 300 < 150) y++;
        if (winged) {
            boolean down = feeling.asleep() || beat % 700 >= 350;
            drawWings(mesh, config, down ? WING_DOWN : WING_UP, middle, y + 1 + duck, top);
        }
        for (int row = 0; row < rows.length; row++) {
            boolean paws = row >= rows.length - 2;
            int py = y + row + (paws ? 0 : duck);
            if (!paws && duck > 0 && py >= top) continue;
            for (int column = 0; column < rows[row].length(); column++) {
                char pixel = rows[row].charAt(column);
                if (blink && (pixel == 'E' || pixel == 'W')) {
                    boolean above = row > 0 && "EW".indexOf(rows[row - 1].charAt(column)) >= 0;
                    boolean below = row + 1 < rows.length && rows[row + 1].charAt(column) == 'E';
                    pixel = below ? 'B' : above ? 'K' : 'D';
                }
                int color = getPaintColor(config, pixel);
                if (color >= 0) mesh.fillRect(x + column, py, x + column + 1, py + 1, argb(color, 255));
            }
        }
        mesh.anchor(x + rows[0].length() / 2f, top - 4);
        if (feeling.helmet() >= 0 && !winged) drawHelmet(mesh, config, x + (rows[0].length() - HELMET[0].length()) / 2,
                y + duck + findHeadRow(config.cozyBuddy, rows) - 1, feeling.helmet());
        if (config.jojo && isScary(TooltipManager.getStack())) drawMenace(mesh, x, top, rows[0].length(), beat);
        if (mood == BuddyReactions.Mood.CRY) drawTears(mesh, rows, x, y, beat);
        if (mood == BuddyReactions.Mood.HIDE) drawPixelArt(mesh, BANG, x - 4, top - 9, argb(0xFF6B5E, 255));
        if (feeling.asleep()) {
            for (int i = 0; i < 2; i++) {
                float rise = (beat % 2400 / 2400f + i * 0.5f) % 1;
                drawPixelArt(mesh, SNORE, x - 3 - Math.round(rise * 5), y + 3 - Math.round(rise * 9),
                        argb(config.color(Cozy.Part.TITLE), (int) (255 * (1 - rise * rise))));
            }
        } else if (mood == BuddyReactions.Mood.YUCK) {
            for (int i = 0; i < 2; i++) {
                float rise = (beat % 1800 / 1800f + i * 0.5f) % 1;
                drawPixelArt(mesh, STINK, x - 4 - i * 3, top - 5 - Math.round(rise * 8), argb(0x8DBB4A, (int) (255 * (1 - rise * rise))));
            }
        } else if (mood == BuddyReactions.Mood.SNIFF) {
            float rise = beat % 1600 / 1600f;
            drawPixelArt(mesh, HEART, x - 6, top - 7 - Math.round(rise * 6),
                    argb(config.color(Cozy.Part.BLUSH), (int) (255 * (1 - rise * rise))));
        }
    }

    private static void drawWings(GuiMesh mesh, Config config, String[] rows, int x, int y, int top) {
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
                mesh.fillRect(left, y + row, left + 1, y + row + 1, argb(color, 255));
                mesh.fillRect(right, y + row, right + 1, y + row + 1, argb(color, 255));
            }
        }
    }

    private static boolean isScary(ItemStack stack) {
        var tier = Tier.of(stack);
        return tier == Tier.LEGENDARY || tier == Tier.ANCIENT;
    }

    private static void drawMenace(GuiMesh mesh, int x, int top, int width, long beat) {
        int[][] spots = {{-13, -7}, {width + 1, -11}, {-5, -20}};
        for (int i = 0; i < spots.length; i++) {
            float age = (beat / 1600f + i / 3f) % 1;
            int shake = (int) (beat / 110 + i) % 2;
            int px = x + spots[i][0] + shake;
            int py = top + spots[i][1] - Math.round(age * 6);
            int alpha = (int) (255 * Mth.clamp(Math.min(age * 10, (1 - age) * 5), 0, 1));
            if (alpha < 8) continue;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) drawPixelArt(mesh, MENACE, px + dx, py + dy, argb(0x1D0F2E, alpha));
            }
            drawPixelArt(mesh, MENACE, px, py, argb(0xB77BFF, alpha));
        }
    }

    private static int findEyeRow(String[] rows) {
        for (int row = rows.length - 1; row > 0; row--) {
            if (rows[row].indexOf('E') >= 0) return row;
        }
        return rows.length / 2;
    }

    private static int findHeadRow(Cozy.Buddy buddy, String[] rows) {
        if (buddy == Cozy.Buddy.CUSTOM) {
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

    private static void drawHelmet(GuiMesh mesh, Config config, int x, int y, int metal) {
        for (int row = 0; row < HELMET.length; row++) {
            for (int column = 0; column < HELMET[row].length(); column++) {
                int color = switch (HELMET[row].charAt(column)) {
                    case 'K' -> config.color(Cozy.Part.OUTLINE);
                    case 'M' -> metal;
                    case 'L' -> TooltipRenderer.mix(metal, 0xFFFFFF, 0.55f);
                    case 'D' -> TooltipRenderer.mix(metal, 0x000000, 0.25f);
                    default -> -1;
                };
                if (color >= 0) mesh.fillRect(x + column, y + row, x + column + 1, y + row + 1, argb(color, 255));
            }
        }
    }

    private static void drawTears(GuiMesh mesh, String[] rows, int x, int y, long beat) {
        int eyes = findEyeRow(rows);
        int first = rows[eyes].indexOf('E'), last = rows[eyes].lastIndexOf('E');
        if (first < 0) return;
        for (int column : new int[]{first, last}) {
            int fall = (int) (beat / 130 % 4) + (column == first ? 0 : 2);
            int drop = y + eyes + 1 + fall % 4;
            mesh.fillRect(x + column, y + eyes + 1, x + column + 1, y + eyes + 2, argb(0x9BD8FF, 255));
            mesh.fillRect(x + column, drop, x + column + 1, drop + 2, argb(0x6FC3FF, 255));
        }
    }

    private static int argb(int rgb, int alpha) {
        return Mth.clamp(alpha, 0, 255) << 24 | rgb & 0xFFFFFF;
    }
}
