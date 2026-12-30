package dev.astra.tooltips;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.List;

public final class Hotbar {

    private static final int ENCHANTMENTS = 3;
    private static final float EXIT = 200;
    private static final float RESIZE = 220;
    private static final float ENTER = 260;
    private static final Tooltips.Look LOOK = new Tooltips.Look();

    private static ItemStack last = ItemStack.EMPTY;
    private static long time;
    private static float shown;
    private static float fromWidth;
    private static float fromHeight;
    private static float shownWidth;
    private static float shownHeight;
    private static long resized;
    private static GuiGraphicsExtractor handled;
    private static List<ClientTooltipComponent> lines;
    private static Font font;
    private static int targetWidth;
    private static int targetHeight;
    private static int bottom;

    public static void draw(GuiGraphicsExtractor graphics, Font font, ItemStack stack, Component name, int x, int y, int textWidth, int color) {
        var config = Config.get();
        if (!config.enabled || !config.hotbar) {
            graphics.textWithBackdrop(font, name, x, y, textWidth, color);
            return;
        }
        if (Minecraft.getInstance().screen instanceof AbstractContainerScreen<?>) return;

        long now = Util.getMillis();
        float delta = Math.min(now - time, 1000);
        boolean gap = delta > 300 || shown <= 0;
        boolean fresh = gap || !config.animation;
        time = now;
        Hotbar.font = font;
        bottom = y + 3;
        lines = Card.wrap(stack, lines(stack, name), font, false);
        targetWidth = 0;
        targetHeight = lines.size() == 1 ? -2 : 0;
        for (var line : lines) {
            targetWidth = Math.max(targetWidth, line.getWidth(font));
            targetHeight += line.getHeight(font);
        }

        boolean different = gap || !stack.is(last.getItem()) || !stack.getHoverName().equals(last.getHoverName());
        var kind = Kind.of(stack);
        if (different) {
            LOOK.oldColor = fresh ? config.color(kind) : Painter.mix(LOOK.oldColor, LOOK.color, LOOK.recolor);
            LOOK.recolor = fresh ? 1 : 0;
            LOOK.changed = now;
            if (gap) shown = 0;
            LOOK.ripples.clear();
            if (config.animation) {
                var card = lines.getFirst() instanceof Card v ? v : null;
                LOOK.ripples.add(new Tooltips.Ripple(now, 7 + (card == null ? 10 : card.focusX()), 6 + (card == null ? 10 : card.focusY()), config.color(kind)));
            }
        }
        last = stack.copy();
        LOOK.kind = kind;
        LOOK.foil = stack.hasFoil();
        LOOK.color = config.color(kind);
        LOOK.recolor = Math.min(1, LOOK.recolor + delta / 180);

        LOOK.leaving = ARGB.alpha(color) < 255;
        if (!config.animation) shown = LOOK.leaving ? 0 : 1;
        else if (LOOK.leaving) shown = Math.max(0, shown - Math.min(delta, 40) / EXIT);
        else shown = Math.min(1, shown + Math.min(delta, 40) / 130);

        handled = graphics;
        if (fresh) {
            resized = 0;
        } else if (different) {
            fromWidth = shownWidth;
            fromHeight = shownHeight;
            resized = now;
        }
        float share = stack.isDamageableItem() ? 1 - stack.getDamageValue() / (float) stack.getMaxDamage() : 1;
        float wiggle = stack.isDamageableItem() ? 1 : 0;
        float ease = fresh ? 0 : (float) Math.exp(-delta / 110);
        LOOK.level = share + (LOOK.level - share) * ease;
        LOOK.swing = wiggle + (LOOK.swing - wiggle) * ease;

        render(graphics, now);
    }

    public static void finish(GuiGraphicsExtractor graphics) {
        // NeoForge passes through two methods per frame, so only the first one counts.
        if (handled == graphics) return;
        handled = graphics;
        if (shown <= 0) return;
        var config = Config.get();
        long now = Util.getMillis();
        float delta = now - time;
        time = now;
        boolean gone = !config.enabled || !config.hotbar || !config.animation || delta > 300
                || Minecraft.getInstance().screen instanceof AbstractContainerScreen<?>;
        shown = gone ? 0 : Math.max(0, shown - Math.min(delta, 40) / EXIT);
        LOOK.leaving = true;
        if (shown > 0) render(graphics, now);
    }

    private static void render(GuiGraphicsExtractor graphics, long now) {
        float gone = Mth.square(1 - shown);
        LOOK.alpha = LOOK.leaving ? 1 - gone : shown;
        if (LOOK.alpha <= 0.03f) return;
        float scale = LOOK.leaving ? 1 - 0.25f * gone : 1;
        float p = resized == 0 ? 1 : Mth.clamp((now - resized) / RESIZE, 0, 1);
        float eased = 1 - (1 - p) * (1 - p);
        shownWidth = p < 1 ? Mth.lerp(eased, fromWidth, targetWidth) : targetWidth;
        shownHeight = p < 1 ? Mth.lerp(eased, fromHeight, targetHeight) : targetHeight;
        // A short squeeze and release marks every switch, also between cards of the same size.
        if (p < 1) scale *= 1 - 0.06f * Mth.sin(p * Mth.PI);
        float drop = !Config.get().animation ? 0 : gone * (LOOK.leaving ? 14 : 6);
        int left = (graphics.guiWidth() - targetWidth) / 2;
        int top = bottom - targetHeight;
        float center = graphics.guiWidth() / 2f;
        graphics.nextStratum();
        graphics.pose().pushMatrix();
        graphics.pose().translate(center, bottom + Tooltips.snap(drop));
        graphics.pose().scale(scale, scale);
        graphics.pose().translate(-center, -bottom);
        Tooltips.overlay(graphics, LOOK, lines, font, left, top, targetWidth, targetHeight, shownWidth, shownHeight, resized == 0 ? 1 : Mth.clamp((now - resized) / ENTER, 0, 1), now);
        graphics.pose().popMatrix();
    }

    private static List<ClientTooltipComponent> lines(ItemStack stack, Component name) {
        var lines = new ArrayList<ClientTooltipComponent>();
        lines.add(ClientTooltipComponent.create(name.getVisualOrderText()));
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        int count = 0;
        for (var entry : enchantments.entrySet()) {
            if (count++ == ENCHANTMENTS) break;
            lines.add(ClientTooltipComponent.create(Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getVisualOrderText()));
        }
        int more = enchantments.size() - ENCHANTMENTS;
        if (more > 0) lines.add(ClientTooltipComponent.create(Component.literal("+" + more + " more").getVisualOrderText()));
        return lines;
    }
}
