package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Shows up to three enchantments as one current of light that runs through the tooltip.
 * Each is a {@link Strand} with its own color and way of moving. They wind around each other, so any mix fits together.
 * Every vertex is kept inside the panel's outline.
 */
final class Effects {

    private static final int MOST = 3;

    private final Mesh mesh;
    private final float left;
    private final float top;
    private final float w;
    private final float h;
    private final float radius;
    private final float t;
    private final float amount;
    private final List<Strand> strands;
    private final float[][] places = new float[MOST][];
    private float ceiling;

    private Effects(Mesh mesh, float left, float top, float w, float h, float radius, float t, float amount, List<Strand> strands) {
        this.mesh = mesh;
        this.left = left;
        this.top = top;
        this.w = w;
        this.h = h;
        this.radius = radius;
        this.t = t;
        this.amount = amount;
        this.strands = strands;
    }

    /** The enchantments to show, highest level first. */
    static List<Strand> of(ItemStack stack) {
        var strands = new ArrayList<Strand>();
        for (var entry : ranked(stack)) {
            if (strands.size() == MOST) break;
            float power = Mth.clamp(entry.getIntValue() / (float) Math.max(1, entry.getKey().value().getMaxLevel()), 0, 1);
            strands.add(Strand.of(id(entry.getKey()), power).apart(strands));
        }
        return List.copyOf(strands);
    }

    static List<Object2IntMap.Entry<Holder<Enchantment>>> ranked(ItemStack stack) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet().stream()
                .sorted(Comparator.<Object2IntMap.Entry<Holder<Enchantment>>>comparingInt(entry -> -entry.getIntValue()).thenComparing(entry -> id(entry.getKey())))
                .toList();
    }

    static String id(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(key -> key.identifier().getPath()).orElse("");
    }

    static void draw(GuiGraphicsExtractor graphics, Card card, float text, float x, float y, float width, float height, int head, int clear, float alpha, long age, long now) {
        var config = Config.get();
        var strands = card.effects();
        if (strands.isEmpty() || config.amount <= 0 || alpha <= 0.02f) return;

        // The area inside each theme's border.
        boolean astra = config.theme == Theme.ASTRA;
        float inset = astra ? 1 : 2;
        float padX = astra || config.theme == Theme.VANILLA ? 7 : 4;
        float padY = astra ? 6 : 4;
        float left = x - padX + inset;
        float right = x + width + padX - inset;
        float top = y - padY + inset;
        float bottom = y + height + padY - inset;
        // The ribbon stays clear.
        if (config.theme == Theme.VANILLA) top = y + (head > 0 ? head : -2) + Painter.BANNER;
        float radius = astra ? Math.min(9, (bottom - top) / 2) : 1;

        var area = new ScreenRectangle((int) left - 1, (int) top - 1, (int) (right - left) + 3, (int) (bottom - top) + 3);
        var mesh = new Mesh(graphics.pose(), area, Math.min(alpha * Math.min(config.amount, 1.3f), 1));
        float time = config.animation ? (now % 3_600_000) / 1000f : 0.6f;
        var effects = new Effects(mesh, left, top, right - left, bottom - top, radius, time, config.amount, strands);
        for (int k = 0; k < strands.size(); k++) {
            var spot = k < card.spots().size() ? card.spots().get(k) : null;
            effects.places[k] = spot == null ? null : new float[]{text + spot.x() - left, y + spot.y() - top, spot.size() / 2.4f};
        }
        effects.ceiling = Math.max(0, y + clear - top);
        effects.flow(config.animation ? age / 1000f : 9);
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
        // Elements sharing a layer are reordered by render type, so the text needs a new one to stay on top.
        graphics.nextStratum();
    }

    private void flow(float age) {
        halo(0.34f * smooth(age / 0.5f), 12);
        // A single enchantment winds around a fainter strand of its own second color.
        int count = Math.max(2, strands.size());
        float dim = strands.size() == 3 ? 0.85f : 1;
        for (int k = 0; k < count; k++) {
            boolean echo = k >= strands.size();
            var strand = strands.get(echo ? 0 : k);
            float strength = dim * (0.65f + 0.35f * strand.power());
            strand(strand, k, count, echo ? strand.tip() : strand.color(), echo ? strength * 0.5f : strength, age);
            if (!echo) sparks(strand, k, count, strength, age);
        }
        for (int k = 0; k < strands.size(); k++) scene(k, count, age);
    }

    // Every strand acts out its enchantment where it passes a place without text.
    private void scene(int k, int count, float age) {
        var strand = strands.get(k);
        float alpha = (0.75f + 0.25f * strand.power()) * arrived(places[k] == null ? w / 2 : places[k][0], age);
        float x, y, size;
        if (places[k] != null) {
            size = places[k][2];
            x = Mth.clamp(places[k][0], size, Math.max(size, w - size));
            y = places[k][1] + Mth.sin(t * 1.7f + k * 2);
        } else {
            // No room, so it stays in the background.
            alpha *= 0.4f;
            size = 9;
            x = w * (0.8f - 0.27f * k);
            y = Mth.clamp(line(strand, k, count, x, t), Math.min(ceiling + size, h / 2), Math.max(h / 2, h - size * 1.4f));
        }
        float turns = t / Scene.LENGTH + k / (float) strands.size();
        int turn = Mth.floor(turns);
        new Scene(this, strand, x, y, size, alpha, t, (turns - turn) * Scene.LENGTH, turn).play(strand.id());
    }

    // Where a strand is at some point and time: the current they all share, their winding, and its own movement.
    private float line(Strand strand, int k, int count, float x, float time) {
        var nature = strand.nature();
        float u = x / Math.max(w, 90);
        float current = 0.62f + 0.13f * Mth.sin(u * 3.6f - time * 0.55f) + 0.05f * Mth.sin(u * 8 - time * 0.9f);
        float wind = 0.17f * nature.swell * Mth.sin(phase(k, count, u, time));
        float own = switch (nature) {
            case WATER -> 1.4f * Mth.sin(x * 0.11f - time * 2.6f);
            case FIRE, SOUL -> 0.8f * Mth.sin(x * 0.19f - time * 4.5f);
            case CURSE -> 1.1f * Mth.sin(x * 0.55f + time * 17) * Mth.square(Mth.sin(time * 1.3f + u * 2));
            case STORM -> strike(time) * 7 * (rnd((int) (x / 9), (int) (time * 14)) - 0.5f);
            // The strand is knocked down and swings back.
            case IMPACT -> {
                float since = beat(time, k);
                yield 9 * (float) (Math.exp(-since * 3.2f) * Math.sin(since * 9)) * bump((u - 0.5f) / 0.5f);
            }
            default -> 0;
        };
        float y = h * (current + wind) + own * Math.min(1, h / 45);
        // Drawn towards the place where its scene plays. The echo of a single enchantment keeps to itself.
        if (k >= strands.size() || places[k] == null) return y;
        float near = (x - places[k][0]) / (places[k][2] * 2.6f);
        return Mth.lerp(0.85f * (float) Math.exp(-near * near), y, places[k][1]);
    }

    private static float phase(int k, int count, float u, float time) {
        return u * 5.2f - time * 0.95f + Mth.TWO_PI * k / count;
    }

    private static float strike(float time) {
        float since = Mth.positiveModulo(time, 2.3f);
        float again = since - 0.28f;
        return Math.max(Math.max(0, 1 - since / 0.2f), again < 0 ? 0 : Math.max(0, 0.7f - again / 0.25f));
    }

    private static float beat(float time, int k) {
        return Mth.positiveModulo(time + k * 0.8f, 2.4f);
    }

    private static float bump(float p) {
        return Math.abs(p) >= 1 ? 0 : Mth.square(1 - p * p);
    }

    // The strands run in from the left when the tooltip opens.
    private float arrived(float x, float age) {
        return smooth((age * 2.2f - x / w) / 0.5f);
    }

    private void strand(Strand strand, int k, int count, int color, float strength, float age) {
        var nature = strand.nature();
        int columns = Math.max(12, (int) Math.ceil(w / 3));
        float reach = Mth.clamp(h * 0.34f, 9, 34) * nature.reach;
        float[] line = new float[columns + 1], up = new float[columns + 1], down = new float[columns + 1];
        int[] body = new int[columns + 1], core = new int[columns + 1], edge = new int[columns + 1];
        for (int i = 0; i <= columns; i++) {
            float x = w * i / columns;
            float u = x / Math.max(w, 90);
            line[i] = line(strand, k, count, x, t);
            // The half of the winding that lies behind is dimmer.
            float near = 0.72f + 0.28f * Mth.cos(phase(k, count, u, t));
            // Light that runs along the strand.
            float run = strand.run(u, t, k);
            float folds = 0.68f + 0.32f * Mth.sin(x * 0.13f - t * nature.speed * 3.1f + k) * Mth.sin(x * 0.047f + t * 0.8f);
            float glow = strength * near * arrived(x, age);
            float spread = switch (nature) {
                // Tongues that lick up and fall back.
                case FIRE, SOUL -> 0.45f + 0.75f * Mth.square(Mth.sin(x * 0.085f - t * 2.1f)) * (0.7f + 0.3f * Mth.sin(x * 0.31f + t * 6.3f));
                // Swells where a pulse passes.
                case WARD -> 0.55f + 0.75f * run;
                case IMPACT -> 0.7f + 0.8f * (float) Math.exp(-beat(t, k) * 3);
                case STORM -> 0.7f + 0.9f * strike(t);
                default -> 0.8f + 0.25f * folds;
            };
            float flare = switch (nature) {
                case STORM -> 1 + 0.9f * strike(t);
                case IMPACT -> 1 + 0.5f * (float) Math.exp(-beat(t, k) * 4);
                case CURSE -> 0.75f + 0.45f * Mth.square(Mth.sin(t * 2.6f)) * Mth.square(Mth.sin(t * 1.3f));
                case BLADE -> 0.8f + 0.9f * bump((u - Mth.positiveModulo(t * 0.62f + k * 0.4f, 1.7f) + 0.2f) / 0.13f);
                default -> 1;
            };
            float length = reach * spread;
            up[i] = nature.veil > 0 ? 3 : length;
            down[i] = nature.veil < 0 ? 3 : length;
            body[i] = argb(color, 0.42f * glow * folds * flare);
            core[i] = argb(Painter.mix(color, strand.tip(), 0.35f + 0.65f * run), (0.2f + 0.36f * run) * glow * flare);
            edge[i] = argb(color, 0);
        }
        for (int i = 0; i < columns; i++) {
            float x0 = w * i / columns, x1 = w * (i + 1) / columns;
            veil(x0, line[i], -up[i], body[i], x1, line[i + 1], -up[i + 1], body[i + 1]);
            veil(x0, line[i], down[i], body[i], x1, line[i + 1], down[i + 1], body[i + 1]);
            for (int side = -1; side <= 1; side += 2) {
                quad(x0, line[i], core[i], x1, line[i + 1], core[i + 1], x1, line[i + 1] + 2.6f * side, edge[i + 1], x0, line[i] + 2.6f * side, edge[i]);
            }
        }
    }

    // One slice of a strand's light, fading in a curve.
    private void veil(float x0, float y0, float l0, int c0, float x1, float y1, float l1, int c1) {
        for (int part = 0; part < 3; part++) {
            float a = part / 3f, b = (part + 1) / 3f;
            quad(x0, y0 + l0 * a, fade(c0, a), x1, y1 + l1 * a, fade(c1, a), x1, y1 + l1 * b, fade(c1, b), x0, y0 + l0 * b, fade(c0, b));
        }
    }

    private static int fade(int color, float p) {
        return (int) ((color >>> 24) * (1 - p) * (1 - p)) << 24 | color & 0xFFFFFF;
    }

    // Lights that come loose from a strand, are carried along and go their own way.
    private void sparks(Strand strand, int k, int count, float strength, float age) {
        var nature = strand.nature();
        int base = count(strands.size() == 1 ? 10 : strands.size() == 2 ? 7 : 5);
        float life = nature == Strand.Nature.WIND || nature == Strand.Nature.BLADE ? 1.5f : 2.6f;
        for (int i = 0; i < base; i++) {
            float turns = t / life + (i + rnd(i, k)) / base;
            int turn = Mth.floor(turns);
            float p = turns - turn;
            float from = rnd(i * 31 + turn, 40 + k) * w * 0.95f;
            float x = from + p * (10 + 26 * nature.speed);
            float y = line(strand, k, count, from, t - p * life) + nature.lift * ease(p) * Mth.clamp(h * 0.45f, 10, 38)
                    + Mth.sin(p * 8 + i * 2) * 2.5f * nature.swell;
            float alpha = Mth.sin(p * Mth.PI) * strength * arrived(from, age);
            if (nature == Strand.Nature.FORTUNE || nature == Strand.Nature.FROST) alpha *= 0.45f + 0.55f * Mth.square(Mth.sin(t * 5 + i * 1.7f));
            if (alpha <= 0.02f) continue;
            if (nature == Strand.Nature.WIND || nature == Strand.Nature.BLADE) {
                float back = 9 * nature.speed;
                quad(x - back, y - 0.2f, argb(strand.tip(), 0), x - back, y + 0.2f, argb(strand.tip(), 0),
                        x, y + 0.5f, argb(strand.tip(), alpha * 0.7f), x, y - 0.5f, argb(strand.tip(), alpha * 0.7f));
            }
            disc(x, y, 3.4f, strand.color(), alpha * 0.45f);
            float half = i % 3 == 0 ? 1 : 0.5f;
            int core = argb(strand.tip(), alpha * 0.9f);
            quad(x - half, y - half, core, x - half, y + half, core, x + half, y + half, core, x + half, y - half, core);
        }
    }

    // A glow along the inside of the border in which the colors follow each other round, shaded by distance so it has no inner edge.
    private void halo(float alpha, float depth) {
        float reach = depth * 1.6f;
        int columns = Math.max(2, (int) Math.ceil(w / 3));
        int rows = Math.max(2, (int) Math.ceil(h / 3));
        int[] above = new int[columns + 1];
        int[] below = new int[columns + 1];
        for (int row = 0; row <= rows; row++) {
            float y = h * row / rows;
            for (int i = 0; i <= columns; i++) {
                float x = w * i / columns;
                float near = shade(x, y, reach);
                below[i] = near <= 0 ? 0 : argb(around(x, y), alpha * near);
            }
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

    private int around(float x, float y) {
        int count = Math.max(2, strands.size());
        float angle = (float) Math.atan2((y - h / 2) / h, (x - w / 2) / w);
        float at = Mth.positiveModulo(angle / Mth.TWO_PI - t * 0.13f, 1) * count;
        int k = (int) at % count;
        return Painter.mix(strandColor(k), strandColor((k + 1) % count), smooth(at - (int) at));
    }

    private int strandColor(int k) {
        return k < strands.size() ? strands.get(k).color() : Painter.mix(strands.getFirst().color(), strands.getFirst().tip(), 0.5f);
    }

    void disc(float cx, float cy, float size, int color, float alpha) {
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

    // Anything outside the outline is pulled onto it and made invisible, so effects fade out at the border.
    void quad(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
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

    static int argb(int color, float alpha) {
        return (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | color & 0xFFFFFF;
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

    static float rnd(int i, int salt) {
        int v = i * 73856093 ^ salt * 19349663;
        v ^= v >>> 13;
        v *= 0x5bd1e995;
        v ^= v >>> 15;
        return (v & 0xFFFF) / 65536f;
    }
}
