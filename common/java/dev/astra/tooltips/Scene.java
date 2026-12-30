package dev.astra.tooltips;

import net.minecraft.util.Mth;

/**
 * What an enchantment does, acted out in pixels and the game's own particles where its strand passes.
 * Positions are in units of the scene around its center, so it fits any panel, but everything lands on whole pixels.
 */
final class Scene {

    // How long one performance takes, in seconds.
    static final float LENGTH = 3.2f;

    private static final String[] SHIELD = {
            "ooooooooooooo",
            "oLLLLLwmmmmmo",
            "oLLLLLwmmmmmo",
            "oLLLLLwmmmmmo",
            "oLLLLLwmmmmmo",
            "owwwwwwwwwwwo",
            "ommmmmwdddddo",
            "ommmmmwdddddo",
            "ommmmmwdddddo",
            ".ommmmwddddo.",
            ".ommmmwddddo.",
            "..ommmwdddo..",
            "...ommwddo...",
            "....omwdo....",
            ".....ooo.....",
    };

    private final Effects effects;
    private final Strand strand;
    private final float x;
    private final float y;
    private final float size;
    private final float alpha;
    private final float t;
    private final float p;
    private final int turn;

    Scene(Effects effects, Strand strand, float x, float y, float size, float alpha, float time, float at, int turn) {
        this.effects = effects;
        this.strand = strand;
        this.x = x;
        this.y = y;
        this.size = size;
        this.alpha = alpha;
        this.t = time;
        this.p = at;
        this.turn = turn;
    }

    void play(String id) {
        switch (id) {
            case "protection" -> protection();
            case "sharpness" -> {
                slash(0.15f, 1);
                slash(0.6f, -1);
                slash(1.9f, 1);
            }
            case "fire_aspect" -> fire();
            default -> {
            }
        }
    }

    // Blows fly in and glance off the shield, which flashes white like anything that is hit in the game.
    private void protection() {
        float flash = 0, knock = 0;
        for (int i = 0; i < 3; i++) {
            float hit = 0.5f + i * 0.9f;
            flash = Math.max(flash, p >= hit && p < hit + 0.12f ? 0.55f : 0);
            knock = Math.max(knock, after(hit, 9));
        }
        art(SHIELD, Math.round(knock * 2), 0, flash);
        for (int i = 0; i < 3; i++) {
            float hit = 0.5f + i * 0.9f, row = (i - 1) * 0.5f;
            float in = part(hit - 0.3f, hit), off = part(hit, hit + 0.55f);
            if (in > 0 && in < 1) spark(Spark.CRIT, 0, 0, -2.9f + in * 2, row - 0.5f * (1 - in), 1);
            if (off <= 0 || off >= 1) continue;
            for (int j = 0; j < 4; j++) {
                float angle = Mth.PI + (j - 1.5f) * 0.65f, far = 0.9f + ease(off) * 1.1f;
                spark(Spark.MAGIC_CRIT, j, off, Mth.cos(angle) * far, row + Mth.sin(angle) * far * 0.9f + off * off * 0.5f, off > 0.75f ? 0.5f : 1);
            }
        }
    }

    // A cut drawn in a few quick frames, with the stars of a critical hit.
    private void slash(float at, int way) {
        float since = p - at;
        if (since < 0 || since > 1) return;
        float to = Math.min(1, since / 0.12f), from = part(at + 0.14f, at + 0.34f);
        int reach = Math.round(size * 1.35f);
        for (int i = -reach; i <= reach; i++) {
            float along = (i + reach) / (2f * reach);
            if (along > to || along < from) continue;
            // Widest in the middle, like the game's own sweep.
            float bulge = 1 - Mth.square(along * 2 - 1);
            int wide = Math.round(bulge * 2.4f);
            int column = Math.round(x) + i, row = Math.round(y - way * i * 0.8f - bulge * 3);
            for (int j = 0; j <= wide; j++) effects.pixel(column, row + j, j == wide && wide > 0 ? strand.color() : j == 0 ? 0xFFFFFF : strand.tip(), alpha);
        }
        float fly = part(at + 0.08f, at + 0.75f);
        if (fly <= 0 || fly >= 1) return;
        for (int i = 0; i < 5; i++) {
            float angle = (i + Effects.rnd(turn * 5 + i, 71)) * Mth.TWO_PI / 5, far = 0.3f + ease(fly) * (0.9f + 0.5f * Effects.rnd(turn * 5 + i, 72));
            spark(Spark.CRIT, i, fly, Mth.cos(angle) * far, Mth.sin(angle) * far + fly * fly * 0.6f, fly > 0.8f ? 0.5f : 1);
        }
    }

    // A small fire of the game's flames, with embers of lava jumping out.
    private void fire() {
        for (int i = 0; i < 9; i++) {
            float life = t / (0.7f + 0.3f * Effects.rnd(i, 73)) + Effects.rnd(i, 74);
            int round = Mth.floor(life);
            float q = life - round;
            float side = (i % 5 - 2) * 0.5f + (Effects.rnd(round * 9 + i, 75) - 0.5f) * 0.4f;
            float tall = 2 - Math.abs(side) * 0.8f;
            spark(Spark.FLAME, 0, q, side * (1 - q * 0.45f), 0.95f - q * tall, q > 0.8f ? 0.5f : 1);
        }
        for (int i = 0; i < 2; i++) {
            float life = t / 1.3f + i * 0.5f;
            int round = Mth.floor(life);
            float q = life - round, way = Effects.rnd(round * 2 + i, 76) * 2 - 1;
            spark(Spark.LAVA, 0, q, way * q * 1.6f, 0.6f - q * 3.4f + q * q * 3.6f, q > 0.85f ? 0.5f : 1);
        }
    }

    private void spark(Spark spark, int pick, float q, float cx, float cy, float a) {
        effects.sprite(spark, pick, q, x + cx * size, y + cy * size, strand, a * alpha);
    }

    private void art(String[] rows, int shiftX, int shiftY, float white) {
        int left = Math.round(x) - rows[0].length() / 2 + shiftX, top = Math.round(y) - rows.length / 2 + shiftY;
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                int color = switch (rows[row].charAt(column)) {
                    case 'o' -> Painter.mix(strand.color(), 0x080814, 0.78f);
                    case 'L' -> Painter.mix(strand.color(), strand.tip(), 0.6f);
                    case 'm' -> strand.color();
                    case 'd' -> Painter.mix(strand.color(), 0x080814, 0.4f);
                    case 'w' -> Painter.mix(strand.tip(), 0xFFFFFF, 0.5f);
                    default -> -1;
                };
                if (color >= 0) effects.pixel(left + column, top + row, Painter.mix(color, 0xFFFFFF, white), alpha);
            }
        }
    }

    /** How far between two moments the scene is, from 0 to 1. */
    private float part(float from, float to) {
        return Mth.clamp((p - from) / (to - from), 0, 1);
    }

    /** Jumps to 1 at a moment and dies away. */
    private float after(float at, float decay) {
        return p < at ? 0 : (float) Math.exp((at - p) * decay);
    }

    private static float ease(float q) {
        return 1 - (1 - q) * (1 - q);
    }
}
