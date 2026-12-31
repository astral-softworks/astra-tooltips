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

/** Draws the chosen theme's panel where Jade would draw the box around what you are looking at. */
public final class JadePanel {

    /** Whether Jade is there at all. */
    static final boolean PRESENT = JadePanel.class.getClassLoader().getResource("snownee/jade/api/ui/BoxStyle.class") != null;
    // The panel reaches a little past Jade's own box, so its frame stays clear of the text.
    private static final int INSET = 2;
    // Jade fades its box to this by default. Ours has its own opacity setting instead.
    private static final float USUAL_ALPHA = 0.7f;

    /** The outermost box of the overlay being drawn. The boxes nested in it stay Jade's own. */
    public static Object box;

    private JadePanel() {}

    /** Whether Jade should stay away: the item you are aiming at already has a card of its own. */
    public static boolean hidden() {
        var config = Config.get();
        return config.enabled && config.jadeLook && LootCard.showing();
    }

    /** Returns whether the panel was drawn in place of Jade's. */
    public static boolean draw(GuiGraphicsExtractor graphics, Object element, float x, float y, float width, float height, float alpha) {
        var config = Config.get();
        if (element != box || !config.enabled || !config.jadeLook || width <= 2 * INSET || height <= 2 * INSET) return false;
        // Jade sits right against the top of the screen, and our frames need room there. Whatever it draws
        // next moves down with the panel, until it takes its own matrix off again.
        var pose = graphics.pose();
        float top = pose.transformPosition(x, y, new Vector2f()).y;
        float room = Painter.padY() - INSET + 2;
        if (top < room) pose.translate(0, (room - top) / pose.m11());
        var stack = lookedAt();
        var kind = Kind.of(stack);
        int across = Math.round(width) - 2 * INSET - 1, down = Math.round(height) - 2 * INSET - 1;
        Painter.bare();
        Painter.about(stack);
        Painter.draw(graphics, kind, false, config.color(kind), Math.round(x) + INSET, Math.round(y) + INSET, across, down,
                across / 2, down / 2, Math.min(1, alpha / USUAL_ALPHA), Util.getMillis());
        return true;
    }

    /** What the panel takes its rarity color from. */
    private static ItemStack lookedAt() {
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
