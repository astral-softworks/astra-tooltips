package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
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
 * All of it is made of whole pixels and the game's own particles, and stays inside the panel's outline.
 */
final class Effects {

    private static final int MOST = 3;

    private final Raster raster;
    private final List<Sprite> sprites = new ArrayList<>();
    private final float w;
    private final float h;
    private final float radius;
    private final float t;
    private final float amount;
    private final List<Strand> strands;
    private final float[][] places = new float[MOST][];
    private float ceiling;

    private Effects(float w, float h, float radius, float t, float amount, List<Strand> strands) {
        this.raster = new Raster(w, h, radius);
        this.w = w;
        this.h = h;
        this.radius = radius;
        this.t = t;
        this.amount = amount;
        this.strands = strands;
    }

    /** One of the game's particle textures, placed by its center. */
    private record Sprite(Identifier texture, int size, int u, int v, int sheet, int x, int y, int color) {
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
        var effects = new Effects(right - left, bottom - top, radius, time, config.amount, strands);
        for (int k = 0; k < strands.size(); k++) {
            var spot = k < card.spots().size() ? card.spots().get(k) : null;
            effects.places[k] = spot == null ? null : new float[]{text + spot.x() - left, y + spot.y() - top, spot.size() / 2.4f};
        }
        effects.ceiling = Math.max(0, y + clear - top);
        effects.flow(config.animation ? age / 1000f : 9);
        effects.raster.draw(mesh, left, top);
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
        // Elements sharing a layer are reordered by render type, so what follows needs a new one to stay on top.
        graphics.nextStratum();
        if (effects.sprites.isEmpty()) return;
        graphics.enableScissor((int) Math.ceil(left), (int) Math.ceil(top), (int) right, (int) bottom);
        graphics.pose().pushMatrix();
        graphics.pose().translate(left, top);
        for (var sprite : effects.sprites) {
            int color = (int) ((sprite.color >>> 24) * Math.min(alpha * Math.min(config.amount, 1), 1)) << 24 | sprite.color & 0xFFFFFF;
            if (color >>> 24 < 8) continue;
            graphics.blit(RenderPipelines.GUI_TEXTURED, sprite.texture, sprite.x - sprite.size / 2, sprite.y - sprite.size / 2, sprite.u, sprite.v,
                    sprite.size, sprite.size, sprite.sheet, sprite.sheet, color);
        }
        graphics.pose().popMatrix();
        graphics.disableScissor();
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
        float reach = Mth.clamp(h * 0.3f, 8, 28) * nature.reach;
        int last = 0;
        for (int column = 0; column < raster.width; column++) {
            float x = column + 0.5f;
            float u = x / Math.max(w, 90);
            int y = Math.round(line(strand, k, count, x, t) - 0.5f);
            // The half of the winding that lies behind is dimmer.
            float near = 0.7f + 0.3f * Mth.cos(phase(k, count, u, t));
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
            int length = Math.max(2, Math.round(reach * spread));
            for (int i = 1; i <= length; i++) {
                float fade = 0.32f * glow * folds * flare * Mth.square(1 - (i - 1) / (float) length);
                if (nature.veil <= 0) raster.set(column, y - i, color, fade);
                if (nature.veil >= 0) raster.set(column, y + i, color, fade);
            }
            // The strand itself is one unbroken row of pixels.
            int shade = Painter.mix(color, strand.tip(), 0.2f + 0.8f * run);
            float bright = (0.3f + 0.45f * run) * glow * flare;
            int step = column == 0 || y == last ? 0 : y > last ? 1 : -1;
            for (int at = step == 0 ? y : last + step; ; at += step) {
                raster.set(column, at, shade, bright);
                if (at == y) break;
            }
            last = y;
        }
    }

    // Single pixels that come loose from a strand and are carried along. The game's particles stay with the scenes, clear of the text.
    private void sparks(Strand strand, int k, int count, float strength, float age) {
        var nature = strand.nature();
        int base = count(strands.size() == 1 ? 10 : strands.size() == 2 ? 7 : 5);
        float life = nature == Strand.Nature.WIND || nature == Strand.Nature.BLADE ? 1.6f : 2.4f;
        for (int i = 0; i < base; i++) {
            float turns = t / life + (i + rnd(i, k)) / base;
            int turn = Mth.floor(turns);
            float p = turns - turn;
            float from = rnd(i * 31 + turn, 40 + k) * w * 0.95f;
            float x = from + p * (10 + 26 * nature.speed);
            float y = line(strand, k, count, from, t - p * life) + nature.lift * ease(p) * Mth.clamp(h * 0.45f, 10, 38)
                    + Mth.sin(p * 8 + i * 2) * 2.5f * nature.swell;
            float alpha = (p < 0.1f || p > 0.85f ? 0.4f : 0.85f) * strength * arrived(from, age);
            int size = i % 3 == 0 && p < 0.7f ? 2 : 1;
            for (int a = 0; a < size; a++) for (int b = 0; b < size; b++) raster.set((int) x + a, (int) y + b, a + b == 0 ? strand.tip() : strand.color(), alpha);
        }
    }

    void sprite(Spark spark, int pick, float p, float x, float y, Strand strand, float alpha) {
        if (alpha <= 0.03f) return;
        int color = switch (spark.tint()) {
            case OWN -> 0xFFFFFF;
            case STRAND -> pick % 2 == 0 ? strand.color() : strand.tip();
            case PALE -> strand.tip();
        };
        int frame = Mth.clamp(spark.plays() ? (int) (p * spark.frames()) : Math.floorMod(pick, spark.frames()), 0, spark.frames() - 1);
        int u = 0, v = 0;
        if (spark.sheet() != spark.size()) {
            int across = spark.sheet() / spark.size();
            u = frame % across * spark.size();
            v = frame / across * spark.size();
        }
        sprites.add(new Sprite(spark.texture(frame), spark.size(), u, v, spark.sheet(), Math.round(x), Math.round(y), (int) (Math.min(alpha, 1) * 255) << 24 | color));
    }

    void pixel(int x, int y, int color, float alpha) {
        raster.set(x, y, color, alpha);
    }

    // A glow along the inside of the border in which the colors follow each other round.
    private void halo(float alpha, float depth) {
        float reach = depth * 1.6f;
        // Rounder than the outline itself, so the glow has no corners inside it.
        float round = Math.min(Math.max(radius, reach), Math.min(w, h) / 2);
        for (int y = 0; y < raster.height; y++) {
            for (int x = 0; x < raster.width; x++) {
                float near = 1 - Raster.distance(x + 0.5f, y + 0.5f, w, h, round) / reach;
                if (near > 0) raster.set(x, y, around(x, y), alpha * Mth.square(Math.min(near, 1)));
            }
        }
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
