package dev.astra.tooltips;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.joml.Vector2f;

public final class JadeIntegration {

    static final boolean PRESENT = JadeIntegration.class.getClassLoader().getResource("snownee/jade/api/ui/BoxStyle.class") != null;
    private static final int INSET = 2;
    private static final float USUAL_ALPHA = 0.7f;

    public static Object box;

    private static final float[] PLACE = new float[4];

    private JadeIntegration() {}

    public static boolean isHidden() {
        var config = Config.get();
        return config.enabled && config.jadeLook && LootTooltip.isShowing();
    }

    public static boolean draw(GuiGraphicsExtractor graphics, Object element, float x, float y, float width, float height, float alpha) {
        var config = Config.get();
        if (element != box || !config.enabled || !config.jadeLook || width <= 2 * INSET || height <= 2 * INSET) return false;
        var pose = graphics.pose();
        float top = pose.transformPosition(x, y, new Vector2f()).y;
        float room = TooltipRenderer.getPaddingY() - INSET + 2;
        if (top < room) pose.translate(0, (room - top) / pose.m11());
        var stack = getTargetStack();
        var tier = Tier.of(stack);
        float unit = Minecraft.getInstance().getWindow().getGuiScale() * pose.m00();
        float middle = updatePosition(0, (x + width / 2) * unit) / unit, upper = updatePosition(1, y * unit) / unit;
        float half = updatePosition(2, width / 2 * unit) / unit, tall = updatePosition(3, height * unit) / unit;
        float across = 2 * half - 2 * INSET - 1, down = tall - 2 * INSET - 1;
        pose.pushMatrix();
        pose.translate(middle - half + INSET, upper + INSET);
        TooltipRenderer.skipEffects();
        TooltipRenderer.setItem(stack);
        TooltipRenderer.draw(graphics, tier, false, SigilTheme.getColor(stack, tier), 0, 0, across, down,
                (int) across / 2, (int) down / 2, Math.min(1, alpha / USUAL_ALPHA), Util.getMillis());
        pose.popMatrix();
        return true;
    }

    private static float updatePosition(int index, float value) {
        if (Math.abs(value - PLACE[index]) > 0.75f) PLACE[index] = Math.round(value);
        return PLACE[index];
    }

    private static ItemStack getTargetStack() {
        var minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.hitResult instanceof BlockHitResult block) {
            return new ItemStack(minecraft.level.getBlockState(block.getBlockPos()).getBlock().asItem());
        }
        if (minecraft.hitResult instanceof EntityHitResult hit) {
            if (hit.getEntity() instanceof ItemEntity item) return item.getItem();
            if (hit.getEntity() instanceof ItemFrame frame) return frame.getItem();
        }
        return ItemStack.EMPTY;
    }
}
