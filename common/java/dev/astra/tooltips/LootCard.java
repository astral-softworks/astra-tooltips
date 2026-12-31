package dev.astra.tooltips;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The card over the rare item on the ground that you are aiming at. */
public final class LootCard {

    // Close enough to be worth reading, a few steps past where you could pick it up.
    private static final double RANGE = 6;
    // How far off the item the crosshair may be, in blocks.
    private static final double AIM = 0.45;
    // Clear space between the card and the item under it, in screen units.
    private static final int GAP = 18;
    private static final float IN = 140;
    private static final float OUT = 160;

    private static final class Shown {
        final Tooltips.Look look = new Tooltips.Look();
        ItemStack stack;
        Vec3 at;
        int count;
        float shown;
        boolean wanted;
    }

    // By entity id. More than one only while one card fades into the next.
    private static final Map<Integer, Shown> CARDS = new HashMap<>();
    private static Object level;
    private static int target = -1;
    private static long time;

    private LootCard() {}

    /** Whether an item on the ground has its card up. */
    static boolean showing() {
        return !CARDS.isEmpty();
    }

    public static void draw(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        var minecraft = Minecraft.getInstance();
        var config = Config.get();
        long now = Util.getMillis();
        float passed = Math.min(now - time, 100);
        time = now;
        if (level != minecraft.level) {
            CARDS.clear();
            level = minecraft.level;
        }
        if (!config.enabled || !config.lootBeams || minecraft.level == null || minecraft.player == null || minecraft.screen != null || minecraft.options.hideGui) {
            CARDS.clear();
            target = -1;
            return;
        }
        aim(minecraft, delta.getGameTimeDeltaPartialTick(false));
        CARDS.values().forEach(v -> v.shown = !config.animation ? v.wanted ? 1 : 0
                : Mth.clamp(v.shown + (v.wanted ? passed / IN : -passed / OUT), 0, 1));
        CARDS.values().removeIf(v -> !v.wanted && v.shown <= 0);
        // The one on its way out goes under the one coming in.
        CARDS.values().stream().filter(v -> !v.wanted).forEach(v -> card(graphics, minecraft, v, now));
        CARDS.values().stream().filter(v -> v.wanted).forEach(v -> card(graphics, minecraft, v, now));
    }

    /** Finds the rare item closest to the crosshair. */
    private static void aim(Minecraft minecraft, float partial) {
        CARDS.values().forEach(v -> v.wanted = false);
        var player = minecraft.player;
        var camera = minecraft.gameRenderer.getMainCamera();
        var eye = camera.position();
        var forward = new Vec3(camera.forwardVector().x(), camera.forwardVector().y(), camera.forwardVector().z());
        var near = minecraft.level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(RANGE),
                v -> LootBeam.rare(v.getItem()) && v.distanceToSqr(player) <= RANGE * RANGE);
        ItemEntity best = null;
        double closest = Double.MAX_VALUE;
        for (var item : near) {
            var foot = item.getPosition(partial);
            double off = Double.MAX_VALUE;
            // The item and the lower part of its beam both count.
            for (double up = 0.25; up <= 0.85; up += 0.2) {
                var to = foot.add(0, up, 0).subtract(eye);
                double along = to.dot(forward);
                if (along > 0.2) off = Math.min(off, to.subtract(forward.scale(along)).length());
            }
            // The one already picked holds on a little, so two close ones don't flicker.
            double reach = item.getId() == target ? AIM * 1.3 : AIM;
            double score = item.getId() == target ? off * 0.8 : off;
            if (off > reach || score >= closest) continue;
            // Nothing shows through walls.
            var hit = minecraft.level.clip(new ClipContext(eye, foot.add(0, 0.35, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) continue;
            best = item;
            closest = score;
        }
        target = best == null ? -1 : best.getId();
        if (best == null) return;
        var card = CARDS.computeIfAbsent(best.getId(), v -> new Shown());
        if (card.shown <= 0) card.look.changed = Util.getMillis();
        card.stack = best.getItem().copy();
        card.at = best.getPosition(partial).add(0, 0.75, 0);
        card.wanted = true;
        // A heap of the same thing counts as one.
        card.count = 0;
        for (var other : near) {
            if (other.distanceToSqr(best) < 2.25 && ItemStack.isSameItemSameComponents(other.getItem(), best.getItem())) card.count += other.getItem().getCount();
        }
    }

    private static void card(GuiGraphicsExtractor graphics, Minecraft minecraft, Shown card, long now) {
        var camera = minecraft.gameRenderer.getMainCamera();
        var away = card.at.subtract(camera.position());
        var forward = camera.forwardVector();
        float alpha = card.shown * (2 - card.shown);
        if (alpha <= 0.03f || away.x * forward.x() + away.y * forward.y() + away.z * forward.z() < 0.2) return;
        var point = minecraft.gameRenderer.projectPointToScreen(card.at);
        float x = (float) (point.x + 1) / 2 * graphics.guiWidth();
        float y = (float) (1 - point.y) / 2 * graphics.guiHeight();

        var stack = card.stack;
        var more = card.count > 1 ? " x" + card.count : "";
        var text = new ArrayList<ClientTooltipComponent>();
        // Only what decides whether it is worth picking up: the name and the enchantments.
        var name = stack.getStyledHoverName().copy().append(Component.literal(more));
        var config = Config.get();
        var rank = Kind.of(stack);
        if (rank != Kind.COMMON && config.theme != Theme.JADE) name = name.withColor(Painter.mix(config.color(rank), 0xFFFFFF, 0.2f) & 0xFFFFFF);
        text.add(ClientTooltipComponent.create(name.getVisualOrderText()));
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            var line = Enchantment.getFullname(entry.getKey(), entry.getIntValue());
            text.add(ClientTooltipComponent.create(line.getVisualOrderText()));
        }
        Card.more = more;
        List<ClientTooltipComponent> lines = Card.wrap(stack, text, minecraft.font, false, false);
        Card.more = "";
        int width = 0, height = lines.size() == 1 ? -2 : 0;
        for (var line : lines) {
            width = Math.max(width, line.getWidth(minecraft.font));
            height += line.getHeight(minecraft.font);
        }

        // The same size as the tooltips in the inventory.
        float scale = 1;
        float across = (width + 2 * Painter.padX()) * scale, down = (height + 2 * Painter.padY()) * scale;
        // Stays on the screen when the item is close or near an edge.
        x = Mth.clamp(x, across / 2 + 2, Math.max(across / 2 + 2, graphics.guiWidth() - across / 2 - 2));
        float bottom = Mth.clamp(y - GAP, down + 2, Math.max(down + 2, graphics.guiHeight() - 2));

        var kind = Kind.of(stack);
        var look = card.look;
        look.kind = kind;
        look.foil = Kind.foil(stack);
        look.color = look.oldColor = Config.get().color(kind);
        look.alpha = alpha;
        look.level = stack.isDamageableItem() ? 1 - stack.getDamageValue() / (float) stack.getMaxDamage() : 1;
        look.swing = stack.isDamageableItem() ? 1 : 0;
        look.leaving = !card.wanted;
        look.quiet = true;

        float pixel = Tooltips.pixel();
        float grow = scale * (0.9f + 0.1f * alpha);
        graphics.nextStratum();
        graphics.pose().pushMatrix();
        graphics.pose().translate(Math.round(x / pixel) * pixel, Math.round(bottom / pixel) * pixel);
        graphics.pose().scale(grow, grow);
        Tooltips.overlay(graphics, look, lines, minecraft.font, -width / 2, -height - Painter.padY(), width, height, width, height, now);
        graphics.pose().popMatrix();
    }
}
