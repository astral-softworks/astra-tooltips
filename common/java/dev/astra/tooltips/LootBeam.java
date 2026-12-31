package dev.astra.tooltips;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The loot beam over a rare item lying around, drawn in square pixels the size of a block's: a streak in the color
 * of its rarity that thins in steps, a pool of light with a ring around it, and sparks rising off the pool.
 * The rarer the item, the taller and busier.
 */
public final class LootBeam {

    /** What the item's render state carries over from the item to the drawing of it. */
    public interface Holder {
        Kind astra$kind();

        void astra$beam(Kind kind);
    }

    private static final float FOOT = 0.03f;
    // One pixel of a block.
    private static final float PX = 1 / 16f;
    // How long the beam takes to show up when an item drops, in ticks.
    private static final float FADE = 12;

    private static final Identifier GLOW = texture("glow");
    private static final Identifier RING = texture("ring");
    private static final Identifier PIXEL = texture("pixel");

    private LootBeam() {}

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("astra_tooltips", "textures/loot/" + name + ".png");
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

    public static void submit(PoseStack pose, SubmitNodeCollector collector, Kind kind, float age, float phase,
                              Vec3 toEyes, Quaternionf camera) {
        var config = Config.get();
        int color = config.color(kind) & 0xFFFFFF;
        int hot = Painter.mix(color, 0xFFFFFF, 0.75f);
        // Thins out right in front of the eyes, where it would be in the way.
        float near = Mth.clamp(((float) toEyes.length() - 0.6f) / 2f, 0.3f, 1);
        boolean moving = config.animation;
        float time = moving ? age + phase * 20 : 30;
        // A new drop's beam simply fades in.
        if (moving) near *= Mth.clamp(age / FADE, 0, 1);

        float height = switch (kind) {
            case CURSED -> 4.2f;
            case EPIC -> 3.8f;
            case ENCHANTED -> 3.1f;
            default -> 2.6f;
        };
        int sparks = switch (kind) {
            case CURSED -> 130;
            case EPIC -> 100;
            case ENCHANTED -> 70;
            default -> 52;
        };

        ground(pose, collector, color, hot, kind == Kind.RARE ? 0.45f : 0.95f, near);
        streaks(pose, collector, color, hot, height, near, time, (float) Mth.atan2(toEyes.x, toEyes.z));
        sparks(pose, collector, color, hot, sparks, height, near, time, camera);
    }

    /** A pool of light in flat steps, hot in the middle, with a thin ring around it. */
    private static void ground(PoseStack pose, SubmitNodeCollector collector, int color, int hot, float ring, float near) {
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(GLOW, true), (at, buffer) -> {
            flat(at, buffer, FOOT, 10 * PX, color, 0.85f * near);
            flat(at, buffer, FOOT + 0.004f, 4 * PX, hot, 0.7f * near);
        });
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(RING, true),
                (at, buffer) -> flat(at, buffer, FOOT + 0.008f, 8 * PX, color, ring * near));
    }

    /** The beam itself, turned to face the eyes: three layers that step narrower going up, and dashes running up it. */
    private static void streaks(PoseStack pose, SubmitNodeCollector collector, int color, int hot, float height, float near,
                                float time, float yaw) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(yaw));
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(PIXEL, true), (at, buffer) -> {
            int tall = Math.round(height / PX);
            // Around the streak, then the streak, then its hot middle. Sizes are in pixels.
            bar(at, buffer, 0, 0, tall * 3 / 10, 5, color, 0.28f * near);
            bar(at, buffer, 0, tall * 3 / 10, tall * 6 / 10, 3, color, 0.22f * near);
            bar(at, buffer, 0, 0, tall * 4 / 10, 3, color, 0.8f * near);
            bar(at, buffer, 0, tall * 4 / 10, tall * 7 / 10, 1, color, 0.85f * near);
            bar(at, buffer, 0, tall * 7 / 10, tall * 85 / 100, 1, color, 0.55f * near);
            bar(at, buffer, 0, 0, tall * 55 / 100, 1, hot, near);
            // The tip breaks up into single pixels.
            for (int y = tall * 85 / 100 + 1; y < tall; y += 2) bar(at, buffer, 0, y, y + 1, 1, color, 0.4f * near);
            for (int i = 0; i < 4; i++) {
                float way = Mth.frac(time * (0.016f + 0.003f * i) + i * 0.27f);
                int x = (i % 2 == 0 ? 1 : -1) * (2 + i / 2);
                int y = (int) (way * tall * 0.7f);
                float shown = step(Mth.sin(way * Mth.PI)) * 0.65f * near;
                bar(at, buffer, x, y, y + 3, 1, color, shown);
                bar(at, buffer, x, y - 3, y, 1, color, shown * 0.45f);
            }
        });
        pose.popPose();
    }

    /** An upright bar, so many pixels wide, between two heights in pixels. */
    private static void bar(PoseStack.Pose pose, VertexConsumer buffer, int across, int bottom, int top, int wide, int color, float alpha) {
        int tint = ARGB.color((int) (Mth.clamp(alpha, 0, 1) * 255), color);
        float left = (across - wide / 2f) * PX, right = left + wide * PX;
        float low = FOOT + Math.max(bottom, 0) * PX, high = FOOT + Math.max(top, 0) * PX;
        vertex(pose, buffer, left, low, 0, tint, 0, 1);
        vertex(pose, buffer, right, low, 0, tint, 1, 1);
        vertex(pose, buffer, right, high, 0, tint, 1, 0);
        vertex(pose, buffer, left, high, 0, tint, 0, 0);
    }

    /** Fades go in four steps, the way the game's own particles do. */
    private static float step(float alpha) {
        return Mth.ceil(Mth.clamp(alpha, 0, 1) * 4) / 4f;
    }

    /**
     * Square sparks going up, thick around the foot and fewer higher up. Each one takes a new place and height
     * every time it starts over, and climbs a pixel at a time.
     */
    private static void sparks(PoseStack pose, SubmitNodeCollector collector, int color, int hot, int count, float height,
                               float near, float time, Quaternionf camera) {
        var right = camera.transform(new Vector3f(1, 0, 0));
        var up = camera.transform(new Vector3f(0, 1, 0));
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(PIXEL, true), (at, buffer) -> {
            for (int i = 0; i < count; i++) {
                float run = time * (0.012f + 0.016f * random(i, 0)) + random(i, 1);
                int pass = (int) Math.floor(run);
                float way = run - pass;
                float reach = random(i, pass * 3 + 2);
                float angle = random(i, pass * 3 + 3) * Mth.TWO_PI;
                float wide = (0.07f + 0.36f * random(i, pass * 3 + 4)) * (1 - 0.6f * way);
                float x = Mth.cos(angle) * wide, z = Mth.sin(angle) * wide;
                float y = FOOT + (int) (way * height * (0.12f + 0.75f * reach * reach) / PX) * PX;
                // A few big ones among many small.
                float half = (random(i, 5) < 0.2f ? 0.5f : 0.3f) * PX;
                float alpha = step(Math.min(way * 8, (1 - way) * 2.5f)) * near;
                int tint = ARGB.color((int) (alpha * 255), i % 3 == 0 ? hot : color);
                corner(at, buffer, x, y, z, right, up, -half, -half, tint, 0, 1);
                corner(at, buffer, x, y, z, right, up, half, -half, tint, 1, 1);
                corner(at, buffer, x, y, z, right, up, half, half, tint, 1, 0);
                corner(at, buffer, x, y, z, right, up, -half, half, tint, 0, 0);
            }
        });
    }

    /** A number from 0 to 1 that stays the same for the same two inputs. */
    private static float random(int i, int j) {
        int n = i * 374761393 + j * 668265263;
        n = (n ^ (n >>> 13)) * 1274126177;
        return ((n ^ (n >>> 16)) & 0xFFFF) / 65536f;
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, Vector3f right, Vector3f up,
                               float across, float along, int color, float u, float v) {
        vertex(pose, buffer, x + right.x * across + up.x * along, y + right.y * across + up.y * along,
                z + right.z * across + up.z * along, color, u, v);
    }

    private static void flat(PoseStack.Pose pose, VertexConsumer buffer, float y, float half, int color, float alpha) {
        int tint = ARGB.color((int) (Mth.clamp(alpha, 0, 1) * 255), color);
        vertex(pose, buffer, -half, y, -half, tint, 0, 0);
        vertex(pose, buffer, -half, y, half, tint, 0, 1);
        vertex(pose, buffer, half, y, half, tint, 1, 1);
        vertex(pose, buffer, half, y, -half, tint, 1, 0);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, int color, float u, float v) {
        buffer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
