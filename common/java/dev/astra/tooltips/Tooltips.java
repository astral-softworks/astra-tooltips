package dev.astra.tooltips;

import dev.astra.tooltips.mixin.ContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.List;

public final class Tooltips {

    private static final float FADE_IN = 130;
    private static final float FADE_OUT = 170;
    private static final float GLIDE = 45;

    static final float RIPPLE = 850;
    private static final int RIPPLES = 5;

    public record Ripple(long start, float x, float y, int color) {}

    public record Content(Font font, List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner positioner) {}

    private static ItemStack pending = ItemStack.EMPTY;
    private static Content queued;
    private static Content content;
    private static Screen screen;

    private static ItemStack last = ItemStack.EMPTY;
    private static Kind kind = Kind.COMMON;
    private static boolean foil;
    private static int color;
    private static int oldColor;
    private static float recolor = 1;
    private static float level;
    private static float swing;
    private static ArrayDeque<Ripple> ripples = new ArrayDeque<>();

    private static float alpha;
    private static int x;
    private static int y;
    private static int width;
    private static int height;
    private static final Spring glideX = new Spring();
    private static final Spring glideY = new Spring();
    private static final Spring glideWidth = new Spring();
    private static final Spring glideHeight = new Spring();
    private static final Spring glideHead = new Spring();
    private static float placeX;
    private static float placeY;
    private static float anchor;
    private static int head;
    private static int headShift;
    private static float scroll;
    private static float scrollTarget;
    private static float scrollLimit;
    private static long time;
    private static long changed;

    private static boolean shown;
    private static boolean closing;
    private static boolean active;
    private static boolean pushed;
    private static boolean clipped;

    public static void queue(ItemStack stack) {
        pending = stack;
    }

    public static void queue(Content content) {
        queued = content;
    }

    public static boolean scroll(double amount) {
        if (alpha == 0 || scrollLimit <= 0 || content == null) return false;
        scrollTarget = Mth.clamp(scrollTarget - (float) amount * 24, 0, scrollLimit);
        return true;
    }

    public static void begin() {
        active = true;
    }

    public static void end(GuiGraphicsExtractor graphics) {
        if (pushed) graphics.pose().popMatrix();
        if (clipped) graphics.disableScissor();
        if (pushed) graphics.pose().popMatrix();
        clipped = false;
        pushed = false;
        active = false;
    }

    public static int fade(int color) {
        if (!pushed) return color;
        if (alpha >= 1) return color;
        return ARGB.color((int) (ARGB.alpha(color) * alpha), color);
    }

    static int headShift() {
        return pushed ? headShift : 0;
    }

    public static boolean closing() {
        return closing;
    }

    public static float alpha() {
        return alpha;
    }

    public static int color() {
        return Painter.mix(oldColor, color, recolor);
    }

    static Iterable<Ripple> ripples() {
        return ripples;
    }

    static float level() {
        return level;
    }

    static float swing() {
        return swing;
    }

    static float scrolled() {
        return snap(scroll);
    }

    static float pixel() {
        return 1f / Minecraft.getInstance().getWindow().getGuiScale();
    }

    static float still() {
        return closing ? alpha * alpha : 1;
    }

    public static float pop(int delay, int length) {
        if (!Config.get().animation) return 1;
        float t = Mth.clamp((time - changed - delay) / (float) length, 0, 1) - 1;
        float pop = 1 + 2.9f * t * t * t + 1.9f * t * t;
        return closing ? pop * alpha * alpha : pop;
    }

    public static ItemStack stack() {
        return hovered();
    }

    public static void finish(GuiGraphicsExtractor graphics) {
        if (!shown && alpha > 0) {
            if (content == null || screen != Minecraft.getInstance().screen || !Config.get().animation || !Config.get().enabled) {
                alpha = 0;
            } else {
                closing = true;
                graphics.nextStratum();
                graphics.tooltip(content.font(), content.lines(), content.x(), content.y(), content.positioner(), null);
                closing = false;
            }
            if (alpha == 0) content = null;
        }
        shown = false;
        queued = null;
        pending = ItemStack.EMPTY;
    }

    public static void draw(GuiGraphicsExtractor graphics, int newX, int newY, int newWidth, int newHeight) {
        long now = Util.getMillis();
        if (shown || !active) {
            var stack = pending;
            var kind = Kind.of(stack);
            Painter.draw(graphics, kind, stack.hasFoil(), Config.get().color(kind), newX, newY, newWidth, newHeight, 10, 10, 1, now);
            return;
        }

        float delta = now - time;
        time = now;
        if (closing) {
            alpha = Math.max(0, alpha - Math.min(delta, 40) / FADE_OUT);
        } else {
            open(newX, newY, newWidth, newHeight, delta);
        }
        float keep = (float) Math.exp(-delta / GLIDE);
        glideX.step(delta);
        glideY.step(delta);
        glideWidth.step(delta);
        glideHeight.step(delta);
        glideHead.step(delta);
        headShift = Math.round(glideHead.value);
        recolor = Math.min(1, recolor + delta / 70);

        boolean astra = Config.get().theme == Theme.ASTRA || Config.get().theme == Theme.VANILLA;
        float shrink = astra ? 0.04f : 0.08f;
        float scale = 1 - shrink + shrink * (1 - (1 - alpha) * (1 - alpha));
        float currentWidth = snap(width + glideWidth.value);
        float currentHeight = snap(height + glideHeight.value);
        boolean centered = Config.get().theme == Theme.VANILLA;
        float lead = centered ? snap(-glideWidth.value / 2) : 0;
        float moveX = snap(placeX + glideX.value) - x;
        float moveY = snap(placeY + glideY.value) - y;
        var card = content != null && content.lines().getFirst() instanceof Card v ? v : null;
        scrollLimit = card != null ? card.overflow() : height + 20 - graphics.guiHeight();
        scrollTarget = Mth.clamp(scrollTarget, 0, Math.max(0, scrollLimit));
        scroll = Config.get().animation ? scrollTarget + settle((scroll - scrollTarget) * keep) : scrollTarget;
        if (card == null) moveY -= snap(scroll);
        float centerX = x + lead + currentWidth / 2;
        float centerY = y + currentHeight / 2;
        graphics.pose().pushMatrix();
        graphics.pose().translate(moveX + centerX, moveY + centerY);
        graphics.pose().scale(scale, scale);
        graphics.pose().translate(-centerX, -centerY);
        pushed = true;

        graphics.pose().pushMatrix();
        graphics.pose().translate(lead, 0);
        panels(graphics, card, kind, foil, x, y, currentWidth, currentHeight, height, alpha, now);
        graphics.pose().popMatrix();
        if (glideWidth.value != 0 || glideHeight.value != 0) {
            graphics.enableScissor((int) Math.floor(x + lead) - 30, y - 3, (int) Math.ceil(x + lead + currentWidth) + 30, (int) Math.ceil(y + currentHeight) + 3);
            clipped = true;
        }
        float fitted = Math.min(1, currentWidth / width);
        float pivot = centered ? x + width / 2f : x;
        graphics.pose().pushMatrix();
        graphics.pose().translate(pivot, y);
        graphics.pose().scale(fitted, fitted);
        graphics.pose().translate(-pivot, -y);
    }

    private static void panels(GuiGraphicsExtractor graphics, Card card, Kind kind, boolean foil, int x, int y, float width, float height, int full, float alpha, long now) {
        int focusX = card == null ? 10 : card.focusX();
        int focusY = card == null ? 10 : card.focusY();
        if (card != null && card.split() > 0) {
            int split = card.split();
            float box = height - (full - card.modelHeight());
            float body = height - (full - card.content());
            int lift = Config.get().theme == Theme.VANILLA ? 3 : 0;
            Painter.draw(graphics, kind, foil, color(), x, y - lift, card.modelWidth(), box + lift, card.modelWidth() / 2, card.modelHeight() / 2, alpha, now);
            if (lift > 0) Painter.shape(0);
            Painter.draw(graphics, kind, foil, color(), x + split, y, width - split, body, 10, 10, alpha, now);
            Effects.draw(graphics, card, x + split, x + split, y, width - split, body, 0, card.clear(), alpha, time - changed, now);
        } else {
            if (card != null) Painter.shape(Math.max(0, card.head() + headShift));
            Painter.draw(graphics, kind, foil, color(), x, y, width, height, focusX, focusY, alpha, now);
            if (card != null) {
                int head = Config.get().theme == Theme.VANILLA ? Math.max(0, card.head() + headShift) : 0;
                Effects.draw(graphics, card, x + card.side(), x, y, width, height, head, card.clear(), alpha, time - changed, now);
            }
        }
    }

    static final class Look {
        Kind kind = Kind.COMMON;
        boolean foil;
        boolean leaving;
        int color;
        int oldColor;
        float recolor = 1;
        float alpha;
        float level;
        float swing;
        long changed;
        final ArrayDeque<Ripple> ripples = new ArrayDeque<>();
    }

    static void overlay(GuiGraphicsExtractor graphics, Look look, List<ClientTooltipComponent> lines, Font font, int x, int y, int width, int height, float shownWidth, float shownHeight, float enter, long now) {
        var saved = ripples;
        int savedColor = color, savedOld = oldColor;
        float savedRecolor = recolor, savedAlpha = alpha, savedLevel = level, savedSwing = swing, savedScroll = scroll;
        long savedTime = time, savedChanged = changed;
        boolean savedPushed = pushed, savedClosing = closing;
        int savedShift = headShift;
        headShift = 0;
        ripples = look.ripples;
        color = look.color;
        oldColor = look.oldColor;
        recolor = look.recolor;
        alpha = look.alpha;
        level = look.level;
        swing = look.swing;
        scroll = 0;
        time = now;
        changed = look.changed;
        pushed = true;
        closing = look.leaving;

        var card = lines.getFirst() instanceof Card v ? v : null;
        float center = x + width / 2f;
        float base = y + height;
        graphics.pose().pushMatrix();
        graphics.pose().translate(center - shownWidth / 2 - x, base - shownHeight - y);
        panels(graphics, card, look.kind, look.foil, x, y, shownWidth, shownHeight, height, alpha, now);
        graphics.pose().popMatrix();
        float fitted = Math.min(1, Math.min(shownWidth / width, shownHeight / Math.max(1f, height)));
        graphics.pose().pushMatrix();
        graphics.pose().translate(center, base);
        graphics.pose().scale(fitted, fitted);
        graphics.pose().translate(-center, -base);
        float eased = 1 - (1 - enter) * (1 - enter);
        graphics.pose().translate(0, (1 - eased) * 7);
        alpha = look.alpha * (0.35f + 0.65f * eased);
        int line = y;
        for (var part : lines) {
            part.extractText(graphics, font, x, line);
            line += part.getHeight(font);
        }
        line = y;
        for (var part : lines) {
            part.extractImage(font, x, line, width, height, graphics);
            line += part.getHeight(font);
        }
        graphics.pose().popMatrix();

        ripples = saved;
        color = savedColor;
        oldColor = savedOld;
        recolor = savedRecolor;
        alpha = savedAlpha;
        level = savedLevel;
        swing = savedSwing;
        scroll = savedScroll;
        time = savedTime;
        changed = savedChanged;
        pushed = savedPushed;
        closing = savedClosing;
        headShift = savedShift;
    }

    private static void open(int newX, int newY, int newWidth, int newHeight, float delta) {
        shown = true;
        content = queued;
        var current = Minecraft.getInstance().screen;
        if (screen != current) alpha = 0;
        screen = current;

        var stack = hovered();
        boolean different = stack != last && !ItemStack.isSameItemSameComponents(stack, last);
        boolean visible = alpha > 0 && Config.get().animation;
        int shade = color();
        if (different) {
            last = stack.copy();
            scrollTarget = 0;
            kind = Kind.of(stack);
            foil = stack.hasFoil();
        }
        color = Config.get().color(kind);
        if (different || !visible) {
            changed = time;
            ripple();
        }
        float share = stack.isDamageableItem() ? 1 - stack.getDamageValue() / (float) stack.getMaxDamage() : 1;
        float wiggle = stack.isDamageableItem() ? 1 : 0;
        float keep = Config.get().animation ? (float) Math.exp(-Math.min(delta, 120) / 110) : 0;
        if (!visible) level = swing = 0;
        level = approach(level, share, keep);
        swing = approach(swing, wiggle, keep);

        var theme = Config.get().theme;
        boolean centered = theme == Theme.VANILLA;
        var window = Minecraft.getInstance().getWindow();
        float nextX = fit(newX, newWidth, window.getGuiScaledWidth(), centered ? 13 : theme == Theme.ASTRA ? 10 : 7);
        float nextY = fit(newY, newHeight, window.getGuiScaledHeight(), 10);
        float nextAnchor = centered ? nextX + newWidth / 2f : nextX;
        var card = content != null && content.lines().getFirst() instanceof Card v ? v : null;
        int nextHead = card == null ? 0 : card.head();
        if (!visible) {
            glideX.stop();
            glideY.stop();
            glideWidth.stop();
            glideHeight.stop();
            glideHead.stop();
            headShift = 0;
            recolor = 1;
            scroll = scrollTarget = 0;
        } else {
            boolean jumped = Math.abs(nextAnchor - anchor) > 12 || Math.abs(nextY - placeY) > 12;
            if (different || jumped || newWidth != width || newHeight != height) {
                glideX.push(anchor - nextAnchor);
                glideY.push(placeY - nextY);
                glideWidth.push(width - newWidth);
                glideHeight.push(height - newHeight);
                glideHead.push(head - nextHead);
            }
            if (different) {
                oldColor = shade;
                recolor = 0;
            }
        }
        placeX = nextX;
        placeY = nextY;
        anchor = nextAnchor;
        head = nextHead;
        x = newX;
        y = newY;
        width = newWidth;
        height = newHeight;
        alpha = Config.get().animation ? Math.min(1, alpha + Mth.clamp(delta, 1, 40) / FADE_IN) : 1;
    }

    private static void ripple() {
        if (!Config.get().animation) return;
        if (ripples.size() == RIPPLES) ripples.removeFirst();
        var card = content != null && content.lines().getFirst() instanceof Card v ? v : null;
        ripples.add(new Ripple(time, 7 + (card == null ? 10 : card.focusX()), 6 + (card == null ? 10 : card.focusY()), color));
    }

    private static float fit(float position, float size, int limit, int margin) {
        return Math.max(margin, Math.min(position, limit - size - margin));
    }

    private static float approach(float from, float to, float keep) {
        return Math.abs(from - to) < 0.004f ? to : to + (from - to) * keep;
    }

    private static float settle(float offset) {
        return Math.abs(offset) < 0.2f ? 0 : offset;
    }

    static float snap(float value) {
        float scale = Minecraft.getInstance().getWindow().getGuiScale();
        return Math.round(value * scale) / scale;
    }

    private static ItemStack hovered() {
        if (Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> screen) {
            var slot = ((ContainerScreenAccessor) screen).astra$slot();
            if (slot != null && slot.hasItem()) return slot.getItem();
        }
        return pending;
    }
}
