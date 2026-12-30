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
 * Shows up to three enchantments on the tooltip panel. They all share one build, a {@link Charm}, and take turns,
 * so there is only ever one emblem and one color of light at a time.
 * Every vertex is kept inside the panel's outline.
 */
final class Effects {

    private static final int MOST = 3;
    // One turn in seconds: the emblem arrives, acts on the beat and leaves.
    private static final float TURN = 2.6f;
    private static final float BEAT = 0.95f;
    private static final float SWAP = 0.3f;

    private final Mesh mesh;
    private final float left;
    private final float top;
    private final float w;
    private final float h;
    private final float radius;
    private final float t;
    private final float amount;
    private float level = 1;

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

    static void draw(GuiGraphicsExtractor graphics, Card card, float cardX, float x, float y, float width, float height, int head, float alpha, long age, long now) {
        var config = Config.get();
        var ids = card.effects();
        if (ids.isEmpty() || config.amount <= 0 || alpha <= 0.02f) return;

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
        var mesh = new Mesh(graphics.pose(), area, Math.min(alpha * Math.min(config.amount, 1.3f), 1));
        boolean moving = config.animation;
        float time = moving ? (now % 3_600_000) / 1000f : 0.6f;
        var effects = new Effects(mesh, left, top, right - left, bottom - top, radius, time, config.amount);

        float seconds = moving ? age / 1000f : BEAT + 0.8f;
        int turn = (int) (seconds / TURN);
        float at = seconds - turn * TURN;
        boolean alone = ids.size() == 1;
        // A single enchantment stays, several fade over into each other.
        float in = alone && turn > 0 || !moving ? 1 : smooth(at / SWAP);
        float out = alone || !moving ? 1 : smooth((TURN - at) / SWAP);
        var charm = Charm.of(ids.get(turn % ids.size()));
        var spot = card.spot();
        float spotX = spot == null ? right - left : cardX + spot.x() - left;
        float spotY = spot == null ? (bottom - top) / 2 : y + spot.y() - top;
        // The border light stays on between turns and only changes color.
        int next = Charm.of(ids.get((turn + 1) % ids.size())).color();
        effects.level = turn > 0 ? 1 : in;
        effects.border(Painter.mix(charm.color(), next, 1 - out), at);
        effects.level = in * out;
        effects.lights(charm, spotX, spotY, spot == null ? 0 : spot.size(), at, turn);
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
        // Elements sharing a layer are reordered by render type, so what follows needs a new one to stay on top.
        graphics.nextStratum();
        if (spot == null) return;

        float size = spot.size() / 16f * alpha * alpha;
        if (moving) {
            if (!alone || turn == 0) size *= arrive((at - 0.15f) / 0.3f, config.popup);
            if (!alone) size *= smooth((TURN - 0.05f - at) / 0.2f);
        }
        if (size > 0.05f) emblem(graphics, charm, cardX + spot.x(), y + spot.y(), size, at, time, moving);
    }

    private static float arrive(float p, boolean pop) {
        p = Mth.clamp(p, 0, 1) - 1;
        return pop ? 1 + 2.7f * p * p * p + 1.7f * p * p : smooth(p + 1);
    }

    private static void emblem(GuiGraphicsExtractor graphics, Charm charm, float x, float y, float size, float at, float time, boolean moving) {
        float turn = 0, dx = 0, dy = 0, wide = 1, tall = 1;
        if (moving) {
            float before = at - BEAT;
            // Rises to one just before the beat, and falls off after it.
            float windup = before < 0 ? smooth(1 + before / 0.28f) : Math.max(0, 1 - before / 0.07f);
            float hit = before < 0 ? 0 : (float) Math.exp(-before * 7);
            float settle = before < 0 ? 0 : (float) (Math.exp(-before * 5) * Math.sin(before * 16));
            dy = Mth.sin(time * 2.2f) * 0.5f;
            switch (charm.move()) {
                case STRIKE -> {
                    dy -= windup * 4;
                    wide += hit * 0.16f;
                    tall -= hit * 0.18f;
                    dy += hit * 1.2f;
                }
                case SWING -> turn = -windup * 0.45f + settle * 0.7f;
                case FLOAT -> {
                    dy = Mth.sin(time * 2.2f) * 1.3f - hit;
                    turn = Mth.sin(time * 1.5f) * 0.12f;
                    wide = tall = 1 + hit * 0.1f;
                }
                case SPIN -> turn = Mth.TWO_PI * smooth((before + 0.2f) / 0.6f);
                case SHAKE -> {
                    turn = windup * Mth.sin(time * 45) * 0.12f;
                    wide = tall = 1 - windup * 0.06f + hit * 0.16f;
                }
                case DASH -> dx = -windup * 3 + settle * 4;
                case PULSE -> wide = tall = 1 - windup * 0.07f + hit * 0.2f;
            }
        }
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x + dx, y + dy);
        pose.rotate(turn);
        pose.scale(size * wide, size * tall);
        charm.draw(graphics);
        pose.popMatrix();
    }

    // The same for every enchantment: a tinted border, a glow behind the emblem and a ring on the beat.
    private void border(int color, float at) {
        halo(color, 0.3f + 0.3f * flash(at), 8);
    }

    private static float flash(float at) {
        return at < BEAT ? 0 : (float) Math.exp((BEAT - at) * 4);
    }

    private void lights(Charm charm, float x, float y, float size, float at, int turn) {
        int color = charm.color();
        float since = at - BEAT;
        if (size > 0) disc(x, y, size * 1.15f, color, 0.2f + 0.25f * flash(at));
        if (since >= 0 && since < 0.8f && size > 0) {
            float p = since / 0.8f;
            ring(x, y, size * 0.4f + ease(p) * 34, 7, color, (1 - p) * (1 - p) * 0.55f);
        }
        switch (charm.air()) {
            case RISE -> {
                rise(h, h - Math.min(h, Math.max(14, h * 0.3f)), color, 0.22f);
                drift(9, 2.6f, -1, 4, color, 1);
            }
            case FALL -> drift(9, 3.2f, 1, 5, color, 2);
            case HOVER -> drift(9, 3.6f, 0, 6, color, 3);
            case GATHER -> gather(10, x, y, color);
            case BURST -> {
                drift(5, 3.6f, 0, 5, color, 4);
                if (since >= 0 && since < 1) burst(12, x, y, since, turn, color);
            }
            case GUST -> gust(6, color);
            case WAVES -> {
                ribbon(0.8f, 2.5f, 0.07f, 1.8f, color, 0.4f);
                ribbon(0.9f, 2, 0.1f, -2.2f, color, 0.3f);
                drift(5, 3.4f, -1, 4, color, 5);
            }
        }
    }

    // Small lights that cross the panel downwards (way 1), upwards (way -1) or stay around (way 0).
    private void drift(int base, float period, int way, float sway, int color, int seed) {
        for (int i = 0; i < count(base); i++) {
            float turns = t / period + rnd(i, seed);
            int turn = Mth.floor(turns);
            float p = turns - turn;
            float cx = rnd(i * 31 + turn, seed + 40) * w + Mth.sin(p * 7 + i) * sway;
            float cy = way > 0 ? p * h : way < 0 ? h - p * h * (0.45f + 0.5f * rnd(i, seed + 80)) : rnd(i * 31 + turn, seed + 80) * h + Mth.sin(p * 5 + i * 2) * sway * 0.6f;
            spark(cx, cy, i, color, Mth.sin(p * Mth.PI));
        }
    }

    // Small lights that are drawn in towards the emblem.
    private void gather(int base, float x, float y, int color) {
        int count = count(base);
        for (int i = 0; i < count; i++) {
            float turns = t / 2 + i / (float) count;
            float p = turns - Mth.floor(turns);
            float angle = rnd(i + Mth.floor(turns) * 17, 60) * Mth.TWO_PI;
            float reach = (1 - p * p) * (0.4f + 0.4f * rnd(i, 61));
            spark(x + Mth.cos(angle) * w * reach, y + Mth.sin(angle) * h * reach, i, color, Mth.sin(p * Mth.PI));
        }
    }

    // Small lights thrown out from the emblem, falling as they go.
    private void burst(int base, float x, float y, float age, int turn, int color) {
        for (int i = 0; i < count(base); i++) {
            float angle = rnd(turn * 31 + i, 62) * Mth.TWO_PI;
            float reach = (14 + 26 * rnd(turn * 31 + i, 63)) * ease(age);
            spark(x + Mth.cos(angle) * reach, y + Mth.sin(angle) * reach * 0.8f + 14 * age * age, i, color, 1 - age * age);
        }
    }

    // Streaks of light blowing across.
    private void gust(int base, int color) {
        for (int i = 0; i < count(base); i++) {
            float turns = t / 1.7f + rnd(i, 64);
            int turn = Mth.floor(turns);
            float p = turns - turn;
            float cy = 4 + rnd(i * 31 + turn, 65) * (h - 8);
            float head = p * (w + 26);
            streak(head - 24, cy, head, cy, 1.4f, color, Mth.sin(p * Mth.PI) * 0.6f);
        }
    }

    // The one particle everything uses: a pixel with a soft glow around it.
    private void spark(float cx, float cy, int i, int color, float alpha) {
        if (alpha <= 0.02f) return;
        disc(cx, cy, 3.6f, color, alpha * 0.4f);
        float half = i % 3 == 0 ? 1 : 0.5f;
        int core = argb(Painter.mix(color, 0xFFFFFF, 0.5f), alpha * 0.85f);
        quad(cx - half, cy - half, core, cx - half, cy + half, core, cx + half, cy + half, core, cx + half, cy - half, core);
    }

    // A wavy ribbon across the panel, fading out at both ends.
    private void ribbon(float at, float swell, float frequency, float speed, int color, float alpha) {
        int parts = Math.max(8, (int) (w / 4));
        float lastX = 0, lastY = 0, lastLight = 0;
        for (int i = 0; i <= parts; i++) {
            float u = i / (float) parts;
            float x = u * w;
            float y = h * at + Mth.sin(x * frequency + t * speed) * swell;
            float light = alpha * Math.min(1, Math.min(u, 1 - u) * 5);
            if (i > 0) {
                for (int side = -1; side <= 1; side += 2) {
                    quad(lastX, lastY, argb(color, lastLight), x, y, argb(color, light), x, y + side * 2.4f, argb(color, 0), lastX, lastY + side * 2.4f, argb(color, 0));
                }
            }
            lastX = x;
            lastY = y;
            lastLight = light;
        }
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

    // A glow along the inside of the border, shaded by distance so it has no inner edge.
    private void halo(int color, float alpha, float depth) {
        float reach = depth * 1.6f;
        int columns = Math.max(2, (int) Math.ceil(w / 3));
        int rows = Math.max(2, (int) Math.ceil(h / 3));
        int[] above = new int[columns + 1];
        int[] below = new int[columns + 1];
        for (int row = 0; row <= rows; row++) {
            float y = h * row / rows;
            for (int i = 0; i <= columns; i++) below[i] = argb(color, alpha * shade(w * i / columns, y, reach));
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

    private float shade(float x, float y, float reach) {
        // Rounder than the outline itself, so the glow has no corners inside it.
        float round = Math.min(Math.max(radius, reach), Math.min(w, h) / 2);
        float qx = Math.abs(x - w / 2) - (w / 2 - round), qy = Math.abs(y - h / 2) - (h / 2 - round);
        float inside = -(Mth.length(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - round);
        return Mth.square(1 - Mth.clamp(inside / reach, 0, 1));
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

    private int argb(int color, float alpha) {
        return (int) (Math.clamp(alpha * level, 0, 1) * 255) << 24 | color & 0xFFFFFF;
    }

    private static float smooth(float p) {
        p = Mth.clamp(p, 0, 1);
        return p * p * (3 - 2 * p);
    }

    private static float ease(float p) {
        return 1 - (1 - p) * (1 - p);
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
