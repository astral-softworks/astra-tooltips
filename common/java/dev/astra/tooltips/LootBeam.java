package dev.astra.tooltips;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.astra.tooltips.mixin.PipelineAccessor;
import dev.astra.tooltips.mixin.RenderTypeInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.HashMap;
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

        /** Whether the eyes have a clear line to it. */
        boolean astra$seen();

        void astra$beam(Kind kind, boolean runes, boolean seen);
    }

    private static final float FOOT = 0.03f;
    // How long the beam takes to show up when an item drops, in ticks.
    private static final float FADE = 12;

    private static final Identifier GLOW = light("glow");
    private static final Identifier STREAK = light("streak");
    private static final Identifier[] SPARKLES = frames("glitter_", 8);
    private static final Identifier[] GLYPHS = letters();
    private static final Identifier[] SKULLS = {particle("raid_omen")};

    // The same light once more, only where something stands in front of it.
    private static final Map<Identifier, RenderType> BEHIND = new HashMap<>();
    private static RenderPipeline behindPipeline;

    // The beam fades away between these two distances from the eyes, in blocks.
    private static final float FADES = 10;
    private static final float GONE = 14;

    private LootBeam() {}

    private static RenderType behind(Identifier texture) {
        if (behindPipeline == null) {
            behindPipeline = RenderPipeline.builder(PipelineAccessor.astra$beamSnippet())
                    .withLocation(Identifier.fromNamespaceAndPath("astra_tooltips", "pipeline/beam_behind"))
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN, false))
                    .build();
        }
        return BEHIND.computeIfAbsent(texture, v -> RenderTypeInvoker.astra$create("astra_beam_behind",
                RenderSetup.builder(behindPipeline).withTexture("Sampler0", v).sortOnUpload().createRenderSetup()));
    }

    /**
     * Whether nothing but trees, plants and the like stand between the eyes and the item. Then none of them may
     * cut into its light. Walls and hills still hide it.
     */
    public static boolean seen(ItemEntity item) {
        var eye = Minecraft.getInstance().gameRenderer.getMainCamera().position();
        var level = item.level();
        for (double up = 0.2; up <= 0.8; up += 0.3) {
            var to = item.position().add(0, up, 0);
            if (to.distanceToSqr(eye) > GONE * GONE) return false;
            boolean hidden = BlockGetter.traverseBlocks(eye, to, level, (world, at) -> {
                var block = world.getBlockState(at);
                return block.isSolidRender() && !block.is(BlockTags.LOGS) ? Boolean.TRUE : null;
            }, world -> Boolean.FALSE);
            if (!hidden) return true;
        }
        return false;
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
            case EPIC -> 3.6f;
            case ENCHANTED, CURSED -> 3.0f;
            default -> 2.6f;
        };
    }

    public static void submit(PoseStack pose, SubmitNodeCollector collector, Kind kind, boolean runes, boolean seen, float age, float phase,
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

        ground(pose, collector, color, bright, pulse, near, seen);
        shaft(pose, collector, color, bright, height, pulse, near, (float) Mth.atan2(toEyes.x, toEyes.z), seen);

        switch (kind) {
            case EPIC -> {
                helix(pose, collector, SPARKLES, bright, 2, 7, height, 0.34f, 0.13f, 0.18f, 0.012f, time, near, color, camera, seen);
                // A star beats at the top.
                icon(pose, collector, SPARKLES[7], 0, height * 0.78f, 0, 0.2f * pulse, bright, color, 0.9f * near, camera, seen);
            }
            case CURSED -> helix(pose, collector, SKULLS, 0xFFFFFF, 1, 5, height, 0.34f, -0.07f, 0.15f, 0.008f, time, near, color, camera, seen);
            default -> {
                // Enchanted things get the letters, everything else sparkles.
                if (!runes) helix(pose, collector, SPARKLES, bright, 1, 8, height, 0.3f, 0.11f, 0.16f, 0.010f, time, near, color, camera, seen);
            }
        }
        if (runes && kind != Kind.CURSED) helix(pose, collector, GLYPHS, bright, 2, 5, height, 0.42f, 0.09f, 0.15f, 0.007f, time, near, color, camera, seen);
    }

    /** A soft pool of light under the item, hot in the middle. */
    private static void ground(PoseStack pose, SubmitNodeCollector collector, int color, int bright, float pulse, float near,
                               boolean seen) {
        // Snow and the like lie over the ground the item rests on.
        if (seen) collector.submitCustomGeometry(pose, behind(GLOW), (at, buffer) -> flat(at, buffer, FOOT, 0.85f * pulse, color, 0.55f * near));
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(GLOW, true), (at, buffer) -> {
            flat(at, buffer, FOOT, 0.85f * pulse, color, 0.9f * near);
            flat(at, buffer, FOOT + 0.004f, 0.36f, bright, 0.85f * near);
        });
    }

    /** A shaft of light narrowing to a point, turned to face the eyes: a wide haze, the beam and a hot core. */
    private static void shaft(PoseStack pose, SubmitNodeCollector collector, int color, int bright, float height, float pulse,
                              float near, float yaw, boolean seen) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(yaw));
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(STREAK, true), (at, buffer) -> {
            blade(at, buffer, height * 0.75f, 0.34f * pulse, color, 0.45f * near);
            blade(at, buffer, height, 0.13f * pulse, color, near);
            blade(at, buffer, height * 0.8f, 0.045f, bright, near);
        });
        if (seen) collector.submitCustomGeometry(pose, behind(STREAK), (at, buffer) -> {
            above(at, buffer, height * 0.75f, 0.34f * pulse, color, 0.45f * near);
            above(at, buffer, height, 0.13f * pulse, color, near);
            above(at, buffer, height * 0.8f, 0.045f, bright, near);
        });
        pose.popPose();
    }

    /** The part of a blade over the item itself, so the item isn't painted over. */
    private static void above(PoseStack.Pose pose, VertexConsumer buffer, float height, float half, int color, float alpha) {
        piece(pose, buffer, FOOT + 0.6f, FOOT + height * 0.45f, half * 0.95f, half * 0.62f, color, alpha, alpha * 0.8f);
        piece(pose, buffer, FOOT + height * 0.45f, FOOT + height, half * 0.62f, 0, color, alpha * 0.8f, 0);
    }

    /** Full at the foot, then thinner and fainter up to nothing. */
    private static void blade(PoseStack.Pose pose, VertexConsumer buffer, float height, float half, int color, float alpha) {
        piece(pose, buffer, FOOT, FOOT + 0.12f, half * 0.6f, half, color, alpha * 0.6f, alpha);
        piece(pose, buffer, FOOT + 0.12f, FOOT + height * 0.45f, half, half * 0.62f, color, alpha, alpha * 0.8f);
        piece(pose, buffer, FOOT + height * 0.45f, FOOT + height, half * 0.62f, 0, color, alpha * 0.8f, 0);
    }

    private static void piece(PoseStack.Pose pose, VertexConsumer buffer, float bottom, float top, float low, float high,
                              int color, float lowAlpha, float highAlpha) {
        int below = ARGB.color((int) (Mth.clamp(lowAlpha, 0, 1) * 255), color);
        int above = ARGB.color((int) (Mth.clamp(highAlpha, 0, 1) * 255), color);
        vertex(pose, buffer, -low, bottom, 0, below, 0, 1);
        vertex(pose, buffer, low, bottom, 0, below, 1, 1);
        vertex(pose, buffer, high, top, 0, above, 1, 0);
        vertex(pose, buffer, -high, top, 0, above, 0, 0);
    }

    /** A particle with its own light around it. */
    private static void icon(PoseStack pose, SubmitNodeCollector collector, Identifier art, float x, float y, float z,
                             float size, int color, int glow, float alpha, Quaternionf camera,
                             boolean seen) {
        sprite(pose, collector, GLOW, x, y, z, size * 2.4f, glow, alpha * 0.55f, camera, seen);
        sprite(pose, collector, art, x, y, z, size, color, alpha, camera, seen);
    }

    /**
     * Particles going round and up the beam, or down it for a speed below zero. Each one grows in at one end,
     * fades out at the other, and steps through the frames of its art on the way.
     */
    private static void helix(PoseStack pose, SubmitNodeCollector collector, Identifier[] art, int color, int strands, int each,
                              float height, float radius, float turn, float size, float speed, float time, float near,
                              int glow, Quaternionf camera, boolean seen) {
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
                icon(pose, collector, frame, Mth.cos(angle) * wide, 0.15f + up * height * 0.85f, Mth.sin(angle) * wide,
                        size * (0.6f + 0.4f * shown), color, glow, shown * near, camera, seen);
            }
        }
    }

    /** A particle that always faces the eyes. */
    private static void sprite(PoseStack pose, SubmitNodeCollector collector, Identifier art, float x, float y, float z,
                               float size, int color, float alpha, Quaternionf camera, boolean seen) {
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
        collector.submitCustomGeometry(pose, RenderTypes.beaconBeam(art, true), quad);
        if (seen) collector.submitCustomGeometry(pose, behind(art), quad);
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
