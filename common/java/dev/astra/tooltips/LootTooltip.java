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

public final class LootTooltip {

    private static final double RANGE = 6;
    private static final double AIM = 0.45;
    private static final int GAP = 18;
    private static final float IN = 140;
    private static final float OUT = 160;

    private static final class TrackedItem {
        final TooltipManager.RenderState look = new TooltipManager.RenderState();
        ItemStack stack;
        Vec3 at;
        float shown;
        boolean wanted;
    }

    private static final Map<Integer, TrackedItem> CARDS = new HashMap<>();
    private static Object level;
    private static int target = -1;
    private static long time;

    private LootTooltip() {}

    static boolean isShowing() {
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
        if (!config.enabled || !config.lootBeams || minecraft.level == null || minecraft.player == null || minecraft.screen != null
                || minecraft.options.hideGui) {
            CARDS.clear();
            target = -1;
            return;
        }
        updateTarget(minecraft, delta.getGameTimeDeltaPartialTick(false));
        CARDS.values().forEach(v -> v.shown = !config.animation ? v.wanted ? 1 : 0
                : Mth.clamp(v.shown + (v.wanted ? passed / IN : -passed / OUT), 0, 1));
        CARDS.values().removeIf(v -> !v.wanted && v.shown <= 0);
        CARDS.values().stream().filter(v -> !v.wanted).forEach(v -> drawCard(graphics, minecraft, v, now));
        CARDS.values().stream().filter(v -> v.wanted).forEach(v -> drawCard(graphics, minecraft, v, now));
    }

    private static void updateTarget(Minecraft minecraft, float partial) {
        CARDS.values().forEach(v -> v.wanted = false);
        var player = minecraft.player;
        var camera = minecraft.gameRenderer.getMainCamera();
        var eye = camera.position();
        var forward = new Vec3(camera.forwardVector().x(), camera.forwardVector().y(), camera.forwardVector().z());
        var near = minecraft.level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(RANGE),
                v -> LootBeam.isRare(v.getItem()) && v.distanceToSqr(player) <= RANGE * RANGE);
        ItemEntity best = null;
        double closest = Double.MAX_VALUE;
        for (var item : near) {
            var foot = item.getPosition(partial);
            double off = Double.MAX_VALUE;
            for (double up = 0.25; up <= 0.85; up += 0.2) {
                var to = foot.add(0, up, 0).subtract(eye);
                double along = to.dot(forward);
                if (along > 0.2) off = Math.min(off, to.subtract(forward.scale(along)).length());
            }
            double reach = item.getId() == target ? AIM * 1.3 : AIM;
            double score = item.getId() == target ? off * 0.8 : off;
            if (off > reach || score >= closest) continue;
            var hit = minecraft.level.clip(new ClipContext(eye, foot.add(0, 0.35, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                    player));
            if (hit.getType() != HitResult.Type.MISS) continue;
            best = item;
            closest = score;
        }
        target = best == null ? -1 : best.getId();
        if (best == null) return;
        var card = CARDS.computeIfAbsent(best.getId(), v -> new TrackedItem());
        if (card.shown <= 0) card.look.changedAt = Util.getMillis();
        card.stack = best.getItem().copy();
        card.at = best.getPosition(partial).add(0, 0.75, 0);
        card.wanted = true;
    }

    private static void drawCard(GuiGraphicsExtractor graphics, Minecraft minecraft, TrackedItem card, long now) {
        var camera = minecraft.gameRenderer.getMainCamera();
        var away = card.at.subtract(camera.position());
        var forward = camera.forwardVector();
        float alpha = card.shown * (2 - card.shown);
        if (alpha <= 0.03f || away.x * forward.x() + away.y * forward.y() + away.z * forward.z() < 0.2) return;
        var point = minecraft.gameRenderer.projectPointToScreen(card.at);
        float x = (float) (point.x + 1) / 2 * graphics.guiWidth();
        float y = (float) (1 - point.y) / 2 * graphics.guiHeight();

        var stack = card.stack;
        var more = stack.getCount() > 1 ? " x" + stack.getCount() : "";
        var text = new ArrayList<ClientTooltipComponent>();
        var name = stack.getStyledHoverName().copy().append(Component.literal(more));
        var config = Config.get();
        var rank = Tier.of(stack);
        if (rank != Tier.COMMON && config.theme != TooltipTheme.JADE) name = name.withColor(TooltipRenderer.mix(config.color(rank),
                0xFFFFFF, 0.2f) & 0xFFFFFF);
        text.add(ClientTooltipComponent.create(name.getVisualOrderText()));
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            var line = Enchantment.getFullname(entry.getKey(), entry.getIntValue());
            text.add(ClientTooltipComponent.create(line.getVisualOrderText()));
        }
        TooltipCard.titleSuffix = more;
        List<ClientTooltipComponent> lines = TooltipCard.wrap(stack, text, minecraft.font, false, false);
        TooltipCard.titleSuffix = "";
        int width = 0, height = lines.size() == 1 ? -2 : 0;
        for (var line : lines) {
            width = Math.max(width, line.getWidth(minecraft.font));
            height += line.getHeight(minecraft.font);
        }

        float scale = 1;
        float across = (width + 2 * TooltipRenderer.getPaddingX()) * scale, down = (height + 2 * TooltipRenderer.getPaddingY()) * scale;
        x = Mth.clamp(x, across / 2 + 2, Math.max(across / 2 + 2, graphics.guiWidth() - across / 2 - 2));
        float bottom = Mth.clamp(y - GAP, down + 2, Math.max(down + 2, graphics.guiHeight() - 2));

        var tier = Tier.of(stack);
        var look = card.look;
        look.tier = tier;
        look.foil = Tier.hasFoil(stack);
        look.color = look.oldColor = SigilTheme.getColor(stack, tier);
        look.alpha = alpha;
        look.durability = stack.isDamageableItem() ? 1 - stack.getDamageValue() / (float) stack.getMaxDamage() : 1;
        look.durabilityVisibility = stack.isDamageableItem() ? 1 : 0;
        look.closing = !card.wanted;
        look.secondary = true;

        float pixel = TooltipManager.getPixelSize();
        float grow = scale * (0.9f + 0.1f * alpha);
        graphics.nextStratum();
        graphics.pose().pushMatrix();
        graphics.pose().translate(Math.round(x / pixel) * pixel, Math.round(bottom / pixel) * pixel);
        graphics.pose().scale(grow, grow);
        TooltipManager.drawOverlay(graphics, look, lines, minecraft.font, -width / 2, -height - TooltipRenderer.getPaddingY(), width,
                height, width, height, now);
        graphics.pose().popMatrix();
    }
}
