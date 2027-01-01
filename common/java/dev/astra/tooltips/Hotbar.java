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

public final class Hotbar {

    private static final int ENCHANTMENTS = 6;
    // How long the card stays up after Shift is let go.
    private static final long LINGER = 3000;
    private static final float EXIT = 200;
    private static final float RESIZE = 220;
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
    private static Component name;
    private static boolean expanded;
    private static long until;
    private static boolean shift;
    // Shift was pressed for this card and is still down.
    private static boolean holding;

    public static void draw(GuiGraphicsExtractor graphics, Font font, ItemStack stack, Component name, int x, int y, int textWidth, int color) {
        var config = Config.get();
        if (!config.enabled || !config.hotbar) {
            graphics.textWithBackdrop(font, name, x, y, textWidth, color);
            return;
        }
        if (Minecraft.getInstance().screen instanceof AbstractContainerScreen<?>) return;

        long now = Util.getMillis();
        float delta = now - time;
        boolean gap = shown <= 0;
        boolean fresh = gap || !config.animation;
        time = now;
        Hotbar.font = font;
        Hotbar.name = name;
        bottom = y + 8 - Painter.padY();
        var before = lines;
        int beforeWidth = targetWidth, beforeHeight = targetHeight;
        boolean different = gap || !stack.is(last.getItem()) || !stack.getHoverName().equals(last.getHoverName());
        boolean pressed = pressed();
        // Every new card starts out brief. Once it is on its way out, Shift no longer reaches it.
        if (different) {
            until = 0;
            holding = false;
        } else if ((pressed || holding) && !LOOK.leaving) {
            until = now + LINGER;
            holding = true;
        }
        // The extra lines only show while Shift is down.
        boolean toggled = holding != expanded;
        layout(stack, holding);

        var kind = Kind.of(stack);
        if (different) {
            LOOK.oldColor = fresh ? Sigil.color(stack, kind) : Painter.mix(LOOK.oldColor, LOOK.color, LOOK.recolor);
            LOOK.recolor = fresh ? 1 : 0;
            if (fresh) {
                shown = 0;
                LOOK.changed = now;
                LOOK.ripples.clear();
                LOOK.past = null;
                LOOK.swap = 1;
            } else if (LOOK.past == null || !Tooltips.early(LOOK.swap)) {
                LOOK.past = before;
                LOOK.pastWidth = beforeWidth;
                LOOK.pastHeight = beforeHeight;
                LOOK.pastInk = LOOK.swap < 1 ? Tooltips.inkOf(LOOK.swap) : 1;
                LOOK.swap = 0;
                LOOK.changed = now + Tooltips.popDelay();
            }
            if (config.animation) {
                if (LOOK.ripples.size() == 5) LOOK.ripples.removeFirst();
                var card = lines.getFirst() instanceof Card v ? v : null;
                LOOK.ripples.add(new Tooltips.Ripple(now, Painter.padX() + (card == null ? 10 : card.focusX()), Painter.padY() + (card == null ? 10 : card.focusY()), Sigil.color(stack, kind)));
            }
        }
        last = stack.copy();
        LOOK.kind = kind;
        LOOK.foil = Kind.foil(stack);
        LOOK.color = Sigil.color(stack, kind);
        LOOK.recolor = Math.min(1, LOOK.recolor + delta / 180);

        if (!different) LOOK.swap = Math.min(1, LOOK.swap + Math.min(delta, 100) / Tooltips.SWAP);

        LOOK.leaving = now >= until && ARGB.alpha(color) < 255;
        if (!config.animation) shown = LOOK.leaving ? 0 : 1;
        else if (LOOK.leaving) shown = Math.max(0, shown - Math.min(delta, 40) / EXIT);
        else shown = Math.min(1, shown + Math.min(delta, 40) / 130);

        handled = graphics;
        if (fresh) {
            resized = 0;
        } else if (different || toggled) {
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
        var minecraft = Minecraft.getInstance();
        boolean gone = !config.enabled || !config.hotbar || delta > 2000 || minecraft.screen instanceof AbstractContainerScreen<?>;
        var held = minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getMainHandItem();
        boolean same = !gone && held.is(last.getItem()) && held.getHoverName().equals(last.getHoverName());
        boolean pressed = pressed();
        if ((pressed || holding) && same && !LOOK.leaving) {
            until = now + LINGER;
            holding = true;
        }
        if (same && holding != expanded) {
            layout(last, holding);
            fromWidth = shownWidth;
            fromHeight = shownHeight;
            resized = config.animation ? now : 0;
        }
        boolean kept = same && now < until;
        if (kept) shown = config.animation ? Math.min(1, shown + Math.min(delta, 40) / 130) : 1;
        else shown = gone || !config.animation ? 0 : Math.max(0, shown - Math.min(delta, 40) / EXIT);
        LOOK.leaving = !kept;
        if (shown > 0) render(graphics, now);
    }

    /** A fresh press of Shift. One that was already held doesn't count. */
    private static boolean pressed() {
        var minecraft = Minecraft.getInstance();
        boolean down = minecraft.screen == null && minecraft.hasShiftDown();
        boolean pressed = down && !shift;
        shift = down;
        if (!down) holding = false;
        return pressed;
    }

    /** Brief is the item and its name. Asked for more, it adds the rarity, the type and the enchantments. */
    private static void layout(ItemStack stack, boolean more) {
        expanded = more;
        var text = new ArrayList<ClientTooltipComponent>();
        text.add(ClientTooltipComponent.create(name.getVisualOrderText()));
        if (more) {
            var enchantments = EnchantText.ranked(stack);
            for (var entry : enchantments.subList(0, Math.min(ENCHANTMENTS, enchantments.size()))) {
                text.add(ClientTooltipComponent.create(Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getVisualOrderText()));
            }
            int rest = enchantments.size() - ENCHANTMENTS;
            if (rest > 0) text.add(ClientTooltipComponent.create(Component.literal("+" + rest + " more").getVisualOrderText()));
        }
        lines = Card.wrap(stack, text, font, false, !more);
        targetWidth = 0;
        targetHeight = lines.size() == 1 ? -2 : 0;
        for (var line : lines) {
            targetWidth = Math.max(targetWidth, line.getWidth(font));
            targetHeight += line.getHeight(font);
        }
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
        float drop = !Config.get().animation ? 0 : gone * (LOOK.leaving ? 14 : 6);
        int left = (graphics.guiWidth() - targetWidth) / 2;
        int top = bottom - targetHeight;
        float center = graphics.guiWidth() / 2f;
        graphics.nextStratum();
        graphics.pose().pushMatrix();
        graphics.pose().translate(center, bottom + Tooltips.snap(drop));
        graphics.pose().scale(scale, scale);
        graphics.pose().translate(-center, -bottom);
        Tooltips.overlay(graphics, LOOK, lines, font, left, top, targetWidth, targetHeight, shownWidth, shownHeight, now);
        graphics.pose().popMatrix();
    }
}
