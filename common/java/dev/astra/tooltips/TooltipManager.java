package dev.astra.tooltips;

import dev.astra.tooltips.mixin.gui.AbstractContainerScreenAccessor;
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

public final class TooltipManager {

    private static final float FADE_IN = 130;
    private static final float FADE_OUT = 170;
    private static final float RESIZE_TIME = 45;
    private static final float CLOSE_DELAY = 90;
    static final float SWAP_TIME = 190;
    private static final float SWAP_MIDPOINT = 0.4f;

    static final float RIPPLE_TIME = 850;
    private static final int MAX_RIPPLES = 5;

    public record Ripple(long start, float x, float y, int color) {}

    public record TooltipContent(Font font, List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner positioner) {}

    private static ItemStack pendingStack = ItemStack.EMPTY;
    private static TooltipContent pendingContent;
    private static TooltipContent content;
    private static Screen screen;

    private static ItemStack lastStack = ItemStack.EMPTY;
    private static Tier tier = Tier.COMMON;
    private static boolean foil;
    private static int color;
    private static int oldColor;
    private static float colorProgress = 1;
    private static float durability;
    private static float durabilityVisibility;
    private static ArrayDeque<Ripple> ripples = new ArrayDeque<>();

    private static float alpha;
    private static float idleTime;
    private static TooltipContent previousLines;
    private static int previousWidth;
    private static int previousHeight;
    private static int previousHeadHeight;
    private static float previousTextAlpha;
    private static int previousTitleGap = 2;
    private static float textAlpha = 1;
    private static float swapProgress = 1;
    private static boolean drawingPrevious;
    private static boolean hasModel;
    private static int x;
    private static int y;
    private static int width;
    private static int height;
    private static final Spring offsetX = new Spring();
    private static final Spring offsetY = new Spring();
    private static final Spring widthOffset = new Spring();
    private static final Spring heightOffset = new Spring();
    private static final Spring headOffset = new Spring();
    private static float targetX;
    private static float targetY;
    private static float anchor;
    private static int headHeight;
    private static int headShift;
    private static float scroll;
    private static float scrollTarget;
    private static float scrollLimit;
    private static long lastFrameTime;
    private static long changedAt;
    private static long revealedAt;
    private static boolean secondary;

    private static boolean shown;
    private static boolean closing;
    private static int renderDepth;
    private static boolean useTheme;
    private static boolean posePushed;
    private static boolean scissorActive;
    private static float boxLeft, boxTop, boxRight, boxBottom;
    private static float frameRight, frameBottom, stretchX, stretchY;
    private static float[] revealBounds = new float[4];
    private static float[] revealModelBounds;
    private static float revealTitleTop;

    public static boolean isSettingsScreen() {
        return Minecraft.getInstance().screen instanceof TabbedScreen;
    }

    public static void setPending(ItemStack stack) {
        pendingStack = stack;
    }

    public static void setPending(TooltipContent content) {
        pendingContent = content;
    }

    public static boolean onScroll(double amount) {
        if (alpha == 0 || scrollLimit <= 0 || content == null) return false;
        scrollTarget = Mth.clamp(scrollTarget - (float) amount * 24, 0, scrollLimit);
        return true;
    }

    public static List<ClientTooltipComponent> getCachedLines(List<ClientTooltipComponent> lines, int x, int y,
            ClientTooltipPositioner positioner) {
        var mine = closing ? content : pendingContent;
        if (renderDepth > (closing ? 2 : 1) || mine == null || mine.x() != x || mine.y() != y
                || mine.positioner() != positioner) return lines;
        return mine.lines().getFirst() instanceof TooltipCard ? mine.lines() : lines;
    }

    private static void updateRevealBounds(TooltipCard card, float width, float height) {
        revealBounds = new float[]{boxLeft, boxTop, boxRight, boxBottom};
        revealTitleTop = boxTop;
        revealModelBounds = null;
        if (card == null) return;
        if (card.getSplitOffset() > 0) {
            float box = height - (TooltipManager.height - card.getModelHeight());
            float body = height - (TooltipManager.height - card.getContentHeight());
            int lift = Config.get().theme == TooltipTheme.VANILLA ? 3 : 0;
            revealModelBounds = new float[]{boxLeft, boxTop - lift, boxLeft + card.getModelWidth() + 2 * TooltipRenderer.getPaddingX(),
                    boxTop + box + 2 * TooltipRenderer.getPaddingY()};
            revealBounds[0] += card.getSplitOffset();
            revealBounds[3] = boxTop + body + 2 * TooltipRenderer.getPaddingY();
        } else {
            revealBounds[1] += Math.max(0, card.getHeadHeight() + headShift - 4);
            if (card.getHeadHeight() > 0) revealTitleTop = -1;
        }
    }

    public static void beginTooltip() {
        renderDepth++;
    }

    public static void endTooltip(GuiGraphicsExtractor graphics) {
        if (--renderDepth > 0) return;
        useTheme = false;
        boolean card = posePushed && content != null;
        if (posePushed) graphics.pose().popMatrix();
        if (scissorActive) GuiMesh.popClip(graphics);
        if (posePushed) {
            if (revealedAt != 0 && !closing) {
                if (revealModelBounds != null) RevealEffect.draw(graphics, revealModelBounds[0], revealModelBounds[1], revealModelBounds[2],
                        revealModelBounds[3], getColor(), lastFrameTime - revealedAt, alpha, false, 0);
                RevealEffect.draw(graphics, revealBounds[0], revealBounds[1], revealBounds[2], revealBounds[3], getColor(),
                        lastFrameTime - revealedAt, alpha, true, revealTitleTop);
            }
            graphics.pose().popMatrix();
        }
        scissorActive = false;
        posePushed = false;
        if (card) GearComparison.draw(graphics, content.font(), getHoveredStack(), Math.round(boxLeft), Math.round(boxTop),
                Math.round(boxRight), Math.round(boxBottom), alpha, changedAt, closing);
        if (card) TimeStopEffect.draw(graphics, !closing && getHoveredStack().is(Items.CLOCK));
    }

    public static boolean isThemed() {
        return useTheme;
    }

    public static int applyAlpha(int color) {
        if (!posePushed) return color;
        float visible = getAlpha();
        if (visible >= 1) return color;
        return ARGB.color((int) (ARGB.alpha(color) * visible), color);
    }

    static int getHeadShift() {
        return posePushed ? headShift : 0;
    }

    public static boolean isClosing() {
        return closing;
    }

    public static float getAlpha() {
        return alpha * textAlpha;
    }

    static boolean isFirstHalf(float swap) {
        return swap < SWAP_MIDPOINT;
    }

    static float getTextAlpha(float swap) {
        float q = Mth.clamp((swap - SWAP_MIDPOINT) / (1 - SWAP_MIDPOINT), 0, 1);
        return q * (2 - q);
    }

    static long getPopDelay() {
        return (long) (SWAP_MIDPOINT * SWAP_TIME);
    }

    static boolean isDrawingPrevious() {
        return drawingPrevious;
    }

    static float getItemScale() {
        if (swapProgress >= 1) return 1;
        if (drawingPrevious) return isFirstHalf(swapProgress) ? 1 - 0.3f * swapProgress / SWAP_MIDPOINT : 0;
        if (isFirstHalf(swapProgress)) return 0;
        float q = (swapProgress - SWAP_MIDPOINT) / (1 - SWAP_MIDPOINT);
        return 0.7f + 0.3f * q * (2 - q);
    }

    static float getModelScale() {
        if (drawingPrevious || isFirstHalf(swapProgress) && !hasModel) return 0;
        return 0.88f + 0.12f * swapProgress * (2 - swapProgress);
    }

    public static int getColor() {
        return TooltipRenderer.mix(oldColor, color, colorProgress);
    }

    static boolean isSecondary() {
        return secondary;
    }

    static Iterable<Ripple> getRipples() {
        return ripples;
    }

    static float getDurability() {
        return durability;
    }

    static float getDurabilityVisibility() {
        return durabilityVisibility;
    }

    static float getStretchX() {
        return stretchX;
    }

    static float getStretchY() {
        return stretchY;
    }

    private static void updateStretch(float right, float bottom) {
        stretchX = frameRight - right;
        stretchY = frameBottom - bottom;
    }

    static float getScroll() {
        return snapToPixel(scroll);
    }

    static float getPixelSize() {
        return 1f / Minecraft.getInstance().getWindow().getGuiScale();
    }

    static float getCloseScale() {
        return closing ? alpha * alpha : 1;
    }

    static long getTime() {
        return lastFrameTime;
    }

    static long getAge() {
        return lastFrameTime - changedAt;
    }

    static float getFlipScale() {
        if (!Config.get().animation || !Config.get().popup || closing || drawingPrevious) return 1;
        float t = 1 - Mth.clamp(getAge() / 460f, 0, 1);
        return Math.max(0.08f, Math.abs(Mth.cos(Mth.PI * 1.5f * t * t)));
    }

    public static float getPopScale(int delay, int length) {
        if (!Config.get().animation) return 1;
        float t = Mth.clamp((lastFrameTime - changedAt - delay) / (float) length, 0, 1) - 1;
        float pop = 1 + 2.9f * t * t * t + 1.9f * t * t;
        return closing ? pop * alpha * alpha : pop;
    }

    public static ItemStack getStack() {
        return getHoveredStack();
    }

    public static void endFrame(GuiGraphicsExtractor graphics) {
        if (!shown && alpha > 0) {
            if (content == null || screen != Minecraft.getInstance().screen || !Config.get().animation || !Config.get().enabled) {
                alpha = 0;
            } else {
                closing = true;
                graphics.nextStratum();
                graphics.tooltip(content.font(), content.lines(), content.x(), content.y(), content.positioner(), null);
                closing = false;
            }
            if (alpha == 0) content = previousLines = null;
        }
        TimeStopEffect.endFrame();
        shown = false;
        pendingContent = null;
        pendingStack = ItemStack.EMPTY;
    }

    public static void draw(GuiGraphicsExtractor graphics, int newX, int newY, int newWidth, int newHeight) {
        long now = Util.getMillis();
        useTheme = true;
        if (shown || renderDepth == 0) {
            var stack = pendingStack;
            var tier = Tier.of(stack);
            if (renderDepth > 1) graphics.nextStratum();
            stretchX = stretchY = 0;
            TooltipRenderer.skipEffects();
            TooltipRenderer.setItem(stack);
            TooltipRenderer.draw(graphics, tier, Tier.hasFoil(stack), SigilTheme.getColor(stack, tier), newX, newY, newWidth, newHeight, 10,
                    10, posePushed ? getAlpha() : 1, now);
            return;
        }

        float delta = now - lastFrameTime;
        lastFrameTime = now;
        swapProgress = Math.min(1, swapProgress + Math.min(delta, 100) / SWAP_TIME);
        if (closing) {
            idleTime += Math.min(delta, 40);
            if (idleTime > CLOSE_DELAY) alpha = Math.max(0, alpha - Math.min(delta, 40) / FADE_OUT);
        } else {
            updateOpen(newX, newY, newWidth, newHeight, delta);
        }
        float keep = (float) Math.exp(-delta / RESIZE_TIME);
        offsetX.update(delta);
        offsetY.update(delta);
        widthOffset.update(delta);
        heightOffset.update(delta);
        headOffset.update(delta);
        headShift = Math.round(headOffset.value);
        colorProgress = Math.min(1, colorProgress + delta / 140);

        boolean astra = Config.get().theme == TooltipTheme.ASTRA || Config.get().theme == TooltipTheme.VANILLA
                || Config.get().theme == TooltipTheme.COZY;
        float shrink = astra ? 0.04f : 0.08f;
        float scale = 1 - shrink + shrink * (1 - (1 - alpha) * (1 - alpha));
        float currentWidth = snapToPixel(width + widthOffset.value);
        float currentHeight = snapToPixel(height + heightOffset.value);
        boolean centered = Config.get().theme == TooltipTheme.VANILLA;
        float lead = centered ? snapToPixel(-widthOffset.value / 2) : 0;
        if (centered) currentWidth = width - 2 * lead;
        float moveX = snapToPixel(targetX + offsetX.value) - x;
        float moveY = snapToPixel(targetY + offsetY.value) - y;
        var card = content != null && content.lines().getFirst() instanceof TooltipCard v ? v : null;
        scrollLimit = card != null ? card.getOverflow() : height + 20 - graphics.guiHeight();
        scrollTarget = Mth.clamp(scrollTarget, 0, Math.max(0, scrollLimit));
        scroll = Config.get().animation ? scrollTarget + settle((scroll - scrollTarget) * keep) : scrollTarget;
        if (card == null) moveY -= snapToPixel(scroll);
        float centerX = x + lead + currentWidth / 2;
        float centerY = y + currentHeight / 2;
        graphics.pose().pushMatrix();
        graphics.pose().translate(moveX + centerX, moveY + centerY);
        graphics.pose().scale(scale, scale);
        graphics.pose().translate(-centerX, -centerY);
        posePushed = true;

        boxLeft = x + lead - TooltipRenderer.getPaddingX();
        boxTop = y - TooltipRenderer.getPaddingY();
        boxRight = x + lead + currentWidth + TooltipRenderer.getPaddingX();
        boxBottom = y + currentHeight + TooltipRenderer.getPaddingY();
        updateRevealBounds(card, currentWidth, currentHeight);
        graphics.pose().pushMatrix();
        graphics.pose().translate(lead, 0);
        drawPanels(graphics, card, tier, foil, x, y, currentWidth, currentHeight, height, alpha, now);
        graphics.pose().popMatrix();
        if (swapProgress < 1 || widthOffset.value != 0 || heightOffset.value != 0) {
            int side = astra && swapProgress < 1 ? 6 : 2;
            GuiMesh.pushClip(graphics, (int) Math.floor(x + lead) - side, y - 3, (int) Math.ceil(x + lead + currentWidth) + side,
                    (int) Math.ceil(y + currentHeight) + 3);
            scissorActive = true;
        }
        textAlpha = 1;
        frameRight = lead + currentWidth;
        frameBottom = currentHeight;
        if (swapProgress < 1 && previousLines != null) {
            int shift = headShift;
            headShift += headHeight - previousHeadHeight;
            drawLines(graphics, previousLines.lines(), previousLines.font(), x, y, previousWidth, previousHeight, centered
                    ? (width - previousWidth) / 2f : 0, 0, true);
            headShift = shift;
            textAlpha = getTextAlpha(swapProgress);
        }
        updateStretch(width, height);
        graphics.pose().pushMatrix();
    }

    private static void drawLines(GuiGraphicsExtractor graphics, List<ClientTooltipComponent> lines, Font font, int x, int y, int width,
            int height, float moveX, float moveY, boolean leaving) {
        textAlpha = leaving ? previousTextAlpha * Math.max(0, 1 - swapProgress / SWAP_MIDPOINT) : swapProgress < 1
                ? getTextAlpha(swapProgress) : 1;
        if (textAlpha <= 0.03f) return;
        drawingPrevious = leaving;
        updateStretch(moveX + width, moveY + height);
        graphics.pose().pushMatrix();
        graphics.pose().translate(snapToPixel(moveX), snapToPixel(moveY));
        int line = y;
        for (int i = 0; i < lines.size(); i++) {
            lines.get(i).extractText(graphics, font, x, line);
            line += lines.get(i).getHeight(font) + (i == 0 && leaving ? previousTitleGap : 0);
        }
        line = y;
        for (int i = 0; i < lines.size(); i++) {
            lines.get(i).extractImage(font, x, line, width, height, graphics);
            line += lines.get(i).getHeight(font) + (i == 0 && leaving ? previousTitleGap : 0);
        }
        graphics.pose().popMatrix();
        drawingPrevious = false;
    }

    private static void drawPanels(GuiGraphicsExtractor graphics, TooltipCard card, Tier tier, boolean foil, int x, int y, float width,
            float height, int full, float alpha, long now) {
        if (card != null && !secondary) {
            BuddyReactions.update(card.getStack(), Math.max(0, getAge()));
        }
        int focusX = card == null ? 10 : card.getFocusX();
        int focusY = card == null ? 10 : card.getFocusY();
        var about = card != null ? card.getStack() : getStack();
        if (card != null && card.getSplitOffset() > 0) {
            int split = card.getSplitOffset();
            float box = Math.max(0, height - (full - card.getModelHeight()));
            float body = Math.max(0, height - (full - card.getContentHeight()));
            int lift = Config.get().theme == TooltipTheme.VANILLA ? 3 : 0;
            TooltipRenderer.skipEffects();
            TooltipRenderer.drawModelBackground();
            TooltipRenderer.setItem(about);
            TooltipRenderer.draw(graphics, tier, foil, getColor(), x, y - lift, card.getModelWidth(), box + lift, card.getModelWidth() / 2,
                    card.getModelHeight() / 2, alpha, now);
            if (lift > 0) TooltipRenderer.setHeadHeight(0);
            TooltipRenderer.setItem(about);
            TooltipRenderer.draw(graphics, tier, foil, getColor(), x + split, y, width - split, body, 10, 10, alpha, now);
        } else {
            if (card != null) TooltipRenderer.setHeadHeight(Math.max(0, card.getHeadHeight() + headShift));
            if (card != null && card.hasModelArea()) TooltipRenderer.drawModelBackground();
            TooltipRenderer.setItem(about);
            TooltipRenderer.draw(graphics, tier, foil, getColor(), x, y, width, height, focusX, focusY, alpha, now);
        }
        BuddyReactions.clear();
    }

    static final class RenderState {
        Tier tier = Tier.COMMON;
        boolean foil;
        boolean closing;
        boolean secondary;
        int color;
        int oldColor;
        float colorProgress = 1;
        float alpha;
        float durability;
        float durabilityVisibility;
        long changedAt;
        List<ClientTooltipComponent> previousLines;
        int previousWidth;
        int previousHeight;
        float previousTextAlpha;
        float swapProgress = 1;
        final ArrayDeque<Ripple> ripples = new ArrayDeque<>();
    }

    static void drawOverlay(GuiGraphicsExtractor graphics, RenderState look, List<ClientTooltipComponent> lines, Font font, int x, int y,
            int width, int height, float shownWidth, float shownHeight, long now) {
        var saved = ripples;
        int savedColor = color, savedOld = oldColor;
        float savedRecolor = colorProgress, savedAlpha = alpha, savedLevel = durability, savedSwing = durabilityVisibility,
                savedScroll = scroll;
        long savedTime = lastFrameTime, savedChanged = changedAt;
        boolean savedPushed = posePushed, savedClosing = closing;
        int savedShift = headShift, savedGap = previousTitleGap;
        float savedInk = textAlpha, savedSwap = swapProgress, savedPast = previousTextAlpha;
        long savedReveal = revealedAt;
        revealedAt = 0;
        secondary = look.secondary;
        headShift = 0;
        previousTitleGap = 0;
        swapProgress = look.swapProgress;
        previousTextAlpha = look.previousTextAlpha;
        ripples = look.ripples;
        color = look.color;
        oldColor = look.oldColor;
        colorProgress = look.colorProgress;
        alpha = look.alpha;
        durability = look.durability;
        durabilityVisibility = look.durabilityVisibility;
        scroll = 0;
        lastFrameTime = now;
        changedAt = look.changedAt;
        posePushed = true;
        closing = look.closing;

        var card = lines.getFirst() instanceof TooltipCard v ? v : null;
        shownWidth = width + 2 * snapToPixel((shownWidth - width) / 2);
        shownHeight = height + snapToPixel(shownHeight - height);
        float center = x + width / 2f;
        float base = y + height;
        graphics.pose().pushMatrix();
        graphics.pose().translate(center - shownWidth / 2 - x, base - shownHeight - y);
        drawPanels(graphics, card, look.tier, look.foil, x, y, shownWidth, shownHeight, height, alpha, now);
        graphics.pose().popMatrix();
        boolean centered = Config.get().theme == TooltipTheme.VANILLA;
        boolean resizing = swapProgress < 1 || shownWidth != width || shownHeight != height;
        float left = center - shownWidth / 2, top = base - shownHeight;
        frameRight = left + shownWidth - x;
        frameBottom = height;
        int side = Config.get().theme == TooltipTheme.ASTRA || Config.get().theme == TooltipTheme.COZY || centered ? 6 : 2;
        if (resizing) GuiMesh.pushClip(graphics, (int) Math.floor(left) - side, (int) Math.floor(top) - 3,
                (int) Math.ceil(left + shownWidth) + side, (int) Math.ceil(base) + 3);
        if (swapProgress < 1 && look.previousLines != null) {
            drawLines(graphics, look.previousLines, font, x, y, look.previousWidth, look.previousHeight,
                    (centered ? center - look.previousWidth / 2f : left) - x, top - y, true);
        }
        drawLines(graphics, lines, font, x, y, width, height, (centered ? center - width / 2f : left) - x, top - y, false);
        if (resizing) GuiMesh.popClip(graphics);

        secondary = false;
        revealedAt = savedReveal;
        ripples = saved;
        color = savedColor;
        oldColor = savedOld;
        colorProgress = savedRecolor;
        alpha = savedAlpha;
        durability = savedLevel;
        durabilityVisibility = savedSwing;
        scroll = savedScroll;
        lastFrameTime = savedTime;
        changedAt = savedChanged;
        posePushed = savedPushed;
        closing = savedClosing;
        headShift = savedShift;
        previousTitleGap = savedGap;
        textAlpha = savedInk;
        swapProgress = savedSwap;
        previousTextAlpha = savedPast;
    }

    private static void updateOpen(int newX, int newY, int newWidth, int newHeight, float delta) {
        shown = true;
        idleTime = 0;
        var before = content;
        content = pendingContent;
        var current = Minecraft.getInstance().screen;
        if (screen != current) alpha = 0;
        screen = current;

        var stack = getHoveredStack();
        boolean different = stack != lastStack && !ItemStack.isSameItemSameComponents(stack, lastStack);
        boolean visible = alpha > 0 && Config.get().animation;
        int shade = getColor();
        if (different) {
            lastStack = stack.copy();
            scrollTarget = 0;
            tier = Tier.of(stack);
            foil = Tier.hasFoil(stack);
        }
        color = SigilTheme.getColor(stack, tier);
        if (!visible) {
            changedAt = lastFrameTime;
            swapProgress = 1;
            previousLines = null;
        } else if (different && before != null && (previousLines == null || !isFirstHalf(swapProgress))) {
            previousLines = before;
            previousWidth = width;
            previousHeight = height;
            previousHeadHeight = headHeight;
            previousTextAlpha = swapProgress < 1 ? getTextAlpha(swapProgress) : 1;
            swapProgress = 0;
            changedAt = lastFrameTime + getPopDelay();
            hasModel = before.lines().getFirst() instanceof TooltipCard v && v.hasModel();
        }
        if (different || !visible) {
            ripple();
            boolean card = content != null && content.lines().getFirst() instanceof TooltipCard;
            revealedAt = card && Config.get().reveal && Config.get().animation && Minecraft.getInstance().level != null
                    && FoundItems.markFound(stack) ? lastFrameTime : 0;
        }
        float share = stack.isDamageableItem() ? 1 - stack.getDamageValue() / (float) stack.getMaxDamage() : 1;
        float wiggle = stack.isDamageableItem() ? 1 : 0;
        float keep = Config.get().animation ? (float) Math.exp(-Math.min(delta, 120) / 110) : 0;
        if (!visible) durability = durabilityVisibility = 0;
        durability = approach(durability, share, keep);
        durabilityVisibility = approach(durabilityVisibility, wiggle, keep);

        var theme = Config.get().theme;
        boolean centered = theme == TooltipTheme.VANILLA;
        var window = Minecraft.getInstance().getWindow();
        boolean cozy = theme == TooltipTheme.COZY;
        float nextX = fit(newX, newWidth, window.getGuiScaledWidth(), centered ? 13 : TooltipRenderer.getPaddingX() + 3);
        float nextY = fit(newY, newHeight, window.getGuiScaledHeight(), cozy && Config.get().cozyBuddy != Cozy.Buddy.NONE
                ? TooltipRenderer.getPaddingY() + 13 : Math.max(10, TooltipRenderer.getPaddingY() + 6));
        float nextAnchor = centered ? nextX + newWidth / 2f : nextX;
        var card = content != null && content.lines().getFirst() instanceof TooltipCard v ? v : null;
        int nextHead = card == null ? 0 : card.getHeadHeight();
        if (!visible) {
            offsetX.reset();
            offsetY.reset();
            widthOffset.reset();
            heightOffset.reset();
            headOffset.reset();
            headShift = 0;
            colorProgress = 1;
            scroll = scrollTarget = 0;
        } else {
            boolean jumped = Math.abs(nextAnchor - anchor) > 12 || Math.abs(nextY - targetY) > 12;
            if (different || jumped || newWidth != width || newHeight != height) {
                offsetX.add(anchor - nextAnchor);
                offsetY.add(targetY - nextY);
                widthOffset.add(width - newWidth);
                heightOffset.add(height - newHeight);
                headOffset.add(headHeight - nextHead);
            }
            if (different) {
                oldColor = shade;
                colorProgress = 0;
            }
        }
        targetX = nextX;
        targetY = nextY;
        anchor = nextAnchor;
        headHeight = nextHead;
        x = newX;
        y = newY;
        width = newWidth;
        height = newHeight;
        alpha = Config.get().animation ? Math.min(1, alpha + Mth.clamp(delta, 1, 40) / FADE_IN) : 1;
    }

    private static void ripple() {
        if (!Config.get().animation) return;
        if (ripples.size() == MAX_RIPPLES) ripples.removeFirst();
        var card = content != null && content.lines().getFirst() instanceof TooltipCard v ? v : null;
        ripples.add(new Ripple(lastFrameTime, TooltipRenderer.getPaddingX() + (card == null ? 10 : card.getFocusX()),
                TooltipRenderer.getPaddingY() + (card == null ? 10 : card.getFocusY()), color));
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

    static float snapToPixel(float value) {
        float scale = Minecraft.getInstance().getWindow().getGuiScale();
        return Math.round(value * scale) / scale;
    }

    private static ItemStack getHoveredStack() {
        if (Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> screen) {
            var slot = ((AbstractContainerScreenAccessor) screen).astra$slot();
            if (slot != null && slot.hasItem()) return slot.getItem();
        }
        return pendingStack;
    }
}
