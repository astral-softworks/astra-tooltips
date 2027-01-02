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

import java.util.ArrayList;
import java.util.List;

public final class HotbarTooltip {

    private static final int ENCHANTMENTS = 6;
    private static final long LINGER = 3000;
    private static final float EXIT = 200;
    private static final float RESIZE = 220;
    private static final TooltipManager.RenderState LOOK = new TooltipManager.RenderState();

    private static ItemStack last = ItemStack.EMPTY;
    private static long lastFrameTime;
    private static float visibility;
    private static float fromWidth;
    private static float fromHeight;
    private static float shownWidth;
    private static float shownHeight;
    private static long resizedAt;
    private static GuiGraphicsExtractor currentGraphics;
    private static List<ClientTooltipComponent> lines;
    private static Font font;
    private static int targetWidth;
    private static int targetHeight;
    private static int bottom;
    private static Component name;
    private static boolean expanded;
    private static long visibleUntil;
    private static boolean shiftWasDown;
    private static boolean holdingShift;

    public static void draw(GuiGraphicsExtractor graphics, Font font, ItemStack stack, Component name, int x, int y, int textWidth,
            int color) {
        var config = Config.get();
        if (!config.enabled || !config.hotbar) {
            graphics.textWithBackdrop(font, name, x, y, textWidth, color);
            return;
        }
        if (Minecraft.getInstance().screen instanceof AbstractContainerScreen<?>) return;

        long now = Util.getMillis();
        float delta = now - lastFrameTime;
        boolean gap = visibility <= 0;
        boolean fresh = gap || !config.animation;
        lastFrameTime = now;
        HotbarTooltip.font = font;
        HotbarTooltip.name = name;
        bottom = y + 8 - TooltipRenderer.getPaddingY();
        var before = lines;
        int beforeWidth = targetWidth, beforeHeight = targetHeight;
        boolean different = gap || !stack.is(last.getItem()) || !stack.getHoverName().equals(last.getHoverName());
        boolean pressed = isShiftPressed();
        if (different) {
            visibleUntil = 0;
            holdingShift = false;
        } else if ((pressed || holdingShift) && !LOOK.closing) {
            visibleUntil = now + LINGER;
            holdingShift = true;
        }
        boolean toggled = holdingShift != expanded;
        updateLayout(stack, holdingShift);

        var tier = Tier.of(stack);
        if (different) {
            LOOK.oldColor = fresh ? SigilTheme.getColor(stack, tier) : TooltipRenderer.mix(LOOK.oldColor, LOOK.color, LOOK.colorProgress);
            LOOK.colorProgress = fresh ? 1 : 0;
            if (fresh) {
                visibility = 0;
                LOOK.changedAt = now;
                LOOK.ripples.clear();
                LOOK.previousLines = null;
                LOOK.swapProgress = 1;
            } else if (LOOK.previousLines == null || !TooltipManager.isFirstHalf(LOOK.swapProgress)) {
                LOOK.previousLines = before;
                LOOK.previousWidth = beforeWidth;
                LOOK.previousHeight = beforeHeight;
                LOOK.previousTextAlpha = LOOK.swapProgress < 1 ? TooltipManager.getTextAlpha(LOOK.swapProgress) : 1;
                LOOK.swapProgress = 0;
                LOOK.changedAt = now + TooltipManager.getPopDelay();
            }
            if (config.animation) {
                if (LOOK.ripples.size() == 5) LOOK.ripples.removeFirst();
                var card = lines.getFirst() instanceof TooltipCard v ? v : null;
                LOOK.ripples.add(new TooltipManager.Ripple(now, TooltipRenderer.getPaddingX() + (card == null ? 10 : card.getFocusX()),
                        TooltipRenderer.getPaddingY() + (card == null ? 10 : card.getFocusY()), SigilTheme.getColor(stack, tier)));
            }
        }
        last = stack.copy();
        LOOK.tier = tier;
        LOOK.foil = Tier.hasFoil(stack);
        LOOK.color = SigilTheme.getColor(stack, tier);
        LOOK.colorProgress = Math.min(1, LOOK.colorProgress + delta / 180);

        if (!different) LOOK.swapProgress = Math.min(1, LOOK.swapProgress + Math.min(delta, 100) / TooltipManager.SWAP_TIME);

        LOOK.closing = now >= visibleUntil && ARGB.alpha(color) < 255;
        if (!config.animation) visibility = LOOK.closing ? 0 : 1;
        else if (LOOK.closing) visibility = Math.max(0, visibility - Math.min(delta, 40) / EXIT);
        else visibility = Math.min(1, visibility + Math.min(delta, 40) / 130);

        currentGraphics = graphics;
        if (fresh) {
            resizedAt = 0;
        } else if (different || toggled) {
            fromWidth = shownWidth;
            fromHeight = shownHeight;
            resizedAt = now;
        }
        float share = stack.isDamageableItem() ? 1 - stack.getDamageValue() / (float) stack.getMaxDamage() : 1;
        float wiggle = stack.isDamageableItem() ? 1 : 0;
        float ease = fresh ? 0 : (float) Math.exp(-delta / 110);
        LOOK.durability = share + (LOOK.durability - share) * ease;
        LOOK.durabilityVisibility = wiggle + (LOOK.durabilityVisibility - wiggle) * ease;

        render(graphics, now);
    }

    public static void endFrame(GuiGraphicsExtractor graphics) {
        if (currentGraphics == graphics) return;
        currentGraphics = graphics;
        if (visibility <= 0) return;
        var config = Config.get();
        long now = Util.getMillis();
        float delta = now - lastFrameTime;
        lastFrameTime = now;
        var minecraft = Minecraft.getInstance();
        boolean gone = !config.enabled || !config.hotbar || delta > 2000 || minecraft.screen instanceof AbstractContainerScreen<?>;
        var held = minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getMainHandItem();
        boolean same = !gone && held.is(last.getItem()) && held.getHoverName().equals(last.getHoverName());
        boolean pressed = isShiftPressed();
        if ((pressed || holdingShift) && same && !LOOK.closing) {
            visibleUntil = now + LINGER;
            holdingShift = true;
        }
        if (same && holdingShift != expanded) {
            updateLayout(last, holdingShift);
            fromWidth = shownWidth;
            fromHeight = shownHeight;
            resizedAt = config.animation ? now : 0;
        }
        boolean kept = same && now < visibleUntil;
        if (kept) visibility = config.animation ? Math.min(1, visibility + Math.min(delta, 40) / 130) : 1;
        else visibility = gone || !config.animation ? 0 : Math.max(0, visibility - Math.min(delta, 40) / EXIT);
        LOOK.closing = !kept;
        if (visibility > 0) render(graphics, now);
    }

    private static boolean isShiftPressed() {
        var minecraft = Minecraft.getInstance();
        boolean down = minecraft.screen == null && minecraft.hasShiftDown();
        boolean pressed = down && !shiftWasDown;
        shiftWasDown = down;
        if (!down) holdingShift = false;
        return pressed;
    }

    private static void updateLayout(ItemStack stack, boolean more) {
        expanded = more;
        var text = new ArrayList<ClientTooltipComponent>();
        text.add(ClientTooltipComponent.create(name.getVisualOrderText()));
        if (more) {
            var enchantments = EnchantmentText.sortByRarity(stack);
            for (var entry : enchantments.subList(0, Math.min(ENCHANTMENTS, enchantments.size()))) {
                text.add(ClientTooltipComponent.create(Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getVisualOrderText()));
            }
            int rest = enchantments.size() - ENCHANTMENTS;
            if (rest > 0) text.add(ClientTooltipComponent.create(Component.literal("+" + rest + " more").getVisualOrderText()));
        }
        lines = TooltipCard.wrap(stack, text, font, false, !more);
        targetWidth = 0;
        targetHeight = lines.size() == 1 ? -2 : 0;
        for (var line : lines) {
            targetWidth = Math.max(targetWidth, line.getWidth(font));
            targetHeight += line.getHeight(font);
        }
    }

    private static void render(GuiGraphicsExtractor graphics, long now) {
        float gone = Mth.square(1 - visibility);
        LOOK.alpha = LOOK.closing ? 1 - gone : visibility;
        if (LOOK.alpha <= 0.03f) return;
        float scale = LOOK.closing ? 1 - 0.25f * gone : 1;
        float p = resizedAt == 0 ? 1 : Mth.clamp((now - resizedAt) / RESIZE, 0, 1);
        float eased = 1 - (1 - p) * (1 - p);
        shownWidth = p < 1 ? Mth.lerp(eased, fromWidth, targetWidth) : targetWidth;
        shownHeight = p < 1 ? Mth.lerp(eased, fromHeight, targetHeight) : targetHeight;
        float drop = !Config.get().animation ? 0 : gone * (LOOK.closing ? 14 : 6);
        int left = (graphics.guiWidth() - targetWidth) / 2;
        int top = bottom - targetHeight;
        float center = graphics.guiWidth() / 2f;
        graphics.nextStratum();
        graphics.pose().pushMatrix();
        graphics.pose().translate(center, bottom + TooltipManager.snapToPixel(drop));
        graphics.pose().scale(scale, scale);
        graphics.pose().translate(-center, -bottom);
        TooltipManager.drawOverlay(graphics, LOOK, lines, font, left, top, targetWidth, targetHeight, shownWidth, shownHeight, now);
        graphics.pose().popMatrix();
    }
}
