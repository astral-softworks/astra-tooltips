package dev.astra.tooltips;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class LootBeam {

    public interface Holder {
        Tier astra$kind();

        boolean astra$runes();

        float astra$ground();

        float astra$behind();

        void astra$beam(Tier tier, boolean runes, float ground, float behind);
    }

    private static final float FOOT = 0.03f;
    private static final float PULL = 0.7f;
    private static final float BEHIND = 0.32f;
    private static final float ITEM_TOP = 0.75f;
    private static final float FADE = 12;

    private static final Identifier GLOW = lightTexture("glow");
    private static final Identifier STREAK = lightTexture("streak");
    private static final Identifier[] SPARKLES = particleFrames("glitter_", 8);
    private static final Identifier[] GLYPHS = glyphTextures();
    private static final Identifier[] SKULLS = {particleTexture("raid_omen")};

    private static final float FADES = 10;
    private static final float GONE = 14;

    private record QueuedShape(PoseStack.Pose pose, SubmitNodeCollector.CustomGeometryRenderer shape) {}

    private static final int POOL = 0, SHAFT = 1, HALO = 2, PARTICLE = 3;
    private static final List<Map<RenderType,
            List<QueuedShape>>> LAYERS = List.of(new LinkedHashMap<>(), new LinkedHashMap<>(), new LinkedHashMap<>(),
            new LinkedHashMap<>());

    private LootBeam() {}

    private static void queueShape(int layer, PoseStack pose, Identifier texture, SubmitNodeCollector.CustomGeometryRenderer shape) {
        LAYERS.get(layer).computeIfAbsent(RenderTypes.beaconBeam(texture, true),
                type -> new ArrayList<>()).add(new QueuedShape(pose.last().copy(), shape));
    }

    public static void renderQueued() {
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

    public static float ground(ItemEntity item) {
        var at = item.blockPosition();
        var shape = item.level().getBlockState(at).getShape(item.level(), at, CollisionContext.empty());
        if (shape.isEmpty()) return 0;
        float above = (float) (at.getY() + shape.max(Direction.Axis.Y) - item.getY());
        return above > 0 && above < 0.6f ? above : 0;
    }

    public static float getBehindOffset(ItemEntity item) {
        var eyes = Minecraft.getInstance().gameRenderer.getMainCamera().position();
        var away = item.position().subtract(eyes).multiply(1, 0, 1).normalize().scale(BEHIND);
        var at = BlockPos.containing(item.position().add(away).add(0, 0.35, 0));
        return item.level().getBlockState(at).getCollisionShape(item.level(), at).isEmpty() ? BEHIND : 0;
    }

    public static int getOutlineColor(ItemEntity item, Tier tier) {
        var eyes = Minecraft.getInstance().gameRenderer.getMainCamera().position();
        var middle = item.position().add(0, 0.3, 0);
        if (middle.distanceToSqr(eyes) > GONE * GONE) return 0;
        var hit = item.level().clip(new ClipContext(eyes, middle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, item));
        return hit.getType() == HitResult.Type.MISS ? 0xFF000000 | Config.get().color(tier) : 0;
    }

    private static Identifier lightTexture(String name) {
        return Identifier.fromNamespaceAndPath("astra_tooltips", "textures/loot/" + name + ".png");
    }

    private static Identifier particleTexture(String name) {
        return Identifier.withDefaultNamespace("textures/particle/" + name + ".png");
    }

    private static Identifier[] particleFrames(String name, int count) {
        var frames = new Identifier[count];
        for (int i = 0; i < count; i++) frames[i] = particleTexture(name + i);
        return frames;
    }

    private static Identifier[] glyphTextures() {
        var letters = new Identifier[26];
        for (int i = 0; i < 26; i++) letters[i] = particleTexture("sga_" + (char) ('a' + i));
        return letters;
    }

    static boolean isRare(ItemStack stack) {
        var tier = Tier.of(stack);
        return tier != Tier.COMMON && tier != Tier.UNCOMMON;
    }

    public static Tier getTier(ItemStack stack) {
        var config = Config.get();
        return config.enabled && config.lootBeams && isRare(stack) ? Tier.of(stack) : null;
    }

    public static boolean hasRunes(ItemStack stack) {
        return !EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty();
    }

    private static float getBeamHeight(Tier tier) {
        return switch (tier) {
            case EPIC -> 3.4f;
            case ANCIENT -> 3.6f;
            case LEGENDARY -> 3.9f;
            case CURSED -> 3.0f;
            default -> 2.6f;
        };
    }

    public static void submit(PoseStack pose, Tier tier, boolean runes, float ground, float behind, float age, float phase,
                              Vec3 toEyes, Quaternionf camera) {
        var config = Config.get();
        int color = config.color(tier) & 0xFFFFFF;
        int bright = TooltipRenderer.mix(color, 0xFFFFFF, 0.55f);
        float near = Mth.clamp(((float) toEyes.length() - 0.6f) / 2f, 0.3f, 1);
        boolean moving = config.animation;
        near *= Mth.clamp((GONE - (float) toEyes.length()) / (GONE - FADES), 0, 1);
        if (near <= 0) return;
        float time = moving ? age + phase * 20 : 30;
        if (moving) near *= Mth.clamp(age / FADE, 0, 1);
        float pulse = 1 + (moving ? 0.1f * Mth.sin(time * 0.12f) : 0);
        float height = getBeamHeight(tier);

        float yaw = (float) Mth.atan2(toEyes.x, toEyes.z);
        pose.pushPose();
        pose.translate(-Mth.sin(yaw) * behind, ground, -Mth.cos(yaw) * behind);
        ground(pose, color, bright, pulse, near);
        pose.popPose();

        float closer = Math.max(0.4f, 1 - PULL / Math.max((float) toEyes.length(), 0.001f));
        pose.pushPose();
        pose.translate(-Mth.sin(yaw) * behind, 0, -Mth.cos(yaw) * behind);
        float split = behind > 0 ? ITEM_TOP : 0;
        if (split > 0) shaft(pose, color, bright, height, pulse, near, yaw, 0, split);
        double eyeX = toEyes.x + Mth.sin(yaw) * behind, eyeZ = toEyes.z + Mth.cos(yaw) * behind;
        pose.translate(eyeX * (1 - closer), toEyes.y * (1 - closer), eyeZ * (1 - closer));
        pose.scale(closer, closer, closer);
        shaft(pose, color, bright, height, pulse, near, yaw, split, height);

        switch (tier) {
            case EPIC, ANCIENT, LEGENDARY -> {
                helix(pose, SPARKLES, bright, 2, 7, height, 0.34f, 0.13f, 0.18f, 0.012f, time, near, color, camera);
                icon(pose, SPARKLES[7], 0, height * 0.78f, 0, 0.2f * pulse, bright, color, 0.9f * near, camera);
            }
            case CURSED -> helix(pose, SKULLS, 0xFFFFFF, 1, 5, height, 0.34f, -0.07f, 0.15f, 0.008f, time, near, color, camera);
            default -> {
                if (!runes) helix(pose, SPARKLES, bright, 1, 8, height, 0.3f, 0.11f, 0.16f, 0.010f, time, near, color, camera);
            }
        }
        if (runes && tier != Tier.CURSED) helix(pose, GLYPHS, bright, 2, 5, height, 0.42f, 0.09f, 0.15f, 0.007f, time, near, color, camera);
        pose.popPose();
    }

    private static void ground(PoseStack pose, int color, int bright, float pulse, float near) {
        queueShape(POOL, pose, GLOW, (at, buffer) -> {
            addFlatQuad(at, buffer, FOOT, 0.85f * pulse, color, 0.9f * near);
            addFlatQuad(at, buffer, FOOT + 0.004f, 0.36f, bright, 0.85f * near);
        });
    }

    private static void shaft(PoseStack pose, int color, int bright, float height, float pulse,
                              float near, float yaw, float from, float to) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(yaw));
        queueShape(SHAFT, pose, STREAK, (at, buffer) -> {
            blade(at, buffer, height * 0.75f, 0.34f * pulse, color, 0.45f * near, from, to);
            blade(at, buffer, height, 0.13f * pulse, TooltipRenderer.mix(color, bright, 0.4f), near, from, to);
        });
        pose.popPose();
    }

    private static void blade(PoseStack.Pose pose, VertexConsumer buffer, float height, float half, int color, float alpha,
                              float from, float to) {
        float[] ups = {0, 0.3f, 0.6f, height * 0.45f, height};
        float[] halves = {half * 0.6f, half * 0.8f, half, half * 0.62f, 0};
        float[] alphas = {0, alpha * 0.8f, alpha, alpha * 0.8f, 0};
        for (int i = 0; i < 4; i++) {
            float bottom = Math.max(ups[i], from), top = Math.min(ups[i + 1], to);
            if (top <= bottom) continue;
            float low = (bottom - ups[i]) / (ups[i + 1] - ups[i]), high = (top - ups[i]) / (ups[i + 1] - ups[i]);
            piece(pose, buffer, FOOT + bottom, FOOT + top, Mth.lerp(low, halves[i], halves[i + 1]),
                    Mth.lerp(high, halves[i], halves[i + 1]),
                    color, Mth.lerp(low, alphas[i], alphas[i + 1]), Mth.lerp(high, alphas[i], alphas[i + 1]));
        }
    }

    private static final int STRIPS = 10;

    private static void piece(PoseStack.Pose pose, VertexConsumer buffer, float bottom, float top, float low, float high,
                              int color, float lowAlpha, float highAlpha) {
        int below = ARGB.color((int) (Mth.clamp(lowAlpha, 0, 1) * 255), color);
        int above = ARGB.color((int) (Mth.clamp(highAlpha, 0, 1) * 255), color);
        for (int i = 0; i < STRIPS; i++) {
            float u = i / (float) STRIPS, next = (i + 1) / (float) STRIPS;
            addVertex(pose, buffer, low * (u * 2 - 1), bottom, 0, below, u, 1);
            addVertex(pose, buffer, low * (next * 2 - 1), bottom, 0, below, next, 1);
            addVertex(pose, buffer, high * (next * 2 - 1), top, 0, above, next, 0);
            addVertex(pose, buffer, high * (u * 2 - 1), top, 0, above, u, 0);
        }
    }

    private static void icon(PoseStack pose, Identifier art, float x, float y, float z,
                             float size, int color, int glow, float alpha, Quaternionf camera) {
        sprite(pose, GLOW, x, y, z, size * 2.4f, glow, alpha * 0.55f, camera);
        sprite(pose, art, x, y, z, size, color, alpha, camera);
    }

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
                var frame = art == GLYPHS ? art[Math.floorMod((int) Math.floor(run) * 11 + i * 7 + strand * 13, art.length)]
                        : art == SPARKLES ? art[art.length - 1 - (int) (way * (art.length - 1))]
                        : art[(int) (way * (art.length - 1))];
                icon(pose, frame, Mth.cos(angle) * wide, 0.15f + up * height * 0.85f, Mth.sin(angle) * wide,
                        size * (0.6f + 0.4f * shown), color, glow, shown * near, camera);
            }
        }
    }

    private static void sprite(PoseStack pose, Identifier art, float x, float y, float z,
                               float size, int color, float alpha, Quaternionf camera) {
        if (alpha <= 0.02f) return;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(camera);
        int tint = ARGB.color((int) (alpha * 255), color);
        SubmitNodeCollector.CustomGeometryRenderer quad = (at, buffer) -> {
            float half = size / 2;
            addVertex(at, buffer, -half, -half, 0, tint, 0, 1);
            addVertex(at, buffer, half, -half, 0, tint, 1, 1);
            addVertex(at, buffer, half, half, 0, tint, 1, 0);
            addVertex(at, buffer, -half, half, 0, tint, 0, 0);
        };
        queueShape(art == GLOW ? HALO : PARTICLE, pose, art, quad);
        pose.popPose();
    }

    private static void addFlatQuad(PoseStack.Pose pose, VertexConsumer buffer, float y, float half, int color, float alpha) {
        int tint = ARGB.color((int) (Mth.clamp(alpha, 0, 1) * 255), color);
        addVertex(pose, buffer, -half, y, -half, tint, 0, 0);
        addVertex(pose, buffer, -half, y, half, tint, 0, 1);
        addVertex(pose, buffer, half, y, half, tint, 1, 1);
        addVertex(pose, buffer, half, y, -half, tint, 1, 0);
    }

    private static void addVertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, int color, float u, float v) {
        buffer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
