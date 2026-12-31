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
 * The loot beam over a rare item lying around: a tapered streak of light in the color of its rarity, a soft pool
 * under it with a ring around it, and fine sparks rising off the pool. The rarer the item, the taller and busier.
 */
public final class LootBeam {

    /** What the item's render state carries over from the item to the drawing of it. */
    public interface Holder {
        Kind astra$kind();

        void astra$beam(Kind kind);
    }

    private static final float FOOT = 0.03f;
    // How long the beam takes to show up when an item drops, in ticks.
    private static final float FADE = 12;

    private static final Identifier STREAK = texture("streak");
    private static final Identifier GLOW = texture("glow");
    private static final Identifier RING = texture("ring");
    private static final Identifier SPARK = texture("spark");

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

    /** A soft pool of light, hot in the middle, with a thin ring around it. */
    private static void ground(PoseStack pose, SubmitNodeCollector collector, int color, int hot, float ring, float near) {
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(GLOW, true), (at, buffer) -> {
            flat(at, buffer, FOOT, 0.72f, color, 0.85f * near);
            flat(at, buffer, FOOT + 0.004f, 0.3f, hot, 0.8f * near);
        });
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(RING, true),
                (at, buffer) -> flat(at, buffer, FOOT + 0.008f, 0.46f, color, ring * near));
    }

    /** The beam itself: three layers narrowing to a point, turned to face the eyes, and thin wisps running up it. */
    private static void streaks(PoseStack pose, SubmitNodeCollector collector, int color, int hot, float height, float near,
                                float time, float yaw) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(yaw));
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(STREAK, true), (at, buffer) -> {
            blade(at, buffer, 0, FOOT, height * 0.7f, 0.27f, color, 0.4f * near);
            blade(at, buffer, 0, FOOT, height, 0.11f, color, near);
            blade(at, buffer, 0, FOOT, height * 0.8f, 0.04f, hot, near);
            for (int i = 0; i < 4; i++) {
                float way = Mth.frac(time * (0.016f + 0.003f * i) + i * 0.27f);
                float x = (i % 2 == 0 ? 1 : -1) * (0.06f + 0.025f * i);
                float bottom = FOOT + way * height * 0.7f;
                float shown = Mth.sin(way * Mth.PI) * 0.8f * near;
                // Pointed at both ends.
                piece(at, buffer, x, bottom, bottom + 0.25f, 0, 0.012f, hot, 0, shown);
                piece(at, buffer, x, bottom + 0.25f, bottom + 0.65f, 0.012f, 0, hot, shown, 0);
            }
        });
        pose.popPose();
    }

    /** Full at the foot, then thinner and fainter up to nothing. */
    private static void blade(PoseStack.Pose pose, VertexConsumer buffer, float x, float bottom, float height, float half,
                              int color, float alpha) {
        piece(pose, buffer, x, bottom, bottom + 0.12f, half * 0.6f, half, color, alpha * 0.6f, alpha);
        piece(pose, buffer, x, bottom + 0.12f, bottom + height * 0.45f, half, half * 0.62f, color, alpha, alpha * 0.8f);
        piece(pose, buffer, x, bottom + height * 0.45f, bottom + height, half * 0.62f, 0, color, alpha * 0.8f, 0);
    }

    private static void piece(PoseStack.Pose pose, VertexConsumer buffer, float x, float bottom, float top, float low,
                              float high, int color, float lowAlpha, float highAlpha) {
        int below = ARGB.color((int) (Mth.clamp(lowAlpha, 0, 1) * 255), color);
        int above = ARGB.color((int) (Mth.clamp(highAlpha, 0, 1) * 255), color);
        vertex(pose, buffer, x - low, bottom, 0, below, 0, 1);
        vertex(pose, buffer, x + low, bottom, 0, below, 1, 1);
        vertex(pose, buffer, x + high, top, 0, above, 1, 0);
        vertex(pose, buffer, x - high, top, 0, above, 0, 0);
    }

    /**
     * Small points of light drifting up, thick around the foot and fewer higher up. Each one takes a new place
     * and height every time it starts over, and twinkles on the way.
     */
    private static void sparks(PoseStack pose, SubmitNodeCollector collector, int color, int hot, int count, float height,
                               float near, float time, Quaternionf camera) {
        var right = camera.transform(new Vector3f(1, 0, 0));
        var up = camera.transform(new Vector3f(0, 1, 0));
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(SPARK, true), (at, buffer) -> {
            for (int i = 0; i < count; i++) {
                float run = time * (0.012f + 0.016f * random(i, 0)) + random(i, 1);
                int pass = (int) Math.floor(run);
                float way = run - pass;
                float reach = random(i, pass * 3 + 2);
                float angle = random(i, pass * 3 + 3) * Mth.TWO_PI + time * 0.02f;
                float wide = (0.07f + 0.36f * random(i, pass * 3 + 4)) * (1 - 0.6f * way);
                float x = Mth.cos(angle) * wide, z = Mth.sin(angle) * wide;
                float y = FOOT + way * height * (0.12f + 0.75f * reach * reach);
                float half = 0.013f + 0.025f * random(i, 5);
                float twinkle = 0.75f + 0.25f * Mth.sin(time * 0.6f + i * 2.1f);
                float alpha = Mth.clamp(way * 8, 0, 1) * Mth.clamp((1 - way) * 2.5f, 0, 1) * twinkle * near;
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
