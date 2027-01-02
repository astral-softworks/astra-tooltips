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
import net.minecraft.world.item.Items;

import java.util.ArrayDeque;
import java.util.List;

public final class Tooltips {

    private static final float FADE_IN = 130;
    private static final float FADE_OUT = 170;
    private static final float GLIDE = 45;
    // Long enough to cross an empty slot without losing the tooltip.
    private static final float LINGER = 90;
    static final float SWAP = 190;
    private static final float HALFWAY = 0.4f;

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
    private static float idle;
    // When the item changes, the old lines fade out while the new ones fade in and the panel resizes.
    private static Content past;
    private static int pastWidth;
    private static int pastHeight;
    private static int pastHead;
    private static float pastInk;
    private static int pastGap = 2;
    private static float ink = 1;
    private static float swap = 1;
    private static boolean old;
    private static boolean solid;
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
    // When a first find was first looked at, or zero for an item seen before.
    private static long revealed;
    private static boolean quiet;

    private static boolean shown;
    private static boolean closing;
    private static int depth;
    private static boolean themed;
    private static boolean pushed;
    private static boolean clipped;
    // The card as last drawn, frame included.
    private static float boxLeft, boxTop, boxRight, boxBottom;
    // Where the gliding frame ends, and how far that is past the lines being drawn.
    private static float frameRight, frameBottom, stretchX, stretchY;
    // What a first find lights up: the panel with the text, and the item's own where it stands apart.
    private static float[] greeted = new float[4];
    private static float[] stage;
    // The very top of the card, item tab included.
    private static float greetedTop;

    /** The settings keep the game's own tooltips for their options, so none passes for an item's. */
    public static boolean plain() {
        return Minecraft.getInstance().screen instanceof TabbedScreen;
    }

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

    /** The card that was asked for here, whatever another mod has since put in its place. */
    public static List<ClientTooltipComponent> keep(List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner positioner) {
        var mine = closing ? content : queued;
        // NeoForge's fade out goes through one tooltip method into the other.
        if (depth > (closing ? 2 : 1) || mine == null || mine.x() != x || mine.y() != y || mine.positioner() != positioner) return lines;
        return mine.lines().getFirst() instanceof Card ? mine.lines() : lines;
    }

    /** The panels as they are drawn, so that nothing lands in the room between or beside them. */
    private static void greeting(Card card, float width, float height) {
        greeted = new float[]{boxLeft, boxTop, boxRight, boxBottom};
        greetedTop = boxTop;
        stage = null;
        if (card == null) return;
        if (card.split() > 0) {
            // The same measures as in panels().
            float box = height - (Tooltips.height - card.modelHeight());
            float body = height - (Tooltips.height - card.content());
            int lift = Config.get().theme == Theme.VANILLA ? 3 : 0;
            stage = new float[]{boxLeft, boxTop - lift, boxLeft + card.modelWidth() + 2 * Painter.padX(), boxTop + box + 2 * Painter.padY()};
            greeted[0] += card.split();
            greeted[3] = boxTop + body + 2 * Painter.padY();
        } else {
            // Enhanced Vanilla carries the item on a tab above the card.
            greeted[1] += Math.max(0, card.head() + headShift - 4);
            // The top edge is taken by the item's tab, so the caption goes into the bottom one.
            if (card.head() > 0) greetedTop = -1;
        }
    }

    public static void begin() {
        depth++;
    }

    public static void end(GuiGraphicsExtractor graphics) {
        // A bundle draws its selected item's name as a tooltip inside its own.
        if (--depth > 0) return;
        themed = false;
        boolean card = pushed && content != null;
        if (pushed) graphics.pose().popMatrix();
        if (clipped) Mesh.unclip(graphics);
        if (pushed) {
            // Over the card and its contents, and free to reach past them.
            if (revealed != 0 && !closing) {
                if (stage != null) Burst.draw(graphics, stage[0], stage[1], stage[2], stage[3], color(), time - revealed, alpha, false, 0);
                Burst.draw(graphics, greeted[0], greeted[1], greeted[2], greeted[3], color(), time - revealed, alpha, true, greetedTop);
            }
            graphics.pose().popMatrix();
        }
        clipped = false;
        pushed = false;
        if (card) Compare.draw(graphics, content.font(), hovered(), Math.round(boxLeft), Math.round(boxTop), Math.round(boxRight), Math.round(boxBottom), alpha, changed, closing);
        if (card) TimeStop.draw(graphics, !closing && hovered().is(Items.CLOCK));
    }

    /** Whether the tooltip being drawn has one of our cards behind it. */
    public static boolean themed() {
        return themed;
    }

    public static int fade(int color) {
        if (!pushed) return color;
        float visible = alpha();
        if (visible >= 1) return color;
        return ARGB.color((int) (ARGB.alpha(color) * visible), color);
    }

    static int headShift() {
        return pushed ? headShift : 0;
    }

    public static boolean closing() {
        return closing;
    }

    public static float alpha() {
        return alpha * ink;
    }

    /** Whether a card is still on its way in, so that whoever asks again keeps the lines that can be seen. */
    static boolean early(float swap) {
        return swap < HALFWAY;
    }

    static float inkOf(float swap) {
        float q = Mth.clamp((swap - HALFWAY) / (1 - HALFWAY), 0, 1);
        return q * (2 - q);
    }

    /** How long after a switch the new item takes its place and pops in, once the old one is gone. */
    static long popDelay() {
        return (long) (HALFWAY * SWAP);
    }

    static boolean old() {
        return old;
    }

    /** Items can't be see-through, so they turn into each other halfway. */
    static float turn() {
        if (swap >= 1) return 1;
        if (old) return early(swap) ? 1 - 0.3f * swap / HALFWAY : 0;
        if (early(swap)) return 0;
        float q = (swap - HALFWAY) / (1 - HALFWAY);
        return 0.7f + 0.3f * q * (2 - q);
    }

    /** A 3D preview can't be drawn twice, so the new one takes over at once. */
    static float take() {
        if (old || early(swap) && !solid) return 0;
        return 0.88f + 0.12f * swap * (2 - swap);
    }

    public static int color() {
        return Painter.mix(oldColor, color, recolor);
    }

    /** Whether the card being drawn is the second one, beside a tooltip. */
    static boolean quiet() {
        return quiet;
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

    static float stretchX() {
        return stretchX;
    }

    static float stretchY() {
        return stretchY;
    }

    private static void stretch(float right, float bottom) {
        stretchX = frameRight - right;
        stretchY = frameBottom - bottom;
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

    static long now() {
        return time;
    }

    /** How long the item has been on the card. */
    static long age() {
        return time - changed;
    }

    /** The item turns around its own axis once and a half as it pops in, so this is how wide it looks. */
    static float flip() {
        if (!Config.get().animation || !Config.get().popup || closing || old) return 1;
        float t = 1 - Mth.clamp(age() / 460f, 0, 1);
        return Math.max(0.08f, Math.abs(Mth.cos(Mth.PI * 1.5f * t * t)));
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
            if (alpha == 0) content = past = null;
        }
        TimeStop.finish();
        shown = false;
        queued = null;
        pending = ItemStack.EMPTY;
    }

    public static void draw(GuiGraphicsExtractor graphics, int newX, int newY, int newWidth, int newHeight) {
        long now = Util.getMillis();
        themed = true;
        if (shown || depth == 0) {
            var stack = pending;
            var kind = Kind.of(stack);
            // Above the text of the card it opens from.
            if (depth > 1) graphics.nextStratum();
            stretchX = stretchY = 0;
            Painter.bare();
            Painter.about(stack);
            Painter.draw(graphics, kind, Kind.foil(stack), Sigil.color(stack, kind), newX, newY, newWidth, newHeight, 10, 10, pushed ? alpha() : 1, now);
            return;
        }

        float delta = now - time;
        time = now;
        swap = Math.min(1, swap + Math.min(delta, 100) / SWAP);
        if (closing) {
            idle += Math.min(delta, 40);
            if (idle > LINGER) alpha = Math.max(0, alpha - Math.min(delta, 40) / FADE_OUT);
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
        recolor = Math.min(1, recolor + delta / 140);

        boolean astra = Config.get().theme == Theme.ASTRA || Config.get().theme == Theme.VANILLA || Config.get().theme == Theme.COZY;
        float shrink = astra ? 0.04f : 0.08f;
        float scale = 1 - shrink + shrink * (1 - (1 - alpha) * (1 - alpha));
        float currentWidth = snap(width + glideWidth.value);
        float currentHeight = snap(height + glideHeight.value);
        boolean centered = Config.get().theme == Theme.VANILLA;
        float lead = centered ? snap(-glideWidth.value / 2) : 0;
        if (centered) currentWidth = width - 2 * lead;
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

        boxLeft = x + lead - Painter.padX();
        boxTop = y - Painter.padY();
        boxRight = x + lead + currentWidth + Painter.padX();
        boxBottom = y + currentHeight + Painter.padY();
        greeting(card, currentWidth, currentHeight);
        graphics.pose().pushMatrix();
        graphics.pose().translate(lead, 0);
        panels(graphics, card, kind, foil, x, y, currentWidth, currentHeight, height, alpha, now);
        graphics.pose().popMatrix();
        if (swap < 1 || glideWidth.value != 0 || glideHeight.value != 0) {
            // A little room for what overhangs while items swap, none to speak of while one card resizes.
            int side = astra && swap < 1 ? 6 : 2;
            Mesh.clip(graphics, (int) Math.floor(x + lead) - side, y - 3, (int) Math.ceil(x + lead + currentWidth) + side, (int) Math.ceil(y + currentHeight) + 3);
            clipped = true;
        }
        ink = 1;
        frameRight = lead + currentWidth;
        frameBottom = currentHeight;
        if (swap < 1 && past != null) {
            int shift = headShift;
            headShift += head - pastHead;
            layer(graphics, past.lines(), past.font(), x, y, pastWidth, pastHeight, centered ? (width - pastWidth) / 2f : 0, 0, true);
            headShift = shift;
            ink = inkOf(swap);
        }
        stretch(width, height);
        // Lines keep their size while the panel grows or shrinks around them, and are cut off at its edges.
        // end() takes this off again.
        graphics.pose().pushMatrix();
    }

    /** Draws lines that are on their way out or, on the hotbar, all lines. */
    private static void layer(GuiGraphicsExtractor graphics, List<ClientTooltipComponent> lines, Font font, int x, int y, int width, int height, float moveX, float moveY, boolean leaving) {
        ink = leaving ? pastInk * Math.max(0, 1 - swap / HALFWAY) : swap < 1 ? inkOf(swap) : 1;
        if (ink <= 0.03f) return;
        old = leaving;
        stretch(moveX + width, moveY + height);
        graphics.pose().pushMatrix();
        graphics.pose().translate(snap(moveX), snap(moveY));
        int line = y;
        for (int i = 0; i < lines.size(); i++) {
            lines.get(i).extractText(graphics, font, x, line);
            line += lines.get(i).getHeight(font) + (i == 0 && leaving ? pastGap : 0);
        }
        line = y;
        for (int i = 0; i < lines.size(); i++) {
            lines.get(i).extractImage(font, x, line, width, height, graphics);
            line += lines.get(i).getHeight(font) + (i == 0 && leaving ? pastGap : 0);
        }
        graphics.pose().popMatrix();
        old = false;
    }

    private static void panels(GuiGraphicsExtractor graphics, Card card, Kind kind, boolean foil, int x, int y, float width, float height, int full, float alpha, long now) {
        if (card != null && !quiet) {
            Reactions.look(card.stack(), Math.max(0, age()));
        }
        int focusX = card == null ? 10 : card.focusX();
        int focusY = card == null ? 10 : card.focusY();
        var about = card != null ? card.stack() : stack();
        if (card != null && card.split() > 0) {
            int split = card.split();
            // A card still growing out of a short one is not yet tall enough for what these take off it.
            float box = Math.max(0, height - (full - card.modelHeight()));
            float body = Math.max(0, height - (full - card.content()));
            int lift = Config.get().theme == Theme.VANILLA ? 3 : 0;
            Painter.bare();
            Painter.stage();
            Painter.about(about);
            Painter.draw(graphics, kind, foil, color(), x, y - lift, card.modelWidth(), box + lift, card.modelWidth() / 2, card.modelHeight() / 2, alpha, now);
            if (lift > 0) Painter.shape(0);
            Painter.about(about);
            Painter.draw(graphics, kind, foil, color(), x + split, y, width - split, body, 10, 10, alpha, now);
        } else {
            if (card != null) Painter.shape(Math.max(0, card.head() + headShift));
            if (card != null && card.staged()) Painter.stage();
            Painter.about(about);
            Painter.draw(graphics, kind, foil, color(), x, y, width, height, focusX, focusY, alpha, now);
        }
        Reactions.forget();
    }

    static final class Look {
        Kind kind = Kind.COMMON;
        boolean foil;
        boolean leaving;
        // A second card beside a tooltip, which the buddy takes no notice of.
        boolean quiet;
        int color;
        int oldColor;
        float recolor = 1;
        float alpha;
        float level;
        float swing;
        long changed;
        List<ClientTooltipComponent> past;
        int pastWidth;
        int pastHeight;
        float pastInk;
        float swap = 1;
        final ArrayDeque<Ripple> ripples = new ArrayDeque<>();
    }

    static void overlay(GuiGraphicsExtractor graphics, Look look, List<ClientTooltipComponent> lines, Font font, int x, int y, int width, int height, float shownWidth, float shownHeight, long now) {
        var saved = ripples;
        int savedColor = color, savedOld = oldColor;
        float savedRecolor = recolor, savedAlpha = alpha, savedLevel = level, savedSwing = swing, savedScroll = scroll;
        long savedTime = time, savedChanged = changed;
        boolean savedPushed = pushed, savedClosing = closing;
        int savedShift = headShift, savedGap = pastGap;
        float savedInk = ink, savedSwap = swap, savedPast = pastInk;
        long savedReveal = revealed;
        revealed = 0;
        quiet = look.quiet;
        headShift = 0;
        pastGap = 0;
        swap = look.swap;
        pastInk = look.pastInk;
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
        // Grow by the same whole screen pixels on both sides, or the card and its contents take turns rounding.
        shownWidth = width + 2 * snap((shownWidth - width) / 2);
        shownHeight = height + snap(shownHeight - height);
        float center = x + width / 2f;
        float base = y + height;
        graphics.pose().pushMatrix();
        graphics.pose().translate(center - shownWidth / 2 - x, base - shownHeight - y);
        panels(graphics, card, look.kind, look.foil, x, y, shownWidth, shownHeight, height, alpha, now);
        graphics.pose().popMatrix();
        boolean centered = Config.get().theme == Theme.VANILLA;
        boolean resizing = swap < 1 || shownWidth != width || shownHeight != height;
        float left = center - shownWidth / 2, top = base - shownHeight;
        frameRight = left + shownWidth - x;
        frameBottom = height;
        int side = Config.get().theme == Theme.ASTRA || Config.get().theme == Theme.COZY || centered ? 6 : 2;
        if (resizing) Mesh.clip(graphics, (int) Math.floor(left) - side, (int) Math.floor(top) - 3, (int) Math.ceil(left + shownWidth) + side, (int) Math.ceil(base) + 3);
        if (swap < 1 && look.past != null) {
            layer(graphics, look.past, font, x, y, look.pastWidth, look.pastHeight, (centered ? center - look.pastWidth / 2f : left) - x, top - y, true);
        }
        layer(graphics, lines, font, x, y, width, height, (centered ? center - width / 2f : left) - x, top - y, false);
        if (resizing) Mesh.unclip(graphics);

        quiet = false;
        revealed = savedReveal;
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
        pastGap = savedGap;
        ink = savedInk;
        swap = savedSwap;
        pastInk = savedPast;
    }

    private static void open(int newX, int newY, int newWidth, int newHeight, float delta) {
        shown = true;
        idle = 0;
        var before = content;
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
            foil = Kind.foil(stack);
        }
        color = Sigil.color(stack, kind);
        if (!visible) {
            changed = time;
            swap = 1;
            past = null;
        } else if (different && before != null && (past == null || !early(swap))) {
            past = before;
            pastWidth = width;
            pastHeight = height;
            pastHead = head;
            pastInk = swap < 1 ? inkOf(swap) : 1;
            swap = 0;
            changed = time + popDelay();
            solid = before.lines().getFirst() instanceof Card v && v.solid();
        }
        if (different || !visible) {
            ripple();
            boolean card = content != null && content.lines().getFirst() instanceof Card;
            revealed = card && Config.get().reveal && Config.get().animation && Minecraft.getInstance().level != null && Finds.first(stack) ? time : 0;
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
        boolean cozy = theme == Theme.COZY;
        float nextX = fit(newX, newWidth, window.getGuiScaledWidth(), centered ? 13 : Painter.padX() + 3);
        // The buddy sits on top of the card, so it needs some room there.
        float nextY = fit(newY, newHeight, window.getGuiScaledHeight(), cozy && Config.get().cozyBuddy != Cozy.Buddy.NONE ? Painter.padY() + 13 : Math.max(10, Painter.padY() + 6));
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
        ripples.add(new Ripple(time, Painter.padX() + (card == null ? 10 : card.focusX()), Painter.padY() + (card == null ? 10 : card.focusY()), color));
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
