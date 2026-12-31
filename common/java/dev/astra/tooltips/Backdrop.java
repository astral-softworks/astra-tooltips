package dev.astra.tooltips;

import net.minecraft.util.Mth;

/**
 * The card's own weather: little pixel art that drifts behind the text, and a matching trim along the top and
 * bottom edges. What it is made of follows the rarity.
 */
final class Backdrop {
    // '#' is solid, '+' half as strong, 'o' a white heart.
    private static final String[] FLAKE = {"...#...", ".+.#.+.", "..+#+..", "###o###", "..+#+..", ".+.#.+.", "...#..."};
    private static final String[] SMALL_FLAKE = {"..#..", ".+#+.", "##o##", ".+#+.", "..#.."};
    private static final String[] CROSS = {".+.", "+o+", ".+."};
    private static final String[] STAR = {"..+..", "..#..", "+#o#+", "..#..", "..+.."};
    private static final String[] MOTE = {"#+", "+#"};
    private static final String[] EMBER = {"+..", ".#.", ".o#", ".##"};
    private static final String[] DOT = {"#"};

    private static final String[] BUBBLE = {".++.", "#o.+", "#..+", ".##."};
    private static final String[] SMALL_BUBBLE = {".#.", "#.#", ".#."};
    private static final String[] LEAF = {"...#", ".##+", "#o#.", "+#.."};
    private static final String[] SMALL_LEAF = {".#", "#+"};

    // The trim: what hangs from the top edge, and what stands on the bottom one.
    private static final String[] ICICLE = {"+#########+", ".#o##.###..", ".#o#..#o#..", "..#...#o#..", "..#....#...", "..+....+..."};
    private static final String[] OTHER_ICICLE = {"+########+.", "..###.#o##.", "..#o#.#o#..", "...#...#...", "...#...+...", "...+......."};
    private static final String[] SNOW = {"....+#+....", "..##ooo##..", "+#ooooooo#+"};
    private static final String[] FLAME = {"....+....", "....#..+.", "...##..#.", ".+.###.#.", ".#.##o###", ".##ooo##.", "..#ooo#.."};
    private static final String[] LOW_FLAME = {"...+...", "..+#...", "..##.+.", ".##o##.", ".#ooo#."};
    private static final String[] DRIP = {"#####", "..#..", "..+..", "..#..", ".#o#.", ".###."};
    private static final String[] WAVE = {".##.....", "#..#...#", "....###."};
    private static final String[] VINE = {"#####", ".+#..", "..##+", "..#..", "+##..", "..+.."};
    private static final String[] BLADES = {"..+....", "..#..+.", "+.#..#.", "#.#+.#.", "#######"};
    private static final String[] FANG = {"#####", "##o##", ".#.#.", ".+.+."};
    private static final String[] HORNS = {"+...+", "#...#", "#.#.#", "#####"};
    private static final String[] THORN = {"#####", ".###.", "..#..", "..+.."};
    private static final String[] BRIAR = {"..+..", "..#..", ".###.", "#####"};
    private static final String[] STUD = {"..#..", ".#o#.", "..#.."};
    private static final String[] PLUS = {"..+..", "..#..", "+#o#+", "..#..", "..+.."};

    private Backdrop() {
    }

    /** Draws the drifting art inside the card. Time is in seconds, and strength is 1 as the card comes. */
    static void drift(Mesh mesh, boolean smooth, Element element, int color, float left, float top, float right, float bottom,
                      float round, float amount, float strength, float time) {
        float width = right - left, height = bottom - top;
        // Small shapes take more of them.
        float share = element == Element.ENDER || element == Element.NONE ? 460 : element == Element.NATURE || element == Element.WATER ? 800 : 620;
        int count = Mth.clamp(Math.round(width * height / share * Math.min(amount, 2)), 6, 44);
        int light = Painter.mix(color, 0xFFFFFF, element.color == 0 ? 0.35f : 0.1f);
        float inset = Math.max(2, round / 2);
        for (int i = 0; i < count; i++) {
            float near = noise(i, 1);
            String[] art;
            float speed, sway, alpha;
            switch (element) {
                case FROST -> {
                    art = near > 0.75f ? FLAKE : near > 0.45f ? SMALL_FLAKE : near > 0.2f ? CROSS : DOT;
                    speed = 3 + near * 6;
                    sway = 3;
                    alpha = 80 + near * 120;
                }
                case FIRE -> {
                    art = near > 0.6f ? EMBER : DOT;
                    speed = -(6 + near * 10);
                    sway = 2.5f;
                    alpha = 100 + near * 130;
                }
                case WATER -> {
                    art = near > 0.65f ? BUBBLE : near > 0.3f ? SMALL_BUBBLE : DOT;
                    speed = -(4 + near * 6);
                    sway = 2;
                    alpha = 70 + near * 110;
                }
                case NATURE -> {
                    art = near > 0.5f ? LEAF : near > 0.2f ? SMALL_LEAF : DOT;
                    speed = 3 + near * 4;
                    sway = 7;
                    alpha = 90 + near * 110;
                }
                case ENDER -> {
                    art = near > 0.7f ? MOTE : DOT;
                    speed = -(2 + near * 5);
                    sway = 5;
                    alpha = 100 + near * 130;
                }
                case CURSE -> {
                    art = near > 0.55f ? EMBER : DOT;
                    speed = -(2 + near * 4);
                    sway = 4;
                    alpha = 90 + near * 120;
                }
                case MAGIC -> {
                    art = near > 0.82f ? STAR : near > 0.45f ? CROSS : DOT;
                    speed = -(0.6f + near);
                    sway = 1;
                    alpha = 80 + near * 130;
                }
                default -> {
                    art = near > 0.75f ? CROSS : DOT;
                    speed = -(1.5f + near * 3);
                    sway = 4;
                    alpha = 60 + near * 110;
                }
            }
            int wide = art[0].length(), tall = art.length;
            float room = height - tall - 2;
            float roomAcross = width - wide - inset * 2;
            if (room <= 0 || roomAcross <= 0) continue;
            // Each keeps to its own stretch of the card, so that they don't bunch up.
            float lane = (i + noise(i, 2)) / count;
            float way = Mth.positiveModulo(noise(i, 3) + time * speed / height, 1);
            float x = left + inset + lane * roomAcross + Mth.sin(time * (0.4f + noise(i, 4) * 0.5f) + noise(i, 5) * Mth.TWO_PI) * sway;
            x = Mth.clamp(x, left + inset, right - inset - wide);
            float y = top + 1 + way * room;
            // Fades in and out at the edges, and the stars come and go where they are.
            float fade = Math.min(1, Math.min(way, 1 - way) * 7);
            if (element == Element.MAGIC) fade *= 0.35f + 0.65f * (0.5f + 0.5f * Mth.sin(time * (1.2f + near) + i * 2.1f));
            int shade = (int) (alpha * fade * strength);
            if (smooth) soft(mesh, element, near, x + wide / 2f, y + tall / 2f, light, shade, time * 0.3f + i);
            else stamp(mesh, art, x, y, light, shade, false);
        }
    }

    /** The same weather without any pixels, for Astra, with soft edges. */
    private static void soft(Mesh mesh, Element element, float near, float x, float y, int color, int alpha, float turn) {
        switch (element) {
            case FROST -> {
                if (near > 0.45f) flake(mesh, x, y, 1.6f + near * 2.2f, color, alpha, turn);
                else orb(mesh, x, y, 0.8f + near * 1.5f, color, alpha);
            }
            case FIRE -> {
                orb(mesh, x, y, 0.9f + near * 1.6f, color, alpha);
                // A tail under each, as they rise.
                float wide = 0.5f + near * 0.4f;
                mesh.triangle(x - wide, y, Painter.argb(color, alpha / 2), x + wide, y, Painter.argb(color, alpha / 2), x, y + 3 + near * 4, Painter.argb(color, 0));
            }
            case WATER -> {
                if (near > 0.3f) bubble(mesh, x, y, 1 + near * 2.2f, color, alpha);
                else orb(mesh, x, y, 1.2f, color, alpha);
            }
            case NATURE -> {
                float angle = turn + Mth.sin(turn * 2) * 0.6f;
                leaf(mesh, x, y, Mth.cos(angle), Mth.sin(angle), 1.6f + near * 2.4f, color, alpha);
            }
            case MAGIC -> star(mesh, x, y, 1.2f + near * 3, color, alpha);
            // A few are large and faint, as if out of focus.
            default -> orb(mesh, x, y, near > 0.75f ? 2.5f + near * 2 : 0.8f + near * 1.8f, color, near > 0.75f ? alpha * 2 / 3 : alpha);
        }
    }

    private static void bubble(Mesh mesh, float x, float y, float radius, int color, int alpha) {
        if (alpha <= 3) return;
        int rim = Painter.argb(color, alpha), none = Painter.argb(color, 0), skin = Painter.argb(color, alpha / 6);
        for (int i = 0; i < 16; i++) {
            float a = i * Mth.TWO_PI / 16, c = (i + 1) * Mth.TWO_PI / 16;
            float ax = Mth.cos(a), ay = Mth.sin(a), cx = Mth.cos(c), cy = Mth.sin(c);
            float in = radius * 0.6f, out = radius + 0.4f;
            mesh.triangle(x, y, skin, x + ax * in, y + ay * in, skin, x + cx * in, y + cy * in, skin);
            mesh.quad(x + ax * in, y + ay * in, skin, x + ax * radius, y + ay * radius, rim, x + cx * radius, y + cy * radius, rim, x + cx * in, y + cy * in, skin);
            mesh.quad(x + ax * radius, y + ay * radius, rim, x + ax * out, y + ay * out, none, x + cx * out, y + cy * out, none, x + cx * radius, y + cy * radius, rim);
        }
        orb(mesh, x - radius * 0.35f, y - radius * 0.35f, radius * 0.35f, 0xFFFFFF, alpha);
    }

    /** A pointed leaf along the given direction. */
    private static void leaf(Mesh mesh, float x, float y, float dx, float dy, float length, int color, int alpha) {
        if (alpha <= 3) return;
        int full = Painter.argb(color, alpha), edge = Painter.argb(color, 0), rib = Painter.argb(Painter.mix(color, 0xFFFFFF, 0.4f), alpha);
        float nx = -dy * length * 0.55f, ny = dx * length * 0.55f;
        float tx = x + dx * length, ty = y + dy * length, bx = x - dx * length, by = y - dy * length;
        for (int side = -1; side <= 1; side += 2) {
            mesh.triangle(bx, by, full, tx, ty, full, x + nx * side * 0.7f, y + ny * side * 0.7f, full);
            mesh.quad(bx, by, full, x + nx * side * 0.7f, y + ny * side * 0.7f, full, x + nx * side, y + ny * side, edge, bx, by, edge);
            mesh.quad(x + nx * side * 0.7f, y + ny * side * 0.7f, full, tx, ty, full, tx, ty, edge, x + nx * side, y + ny * side, edge);
        }
        float ribX = -dy * 0.25f, ribY = dx * 0.25f;
        mesh.quad(bx + ribX, by + ribY, rib, bx - ribX, by - ribY, rib, tx - ribX, ty - ribY, rib, tx + ribX, ty + ribY, rib);
    }

    /** A tapering spike of light from a wide root to a faint point: an icicle, a flame, a fang. */
    private static void spike(Mesh mesh, float x, float root, float tip, float wide, float lean, int color, int alpha) {
        int base = Painter.argb(color, alpha), heart = Painter.argb(Painter.mix(color, 0xFFFFFF, 0.4f), alpha);
        int end = Painter.argb(color, alpha / 5), none = Painter.argb(color, 0);
        float soft = 0.45f;
        mesh.triangle(x - wide, root, base, x, root, heart, x + lean, tip, end);
        mesh.triangle(x, root, heart, x + wide, root, base, x + lean, tip, end);
        mesh.quad(x - wide - soft, root, none, x - wide, root, base, x + lean, tip, end, x + lean - soft, tip, none);
        mesh.quad(x + wide, root, base, x + wide + soft, root, none, x + lean + soft, tip, none, x + lean, tip, end);
    }

    /** A drift of snow: the upper half of a flat round, soft at its rim. */
    private static void mound(Mesh mesh, float x, float y, float wide, float tall, int color, int alpha) {
        int heart = Painter.argb(Painter.mix(color, 0xFFFFFF, 0.5f), alpha), body = Painter.argb(color, alpha * 3 / 4), edge = Painter.argb(color, 0);
        for (int i = 0; i < 10; i++) {
            float a = Mth.PI + i * Mth.PI / 10, c = Mth.PI + (i + 1) * Mth.PI / 10;
            float ax = Mth.cos(a), ay = Mth.sin(a), cx = Mth.cos(c), cy = Mth.sin(c);
            mesh.triangle(x, y, heart, x + ax * wide, y + ay * tall, body, x + cx * wide, y + cy * tall, body);
            mesh.quad(x + ax * wide, y + ay * tall, body, x + ax * (wide + 0.6f), y + ay * (tall + 0.6f), edge,
                    x + cx * (wide + 0.6f), y + cy * (tall + 0.6f), edge, x + cx * wide, y + cy * tall, body);
        }
    }

    /** A round of light, brightest in the middle. */
    static void orb(Mesh mesh, float x, float y, float radius, int color, int alpha) {
        if (alpha <= 3 || radius <= 0.1f) return;
        int heart = Painter.argb(color, alpha), body = Painter.argb(color, alpha * 2 / 3), edge = Painter.argb(color, 0);
        float inner = radius * 0.55f;
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12, c = (i + 1) * Mth.TWO_PI / 12;
            float ax = Mth.cos(a), ay = Mth.sin(a), cx = Mth.cos(c), cy = Mth.sin(c);
            mesh.triangle(x, y, heart, x + ax * inner, y + ay * inner, body, x + cx * inner, y + cy * inner, body);
            mesh.quad(x + ax * inner, y + ay * inner, body, x + ax * radius, y + ay * radius, edge,
                    x + cx * radius, y + cy * radius, edge, x + cx * inner, y + cy * inner, body);
        }
    }

    /** A four pointed glint with thin tapering arms over a little glow. */
    static void star(Mesh mesh, float x, float y, float radius, int color, int alpha) {
        if (alpha <= 3 || radius <= 0.3f) return;
        orb(mesh, x, y, radius * 0.75f, color, alpha / 2);
        int white = Painter.argb(Painter.mix(color, 0xFFFFFF, 0.6f), alpha), tip = Painter.argb(color, 0);
        float wide = Math.max(0.35f, radius * 0.17f);
        mesh.triangle(x, y - radius, tip, x - wide, y, white, x + wide, y, white);
        mesh.triangle(x, y + radius, tip, x + wide, y, white, x - wide, y, white);
        mesh.triangle(x - radius, y, tip, x, y + wide, white, x, y - wide, white);
        mesh.triangle(x + radius, y, tip, x, y - wide, white, x, y + wide, white);
    }

    private static void flake(Mesh mesh, float x, float y, float radius, int color, int alpha, float turn) {
        if (alpha <= 3) return;
        orb(mesh, x, y, radius * 0.6f, color, alpha / 2);
        int full = Painter.argb(color, alpha), tip = Painter.argb(color, alpha / 4);
        for (int i = 0; i < 6; i++) {
            float angle = turn + i * Mth.TWO_PI / 6;
            float dx = Mth.cos(angle), dy = Mth.sin(angle), nx = -dy * 0.3f, ny = dx * 0.3f;
            mesh.quad(x + nx, y + ny, full, x - nx, y - ny, full, x + dx * radius - nx, y + dy * radius - ny, tip, x + dx * radius + nx, y + dy * radius + ny, tip);
        }
    }

    /** The row of small shapes hanging from the top edge and standing on the bottom one, clear of the corners. */
    static void trim(Mesh mesh, boolean smooth, Element element, int color, float left, float top, float right, float bottom,
                     float crestTop, float crestBottom, float round, int alpha, float time) {
        String[] hanging, standing;
        switch (element) {
            case FROST -> {
                hanging = ICICLE;
                standing = SNOW;
            }
            case FIRE -> {
                hanging = null;
                standing = FLAME;
            }
            case WATER -> {
                hanging = DRIP;
                standing = WAVE;
            }
            case NATURE -> {
                hanging = VINE;
                standing = BLADES;
            }
            case ENDER -> {
                hanging = FANG;
                standing = HORNS;
            }
            case CURSE -> {
                hanging = THORN;
                standing = BRIAR;
            }
            case MAGIC -> {
                hanging = PLUS;
                standing = PLUS;
            }
            default -> {
                hanging = STUD;
                standing = STUD;
            }
        }
        float margin = smooth ? round + 3 : 11;
        float from = left + margin, to = right - margin;
        if (to <= from) return;
        // Ice and flames crowd together, the rest keep their distance.
        float apart = element == Element.FIRE || element == Element.FROST ? 15 : 20;
        int places = Math.max(1, (int) ((to - from) / apart));
        int light = Painter.mix(color, 0xFFFFFF, element.color == 0 ? 0.45f : 0.12f);
        for (int i = 0; i <= places; i++) {
            float x = from + (to - from) * i / places;
            float fromMiddle = Math.abs(x - (left + right) / 2);
            boolean onTop = fromMiddle >= crestTop, onBottom = fromMiddle >= crestBottom;
            if (smooth) {
                if (onTop && onBottom) softTrim(mesh, element, i, x, top + 1, bottom - 1, light, alpha, time);
                continue;
            }
            if (hanging != null && onTop) {
                // The crosses sit on the frame itself, the others hang off it.
                float sink = element == Element.MAGIC ? -2 : 1;
                String[] above = element == Element.FROST && i % 2 == 1 ? OTHER_ICICLE : hanging;
                stamp(mesh, above, Math.round(x - above[0].length() / 2f), top + sink, light, alpha, false);
            }
            if (!onBottom) continue;
            String[] art = element == Element.FIRE && i % 2 == 1 ? LOW_FLAME : standing;
            float sink = element == Element.MAGIC ? -2 : 1;
            stamp(mesh, art, Math.round(x - art[0].length() / 2f), bottom - sink - art.length, light, alpha, false);
        }
    }

    private static void softTrim(Mesh mesh, Element element, int i, float x, float top, float bottom, int color, int alpha, float time) {
        // Every other one is shorter.
        float size = i % 2 == 0 ? 1 : 0.65f;
        switch (element) {
            case FROST -> {
                spike(mesh, x, top, top + 8 * size, 2, 0, color, alpha);
                spike(mesh, x + 3.5f, top, top + 4.5f * size, 1.2f, 0, color, alpha);
                spike(mesh, x - 3, top, top + 3 * size, 1, 0, color, alpha);
                mound(mesh, x, bottom + 1, 7 * size + 1, 3.5f * size, color, alpha);
            }
            case FIRE -> {
                float flicker = Mth.sin(time * 5 + i * 2.3f);
                orb(mesh, x, bottom, 5 * size, color, alpha / 2);
                orb(mesh, x, bottom - 2, 3.2f * size, color, alpha);
                spike(mesh, x, bottom, bottom - (9 + flicker) * size, 3, flicker * 1.4f, color, alpha);
                spike(mesh, x + 2.5f, bottom, bottom - (5 - flicker) * size, 1.6f, 1.2f, color, alpha);
            }
            case WATER -> {
                float fall = (time * 0.6f + i * 0.37f) % 1;
                spike(mesh, x, top, top + 4 * size, 1.2f, 0, color, alpha);
                orb(mesh, x, top + 4 * size + fall * 3, 1.5f, color, (int) (alpha * (1 - fall * 0.7f)));
                orb(mesh, x, bottom + 1, 3, color, alpha / 2);
            }
            case NATURE -> {
                leaf(mesh, x, top + 2.5f, 0.5f, 0.87f, 3 * size, color, alpha);
                leaf(mesh, x - 1.5f, bottom - 2.5f, -0.4f, -0.92f, 3 * size, color, alpha);
                leaf(mesh, x + 2, bottom - 2, 0.6f, -0.8f, 2.4f * size, color, alpha);
            }
            case ENDER -> {
                spike(mesh, x - 2, top, top + 5 * size, 1.2f, -0.5f, color, alpha);
                spike(mesh, x + 2, top, top + 5 * size, 1.2f, 0.5f, color, alpha);
                spike(mesh, x - 2, bottom, bottom - 5 * size, 1.2f, -0.5f, color, alpha);
                spike(mesh, x + 2, bottom, bottom - 5 * size, 1.2f, 0.5f, color, alpha);
            }
            case CURSE -> {
                spike(mesh, x, top, top + 6 * size, 1.3f, 2, color, alpha);
                spike(mesh, x, bottom, bottom - 6 * size, 1.3f, -2, color, alpha);
            }
            case MAGIC -> {
                star(mesh, x, top, 3.5f * size, color, alpha);
                star(mesh, x, bottom, 3.5f * size, color, alpha);
            }
            default -> {
                orb(mesh, x, top + 0.5f, 1.8f * size, color, alpha);
                orb(mesh, x, bottom - 0.5f, 1.8f * size, color, alpha);
            }
        }
    }

    private static void stamp(Mesh mesh, String[] art, float x, float y, int color, int alpha, boolean flipped) {
        if (alpha <= 3) return;
        for (int row = 0; row < art.length; row++) {
            String line = art[flipped ? art.length - 1 - row : row];
            for (int column = 0; column < line.length(); column++) {
                char pixel = line.charAt(column);
                if (pixel == '.') continue;
                int tint = pixel == 'o' ? Painter.mix(color, 0xFFFFFF, 0.8f) : color;
                mesh.rect(x + column, y + row, x + column + 1, y + row + 1, Painter.argb(tint, pixel == '+' ? alpha / 2 : alpha));
            }
        }
    }

    private static float noise(long seed, int salt) {
        long v = seed * 0x9E3779B97F4A7C15L + salt * 0xC2B2AE3D27D4EB4FL;
        v ^= v >>> 29;
        v *= 0xBF58476D1CE4E5B9L;
        v ^= v >>> 32;
        return (v & 0xFFFF) / 65536f;
    }
}
