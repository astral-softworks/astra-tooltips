package dev.astra.tooltips;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The loot beam over a rare item lying around: a glowing streak of light in the color of its rarity over a soft
 * pool of it, with bits of the game's own particle art circling up. Each rarity has its own.
 */
public final class LootBeam {

    /** What the item's render state carries over from the item to the drawing of it. */
    public interface Holder {
        Kind astra$kind();

        /** Whether the item carries enchantments, which circle it as enchanting table letters. */
        boolean astra$runes();

        /** How far above the item's feet the ground it rests on looks to be. */
        float astra$ground();

        /** How far behind the item there is room for the beam to stand, in blocks. */
        float astra$behind();

        void astra$beam(Kind kind, boolean runes, float ground, float behind);
    }

    private static final float FOOT = 0.03f;
    // How much nearer the eyes the beam and its particles count as being, in blocks. Blocks beside or behind
    // them then can't cut into them, while anything really in front still hides them.
    private static final float PULL = 0.7f;
    // The beam stands this far behind its item, and up to this height keeps its real depth so the item covers it.
    private static final float BEHIND = 0.32f;
    private static final float ITEM_TOP = 0.75f;
    // How long the beam takes to show up when an item drops, in ticks.
    private static final float FADE = 12;

    private static final Identifier GLOW = light("glow");
    private static final Identifier STREAK = light("streak");
    private static final Identifier[] SPARKLES = frames("glitter_", 8);
    private static final Identifier[] GLYPHS = letters();
    private static final Identifier[] SKULLS = {particle("raid_omen")};

    // The beam fades away between these two distances from the eyes, in blocks.
    private static final float FADES = 10;
    private static final float GONE = 14;

    private record Later(PoseStack.Pose pose, SubmitNodeCollector.CustomGeometryRenderer shape) {}

    // What goes over what: pools, shafts, the halos of particles, and the particles themselves.
    private static final int POOL = 0, SHAFT = 1, HALO = 2, PARTICLE = 3;
    // Every change of texture costs a draw call, so all the beams of a frame are sorted by it. A pile of a hundred
    // drops then takes hardly more of them than one.
    private static final List<Map<RenderType, List<Later>>> LAYERS = List.of(new LinkedHashMap<>(), new LinkedHashMap<>(), new LinkedHashMap<>(), new LinkedHashMap<>());

    private LootBeam() {}

    private static void later(int layer, PoseStack pose, Identifier texture, SubmitNodeCollector.CustomGeometryRenderer shape) {
        LAYERS.get(layer).computeIfAbsent(RenderTypes.beaconBeam(texture, true), type -> new ArrayList<>()).add(new Later(pose.last().copy(), shape));
    }

    /**
     * Draws the frame's beams once the world is finished. Their light leaves no depth behind, so water, ice, glass
     * and clouds drawn afterwards would paint over it, even from behind.
     */
    public static void flush() {
        if (LAYERS.stream().allMatch(Map::isEmpty)) return;
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (var layer : LAYERS) {
            layer.forEach((type, shapes) -> {
                var buffer = buffers.getBuffer(type);
                for (var later : shapes) later.shape().render(later.pose(), buffer);
            });
            layer.clear();
        }
        buffers.endBatch();
    }

    /** Snow and the like look taller than what an item rests on, and would bury the pool of light. */
    public static float ground(ItemEntity item) {
        var at = item.blockPosition();
        var shape = item.level().getBlockState(at).getShape(item.level(), at, CollisionContext.empty());
        if (shape.isEmpty()) return 0;
        float above = (float) (at.getY() + shape.max(net.minecraft.core.Direction.Axis.Y) - item.getY());
        return above > 0 && above < 0.6f ? above : 0;
    }

    /** Room behind the item, or none when a wall is there and would swallow the foot of the beam. */
    public static float behind(ItemEntity item) {
        var eyes = Minecraft.getInstance().gameRenderer.getMainCamera().position();
        var away = item.position().subtract(eyes).multiply(1, 0, 1).normalize().scale(BEHIND);
        var at = net.minecraft.core.BlockPos.containing(item.position().add(away).add(0, 0.35, 0));
        return item.level().getBlockState(at).getCollisionShape(item.level(), at).isEmpty() ? BEHIND : 0;
    }

    /** The color to outline the item in, or 0 for none. Never for an item out of sight, which would show through walls. */
    public static int outline(ItemEntity item, Kind kind) {
        var eyes = Minecraft.getInstance().gameRenderer.getMainCamera().position();
        var middle = item.position().add(0, 0.3, 0);
        if (middle.distanceToSqr(eyes) > GONE * GONE) return 0;
        var hit = item.level().clip(new ClipContext(eyes, middle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, item));
        return hit.getType() == HitResult.Type.MISS ? 0xFF000000 | Config.get().color(kind) : 0;
    }

    private static Identifier light(String name) {
        return Identifier.fromNamespaceAndPath("astra_tooltips", "textures/loot/" + name + ".png");
    }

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
            case EPIC -> 3.4f;
            case ANCIENT -> 3.6f;
            case LEGENDARY -> 3.9f;
            case CURSED -> 3.0f;
            default -> 2.6f;
        };
    }

    public static void submit(PoseStack pose, Kind kind, boolean runes, float ground, float behind, float age, float phase,
                              Vec3 toEyes, Quaternionf camera) {
        var config = Config.get();
        int color = config.color(kind) & 0xFFFFFF;
        int bright = Painter.mix(color, 0xFFFFFF, 0.55f);
        // Thins out right in front of the eyes, where it would be in the way.
        float near = Mth.clamp(((float) toEyes.length() - 0.6f) / 2f, 0.3f, 1);
        boolean moving = config.animation;
        near *= Mth.clamp((GONE - (float) toEyes.length()) / (GONE - FADES), 0, 1);
        if (near <= 0) return;
        float time = moving ? age + phase * 20 : 30;
        // A new drop's beam simply fades in.
        if (moving) near *= Mth.clamp(age / FADE, 0, 1);
        float pulse = 1 + (moving ? 0.1f * Mth.sin(time * 0.12f) : 0);
        float height = height(kind);

        float yaw = (float) Mth.atan2(toEyes.x, toEyes.z);
        pose.pushPose();
        // The pool sits where the beam comes down.
        pose.translate(-Mth.sin(yaw) * behind, ground, -Mth.cos(yaw) * behind);
        ground(pose, color, bright, pulse, near);
        pose.popPose();

        // Drawn in the same place on the screen, only nearer: everything shrinks towards the eyes.
        float closer = Math.max(0.4f, 1 - PULL / Math.max((float) toEyes.length(), 0.001f));
        pose.pushPose();
        pose.translate(-Mth.sin(yaw) * behind, 0, -Mth.cos(yaw) * behind);
        // The foot keeps its real place, so the item is drawn over it. Higher up it is pulled nearer like the rest.
        float split = behind > 0 ? ITEM_TOP : 0;
        if (split > 0) shaft(pose, color, bright, height, pulse, near, yaw, 0, split);
        // Seen from the eyes, which have moved along with the beam's own place.
        double eyeX = toEyes.x + Mth.sin(yaw) * behind, eyeZ = toEyes.z + Mth.cos(yaw) * behind;
        pose.translate(eyeX * (1 - closer), toEyes.y * (1 - closer), eyeZ * (1 - closer));
        pose.scale(closer, closer, closer);
        shaft(pose, color, bright, height, pulse, near, yaw, split, height);

        switch (kind) {
            case EPIC, ANCIENT, LEGENDARY -> {
                helix(pose, SPARKLES, bright, 2, 7, height, 0.34f, 0.13f, 0.18f, 0.012f, time, near, color, camera);
                // A star beats at the top.
                icon(pose, SPARKLES[7], 0, height * 0.78f, 0, 0.2f * pulse, bright, color, 0.9f * near, camera);
            }
            case CURSED -> helix(pose, SKULLS, 0xFFFFFF, 1, 5, height, 0.34f, -0.07f, 0.15f, 0.008f, time, near, color, camera);
            default -> {
                // Enchanted things get the letters, everything else sparkles.
                if (!runes) helix(pose, SPARKLES, bright, 1, 8, height, 0.3f, 0.11f, 0.16f, 0.010f, time, near, color, camera);
            }
        }
        if (runes && kind != Kind.CURSED) helix(pose, GLYPHS, bright, 2, 5, height, 0.42f, 0.09f, 0.15f, 0.007f, time, near, color, camera);
        pose.popPose();
    }

    /** A soft pool of light under the item, hot in the middle. */
    private static void ground(PoseStack pose, int color, int bright, float pulse, float near) {
        later(POOL, pose, GLOW, (at, buffer) -> {
            flat(at, buffer, FOOT, 0.85f * pulse, color, 0.9f * near);
            flat(at, buffer, FOOT + 0.004f, 0.36f, bright, 0.85f * near);
        });
    }

    /** A shaft of light narrowing to a point, turned to face the eyes: the beam and a wide haze around it. */
    private static void shaft(PoseStack pose, int color, int bright, float height, float pulse,
                              float near, float yaw, float from, float to) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(yaw));
        later(SHAFT, pose, STREAK, (at, buffer) -> {
            blade(at, buffer, height * 0.75f, 0.34f * pulse, color, 0.45f * near, from, to);
            // One soft body of light: a separate thin core shows as a smeared line inside it.
            blade(at, buffer, height, 0.13f * pulse, Painter.mix(color, bright, 0.4f), near, from, to);
        });
        pose.popPose();
    }

    /** Widest just above the ground, then thinner and fainter up to nothing. Only the stretch asked for is drawn. */
    private static void blade(PoseStack.Pose pose, VertexConsumer buffer, float height, float half, int color, float alpha,
                              float from, float to) {
        float[] ups = {0, 0.3f, 0.6f, height * 0.45f, height};
        float[] halves = {half * 0.6f, half * 0.8f, half, half * 0.62f, 0};
        // Rises out of the pool of light without a cut off end.
        float[] alphas = {0, alpha * 0.8f, alpha, alpha * 0.8f, 0};
        for (int i = 0; i < 4; i++) {
            float bottom = Math.max(ups[i], from), top = Math.min(ups[i + 1], to);
            if (top <= bottom) continue;
            float low = (bottom - ups[i]) / (ups[i + 1] - ups[i]), high = (top - ups[i]) / (ups[i + 1] - ups[i]);
            piece(pose, buffer, FOOT + bottom, FOOT + top, Mth.lerp(low, halves[i], halves[i + 1]), Mth.lerp(high, halves[i], halves[i + 1]),
                    color, Mth.lerp(low, alphas[i], alphas[i + 1]), Mth.lerp(high, alphas[i], alphas[i + 1]));
        }
    }

    // A tapered quad bends its texture along the diagonal, which shows as a smeared line. Narrow strips hide that.
    private static final int STRIPS = 10;

    private static void piece(PoseStack.Pose pose, VertexConsumer buffer, float bottom, float top, float low, float high,
                              int color, float lowAlpha, float highAlpha) {
        int below = ARGB.color((int) (Mth.clamp(lowAlpha, 0, 1) * 255), color);
        int above = ARGB.color((int) (Mth.clamp(highAlpha, 0, 1) * 255), color);
        for (int i = 0; i < STRIPS; i++) {
            float u = i / (float) STRIPS, next = (i + 1) / (float) STRIPS;
            vertex(pose, buffer, low * (u * 2 - 1), bottom, 0, below, u, 1);
            vertex(pose, buffer, low * (next * 2 - 1), bottom, 0, below, next, 1);
            vertex(pose, buffer, high * (next * 2 - 1), top, 0, above, next, 0);
            vertex(pose, buffer, high * (u * 2 - 1), top, 0, above, u, 0);
        }
    }

    /** A particle with its own light around it. */
    private static void icon(PoseStack pose, Identifier art, float x, float y, float z,
                             float size, int color, int glow, float alpha, Quaternionf camera) {
        sprite(pose, GLOW, x, y, z, size * 2.4f, glow, alpha * 0.55f, camera);
        sprite(pose, art, x, y, z, size, color, alpha, camera);
    }

    /**
     * Particles going round and up the beam, or down it for a speed below zero. Each one grows in at one end,
     * fades out at the other, and steps through the frames of its art on the way.
     */
    private static void helix(PoseStack pose, Identifier[] art, int color, int strands, int each,
                              float height, float radius, float turn, float size, float speed, float time, float near,
                              int glow, Quaternionf camera) {
        if (height < 0.3f) return;
        for (int strand = 0; strand < strands; strand++) {
            for (int i = 0; i < each; i++) {
                float run = i / (float) each + time * Math.abs(speed);
                float way = Mth.frac(run);
                float up = speed < 0 ? 1 - way : way;
                float angle = time * turn + strand * Mth.TWO_PI / strands + up * 7;
                float wide = radius * (1 - 0.45f * up);
                float shown = Mth.clamp(way * 6, 0, 1) * Mth.clamp((1 - way) * 2.2f, 0, 1);
                // Glyphs change from pass to pass. Sparkles and souls play their frames once on the way.
                var frame = art == GLYPHS ? art[Math.floorMod((int) Math.floor(run) * 11 + i * 7 + strand * 13, art.length)]
                        : art == SPARKLES ? art[art.length - 1 - (int) (way * (art.length - 1))]
                        : art[(int) (way * (art.length - 1))];
                icon(pose, frame, Mth.cos(angle) * wide, 0.15f + up * height * 0.85f, Mth.sin(angle) * wide,
                        size * (0.6f + 0.4f * shown), color, glow, shown * near, camera);
            }
        }
    }

    /** A particle that always faces the eyes. */
    private static void sprite(PoseStack pose, Identifier art, float x, float y, float z,
                               float size, int color, float alpha, Quaternionf camera) {
        if (alpha <= 0.02f) return;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(camera);
        int tint = ARGB.color((int) (alpha * 255), color);
        SubmitNodeCollector.CustomGeometryRenderer quad = (at, buffer) -> {
            float half = size / 2;
            vertex(at, buffer, -half, -half, 0, tint, 0, 1);
            vertex(at, buffer, half, -half, 0, tint, 1, 1);
            vertex(at, buffer, half, half, 0, tint, 1, 0);
            vertex(at, buffer, -half, half, 0, tint, 0, 0);
        };
        later(art == GLOW ? HALO : PARTICLE, pose, art, quad);
        pose.popPose();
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
