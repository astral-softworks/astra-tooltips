package dev.astra.tooltips;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** A slim beacon beam over each rare item lying around, in the color of its rarity. */
public final class LootBeam {

    /** What the item's render state carries over from the item to the drawing of it. */
    public interface Holder {
        int astra$beam();

        void astra$beam(int color);
    }

    private static final float FOOT = 0.05f;
    private static final float BODY = 0.8f;
    private static final float TIP = 2.6f;

    private LootBeam() {}

    /** Whether an item is worth a beam. */
    static boolean rare(ItemStack stack) {
        var kind = Kind.of(stack);
        return kind != Kind.COMMON && kind != Kind.UNCOMMON;
    }

    /** The beam's color for an item, or -1 for none. */
    public static int color(ItemStack stack) {
        var config = Config.get();
        return config.enabled && config.lootBeams && rare(stack) ? config.color(Kind.of(stack)) & 0xFFFFFF : -1;
    }

    public static void submit(PoseStack pose, SubmitNodeCollector collector, int color, float age, double distanceSquared) {
        // Thins out right in front of the eyes, where it would be in the way.
        float near = Mth.clamp(((float) Math.sqrt(distanceSquared) - 0.6f) / 2f, 0.25f, 1);
        boolean moving = Config.get().animation;
        float scroll = moving ? -age * 0.02f : 0;
        var type = RenderTypes.beaconBeam(BeaconRenderer.BEAM_LOCATION, true);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(moving ? age * 2.25f : 45));
        int core = Painter.mix(color, 0xFFFFFF, 0.45f);
        collector.submitCustomGeometry(pose, type, (at, buffer) -> {
            tube(at, buffer, 0.022f, core, 0.95f * near, scroll);
            tube(at, buffer, 0.075f, color, 0.38f * near, scroll);
        });
        pose.popPose();
    }

    /** Four sides, full up to the body and fading out to the tip. */
    private static void tube(PoseStack.Pose pose, VertexConsumer buffer, float radius, int color, float alpha, float scroll) {
        float[][] corners = {{-radius, -radius}, {radius, -radius}, {radius, radius}, {-radius, radius}};
        int solid = ARGB.color((int) (alpha * 255), color);
        int clear = ARGB.color(0, color);
        for (int side = 0; side < 4; side++) {
            var from = corners[side];
            var to = corners[(side + 1) % 4];
            wall(pose, buffer, from, to, FOOT, BODY, solid, solid, scroll);
            wall(pose, buffer, from, to, BODY, TIP, solid, clear, scroll);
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
