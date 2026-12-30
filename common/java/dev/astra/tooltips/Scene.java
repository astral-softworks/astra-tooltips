package dev.astra.tooltips;

import net.minecraft.util.Mth;

/**
 * What an enchantment does, acted out in the light of its strand: hits glancing off a shield, a crack that closes,
 * bubbles that rise. Sizes are in units of the scene, so it fits any panel, and the origin is a point on the strand.
 */
final class Scene {

    // How long one performance takes, in seconds.
    static final float LENGTH = 3.2f;

    private static final float[] SHIELD = {0, -1.1f, 0.45f, -0.9f, 0.9f, -0.85f, 0.88f, -0.1f, 0.68f, 0.45f, 0.36f, 0.85f, 0, 1.15f,
            -0.36f, 0.85f, -0.68f, 0.45f, -0.88f, -0.1f, -0.9f, -0.85f, -0.45f, -0.9f, 0, -1.1f};
    private static final float[] ANVIL = {-1.25f, -0.55f, 1, -0.55f, 1, -0.1f, 0.45f, 0.1f, 0.3f, 0.4f, 0.7f, 0.65f, 0.7f, 0.85f,
            -0.7f, 0.85f, -0.7f, 0.65f, -0.3f, 0.4f, -0.45f, 0.1f, -0.85f, -0.1f, -1.25f, -0.55f};
    private static final float[] SPLIT = {0.1f, -1, -0.2f, -0.55f, 0.15f, -0.2f, -0.15f, 0.25f, 0.1f, 0.6f, 0, 1.1f};
    private static final float[] BOW = {-0.35f, -1.1f, 0.15f, -0.85f, 0.4f, -0.4f, 0.45f, 0, 0.4f, 0.4f, 0.15f, 0.85f, -0.35f, 1.1f};
    private static final float[] FEATHER = {-0.95f, 0.45f, -0.45f, 0.2f, 0.1f, -0.05f, 0.6f, -0.35f, 1, -0.8f};
    private static final float[] GEM = {0, -1, 0.7f, -0.25f, 0, 1, -0.7f, -0.25f, 0, -1};
    private static final float[] LOOP = new float[66];

    static {
        for (int i = 0; i <= 32; i++) {
            float a = i * Mth.TWO_PI / 32;
            LOOP[i * 2] = 1.25f * Mth.sin(a);
            LOOP[i * 2 + 1] = 0.6f * Mth.sin(a * 2);
        }
    }

    private final Effects effects;
    private final int color;
    private final int tip;
    private final float x;
    private final float y;
    private final float size;
    private final float alpha;
    private final float t;
    private final float p;
    private final int turn;

    Scene(Effects effects, Strand strand, float x, float y, float size, float alpha, float time, float at, int turn) {
        this.effects = effects;
        this.color = strand.color();
        this.tip = strand.tip();
        this.x = x;
        this.y = y;
        this.size = size;
        this.alpha = alpha;
        this.t = time;
        // Quick ones happen twice.
        this.p = switch (strand.id()) {
            case "sharpness", "sweeping_edge", "knockback", "punch", "lunge", "channeling" -> at % (LENGTH / 2);
            default -> at;
        };
        this.turn = turn;
    }

    void play(String id) {
        switch (id) {
            case "protection" -> {
                shield(3);
                for (int i = 0; i < 3; i++) threat(i, tip);
            }
            case "fire_protection" -> {
                shield(3);
                for (int i = 0; i < 3; i++) threat(i, 0xFF5010);
            }
            case "projectile_protection" -> {
                shield(3);
                for (int i = 0; i < 3; i++) {
                    float hit = 0.4f + i * 0.75f, to = part(hit - 0.3f, hit), off = part(hit, hit + 0.5f);
                    float ay = (i - 1) * 0.5f;
                    if (off <= 0) arrow(-3.2f + 2.2f * to, ay, 1, 0, 1, to);
                    else arrow(-1 - off * 1.1f, ay - off * 1.2f + off * off * 1.8f, -0.75f, -0.65f + off * 1.6f, 0.8f, 1 - off);
                }
            }
            case "blast_protection" -> {
                shield(1);
                // The blast wave breaks on the shield.
                float out = part(0.05f, 0.75f);
                glow(-2.6f, 0, 0.9f, after(0.05f, 5));
                if (out > 0 && out < 1) arc(-2.6f, 0, 1.7f * out + 0.1f, 1.9f * out + 0.1f, -1.1f, 1.1f, (1 - out) * 1.2f);
                float past = part(0.4f, 1.3f);
                if (past > 0 && past < 1) {
                    arc(-1, 0, 1.6f * past, 2.2f * past, -1.9f, -0.9f, 1 - past);
                    arc(-1, 0, 1.6f * past, 2.2f * past, 0.9f, 1.9f, 1 - past);
                }
            }
            case "thorns" -> {
                // Spikes that shoot out when something comes close.
                float out = 0.35f + 0.1f * Mth.sin(t * 2) + 0.9f * after(0.6f, 2.2f);
                for (int i = 0; i < 10; i++) {
                    float a = i * Mth.TWO_PI / 10 + 0.2f;
                    float reach = 0.45f + out * (i % 2 == 0 ? 0.8f : 0.55f);
                    spike(Mth.cos(a) * 0.4f, Mth.sin(a) * 0.4f, Mth.cos(a) * reach, Mth.sin(a) * reach, 0.16f, 0.75f + 0.25f * after(0.6f, 3));
                }
                float near = part(0.1f, 0.6f), away = part(0.6f, 1.2f);
                dot(-2.4f + near * 1.2f - ease(away) * 1.6f, -0.3f - away * 0.8f, near * (1 - away));
            }
            case "unbreaking" -> {
                // Struck again and again, and it does not give.
                float hit = Math.max(after(0.5f, 6), Math.max(after(1.3f, 6), after(2.1f, 6)));
                path(ANVIL, 0, 1, 0.7f + 0.3f * hit, 0, 0.35f + 0.06f * hit, 1.05f, 0, 1.4f + 0.8f * hit);
                glow(0, 0.4f, 1.1f, 0.35f + 0.5f * hit);
                for (int i = 0; i < 3; i++) {
                    float at = 0.5f + i * 0.8f, fall = part(at - 0.25f, at);
                    float side = i % 2 == 0 ? 0.35f : -0.3f;
                    if (fall > 0 && fall < 1) line(side + 0.5f - fall * 0.5f, -2.3f + fall * fall * 1.7f, side + 0.25f - fall * 0.25f, -1.6f + fall * fall * 1.7f, 0, fall);
                    burst(9, at, 1.5f, side, -0.35f);
                    star(side, -0.3f, 0.6f, after(at, 8));
                }
            }
            case "mending" -> {
                // Experience is drawn in and makes the glow whole again.
                for (int i = 0; i < 6; i++) {
                    float q = part(i * 0.22f, i * 0.22f + 1.3f);
                    float a = i * 2.4f + turn + q * 2.6f, r = 2.3f * (1 - q * q);
                    if (q > 0 && q < 1) orb(Mth.cos(a) * r, Mth.sin(a) * r * 0.75f, 0.24f, Math.min(1, q * 4));
                }
                float full = part(0.9f, 2.4f);
                arc(0, 0, 0.75f, 0.75f, -Mth.HALF_PI, -Mth.HALF_PI + Mth.TWO_PI * full, 1 - part(2.7f, 3.1f));
                glow(0, 0, 0.8f, 0.3f + 0.7f * after(2.4f, 3));
            }
            case "feather_falling" -> {
                // Sways down and settles without a sound.
                float q = part(0, 2.7f);
                float sway = Mth.sin(q * 9);
                float a = Mth.sin(q * Mth.PI);
                float fx = sway * 0.8f * (1 - q * 0.6f), fy = -1.7f + q * 2.7f - 0.25f * Math.abs(sway);
                float lean = -0.2f + 0.5f * Mth.cos(q * 9) * (1 - q);
                path(FEATHER, 0, 1, a, fx, fy, 0.95f, lean, 1.3f);
                for (int i = 0; i < 6; i++) {
                    float[] at = along(FEATHER, 0.28f + i * 0.13f, 0.95f);
                    float c = Mth.cos(lean), s = Mth.sin(lean), long_ = 0.42f - 0.04f * i;
                    float bx = fx + at[0] * c - at[1] * s, by = fy + at[0] * s + at[1] * c;
                    line(bx, by, bx + long_ * (0.35f * c + s), by + long_ * (0.35f * s - c), 0.7f * a, 0);
                    line(bx, by, bx + long_ * (0.8f * c - 0.6f * s), by + long_ * (0.8f * s + 0.6f * c), 0.7f * a, 0);
                }
                float rest = part(2.3f, 3.1f);
                if (rest > 0 && rest < 1) ring(0, 1.15f, 0.4f + rest * 1.2f, 0.1f + rest * 0.25f, (1 - rest) * 0.6f);
            }
            case "respiration" -> {
                for (int i = 0; i < 6; i++) {
                    float q = Mth.frac(t / 2.4f + i / 6f + Effects.rnd(i, 3) * 0.1f);
                    float r = 0.16f + 0.24f * Effects.rnd(i, 4) + q * 0.08f;
                    float bx = (Effects.rnd(i, 5) - 0.5f) * 1.9f + Mth.sin(q * 9 + i) * 0.18f, by = 1.5f - q * 3;
                    if (q > 0.88f) {
                        // Pops.
                        ring(bx, by, r * (1 + (q - 0.88f) * 6), r * (1 + (q - 0.88f) * 6), (1 - q) * 6);
                    } else {
                        ring(bx, by, r, r, Math.min(1, q * 6));
                        dot(bx - r * 0.35f, by - r * 0.4f, 0.6f * Math.min(1, q * 6));
                    }
                }
            }
            case "aqua_affinity" -> {
                // A drop falls in, and the water answers.
                float fall = part(0, 0.55f);
                if (fall < 1) {
                    line(0, -1.9f + fall * fall * 2.1f, 0, -1.4f + fall * fall * 2.2f, 0, 1);
                    dot(0, -1.4f + fall * fall * 2.2f, 1);
                }
                ripples(0, 0.8f, 0.55f, 3);
                for (int i = 0; i < 4; i++) {
                    float q = part(0.55f, 1.2f);
                    if (q > 0 && q < 1) dot((i - 1.5f) * 0.5f * q * 1.6f, 0.8f - 4 * q * (1 - q) * (0.8f + 0.3f * (i % 2)), 1 - q);
                }
            }
            case "depth_strider" -> {
                // Something swift passes through the water and leaves a wake.
                float head = -2.2f + 4.4f * part(0, 1.5f);
                float a = 1 - part(1.4f, 2.4f);
                for (int side = -1; side <= 1; side += 2) {
                    for (int i = 0; i < 3; i++) {
                        float back = 0.5f + i * 0.7f + part(1.5f, 2.5f);
                        line(head - back, side * (0.18f + back * 0.42f), head - i * 0.45f, side * i * 0.1f, 0, a * (1 - i * 0.25f));
                    }
                }
                orb(head, 0, 0.3f, a);
            }
            case "frost_walker" -> {
                // A crystal of ice grows arm by arm.
                float grow = ease(part(0, 1.3f)), a = 1 - part(2.5f, 3.1f);
                for (int i = 0; i < 6; i++) {
                    float d = i * Mth.TWO_PI / 6 + 0.26f;
                    float c = Mth.cos(d), s = Mth.sin(d);
                    line(0, 0, c * 1.2f * grow, s * 1.2f * grow, a, a * 0.7f);
                    for (int j = 1; j <= 2; j++) {
                        float at = 0.38f * j + 0.05f, twig = 0.38f * Mth.clamp((grow - at * 0.7f) * 3, 0, 1);
                        for (int side = -1; side <= 1; side += 2) {
                            line(c * at, s * at, c * at + Mth.cos(d + side * 0.95f) * twig, s * at + Mth.sin(d + side * 0.95f) * twig, a * 0.9f, 0.2f * a);
                        }
                    }
                }
                glow(0, 0, 0.9f, a * (0.25f + 0.5f * after(1.3f, 3)));
            }
            case "soul_speed" -> {
                // Souls that rush past, trailing blue fire.
                for (int i = 0; i < 3; i++) {
                    float q = part(i * 0.45f, i * 0.45f + 1.5f);
                    if (q <= 0 || q >= 1) continue;
                    float a = Mth.sin(q * Mth.PI), sx = -2 + q * 4, sy = (i - 1) * 0.6f + Mth.sin(q * 7 + i * 2) * 0.35f;
                    for (int j = 1; j < 8; j++) {
                        float back = q - j * 0.025f;
                        glow(-2 + back * 4, (i - 1) * 0.6f + Mth.sin(back * 7 + i * 2) * 0.35f, 0.55f - j * 0.05f, a * (0.85f - j * 0.09f));
                    }
                    orb(sx, sy, 0.3f, a);
                }
            }
            case "swift_sneak" -> {
                // Quiet steps, one after the other.
                for (int i = 0; i < 4; i++) {
                    float since = p - i * 0.55f;
                    if (since < 0) continue;
                    float a = Math.max(0, 1 - since / 1.5f), sx = -1.5f + i, sy = i % 2 == 0 ? 0.3f : -0.3f;
                    glow(sx, sy, 0.4f, a);
                    ring(sx, sy, 0.25f, 0.13f, a);
                    ring(sx, sy, 0.25f + since * 0.5f, 0.13f + since * 0.28f, a * a * 0.6f);
                }
            }
            case "sharpness" -> {
                slash(0.1f, -0.75f, 1.45f);
                slash(0.45f, 0.75f, 1.45f);
            }
            case "sweeping_edge" -> {
                // One wide swing.
                float q = ease(part(0.15f, 0.6f)), a = 1 - part(0.6f, 1.5f);
                for (int i = 0; i < 4; i++) {
                    arc(0, -1.1f, 1.9f - i * 0.17f, 2 - i * 0.17f, Mth.PI - 0.3f - q * 2.55f, Mth.PI - 0.3f - Math.max(0, q * 2.55f - 2.3f), q <= 0 ? 0 : a * (1 - i * 0.24f));
                }
                float blade = Mth.PI - 0.3f - q * 2.55f;
                if (q > 0 && q < 1) dot(Mth.cos(blade) * 1.9f, -1.1f + Mth.sin(blade) * 2, 1);
            }
            case "smite" -> {
                // Holy light from above.
                float on = part(0.1f, 0.4f) * (1 - part(1.6f, 2.5f));
                float wide = 0.45f + 0.12f * Mth.sin(t * 5);
                beam(0, -2.6f, 1, wide, on);
                ring(0, 1, 0.75f, 0.2f, on);
                ring(0, -1.2f, 0.5f, 0.13f, on);
                glow(0, 1, 1, on * 0.8f);
                for (int i = 0; i < 5; i++) {
                    float q = Mth.frac(t * 0.7f + i / 5f);
                    dot((Effects.rnd(i, 9) - 0.5f) * 1.2f, 1 - q * 2.2f, on * Mth.sin(q * Mth.PI));
                }
            }
            case "bane_of_arthropods" -> {
                // Something with too many legs, until it is struck.
                float struck = after(2, 5), a = p < 2 ? Math.min(1, p * 4) : Math.max(0, 1 - (p - 2) * 3);
                float walk = Math.min(p, 2);
                float step = walk * 14, bx = -1 + walk * 0.6f, by = 0.15f * Mth.sin(walk * 5);
                orb(bx, by, 0.36f, a);
                orb(bx + 0.42f, by, 0.22f, a);
                for (int i = 0; i < 4; i++) {
                    for (int side = -1; side <= 1; side += 2) {
                        float lift = 0.12f * Mth.sin(step + i * 1.6f + side);
                        float kx = bx + (i - 1.3f) * 0.3f, ky = by + side * 0.45f;
                        line(bx + (i - 1.5f) * 0.12f, by, kx + lift, ky, a, a);
                        line(kx + lift, ky, kx + lift + (i - 1.5f) * 0.12f, by + side * 0.8f, a, a * 0.4f);
                    }
                }
                burst(8, 2, 1.6f, bx, by);
                glow(bx, by, 1.2f, struck);
            }
            case "knockback", "punch" -> {
                // A blow, and everything is pushed that way.
                glow(-1.1f, 0, 0.8f, after(0.2f, 5));
                for (int i = 0; i < 4; i++) {
                    float q = part(0.2f + i * 0.09f, 1.2f + i * 0.09f);
                    if (q <= 0 || q >= 1) continue;
                    float e = ease(q);
                    arc(-1.5f + e * 2.8f, 0, 0.3f + e * 0.35f, 0.5f + e * 0.75f, -1.1f, 1.1f, (1 - q) * (1 - i * 0.17f));
                }
                float shove = ease(part(0.2f, 1));
                orb(-0.5f + shove * 2, -0.35f * Mth.sin(shove * Mth.PI), 0.26f, Math.min(1, p * 5) * (1 - part(1.1f, 1.7f)));
            }
            case "fire_aspect" -> fire(1);
            case "flame" -> {
                // An arrow that burns as it flies.
                float q = part(0.1f, 1.2f), ax = -2.4f + q * 4.8f, ay = -0.9f * Mth.sin(q * Mth.PI) + 0.5f;
                float dy = -0.55f * Mth.cos(q * Mth.PI);
                if (q > 0 && q < 1) {
                    for (int i = 0; i < 9; i++) {
                        float back = Math.max(0, q - i * 0.03f);
                        glow(-2.4f + back * 4.8f, -0.9f * Mth.sin(back * Mth.PI) + 0.5f - i * 0.05f, 0.5f - i * 0.035f, 0.85f - i * 0.09f);
                    }
                    arrow(ax, ay, 1, dy, 1.1f, 1);
                }
                for (int i = 0; i < 8; i++) {
                    float born = 0.2f + i * 0.12f, since = p - born, at = (born - 0.1f) / 1.1f;
                    if (since > 0 && since < 1.1f) dot(-2.4f + at * 4.8f, 0.5f - 0.9f * Mth.sin(at * Mth.PI) - since * 0.7f + 0.1f * Mth.sin(since * 9 + i), 1 - since / 1.1f);
                }
            }
            case "looting" -> {
                // Spoils spill out and tumble down.
                glow(0, 0.2f, 0.9f, after(0.15f, 4));
                for (int i = 0; i < 6; i++) {
                    float since = p - 0.15f - i * 0.11f;
                    if (since <= 0 || since > 1.7f) continue;
                    float kick = 2.3f + 1.7f * Effects.rnd(i + turn * 7, 61);
                    float cx = (i - 2.5f) * 0.5f * Math.min(1.3f, since * (0.9f + 0.7f * Effects.rnd(i + turn * 7, 62))), cy = 0.2f - since * kick + since * since * 3;
                    cy = Math.min(cy, 1.05f);
                    float a = 1 - Mth.clamp((since - 1.2f) / 0.5f, 0, 1);
                    coin(cx, cy, 0.24f, since * 7 + i * 1.3f, a);
                }
            }
            case "fortune" -> {
                // One becomes two becomes four.
                float a = Math.min(1, p * 4) * (1 - part(2.5f, 3.1f));
                float two = ease(part(0.5f, 0.9f)), four = ease(part(1.2f, 1.6f));
                for (int i = 0; i < 4; i++) {
                    if (i % 2 == 1 && four <= 0 || i >= 2 && two <= 0) continue;
                    float gx = (i < 2 ? -1 : 1) * 0.85f * two + (i % 2 == 0 ? -1 : 1) * 0.42f * four;
                    float gy = (i % 2 == 0 ? -0.35f : 0.35f) * four;
                    float scale = 0.7f - 0.16f * two - 0.1f * four;
                    path(GEM, 0, 1, a, gx, gy, scale, 0, 1.2f);
                    line(gx - 0.7f * scale, gy - 0.25f * scale, gx + 0.7f * scale, gy - 0.25f * scale, a * 0.7f, a * 0.7f);
                    glow(gx, gy, scale, a * 0.5f + 0.4f * after(i % 2 == 0 ? 0.5f : 1.2f, 4));
                }
            }
            case "luck_of_the_sea" -> {
                // A fish leaps, and it glitters.
                float q = part(0.15f, 1.35f);
                if (q > 0 && q < 1) fish(-1.4f + q * 2.8f, 0.9f - 2.1f * Mth.sin(q * Mth.PI), -1.15f * Mth.cos(q * Mth.PI), Mth.sin(q * Mth.PI) * 0.4f + 0.6f);
                ripples(-1.4f, 0.95f, 0.15f, 2);
                ripples(1.4f, 0.95f, 1.35f, 2);
                for (int i = 0; i < 5; i++) star(-1.1f + i * 0.55f, -1.2f + 0.6f * Math.abs(i - 2) * 0.5f, 0.3f, bell(0.4f + i * 0.2f, 1.3f + i * 0.2f));
            }
            case "lure" -> {
                // Lights circle closer to the float until it dips.
                float dip = p < 2.1f ? 0 : 0.6f * Mth.sin(Math.min(1, (p - 2.1f) / 0.7f) * Mth.PI);
                float fy = 0.2f + 0.08f * Mth.sin(t * 3) + dip;
                line(0, fy, 0.9f, -1.9f, 0.6f, 0);
                orb(0, fy, 0.24f, 1);
                ring(0, 0.45f, 0.55f + 0.12f * Mth.sin(t * 3), 0.16f, 0.5f);
                ripples(0, 0.45f, 2.1f, 2);
                for (int i = 0; i < 3; i++) {
                    float q = part(0, 2.1f), a = i * 2.1f + p * 1.7f, r = 2 - q * 1.7f;
                    fish(Mth.cos(a) * r, 0.7f + Mth.sin(a) * r * 0.35f, a + Mth.HALF_PI, 0.45f * bell(0, 2.25f));
                }
            }
            case "efficiency" -> {
                // Blow after blow, faster than you can follow.
                for (int i = 0; i < 6; i++) {
                    float at = 0.1f + i * 0.3f, q = part(at, at + 0.14f), a = p < at ? 0 : Math.max(0, 1 - (p - at) / 0.4f);
                    if (a <= 0) continue;
                    arc(-1, 0.6f, 1.55f, 1.55f, -1.75f, -1.75f + 1.6f * q, a);
                    arc(-1, 0.6f, 1.3f, 1.3f, -1.75f, -1.75f + 1.6f * q, a * 0.5f);
                    float since = p - at - 0.14f;
                    for (int j = 0; j < 3 && since > 0; j++) {
                        float d = -2.4f + j * 0.75f + Effects.rnd(i * 7 + j, turn);
                        dot(0.55f + Mth.cos(d) * since * 2.6f, 0.45f + Mth.sin(d) * since * 2.4f + since * since * 3, 1 - since / 0.4f);
                    }
                    glow(0.55f, 0.45f, 0.55f, since < 0 ? 0 : a);
                }
            }
            case "silk_touch" -> {
                // Lifted out whole, without a scratch.
                float up = Mth.sin(part(0.1f, 2.6f) * Mth.PI), a = 0.55f + 0.45f * up;
                cube(0, 0.35f - 0.6f * up, 0.72f, a);
                ring(0, 1.25f, 0.8f - 0.2f * up, 0.22f, 0.5f * a);
                for (int i = 0; i < 4; i++) line((i - 1.5f) * 0.4f, 1.2f, (i - 1.5f) * 0.4f, 1.2f - 0.6f * up, 0.45f * up, 0);
            }
            case "power" -> shot(1.5f, 1);
            case "quick_charge" -> {
                // Drawn again before the last one landed.
                float third = LENGTH / 3, since = p % third;
                draw(since / (third * 0.55f), since > third * 0.55f ? 1 - (since - third * 0.55f) / (third * 0.45f) : 1);
                float fly = (since - third * 0.55f) / (third * 0.45f);
                if (fly > 0) arrow(0.2f + fly * 2.4f, 0, 1, 0, 0.9f, 1 - fly);
            }
            case "multishot" -> shot(1.1f, 3);
            case "piercing" -> {
                // Straight through all of them.
                float q = part(0.3f, 0.8f), ax = -2.4f + q * 4.8f;
                for (int i = 0; i < 3; i++) {
                    float rx = -0.95f + i * 0.95f, since = ax - rx;
                    float a = Math.min(1, p * 4) * (1 - part(1.7f, 2.5f)), kick = since > 0 ? Math.max(0, 1 - since) : 0;
                    ring(rx, 0, 0.2f + kick * 0.12f, 0.75f + kick * 0.25f, a * (0.6f + 0.4f * kick));
                }
                if (q > 0 && q < 1) arrow(ax, 0, 1, 0, 1.6f, 1);
                float trail = after(0.8f, 2.5f);
                line(-1.6f, 0, 1.6f, 0, trail * 0.4f, trail);
            }
            case "infinity" -> {
                path(LOOP, 0, 1, 0.4f, 0, 0, 1, 0, 1.2f);
                float at = Mth.frac(t * 0.4f);
                for (int i = 0; i < 9; i++) {
                    float[] point = along(LOOP, Mth.positiveModulo(at - i * 0.02f, 1), 1);
                    glow(point[0], point[1], 0.4f - i * 0.03f, 0.9f - i * 0.09f);
                }
                float[] head = along(LOOP, at, 1);
                dot(head[0], head[1], 1);
            }
            case "loyalty" -> {
                // Thrown far away, and it always comes back.
                float q = part(0.1f, 1.9f);
                if (q > 0 && q < 1) {
                    for (int i = 0; i < 12; i++) {
                        float b = Math.max(0, q - i * 0.018f) * Mth.TWO_PI;
                        glow(1 - 2.1f * Mth.square(Mth.sin(b / 2)) - 0.1f, 0.8f * Mth.sin(b), 0.36f - i * 0.022f, 0.9f - i * 0.075f);
                    }
                    float b = q * Mth.TWO_PI;
                    dot(0.9f - 2.1f * Mth.square(Mth.sin(b / 2)), 0.8f * Mth.sin(b), 1);
                }
                ring(0.9f, 0, 0.3f, 0.3f, 0.5f);
                float back = part(1.9f, 2.7f);
                if (back > 0 && back < 1) ring(0.9f, 0, 0.3f + back * 0.9f, 0.3f + back * 0.9f, 1 - back);
                glow(0.9f, 0, 0.7f, 0.2f + after(1.9f, 4));
            }
            case "impaling" -> {
                // Three points out of the deep.
                float out = ease(part(0.2f, 0.4f)) * (1 - ease(part(1.3f, 2)));
                for (int i = -1; i <= 1; i++) {
                    float peak = i == 0 ? 2.3f : 1.7f;
                    spike(i * 0.55f, 1.2f, i * 0.55f, 1.2f - peak * out, 0.2f, Math.min(1, out * 2));
                }
                ripples(0, 1.2f, 0.25f, 2);
                burst(7, 0.35f, 1.3f, 0, 0.4f);
            }
            case "riptide" -> {
                // A whirl of water that tightens and lets go.
                for (int arm = 0; arm < 3; arm++) {
                    float last = 0, ly = 0;
                    for (int i = 0; i <= 18; i++) {
                        float q = i / 18f, a = arm * Mth.TWO_PI / 3 - t * 3.6f + q * 3.4f, r = 0.15f + q * 1.3f * (1 + 0.18f * Mth.sin(t * 2));
                        float px = Mth.cos(a) * r, py = Mth.sin(a) * r * 0.8f;
                        if (i > 0) line(last, ly, px, py, (1 - q) * 0.9f + 0.1f, (1 - q) * 0.9f);
                        last = px;
                        ly = py;
                    }
                }
                glow(0, 0, 0.8f, 0.6f);
            }
            case "channeling" -> {
                // Called down from the sky.
                bolt(0.3f, 1);
                bolt(0.55f, 0.8f);
                ripples(0, 1, 0.3f, 2);
                glow(0, 1, 1.4f, Math.max(after(0.3f, 5), after(0.55f, 5)));
                burst(6, 0.35f, 1.2f, 0, 0.9f);
            }
            case "density" -> {
                // The heavier it is, the harder it lands.
                float q = part(0.1f, 0.55f), fy = -2.2f + q * q * 2.7f;
                float a = Math.min(1, q * 3) * (1 - part(1.9f, 2.6f)), squash = after(0.55f, 9) * 0.2f;
                cube(0, fy + squash * 0.4f, 0.62f + squash * 0.3f, a);
                if (q > 0 && q < 1) for (int i = -1; i <= 1; i++) line(i * 0.4f, fy - 1.6f, i * 0.4f, fy - 0.6f, 0, 0.6f);
                ripples(0, 1.15f, 0.55f, 3);
                for (int i = 0; i < 8; i++) {
                    float s = part(0.55f, 1.2f);
                    if (s > 0 && s < 1) dot((i < 4 ? -1 : 1) * (0.5f + ease(s) * (0.6f + i % 4 * 0.35f)), 1.15f - Mth.sin(s * Mth.PI) * 0.25f * (1 + i % 3), 1 - s);
                }
            }
            case "breach" -> {
                // Armor holds, cracks, and falls apart.
                float crack = part(0.5f, 0.75f), apart = ease(part(0.95f, 1.9f)), a = Math.min(1, p * 4) * (1 - part(1.4f, 2.2f));
                for (int side = -1; side <= 1; side += 2) {
                    float from = side > 0 ? 0 : 0.5f;
                    path(SHIELD, from, from + 0.5f, a, side * apart * 0.6f, apart * 0.35f, 1, side * apart * 0.35f, 1.4f);
                    if (crack > 0) path(SPLIT, 0, crack, a, side * apart * 0.6f, apart * 0.35f, 1, side * apart * 0.35f, 1.2f);
                }
                glow(0, 0, 1.2f, 0.25f * a + after(0.5f, 6));
                burst(8, 0.9f, 1.4f, 0, 0);
            }
            case "wind_burst" -> {
                // The ground lets go and air rushes up.
                for (int i = 0; i < 5; i++) {
                    float q = part(0.15f + i * 0.16f, 1.35f + i * 0.16f);
                    if (q <= 0 || q >= 1) continue;
                    float r = 0.35f + ease(q) * 1.1f, turnBy = t * 6 + i * 1.7f;
                    arc(0, 1.2f - ease(q) * 2.6f, r, r * 0.3f, turnBy, turnBy + 4.2f, Mth.sin(q * Mth.PI));
                }
                glow(0, 1.1f, 1, after(0.15f, 4));
                float up = ease(part(0.25f, 1.1f));
                if (up > 0) dot(0, 1 - up * 2.5f, 1 - part(0.9f, 1.4f));
            }
            case "lunge" -> {
                // One long thrust.
                float q = ease(part(0.35f, 0.6f)), back = part(0, 0.35f) * (1 - q), a = Math.min(1, p * 5) * (1 - part(0.9f, 1.7f));
                float head = -0.9f - back * 0.4f + q * 2.6f;
                line(head - 2.1f, 0, head, 0, 0.1f * a, a);
                spike(head - 0.1f, 0, head + 0.55f, 0, 0.2f, a);
                for (int i = -2; i <= 2; i++) if (i != 0) line(head - 1.7f - Math.abs(i) * 0.3f, i * 0.3f, head - 0.3f - Math.abs(i) * 0.35f, i * 0.3f, 0, a * q * 0.6f);
                float pop = part(0.6f, 1.1f);
                if (pop > 0 && pop < 1) ring(head + 0.5f, 0, pop * 0.3f, pop, 1 - pop);
            }
            case "binding_curse" -> {
                // Chains that pull tight and do not let go.
                float tight = ease(part(0.2f, 0.6f)) * (1 - part(2.6f, 3.1f)), shake = after(0.6f, 5) * 0.1f * Mth.sin(p * 50);
                for (int line = -1; line <= 1; line += 2) {
                    for (int i = -3; i <= 3; i++) {
                        float lx = i * 0.48f, sag = (1 - tight) * (0.5f - lx * lx * 0.2f);
                        float ly = line * lx * 0.45f + sag + shake;
                        if (i % 2 == 0) ring(lx, ly, 0.33f, 0.19f, 0.95f);
                        else line(lx - 0.27f, ly - line * 0.12f, lx + 0.27f, ly + line * 0.12f, 1, 1);
                    }
                }
                glow(0, shake, 0.9f, 0.3f + 0.6f * after(0.6f, 3));
            }
            case "vanishing_curse" -> {
                // It was here a moment ago.
                float gone = part(0.9f, 2), a = Math.min(1, p * 2.5f);
                for (int i = 0; i < 26; i++) {
                    float d = i * 2.4f, r = 0.85f * Mth.sqrt((i + 0.5f) / 26);
                    float leave = Mth.clamp(gone * 2 - Effects.rnd(i, 21), 0, 1);
                    dot(Mth.cos(d) * r + leave * (0.6f + Effects.rnd(i, 22)), Mth.sin(d) * r - leave * (0.5f + Effects.rnd(i, 23)), a * (1 - leave));
                }
                ring(0, 0, 0.95f, 0.95f, a * (1 - gone) * 0.8f);
                glow(0, 0, 1, a * (1 - gone) * 0.6f);
            }
            default -> {
                // A rune circle for enchantments this mod does not know.
                float spin = t * 0.7f;
                ring(0, 0, 1.05f, 1.05f, 0.7f);
                for (int i = 0; i < 3; i++) {
                    float a = spin + i * Mth.TWO_PI / 3, b = a + Mth.TWO_PI / 3;
                    line(Mth.cos(a), Mth.sin(a), Mth.cos(b), Mth.sin(b), 0.8f, 0.8f);
                    line(Mth.cos(-a), Mth.sin(-a), Mth.cos(-b), Mth.sin(-b), 0.5f, 0.5f);
                }
                star(0, 0, 0.6f, 0.5f + 0.5f * Mth.sin(t * 3));
            }
        }
    }

    // Always there, and flaring up where the hits land.
    private void shield(int hits) {
        float flare = 0;
        for (int i = 0; i < hits; i++) flare = Math.max(flare, after(0.4f + i * 0.75f, 4));
        path(SHIELD, 0, 1, 0.6f + 0.4f * flare, 0, 0, 1 + 0.06f * flare, 0, 1.4f + flare);
        path(SHIELD, 0, 1, 0.25f + 0.3f * flare, 0, 0, 0.7f, 0, 1.2f);
        glow(0, 0, 1.25f, 0.4f + 0.5f * flare);
        for (int i = 0; i < hits; i++) {
            float out = part(0.4f + i * 0.75f, 1 + i * 0.75f);
            if (out > 0 && out < 1) arc(-0.9f, hits == 1 ? 0 : (i - 1) * 0.5f, out * 0.9f, out * 0.9f, Mth.HALF_PI, Mth.PI * 1.5f, 1 - out);
        }
    }

    // Something that flies at the shield and glances off.
    private void threat(int i, int shade) {
        float hit = 0.4f + i * 0.75f, ay = (i - 1) * 0.5f, to = part(hit - 0.35f, hit), off = part(hit, hit + 0.6f);
        if (to > 0 && off <= 0) {
            float ax = -3 + 2 * to;
            stroke(ax - 0.9f, ay - 0.2f * (1 - to), ax, ay, 1.6f, shade, 0, to);
            glow(ax, ay, 0.35f, to, shade);
        } else if (off > 0 && off < 1) {
            for (int j = -1; j <= 1; j++) {
                float d = Mth.PI + j * 0.75f + (i - 1) * 0.3f, r = ease(off) * (1 + 0.3f * j);
                stroke(-0.95f + Mth.cos(d) * r * 0.6f, ay + Mth.sin(d) * r * 0.6f, -0.95f + Mth.cos(d) * r, ay + Mth.sin(d) * r, 1.2f, shade, 0, 1 - off);
            }
        }
    }

    private void slash(float at, float slope, float reach) {
        float q = ease(part(at, at + 0.16f)), a = 1 - part(at + 0.3f, at + 1.3f);
        if (q <= 0 || a <= 0) return;
        float s = Math.signum(slope), from = Math.max(0, part(at + 0.25f, at + 1.3f));
        // Thin at the ends and widest in the middle, like the trace of a blade.
        for (int i = 0; i < 12; i++) {
            float u = i / 12f, v = (i + 1) / 12f;
            if (u > q || v < from) continue;
            float mid = Mth.sin((u + v) / 2 * Mth.PI);
            float bow0 = 0.3f * Mth.sin(u * Mth.PI), bow1 = 0.3f * Mth.sin(v * Mth.PI);
            stroke(-reach + 2 * reach * u, s * (reach * 0.75f * (1 - 2 * u)) - bow0, -reach + 2 * reach * v, s * (reach * 0.75f * (1 - 2 * v)) - bow1,
                    0.8f + 2.4f * mid * (0.4f + 0.6f * a), Painter.mix(color, 0xFFFFFF, 0.5f), a * mid, a * mid);
        }
        star(0, -0.3f, 0.9f, after(at + 0.12f, 6));
    }

    // Tongues of fire, each a stack of glows that gets smaller towards the top.
    private void fire(float strength) {
        for (int i = 0; i < 5; i++) {
            float tall = (i == 2 ? 2.1f : i % 2 == 1 ? 1.6f : 1) * (0.8f + 0.2f * Mth.sin(t * (5 + i) + i * 2) + 0.12f * Mth.sin(t * 11 + i));
            for (int j = 0; j < 9; j++) {
                float q = j / 9f, sway = q * q * 0.35f * Mth.sin(t * 4 + i * 1.3f - q * 3);
                float r = (0.5f - Math.abs(i - 2) * 0.06f) * (1 - q * 0.85f);
                glow((i - 2) * 0.42f + sway, 1.1f - q * tall, r, strength * (0.5f - 0.2f * q), Painter.mix(color, tip, Math.max(0, 0.75f - q * 1.1f - Math.abs(i - 2) * 0.15f)));
            }
        }
        for (int i = 0; i < 5; i++) {
            float q = Mth.frac(t * 0.65f + i * 0.2f);
            dot((Effects.rnd(i, 31) - 0.5f) * 1.6f + 0.2f * Mth.sin(q * 9 + i), 0.6f - q * 2.3f, strength * Mth.sin(q * Mth.PI));
        }
    }

    // A bow that is drawn and lets go.
    private void shot(float loose, int arrows) {
        float a = Math.min(1, p * 4) * (1 - part(loose + 0.7f, loose + 1.3f));
        draw(p < loose ? ease(p / loose) : 0, a);
        float strain = p < loose ? p / loose : 0;
        glow(-0.35f - strain * 0.7f, 0, 0.7f, strain * strain);
        float fly = part(loose, loose + 0.45f);
        for (int i = 0; i < arrows; i++) {
            float d = arrows == 1 ? 0 : (i - 1) * 0.42f;
            float reach = fly > 0 ? 0.5f + fly * 2.6f : 0.55f - strain * 0.75f;
            float seen = fly > 0 ? 1 - fly : a * (arrows == 1 || i == 1 ? 1 : strain);
            if (seen > 0) arrow(reach * Mth.cos(d), reach * Mth.sin(d), Mth.cos(d), Mth.sin(d), arrows == 1 ? 1.4f : 1, seen);
        }
        if (fly > 0 && fly < 1) arc(0.4f + fly, 0, 0.3f + fly * 0.3f, 0.5f + fly * 0.7f, -1.1f, 1.1f, (1 - fly) * 0.7f);
    }

    private void draw(float pull, float a) {
        pull = Mth.clamp(pull, 0, 1);
        path(BOW, 0, 1, a, -0.1f * pull, 0, 1, 0, 1.5f);
        float hum = p % 0.1f > 0.05f ? 0.03f : 0;
        float string = -0.35f - 0.7f * pull + hum;
        line(-0.35f - 0.1f * pull, -1.1f, string, 0, a * 0.7f, a);
        line(string, 0, -0.35f - 0.1f * pull, 1.1f, a, a * 0.7f);
    }

    private void bolt(float at, float strength) {
        float a = p < at ? 0 : Math.max(0, 1 - (p - at) / 0.45f) * strength;
        if (a <= 0) return;
        int seed = turn * 7 + (int) (at * 20) + (int) ((p - at) * 16);
        float lx = 0.3f, ly = -2.6f;
        for (int i = 1; i <= 7; i++) {
            float nx = i == 7 ? 0 : (Effects.rnd(seed + i, 41) - 0.5f) * 1.1f, ny = -2.6f + i * 3.6f / 7;
            stroke(lx, ly, nx, ny, 3.4f, color, a * 0.6f, a * 0.6f);
            stroke(lx, ly, nx, ny, 1.4f, 0xFFFFFF, a, a);
            if (i == 3 || i == 5) line(nx, ny, nx + (i == 3 ? 0.8f : -0.7f), ny + 0.6f, a, 0);
            lx = nx;
            ly = ny;
        }
    }

    private void beam(float cx, float from, float to, float wide, float a) {
        int core = argb(tip, a * 0.55f), top = argb(tip, a * 0.15f), none = argb(color, 0);
        for (int side = -1; side <= 1; side += 2) {
            quad(cx, from, top, cx, to, core, cx + side * wide * 1.5f, to, none, cx + side * wide * 0.8f, from, none);
        }
    }

    private void ripples(float cx, float cy, float at, int count) {
        for (int i = 0; i < count; i++) {
            float q = part(at + i * 0.22f, at + 1.3f + i * 0.22f);
            if (q > 0 && q < 1) ring(cx, cy, 0.2f + ease(q) * 1.4f, 0.06f + ease(q) * 0.42f, (1 - q) * (1 - i * 0.2f));
        }
    }

    private void burst(int count, float at, float reach, float cx, float cy) {
        float q = part(at, at + 0.75f);
        if (q <= 0 || q >= 1) return;
        for (int i = 0; i < count; i++) {
            float d = (i + Effects.rnd(i + turn * 13, 51)) * Mth.TWO_PI / count, r = ease(q) * reach * (0.6f + 0.4f * Effects.rnd(i + turn * 13, 52));
            dot(cx + Mth.cos(d) * r, cy + Mth.sin(d) * r + q * q * 0.5f, 1 - q);
        }
    }

    private void cube(float cx, float cy, float r, float a) {
        float half = r * 0.5f, side = r * 0.95f;
        float[] top = {cx, cy - r - half * 0.1f, cx + side, cy - half, cx, cy, cx - side, cy - half};
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            line(top[i * 2], top[i * 2 + 1], top[j * 2], top[j * 2 + 1], a, a);
        }
        line(cx - side, cy - half, cx - side, cy + half, a, a);
        line(cx + side, cy - half, cx + side, cy + half, a, a);
        line(cx, cy, cx, cy + r, a, a);
        line(cx - side, cy + half, cx, cy + r, a, a);
        line(cx, cy + r, cx + side, cy + half, a, a);
        glow(cx, cy, r * 1.3f, a * 0.45f);
    }

    private void fish(float cx, float cy, float turned, float a) {
        float c = Mth.cos(turned), s = Mth.sin(turned);
        float[] body = {0.6f, 0, 0.2f, -0.24f, -0.25f, -0.12f, -0.65f, 0.25f, -0.6f, -0.25f, -0.25f, 0.12f, 0.2f, 0.24f, 0.6f, 0};
        path(body, 0, 1, a, cx, cy, 1, turned, 1.3f);
        glow(cx + 0.1f * c, cy + 0.1f * s, 0.45f, a * 0.7f);
    }

    private void coin(float cx, float cy, float r, float spin, float a) {
        float wide = r * (0.25f + 0.75f * Math.abs(Mth.cos(spin)));
        ring(cx, cy, wide, r, a);
        glow(cx, cy, r * 1.6f, a * 0.8f);
        if (Mth.cos(spin) > 0.85f) star(cx, cy, r * 1.8f, a * 0.8f);
    }

    private void star(float cx, float cy, float r, float a) {
        if (a <= 0.02f) return;
        for (int i = 0; i < 4; i++) {
            float d = i * Mth.HALF_PI;
            stroke(cx, cy, cx + Mth.cos(d) * r, cy + Mth.sin(d) * r, 1.2f, tip, a, 0);
        }
    }

    private void arrow(float hx, float hy, float dx, float dy, float length, float a) {
        float n = Mth.sqrt(dx * dx + dy * dy);
        dx /= n;
        dy /= n;
        line(hx - dx * length, hy - dy * length, hx, hy, 0.15f * a, a);
        for (int side = -1; side <= 1; side += 2) line(hx, hy, hx - dx * 0.32f - dy * side * 0.24f, hy - dy * 0.32f + dx * side * 0.24f, a, a * 0.7f);
        glow(hx, hy, 0.4f, a * 0.6f);
    }

    private void spike(float x0, float y0, float x1, float y1, float wide, float a) {
        float dx = x1 - x0, dy = y1 - y0, n = Mth.sqrt(dx * dx + dy * dy);
        if (n < 0.02f) return;
        float nx = -dy / n * wide, ny = dx / n * wide;
        int base = argb(color, a * 0.75f), end = argb(tip, a), dark = argb(color, a * 0.25f);
        quad(x0, y0, base, x0 + nx, y0 + ny, dark, x1, y1, end, x1, y1, end);
        quad(x0, y0, base, x0 - nx, y0 - ny, dark, x1, y1, end, x1, y1, end);
    }

    private void orb(float cx, float cy, float r, float a) {
        glow(cx, cy, r * 2.1f, a * 0.6f);
        glow(cx, cy, r, a, Painter.mix(tip, 0xFFFFFF, 0.3f));
    }

    private void ring(float cx, float cy, float rx, float ry, float a) {
        arc(cx, cy, rx, ry, 0, Mth.TWO_PI, a);
    }

    private void arc(float cx, float cy, float rx, float ry, float from, float to, float a) {
        if (a <= 0.02f || from == to) return;
        int parts = Math.clamp((int) (Math.max(rx, ry) * size * Math.abs(to - from) / 3), 4, 28);
        boolean closed = Math.abs(to - from) > 6.2f;
        for (int i = 0; i < parts; i++) {
            float u = i / (float) parts, v = (i + 1) / (float) parts;
            float d0 = Mth.lerp(u, from, to), d1 = Mth.lerp(v, from, to);
            line(cx + Mth.cos(d0) * rx, cy + Mth.sin(d0) * ry, cx + Mth.cos(d1) * rx, cy + Mth.sin(d1) * ry,
                    closed ? a : a * soft(u), closed ? a : a * soft(v));
        }
    }

    private static float soft(float u) {
        return Math.min(1, 5 * Math.min(u, 1 - u));
    }

    // The part of an outline between two shares of its length.
    private void path(float[] points, float from, float to, float a, float ox, float oy, float scale, float turned, float thick) {
        if (a <= 0.02f || to <= from) return;
        float c = Mth.cos(turned) * scale, s = Mth.sin(turned) * scale, whole = length(points), done = 0;
        for (int i = 0; i + 3 < points.length; i += 2) {
            float ax = points[i], ay = points[i + 1], bx = points[i + 2], by = points[i + 3];
            float part = Mth.sqrt(Mth.square(bx - ax) + Mth.square(by - ay)) / whole;
            float u = Mth.clamp((from - done) / part, 0, 1), v = Mth.clamp((to - done) / part, 0, 1);
            done += part;
            if (v <= u) continue;
            float x0 = Mth.lerp(u, ax, bx), y0 = Mth.lerp(u, ay, by), x1 = Mth.lerp(v, ax, bx), y1 = Mth.lerp(v, ay, by);
            stroke(ox + x0 * c - y0 * s, oy + x0 * s + y0 * c, ox + x1 * c - y1 * s, oy + x1 * s + y1 * c, thick, tip, a, a);
        }
    }

    private static float[] along(float[] points, float share, float scale) {
        float left = Mth.clamp(share, 0, 1) * length(points);
        for (int i = 0; i + 3 < points.length; i += 2) {
            float dx = points[i + 2] - points[i], dy = points[i + 3] - points[i + 1], part = Mth.sqrt(dx * dx + dy * dy);
            if (left <= part || i + 5 >= points.length) {
                float u = Math.min(1, left / part);
                return new float[]{(points[i] + dx * u) * scale, (points[i + 1] + dy * u) * scale};
            }
            left -= part;
        }
        return new float[]{0, 0};
    }

    private static float length(float[] points) {
        float sum = 0;
        for (int i = 0; i + 3 < points.length; i += 2) sum += Mth.sqrt(Mth.square(points[i + 2] - points[i]) + Mth.square(points[i + 3] - points[i + 1]));
        return sum;
    }

    private void line(float x0, float y0, float x1, float y1, float a0, float a1) {
        stroke(x0, y0, x1, y1, 1.3f, tip, a0, a1);
    }

    // A thread of light with a soft halo in the strand's color. The width is in pixels.
    private void stroke(float x0, float y0, float x1, float y1, float thick, int shade, float a0, float a1) {
        if (Math.max(a0, a1) <= 0.02f) return;
        float dx = x1 - x0, dy = y1 - y0, n = Mth.sqrt(dx * dx + dy * dy);
        if (n < 0.001f) return;
        float nx = -dy / n / size, ny = dx / n / size;
        for (int side = -1; side <= 1; side += 2) {
            float wide = thick * 2.4f * side, thin = thick * 0.75f * side;
            quad(x0, y0, argb(color, a0 * 0.3f), x1, y1, argb(color, a1 * 0.3f), x1 + nx * wide, y1 + ny * wide, argb(color, 0), x0 + nx * wide, y0 + ny * wide, argb(color, 0));
            quad(x0, y0, argb(shade, a0 * 0.9f), x1, y1, argb(shade, a1 * 0.9f), x1 + nx * thin, y1 + ny * thin, argb(shade, 0), x0 + nx * thin, y0 + ny * thin, argb(shade, 0));
        }
    }

    private void dot(float cx, float cy, float a) {
        if (a <= 0.02f) return;
        glow(cx, cy, 3.2f / size, a * 0.6f);
        float half = 0.6f / size;
        int core = argb(Painter.mix(tip, 0xFFFFFF, 0.4f), a);
        quad(cx - half, cy - half, core, cx - half, cy + half, core, cx + half, cy + half, core, cx + half, cy - half, core);
    }

    private void glow(float cx, float cy, float r, float a) {
        glow(cx, cy, r, a, color);
    }

    private void glow(float cx, float cy, float r, float a, int shade) {
        if (a > 0.02f && r > 0) effects.disc(x + cx * size, y + cy * size, r * size, shade, Math.min(a, 1.2f) * alpha * 0.5f);
    }

    private void quad(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
        effects.quad(x + x0 * size, y + y0 * size, c0, x + x1 * size, y + y1 * size, c1, x + x2 * size, y + y2 * size, c2, x + x3 * size, y + y3 * size, c3);
    }

    private int argb(int shade, float a) {
        return Effects.argb(shade, a * alpha);
    }

    /** How far between two moments the scene is, from 0 to 1. */
    private float part(float from, float to) {
        return Mth.clamp((p - from) / (to - from), 0, 1);
    }

    private float bell(float from, float to) {
        return Mth.sin(part(from, to) * Mth.PI);
    }

    /** Jumps to 1 at a moment and dies away. */
    private float after(float at, float decay) {
        return p < at ? 0 : (float) Math.exp((at - p) * decay);
    }

    private static float ease(float q) {
        return 1 - (1 - q) * (1 - q);
    }
}
