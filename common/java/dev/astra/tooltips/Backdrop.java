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

    private static final String[] ICICLE = {"#####", ".#o#.", "..#..", "..#..", "..+.."};
    private static final String[] TEETH = {"#+#+#", "#.#.#", "..#.."};
    private static final String[] THORN = {"#####", ".###.", "..#..", "..+.."};
    private static final String[] STUD = {"..#..", ".#o#.", "..#.."};
    private static final String[] PLUS = {"..+..", "..#..", "+#o#+", "..#..", "..+.."};

    private Backdrop() {
    }

    /** Draws the drifting art inside the card, with lines of light behind anything that glints. Time is in seconds, and strength is 1 as the card comes. */
    static void drift(Mesh mesh, Kind kind, boolean foil, int color, float left, float top, float right, float bottom,
                      float focusX, float focusY, float round, float amount, float strength, float time) {
        float width = right - left, height = bottom - top;
        // Motes are tiny, so it takes more of them.
        float share = kind == Kind.EPIC || kind == Kind.UNCOMMON ? 420 : 620;
        int count = Mth.clamp(Math.round(width * height / share * Math.min(amount, 2)), 7, 44);
        int light = Painter.mix(color, 0xFFFFFF, 0.45f);
        if (foil || kind == Kind.ENCHANTED) rays(mesh, light, left + 1, top + 1, right - 1, bottom - 1, focusX, focusY, strength, time);
        float inset = Math.max(2, round / 2);
        for (int i = 0; i < count; i++) {
            float near = noise(i, 1);
            String[] art;
            float speed, sway, alpha;
            switch (kind) {
                case RARE -> {
                    art = near > 0.8f ? FLAKE : near > 0.5f ? SMALL_FLAKE : near > 0.25f ? CROSS : DOT;
                    speed = 3 + near * 6;
                    sway = 3;
                    alpha = 70 + near * 110;
                }
                case EPIC -> {
                    art = near > 0.7f ? MOTE : DOT;
                    speed = -(2 + near * 5);
                    sway = 5;
                    alpha = 90 + near * 130;
                }
                case ENCHANTED -> {
                    art = near > 0.82f ? STAR : near > 0.45f ? CROSS : DOT;
                    speed = -(0.6f + near);
                    sway = 1;
                    alpha = 80 + near * 130;
                }
                case CURSED -> {
                    art = near > 0.6f ? EMBER : DOT;
                    speed = -(5 + near * 9);
                    sway = 2.5f;
                    alpha = 90 + near * 120;
                }
                default -> {
                    art = near > 0.7f ? CROSS : DOT;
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
            if (kind == Kind.ENCHANTED) fade *= 0.35f + 0.65f * (0.5f + 0.5f * Mth.sin(time * (1.2f + near) + i * 2.1f));
            stamp(mesh, art, x, y, light, (int) (alpha * fade * strength), false);
        }
    }

    /** Faint lines of light that turn slowly around the item and reach across the card. */
    private static void rays(Mesh mesh, int color, float left, float top, float right, float bottom, float x, float y, float strength, float time) {
        x = Mth.clamp(x, left + 1, right - 1);
        y = Mth.clamp(y, top + 1, bottom - 1);
        for (int i = 0; i < 11; i++) {
            float angle = i * Mth.TWO_PI / 11 + noise(i, 9) * 0.3f + time * 0.05f;
            float dx = Mth.cos(angle), dy = Mth.sin(angle);
            float across = dx > 0 ? (right - x) / dx : dx < 0 ? (left - x) / dx : 9999;
            float down = dy > 0 ? (bottom - y) / dy : dy < 0 ? (top - y) / dy : 9999;
            float reach = Math.min(across, down);
            if (reach < 12) continue;
            float ex = x + dx * reach, ey = y + dy * reach;
            float nx = -dy * 0.35f, ny = dx * 0.35f;
            int near = Painter.argb(color, (int) (85 * strength)), far = Painter.argb(color, (int) (12 * strength));
            mesh.quad(x + nx, y + ny, near, x - nx, y - ny, near, ex - nx, ey - ny, far, ex + nx, ey + ny, far);
        }
    }

    /** The row of small shapes hanging from the top edge and standing on the bottom one, clear of the corners. */
    static void trim(Mesh mesh, Kind kind, int color, float left, float top, float right, float bottom, float crest, int alpha) {
        String[] art = switch (kind) {
            case RARE -> ICICLE;
            case EPIC -> TEETH;
            case ENCHANTED -> PLUS;
            case CURSED -> THORN;
            default -> STUD;
        };
        float from = left + 13, to = right - 13 - art[0].length();
        if (to <= from) return;
        int places = Math.max(1, (int) ((to - from) / 24));
        int light = Painter.mix(color, 0xFFFFFF, 0.55f);
        // The crosses sit on the frame itself, the others hang off it.
        float sink = kind == Kind.ENCHANTED ? -2 : 1;
        for (int i = 0; i <= places; i++) {
            float x = Math.round(from + (to - from) * i / places);
            if (Math.abs(x + art[0].length() / 2f - (left + right) / 2) < crest) continue;
            stamp(mesh, art, x, top + sink, light, alpha, false);
            stamp(mesh, art, x, bottom - sink - art.length, light, alpha, true);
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
