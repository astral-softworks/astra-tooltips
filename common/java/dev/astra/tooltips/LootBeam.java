package dev.astra.tooltips;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.joml.Quaternionf;

/**
 * The loot beam over a rare item lying around: a square pillar of light in the color of its rarity, a patch of
 * lit pixels under it and a few of the game's own particles climbing it. Each rarity has its own.
 */
public final class LootBeam {

    /** What the item's render state carries over from the item to the drawing of it. */
    public interface Holder {
        Kind astra$kind();

        /** Whether the item carries enchantments, which circle it as enchanting table letters. */
        boolean astra$runes();

        void astra$beam(Kind kind, boolean runes);
    }

    private static final float FOOT = 0.03f;
    // How long the beam takes to shoot up when an item drops, in ticks.
    private static final float RISE = 9;

    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("astra_tooltips", "textures/white.png");
    private static final Identifier[] SPARKLES = frames("glitter_", 8);
    private static final Identifier[] GLYPHS = letters();
    private static final Identifier[] SKULLS = {particle("raid_omen")};

    private LootBeam() {}

    private static Identifier particle(String name) {
        return Identifier.withDefaultNamespace("textures/particle/" + name + ".png");
    }

    private static Identifier[] frames(String name, int count) {
        var frames = new Identifier[count];
        for (int i = 0; i < count; i++) frames[i] = particle(name + i);
        return frames;
    }

    private static Identifier[] letters() {
        var letters = new Identifier[26];
        for (int i = 0; i < 26; i++) letters[i] = particle("sga_" + (char) ('a' + i));
        return letters;
    }

    /** Whether an item is worth a beam. */
    static boolean rare(ItemStack stack) {
        var kind = Kind.of(stack);
        return kind != Kind.COMMON && kind != Kind.UNCOMMON;
    }

    /** The rarity to draw a beam for, or null for none. */
    public static Kind kind(ItemStack stack) {
        var config = Config.get();
        return config.enabled && config.lootBeams && rare(stack) ? Kind.of(stack) : null;
    }

    public static boolean runes(ItemStack stack) {
        return !EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty();
    }

    private static float height(Kind kind) {
        return switch (kind) {
            case EPIC -> 3.6f;
            case ENCHANTED, CURSED -> 3.0f;
            default -> 2.6f;
        };
    }

    public static void submit(PoseStack pose, SubmitNodeCollector collector, Kind kind, boolean runes, float age, float phase,
                              double distanceSquared, Quaternionf camera) {
        var config = Config.get();
        int color = config.color(kind) & 0xFFFFFF;
        int bright = Painter.mix(color, 0xFFFFFF, 0.55f);
        // Thins out right in front of the eyes, where it would be in the way.
        float near = Mth.clamp(((float) Math.sqrt(distanceSquared) - 0.6f) / 2f, 0.3f, 1);
        boolean moving = config.animation;
        float time = moving ? age + phase * 20 : 30;
        float risen = moving ? Mth.clamp(age / RISE, 0, 1) : 1;
        float out = 1 - (1 - risen) * (1 - risen) * (1 - risen);
        float height = height(kind) * out;

        pillar(pose, collector, color, bright, height, near, time);
        ground(pose, collector, color, near);
        if (moving && age < RISE * 2) burst(pose, collector, bright, age / (RISE * 2), near);

        if (runes && kind != Kind.CURSED) helix(pose, collector, GLYPHS, bright, 4, height, 0.34f, 0.11f, time, near, camera);
        else switch (kind) {
            case CURSED -> helix(pose, collector, SKULLS, 0xFFFFFF, 2, height, 0.28f, 0.12f, time, near, camera);
            case EPIC -> helix(pose, collector, SPARKLES, bright, 5, height, 0.28f, 0.14f, time, near, camera);
            default -> helix(pose, collector, SPARKLES, bright, 3, height, 0.26f, 0.11f, time, near, camera);
        }
    }

    /** The beacon's own look, small: a solid core in one see-through shell. */
    private static void pillar(PoseStack pose, SubmitNodeCollector collector, int color, int bright, float height, float near, float time) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(time * 2.25f));
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(BeaconRenderer.BEAM_LOCATION, true), (at, buffer) -> {
            float scroll = -time * 0.035f;
            tube(at, buffer, 0.035f, bright, near, height, scroll);
            tube(at, buffer, 0.08f, color, 0.4f * near, height, scroll);
        });
        pose.popPose();
    }

    /** Lit pixels on the ground, each as big as one of a block's, dimmer further out. */
    private static void ground(PoseStack pose, SubmitNodeCollector collector, int color, float near) {
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(WHITE, true), (at, buffer) -> {
            for (int x = -5; x < 5; x++) {
                for (int z = -5; z < 5; z++) {
                    float out = (x + 0.5f) * (x + 0.5f) + (z + 0.5f) * (z + 0.5f);
                    if (out > 23) continue;
                    float alpha = out < 5 ? 0.6f : out < 13 ? 0.38f : 0.2f;
                    square(at, buffer, (x + 0.5f) / 16, FOOT, (z + 0.5f) / 16, 1 / 32f, color, alpha * near);
                }
            }
        });
    }

    /** A ring that runs out over the ground as the item lands. */
    private static void burst(PoseStack pose, SubmitNodeCollector collector, int color, float done, float near) {
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(WHITE, true), (at, buffer) -> {
            float radius = 0.2f + 1.1f * (1 - (1 - done) * (1 - done));
            for (int i = 0; i < 16; i++) {
                float angle = i * Mth.TWO_PI / 16;
                square(at, buffer, Mth.cos(angle) * radius, FOOT + 0.02f, Mth.sin(angle) * radius, 1 / 32f, color, (1 - done) * near);
            }
        });
    }

    /**
     * A few particles going up around the beam. Like the game's own, they keep their size, move in small jumps
     * and step through the frames of their art on the way.
     */
    private static void helix(PoseStack pose, SubmitNodeCollector collector, Identifier[] art, int color, int count,
                              float height, float radius, float size, float time, float near, Quaternionf camera) {
        if (height < 0.3f) return;
        for (int i = 0; i < count; i++) {
            float run = i / (float) count + time * 0.008f;
            float way = Mth.frac(run);
            float angle = i * 2.4f + (int) Math.floor(run) * 1.7f;
            // Letters change from pass to pass. Sparkles play their frames once on the way, from big to small.
            var frame = art == GLYPHS ? art[Math.floorMod((int) Math.floor(run) * 11 + i * 7, art.length)]
                    : art[art.length - 1 - (int) (way * (art.length - 1))];
            float up = (int) ((0.15f + way * height * 0.7f) * 16) / 16f;
            sprite(pose, collector, frame, Mth.cos(angle) * radius, up, Mth.sin(angle) * radius,
                    size, color, way < 0.8f ? near : near * (1 - way) * 5, camera);
        }
    }

    /** A particle that always faces the eyes. */
    private static void sprite(PoseStack pose, SubmitNodeCollector collector, Identifier art, float x, float y, float z,
                               float size, int color, float alpha, Quaternionf camera) {
        if (alpha <= 0.02f) return;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(camera);
        int tint = ARGB.color((int) (alpha * 255), color);
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(art, true), (at, buffer) -> {
            float half = size / 2;
            vertex(at, buffer, -half, -half, 0, tint, 0, 1);
            vertex(at, buffer, half, -half, 0, tint, 1, 1);
            vertex(at, buffer, half, half, 0, tint, 1, 0);
            vertex(at, buffer, -half, half, 0, tint, 0, 0);
        });
        pose.popPose();
    }

    private static void flat(PoseStack.Pose pose, VertexConsumer buffer, float y, float half, int color, float alpha) {
        int tint = ARGB.color((int) (Mth.clamp(alpha, 0, 1) * 255), color);
        vertex(pose, buffer, -half, y, -half, tint, 0, 0);
        vertex(pose, buffer, -half, y, half, tint, 0, 1);
        vertex(pose, buffer, half, y, half, tint, 1, 1);
        vertex(pose, buffer, half, y, -half, tint, 1, 0);
    }

    /** One square pixel lying on the ground. */
    private static void square(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float half, int color, float alpha) {
        int tint = ARGB.color((int) (Mth.clamp(alpha, 0, 1) * 255), color);
        float u = 0, v = 1;
        vertex(pose, buffer, x - half, y, z - half, tint, u, u);
        vertex(pose, buffer, x - half, y, z + half, tint, u, v);
        vertex(pose, buffer, x + half, y, z + half, tint, v, v);
        vertex(pose, buffer, x + half, y, z - half, tint, v, u);
    }

    /** Four sides, full up to a third of the height and fading out to the tip. */
    private static void tube(PoseStack.Pose pose, VertexConsumer buffer, float radius, int color, float alpha, float height, float scroll) {
        float[][] corners = {{-radius, -radius}, {radius, -radius}, {radius, radius}, {-radius, radius}};
        int solid = ARGB.color((int) (Mth.clamp(alpha, 0, 1) * 255), color);
        int clear = ARGB.color(0, color);
        float body = FOOT + height * 0.35f;
        for (int side = 0; side < 4; side++) {
            var from = corners[side];
            var to = corners[(side + 1) % 4];
            wall(pose, buffer, from, to, FOOT, body, solid, solid, scroll);
            wall(pose, buffer, from, to, body, FOOT + height, solid, clear, scroll);
        }
    }

    private static void wall(PoseStack.Pose pose, VertexConsumer buffer, float[] from, float[] to, float bottom, float top,
                             int low, int high, float scroll) {
        vertex(pose, buffer, from[0], top, from[1], high, 0, scroll + top);
        vertex(pose, buffer, from[0], bottom, from[1], low, 0, scroll + bottom);
        vertex(pose, buffer, to[0], bottom, to[1], low, 1, scroll + bottom);
        vertex(pose, buffer, to[0], top, to[1], high, 1, scroll + top);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, int color, float u, float v) {
        buffer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
