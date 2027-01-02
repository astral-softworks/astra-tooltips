package dev.astra.tooltips;

import dev.astra.tooltips.mixin.gui.GuiGraphicsExtractorAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

public final class TooltipRenderer {

    private static final int MARGIN = 20;
    private static final float WAVE = Mth.TWO_PI / 15;
    private static final RoundedOutline OUTLINE = new RoundedOutline();

    private final GuiMesh mesh;
    private final Config config;
    private final Tier tier;
    private final boolean foil;
    private int color;
    private float left;
    private float top;
    private float right;
    private float bottom;
    private float focusX;
    private float focusY;
    private final long now;
    private float cornerRadius;

    private TooltipRenderer(GuiMesh mesh, Config config, Tier tier, boolean foil, int color, float left, float top, float right,
            float bottom, float focusX, float focusY, long now) {
        this.mesh = mesh;
        this.config = config;
        this.tier = tier;
        this.foil = foil;
        this.color = color;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.focusX = focusX;
        this.focusY = focusY;
        this.now = now;
    }

    private static int headHeight = -1;
    private static boolean noEffects;
    private static boolean hasModel;

    static void setHeadHeight(int value) {
        headHeight = value;
    }

    static void drawModelBackground() {
        hasModel = true;
    }

    static void skipEffects() {
        noEffects = true;
    }

    private static ItemElement element = ItemElement.NONE;
    private static int stars;
    private static boolean winged;

    static void setItem(ItemStack stack) {
        element = ItemElement.of(stack);
        stars = Tier.getStars(stack);
        winged = stack.has(DataComponents.GLIDER);
    }

    static int getPaddingX() {
        var config = Config.get();
        return switch (config.theme) {
            case JADE -> 4;
            case COZY -> config.cozyStitched ? 9 : 7;
            case SIGIL -> 10;
            default -> 7;
        };
    }

    static int getPaddingY() {
        return Config.get().theme == TooltipTheme.VANILLA ? 4 : getPaddingX();
    }

    public static void draw(GuiGraphicsExtractor graphics, Tier tier, boolean foil, int color, int x, int y, float width, float height,
            int focusX, int focusY, float alpha, long now) {
        var config = Config.get();
        width = Math.max(0, width);
        height = Math.max(0, height);
        int padX = getPaddingX();
        int padY = getPaddingY();
        boolean scenery = config.has(TooltipEffect.WAVES) && config.theme != TooltipTheme.ASTRA && config.theme != TooltipTheme.JADE
                && config.theme != TooltipTheme.SIGIL;
        float seconds = config.animation ? now % 6283185 / 1000f : 0;
        var area = new ScreenRectangle(x - padX - MARGIN, y - padY - MARGIN, (int) width + padX * 2 + 1 + MARGIN * 2,
                (int) height + padY * 2 + 1 + MARGIN * 2);
        GuiMesh mesh = new GuiMesh(graphics.pose(), area, alpha);
        var painter = new TooltipRenderer(mesh, config, tier, foil, color, x - padX, y - padY, x + width + padX, y + height + padY,
                x + focusX, y + focusY, now);
        switch (config.theme) {
            case ASTRA -> painter.drawAstra();
            case DUNGEONS -> painter.drawDungeons();
            case BEDROCK -> painter.drawBedrock();
            case JADE -> painter.drawJade();
            case VANILLA -> painter.drawVanilla();
            case SIGIL -> SigilTheme.drawCard(mesh, element, tier, color, Math.round(painter.left), Math.round(painter.top),
                    painter.right - painter.left, painter.bottom - painter.top, noEffects, painter.getPanelColor(250), seconds);
            case COZY -> {
                int totalWidth = Math.round(width) + padX * 2;
                int totalHeight = Math.round(height) + padY * 2;
                graphics.pose().pushMatrix();
                graphics.pose().translate(x - padX, y - padY);
                graphics.pose().scale((width + padX * 2) / totalWidth, (height + padY * 2) / totalHeight);
                graphics.pose().translate(padX - x, padY - y);
                mesh = new GuiMesh(graphics.pose(), area, alpha);
                graphics.pose().popMatrix();
                var cozy = new TooltipRenderer(mesh, config, tier, foil, color, x - padX, y - padY, x + width + padX, y + height + padY,
                        x + focusX, y + focusY, now);
                cozy.cornerRadius = config.cozyRound ? 3 : 1;
                cozy.drawHalo();
                CozyRenderer.drawPanel(mesh, config, tier, color, x - padX, y - padY, totalWidth, totalHeight, noEffects, winged, now,
                        () -> cozy.drawLights(2));
                painter = cozy;
            }
        }
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
        boolean skipped = noEffects;
        headHeight = -1;
        noEffects = false;
        hasModel = false;
        drawOrnaments(graphics, config, tier, color, x - padX, y - padY, x + width + padX, y + height + padY, alpha, now);
        if (!skipped && config.theme == TooltipTheme.SIGIL) SigilTheme.drawLetters(graphics, element, tier, x - padX, y - padY,
                x + width + padX, y + height + padY, alpha, seconds);
        if (!skipped && scenery) ElementEffects.draw(graphics, element, x - padX, y - padY, x + width + padX, y + height + padY,
                alpha * config.opacity(), seconds);
        if (!skipped) drawSparkles(graphics, config, tier, foil, color, x - padX, y - padY, x + width + padX, y + height + padY, alpha,
                now);
        element = ItemElement.NONE;
        stars = 0;
        winged = false;
    }

    public static void drawSlot(GuiGraphicsExtractor graphics, int x, int y, int color, float alpha) {
        var theme = Config.get().theme;
        if (theme == TooltipTheme.ASTRA) drawIconBadge(graphics, x, y, color, alpha);
        else if (theme == TooltipTheme.COZY) CozyRenderer.drawSlot(graphics, x, y, color, alpha);
        else if (theme == TooltipTheme.BEDROCK) {
            var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x, y, TooltipCard.ICON_SIZE, TooltipCard.ICON_SIZE), alpha);
            drawInset(mesh, x, y, TooltipCard.ICON_SIZE, TooltipCard.ICON_SIZE, mix(color, 0x000000, 0.2f));
            ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
        } else if (theme == TooltipTheme.DUNGEONS) drawSprite(graphics, theme, "slot", x, y, TooltipCard.ICON_SIZE, TooltipCard.ICON_SIZE,
                color, alpha);
    }

    static void drawItemShine(GuiGraphicsExtractor graphics, Tier tier, int color, float x, float y, float left, float top, float right,
            float bottom, float alpha, long now) {
        var config = Config.get();
        if (config.theme == TooltipTheme.BEDROCK) {
            element = ItemElement.NONE;
            stars = 0;
            return;
        }
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle((int) left - MARGIN, (int) top - MARGIN,
                (int) (right - left) + MARGIN * 2, (int) (bottom - top) + MARGIN * 2), alpha);
        if (config.theme == TooltipTheme.JADE && color == TooltipTheme.JADE.color(tier)) color = TooltipTheme.ASTRA.color(tier);
        var painter = new TooltipRenderer(mesh, config, tier, false, color, left, top, right, bottom, x, y, now);
        painter.drawRays();
        painter.drawTwinkles();
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
        element = ItemElement.NONE;
        stars = 0;
    }

    public static void drawDivider(GuiGraphicsExtractor graphics, int x, int y, int width, int color, float alpha) {
        var theme = Config.get().theme;
        if (theme == TooltipTheme.JADE) return;
        if (theme == TooltipTheme.ASTRA) {
            drawWave(graphics, x, y, width, color, alpha);
            return;
        }
        if (theme == TooltipTheme.COZY) {
            CozyRenderer.drawDivider(graphics, x, y, width, alpha);
            return;
        }
        if (theme == TooltipTheme.VANILLA) {
            var fading = new GuiMesh(graphics.pose(), new ScreenRectangle(x, y, width, 1), alpha);
            int middle = x + width / 2;
            fading.fillHorizontalGradient(x, y, middle, y + 1, argb(color, 0), argb(color, 230));
            fading.fillHorizontalGradient(middle, y, x + width, y + 1, argb(color, 230), argb(color, 0));
            ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(fading);
            return;
        }
        if (theme == TooltipTheme.BEDROCK) {
            var groove = new GuiMesh(graphics.pose(), new ScreenRectangle(x, y, width, 2), alpha);
            groove.fillRect(x, y, x + width, y + 1, argb(0x1E1E1F, 255));
            groove.fillRect(x, y + 1, x + width, y + 2, argb(0x5A5B5C, 255));
            ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(groove);
            return;
        }
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x, y, width, 1), alpha);
        mesh.fillHorizontalGradient(x, y, x + width, y + 1, argb(color, 170), argb(color, 0));
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    public static void drawDurabilityBar(GuiGraphicsExtractor graphics, int x, int y, int width, Tier tier, int color, float alpha) {
        var theme = Config.get().theme;
        float level = TooltipManager.getDurability();
        int fill = Mth.hsvToRgb(level / 3, 0.8f, 0.95f) & 0xFFFFFF;
        if (theme == TooltipTheme.BEDROCK) {
            var bar = new GuiMesh(graphics.pose(), new ScreenRectangle(x, y, width, 5), alpha);
            drawBlockBar(bar, x, y, width, 5, x + 1 + Math.max(1, Math.round((width - 2) * level)), fill);
            ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(bar);
            return;
        }
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x, y, width, 5), alpha);
        int end = x + 1 + Math.max(1, Math.round((width - 2) * level));
        drawFramedBar(mesh, x, y, width, 5, frame(theme), end, fill, true, theme == TooltipTheme.DUNGEONS ? 7 : 0);
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static int frame(TooltipTheme theme) {
        return theme == TooltipTheme.JADE ? 0x383838 : 0x050405;
    }

    private static void drawFramedBar(GuiMesh mesh, int x, int y, int width, int height, int frame, int end, int fill, boolean shaded,
            int step) {
        drawTile(mesh, x, y, width, height, argb(frame, 255), argb(0x201C22, 255));
        if (end > x + 1) {
            mesh.fillRect(x + 1, y + 1, end, y + height - 1, argb(fill, 255));
            if (shaded) {
                mesh.fillRect(x + 1, y + 1, end, y + 2, argb(mix(fill, 0xFFFFFF, 0.4f), 255));
                mesh.fillRect(x + 1, y + height - 2, end, y + height - 1, argb(mix(fill, 0x000000, 0.3f), 255));
            }
        }
        if (step <= 0) return;
        int blocks = Math.max(1, Math.round((width - 1) / (float) step));
        for (int i = 1; i < blocks; i++) {
            float notch = x + TooltipManager.snapToPixel((width - 1) * i / (float) blocks);
            mesh.fillRect(notch, y + 1, notch + 1, y + height - 1, argb(frame, 255));
        }
    }

    private static void drawTile(GuiMesh mesh, int x, int y, int width, int height, int frame, int back) {
        drawBorder(mesh, x, y, width, height, frame);
        mesh.fillRect(x + 1, y + 1, x + width - 1, y + height - 1, back);
    }

    private static void drawBorder(GuiMesh mesh, int x, int y, int width, int height, int color) {
        mesh.fillRect(x + 1, y, x + width - 1, y + 1, color);
        mesh.fillRect(x + 1, y + height - 1, x + width - 1, y + height, color);
        mesh.fillRect(x, y + 1, x + 1, y + height - 1, color);
        mesh.fillRect(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    static int getBundleInset() {
        var theme = Config.get().theme;
        return theme == TooltipTheme.DUNGEONS || theme == TooltipTheme.BEDROCK ? 0 : 1;
    }

    public static int getBundleRowOffset(int index, int shown, int total) {
        int more = total > 12 ? 1 : 0;
        int places = shown + more, rest = places % 4;
        return rest > 0 && index + more > places - rest ? (4 - rest) * 12 : 0;
    }

    public static void drawBundleBar(GuiGraphicsExtractor graphics, int x, int y, float level) {
        var theme = Config.get().theme;
        var tier = Tier.of(TooltipManager.getStack());
        float alpha = TooltipManager.getAlpha();
        boolean full = level >= 1;
        level = Math.min(level, 1);
        int color = TooltipManager.getColor();
        int fill = full ? getFullBarColor(theme) : getBarColor(theme, tier, color);
        x += getBundleInset();
        int width = 96 - getBundleInset() * 2;
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x - 1, y - 1, width + 2, 15), alpha);
        int end = level <= 0 ? x : x + 1 + Math.max(1, Math.round((width - 2) * level));
        if (theme == TooltipTheme.ASTRA) {
            fillRounded(mesh, x, y, x + width, y + 13, 6.5f, argb(mix(fill, 0xFFFFFF, 0.5f), 34));
            if (level > 0) fillRounded(mesh, x + 1.5f, y + 1.5f, x + 1.5f + Math.max(10, (width - 3) * level), y + 11.5f, 5,
                    argb(mix(fill, 0x000000, 0.12f), 215));
        } else if (theme == TooltipTheme.COZY) {
            CozyRenderer.drawBar(mesh, x, y, width, 13, end, fill);
        } else if (theme == TooltipTheme.BEDROCK) {
            drawBlockBar(mesh, x, y, width, 13, end, fill);
        } else {
            drawFramedBar(mesh, x, y, width, 13, frame(theme), end, fill, theme != TooltipTheme.JADE, theme == TooltipTheme.DUNGEONS ? 8
                    : 0);
        }
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static int getBarColor(TooltipTheme theme, Tier tier, int color) {
        if (theme == TooltipTheme.JADE && color == TooltipTheme.JADE.color(tier)) color = mix(TooltipTheme.ASTRA.color(tier), 0x000000,
                0.2f);
        int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
        return g > r * 1.15f && g > b * 1.15f ? mix(color, 0x2FA8E0, 0.65f) : color;
    }

    private static int getFullBarColor(TooltipTheme theme) {
        return switch (theme) {
            case ASTRA -> 0xF27A62;
            case DUNGEONS -> 0xD9481E;
            case BEDROCK -> 0xC93A2C;
            case JADE -> 0xC8552D;
            case VANILLA -> 0xE0572A;
            case SIGIL -> 0xE8665A;
            case COZY -> 0xE06A52;
        };
    }

    static void drawGrid(GuiGraphicsExtractor graphics, int x, int y, int size, int columns, int count) {
        var theme = Config.get().theme;
        int color = TooltipManager.getColor();
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x - 1, y - 1, columns * size + 2, (count + 8) / 9 * size + 2),
                TooltipManager.getAlpha());
        for (int i = 0; i < count; i++) {
            int left = x + i % 9 * size, top = y + i / 9 * size;
            switch (theme) {
                case ASTRA -> fillRounded(mesh, left + 0.5f, top + 0.5f, left + size - 0.5f, top + size - 0.5f, 5,
                        argb(mix(color, 0xFFFFFF, 0.55f), 26));
                case COZY -> CozyRenderer.drawTile(mesh, Config.get(), left, top, size, color, false);
                case JADE -> drawTile(mesh, left, top, size, size, argb(0x383838, 255), argb(0x1C1C1C, 255));
                case DUNGEONS -> drawTile(mesh, left, top, size, size, argb(0x6B645C, 255), argb(0x17141A, 255));
                case BEDROCK -> drawInset(mesh, left, top, size, size, 0x0B0B0C);
                case SIGIL -> drawTile(mesh, left, top, size, size, argb(mix(0x0A0C10, color, 0.45f), 255), argb(0x0A0C10, 255));
                case VANILLA -> drawTile(mesh, left, top, size, size, argb(mix(0x201C22, color, 0.3f), 255), argb(0x1A161D, 255));
            }
        }
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    public static void drawBundleSlot(GuiGraphicsExtractor graphics, int x, int y, boolean selected) {
        var theme = Config.get().theme;
        float alpha = TooltipManager.getAlpha();
        int color = TooltipManager.getColor();
        if (theme == TooltipTheme.DUNGEONS) drawSprite(graphics, theme, "slot", x, y, 24, 24, color, alpha);
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x - 1, y - 1, 26, 26), alpha);
        switch (theme) {
            case ASTRA -> fillRounded(mesh, x + 1, y + 1, x + 23, y + 23, 7, argb(mix(color, 0xFFFFFF, 0.55f), selected ? 75 : 24));
            case DUNGEONS -> {
                if (selected) mesh.fillRect(x + 3, y + 3, x + 21, y + 21, argb(mix(color, 0xFFFFFF, 0.5f), 90));
            }
            case BEDROCK -> {
                drawInset(mesh, x + 1, y + 1, 22, 22, 0x0B0B0C);
                if (selected) mesh.fillRect(x + 3, y + 3, x + 21, y + 21, argb(0xFFFFFF, 60));
            }
            case JADE -> drawTile(mesh, x + 1, y + 1, 22, 22, argb(0x383838, 255), argb(selected ? 0x3C3C3C : 0x1C1C1C, 255));
            case SIGIL -> drawTile(mesh, x + 1, y + 1, 22, 22, argb(mix(0x0A0C10, color, selected ? 0.9f : 0.45f), 255),
                    argb(0x0A0C10, 255));
            case VANILLA -> drawTile(mesh, x + 1, y + 1, 22, 22, argb(mix(0x201C22, color, 0.3f), 255),
                    argb(selected ? mix(0x201C22, color, 0.35f) : 0x1A161D, 255));
            case COZY -> CozyRenderer.drawTile(mesh, Config.get(), x + 1, y + 1, 22, color, selected);
        }
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    public static void drawBundleSelection(GuiGraphicsExtractor graphics, int x, int y) {
        var theme = Config.get().theme;
        int color = TooltipManager.getColor();
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x - 1, y - 1, 26, 26), TooltipManager.getAlpha());
        switch (theme) {
            case ASTRA -> outlineRounded(mesh, x + 1, y + 1, x + 23, y + 23, 7, argb(mix(color, 0xFFFFFF, 0.45f), 235));
            case DUNGEONS, BEDROCK -> drawBorder(mesh, x, y, 24, 24, argb(0xFFFFFF, 255));
            case JADE -> drawBorder(mesh, x + 1, y + 1, 22, 22, argb(0xE0E0E0, 255));
            case SIGIL, VANILLA -> drawBorder(mesh, x + 1, y + 1, 22, 22, argb(mix(color, 0xFFFFFF, 0.4f), 255));
            case COZY -> drawBorder(mesh, x + 1, y + 1, 22, 22, argb(Config.get().color(Cozy.Part.TITLE), 255));
        }
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    public static void drawModelBackground(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color, float alpha) {
        var theme = Config.get().theme;
        if (theme != TooltipTheme.DUNGEONS && theme != TooltipTheme.BEDROCK) return;
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x, y, width, height), alpha);
        float cx = x + width / 2f;
        float cy = y + height / 2f;
        int inner = argb(color, 70);
        int none = argb(color, 0);
        for (int i = 0; i < 24; i++) {
            float a = i * Mth.TWO_PI / 24;
            float b = (i + 1) * Mth.TWO_PI / 24;
            float rx = width / 2f;
            float ry = Math.min(height, 58) / 2f;
            mesh.addTriangle(cx, cy, inner, cx + Mth.cos(a) * rx, cy + Mth.sin(a) * ry, none, cx + Mth.cos(b) * rx, cy + Mth.sin(b) * ry,
                    none);
        }
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static void drawOrnaments(GuiGraphicsExtractor graphics, Config config, Tier tier, int color, float left, float top,
            float right, float bottom, float alpha, long now) {
        var theme = config.theme;
        if (theme == TooltipTheme.DUNGEONS) {
            drawSprite(graphics, theme, "corner_top_left", left - 2, top - 2, 9, 9, color, alpha);
            drawSprite(graphics, theme, "corner_top_right", right - 7, top - 2, 9, 9, color, alpha);
            drawSprite(graphics, theme, "corner_bottom_left", left - 2, bottom - 7, 9, 9, color, alpha);
            drawSprite(graphics, theme, "corner_bottom_right", right - 7, bottom - 7, 9, 9, color, alpha);
            float pulse = config.animation ? 0.5f - 0.5f * Mth.cos(now % 2600 / 2600f * Mth.TWO_PI) : 0;
            int gem = mix(color, 0xFFFFFF, 0.45f * pulse * Math.min(config.amount, 1));
            drawSprite(graphics, theme, "gem", (left + right) / 2 - 4.5f, top - 6, 9, 9, gem, alpha);
            if (config.animation) drawGemGleam(graphics, config, tier, color, left, top, right, alpha, now);
        }

    }

    private static void drawGemGleam(GuiGraphicsExtractor graphics, Config config, Tier tier, int color, float left, float top, float right,
            float alpha, long now) {
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle((int) left - 3, (int) top - 7, (int) (right - left) + 7, 16), alpha);
        float middle = (left + right) / 2;
        int light = mix(color, 0xFFFFFF, 0.75f);
        int glint = (int) (now % 3700 / 45) - 3;
        for (int dx = -3; dx <= 3; dx++) {
            int dy = glint - dx;
            if (Math.abs(dx) + Math.abs(dy) <= 3) {
                float x = middle - 0.5f + dx, y = top - 2 + dy;
                mesh.fillRect(x, y, x + 1, y + 1, argb(0xFFFFFF, (int) (255 * Math.min(config.amount, 1))));
            }
        }
        if (config.has(TooltipEffect.GLOW) && tier.ordinal() >= Tier.EPIC.ordinal()) {
            float strength = Math.min(config.amount, 1.4f) * config.opacity();
            int time = (int) (now % 5600);
            float half = (right - left) / 2;
            if (time < 600) {
                float head = 4 + time / 600f * (half - 5);
                for (int i = 0; i < 10; i++) {
                    float at = head - i;
                    if (at < 4 || at > half - 5) continue;
                    int tint = argb(light, (int) (255 * (1 - i / 10f) * strength));
                    mesh.fillRect(middle + at, top, middle + at + 1, top + 1, tint);
                    mesh.fillRect(middle - at - 1, top, middle - at, top + 1, tint);
                }
            } else if (time < 1100) {
                int tint = argb(light, (int) (230 * Mth.square((1100 - time) / 500f) * strength));
                mesh.fillRect(left - 1, top - 1, left + 4, top, tint);
                mesh.fillRect(left - 1, top, left, top + 5, tint);
                mesh.fillRect(right - 4, top - 1, right + 1, top, tint);
                mesh.fillRect(right, top, right + 1, top + 5, tint);
            }
        }
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static final Identifier[] TWINKLE = {
            Identifier.withDefaultNamespace("textures/particle/glitter_0.png"),
            Identifier.withDefaultNamespace("textures/particle/glitter_1.png"),
            Identifier.withDefaultNamespace("textures/particle/glow.png")};

    private static int getSparkleCount(Config config, Tier tier, boolean foil) {
        if (!config.has(TooltipEffect.SPARKLES) || tier.sparkles == 0 || config.amount <= 0) return 0;
        return Math.max(3, Math.round((foil ? Math.max(tier.sparkles, 8) : tier.sparkles) * (stars == 3 ? 0.75f : 0.45f) * config.amount));
    }

    private static void drawSparkles(GuiGraphicsExtractor graphics, Config config, Tier tier, boolean foil, int color,
                                float left, float top, float right, float bottom, float alpha, long now) {
        int count = getSparkleCount(config, tier, foil);
        float width = right - left, height = bottom - top;
        for (int i = 0; i < count; i++) {
            float time = noise(i, 4);
            if (config.animation) time += now % 100000000 / (1500 + noise(i, 3) * 1100);
            long seed = (long) time * 31 + i;
            float phase = (time - (long) time) / 0.7f;
            if (phase >= 1) continue;
            float along = (i + noise(seed, 5)) / count * 2 * (width + height);
            float x, y, in = noise(seed, 6) * 6 - 3;
            if (along < width) {
                x = left + along;
                y = top + in;
            } else if (along < width + height) {
                x = right - in;
                y = top + along - width;
            } else if (along < 2 * width + height) {
                x = right - (along - width - height);
                y = bottom - in;
            } else {
                x = left + in;
                y = bottom - (along - 2 * width - height);
            }
            drawSparkle(graphics, color, x, y - phase * 4, phase, noise(seed, 7), alpha);
        }
    }

    private static void drawSparkle(GuiGraphicsExtractor graphics, int color, float x, float y, float phase, float size, float alpha) {
        float open = Mth.sin(phase * Mth.PI);
        if (Config.get().theme == TooltipTheme.ASTRA) {
            var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle((int) x - 8, (int) y - 8, 17, 17), alpha);
            GlowShapes.drawStar(mesh, x, y, (2.5f + 3.5f * size) * open, mix(color, 0xFFFFFF, 0.65f), (int) (255 * Math.min(1, open * 2)));
            ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
            return;
        }
        int frame = open > 0.65f && size > 0.3f ? 2 : open > 0.3f ? 1 : 0;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x - 4.5f, y - 4.5f);
        int tint = argb(mix(color, 0xFFFFFF, 0.65f), (int) (255 * Math.min(1, open * 2) * alpha));
        graphics.blit(RenderPipelines.GUI_TEXTURED, TWINKLE[frame], 0, 0, 0, 0, 8, 8, 8, 8, tint);
        graphics.pose().popMatrix();
    }

    private static void drawSprite(GuiGraphicsExtractor graphics, TooltipTheme theme, String name, float x, float y, int width, int height,
            int color, float alpha) {
        var id = Identifier.fromNamespaceAndPath("astra_tooltips", theme.name().toLowerCase(Locale.ROOT) + "/" + name);
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, id, 0, 0, width, height, argb(color, (int) (255 * alpha)));
        graphics.pose().popMatrix();
    }

    private static void drawIconBadge(GuiGraphicsExtractor graphics, int x, int y, int color, float alpha) {
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x - 1, y - 1, TooltipCard.ICON_SIZE + 2, TooltipCard.ICON_SIZE + 2),
                alpha);
        fillRounded(mesh, x, y, x + TooltipCard.ICON_SIZE, y + TooltipCard.ICON_SIZE, TooltipCard.ICON_SIZE / 2f,
                argb(mix(color, 0xFFFFFF, 0.55f), 30));
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    static void fillRounded(GuiMesh mesh, float left, float top, float right, float bottom, float radius, int color) {
        OUTLINE.set(left, top, right, bottom, radius);
        float cx = (left + right) / 2;
        float cy = (top + bottom) / 2;
        float pixel = TooltipManager.getPixelSize();
        int none = color & 0xFFFFFF;
        for (int i = 0; i < RoundedOutline.COUNT; i++) {
            mesh.addTriangle(cx, cy, color, OUTLINE.x[i], OUTLINE.y[i], color, OUTLINE.x[i + 1], OUTLINE.y[i + 1], color);
            mesh.addQuad(OUTLINE.x[i], OUTLINE.y[i], color, OUTLINE.x(i, pixel), OUTLINE.y(i, pixel), none,
                    OUTLINE.x(i + 1, pixel), OUTLINE.y(i + 1, pixel), none, OUTLINE.x[i + 1], OUTLINE.y[i + 1], color);
        }
    }

    static void outlineRounded(GuiMesh mesh, float left, float top, float right, float bottom, float radius, int color) {
        OUTLINE.set(left, top, right, bottom, radius);
        float pixel = TooltipManager.getPixelSize();
        for (int i = 0; i < RoundedOutline.COUNT; i++) {
            float[] at = {-1 - pixel, -1, 0, pixel};
            for (int band = 0; band < 3; band++) {
                int near = band == 0 ? color & 0xFFFFFF : color;
                int far = band == 2 ? color & 0xFFFFFF : color;
                mesh.addQuad(OUTLINE.x(i, at[band]), OUTLINE.y(i, at[band]), near, OUTLINE.x(i, at[band + 1]), OUTLINE.y(i, at[band + 1]),
                        far,
                        OUTLINE.x(i + 1, at[band + 1]), OUTLINE.y(i + 1, at[band + 1]), far, OUTLINE.x(i + 1, at[band]),
                                OUTLINE.y(i + 1, at[band]), near);
            }
        }
    }

    private static void drawWave(GuiGraphicsExtractor graphics, int x, int y, int width, int color, float alpha) {
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x - 1, y - 4, width + 2, 9), alpha);
        float level = TooltipManager.getDurability();
        float end = x + 1 + (width - 2) * level;
        float phase = Config.get().animation ? Util.getMillis() % 2400 / 2400f * Mth.TWO_PI : 0;
        float swing = TooltipManager.getDurabilityVisibility();
        int track = mix(color, 0xFFFFFF, 0.5f);
        int fill = mix(track, mix(0xFF5A4F, color, (level - 0.15f) * 20), swing);
        drawWaveLine(mesh, x + 1, end, y + 0.5f, 0.6f + 0.25f * swing, Config.get().wavy ? swing * 1.6f : 0, phase,
                argb(fill, (int) (50 + 205 * swing)));
        float rest = end + 4 * swing;
        if (rest < x + width - 1) drawWaveLine(mesh, rest, x + width - 1, y + 0.5f, 0.6f, 0, 0, argb(track, 50));
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static void drawWaveLine(GuiMesh mesh, float from, float to, float y, float radius, float swing, float phase, int color) {
        float feather = TooltipManager.getPixelSize();
        int none = color & 0xFFFFFF;
        int steps = swing < 0.01f ? 1 : Math.max(1, (int) (to - from));
        float step = (to - from) / steps;
        float lastX = from, lastY = 0, lastNx = 0, lastNy = 0;
        for (int i = 0; i <= steps; i++) {
            float x = from + step * i;
            float angle = (x - from) * WAVE - phase;
            float cy = y + Mth.sin(angle) * swing;
            float slope = Mth.cos(angle) * swing * WAVE;
            float ny = 1 / Mth.sqrt(1 + slope * slope);
            float nx = -slope * ny;
            if (i > 0) {
                float r = radius + feather;
                mesh.addQuad(lastX - lastNx * radius, lastY - lastNy * radius, color, lastX + lastNx * radius, lastY + lastNy * radius,
                        color,
                        x + nx * radius, cy + ny * radius, color, x - nx * radius, cy - ny * radius, color);
                for (int side = -1; side <= 1; side += 2) {
                    mesh.addQuad(lastX + lastNx * radius * side, lastY + lastNy * radius * side, color, lastX + lastNx * r * side,
                            lastY + lastNy * r * side, none,
                            x + nx * r * side, cy + ny * r * side, none, x + nx * radius * side, cy + ny * radius * side, color);
                }
            }
            if (i == 0) drawLineCap(mesh, x, cy, -ny, nx, radius, feather, color);
            if (i == steps) drawLineCap(mesh, x, cy, ny, -nx, radius, feather, color);
            lastX = x;
            lastY = cy;
            lastNx = nx;
            lastNy = ny;
        }
    }

    private static void drawLineCap(GuiMesh mesh, float x, float y, float dx, float dy, float radius, float feather, int color) {
        float r = radius + feather;
        int none = color & 0xFFFFFF;
        for (int i = 0; i < 8; i++) {
            float a = Mth.PI * (i / 8f - 0.5f);
            float b = Mth.PI * ((i + 1) / 8f - 0.5f);
            float ax = dx * Mth.cos(a) - dy * Mth.sin(a), ay = dy * Mth.cos(a) + dx * Mth.sin(a);
            float bx = dx * Mth.cos(b) - dy * Mth.sin(b), by = dy * Mth.cos(b) + dx * Mth.sin(b);
            mesh.addTriangle(x, y, color, x + ax * radius, y + ay * radius, color, x + bx * radius, y + by * radius, color);
            mesh.addQuad(x + ax * radius, y + ay * radius, color, x + ax * r, y + ay * r, none, x + bx * r, y + by * r, none,
                    x + bx * radius, y + by * radius, color);
        }
    }

    private void drawAstra() {
        float radius = Math.min(10, (bottom - top) / 2);
        cornerRadius = radius;
        OUTLINE.set(left, top, right, bottom, radius);
        drawShadow();

        int middle = Math.max(1, Mth.ceil((bottom - top - radius * 2) / 6));
        int rows = RoundedOutline.CORNER * 2 + middle;
        int columns = Math.max(4, Mth.ceil((right - left) / 8));
        int[] above = new int[columns + 1];
        int[] below = new int[columns + 1];
        float lastY = top;
        float lastInset = radius;
        for (int row = 0; row <= rows; row++) {
            int corner = Math.min(row, rows - row);
            float inset = 0;
            float y = top + radius + (bottom - top - radius * 2) * (row - RoundedOutline.CORNER) / middle;
            if (corner < RoundedOutline.CORNER) {
                float angle = Mth.HALF_PI * corner / RoundedOutline.CORNER;
                inset = radius * (1 - Mth.sin(angle));
                float drop = radius * (1 - Mth.cos(angle));
                y = row == corner ? top + drop : bottom - drop;
            }
            float width = right - left - inset * 2;
            for (int i = 0; i <= columns; i++) below[i] = getBackgroundColor(left + inset + width * i / columns, y);
            float lastWidth = right - left - lastInset * 2;
            for (int i = 0; row > 0 && i < columns; i++) {
                mesh.addQuad(left + lastInset + lastWidth * i / columns, lastY, above[i], left + inset + width * i / columns, y, below[i],
                        left + inset + width * (i + 1) / columns, y, below[i + 1], left + lastInset + lastWidth * (i + 1) / columns, lastY,
                                above[i + 1]);
            }
            var swap = above;
            above = below;
            below = swap;
            lastY = y;
            lastInset = inset;
        }

        drawLights(1);

        boolean lit = config.has(TooltipEffect.GLOW) && tier != Tier.COMMON;
        if (lit) drawGlowRing();
        float pixel = TooltipManager.getPixelSize();
        float line = Math.max(pixel, 0.5f);
        int border = argb(mix(color, 0xFFFFFF, 0.45f), getPanelColor(55));
        for (int i = 0; i < RoundedOutline.COUNT; i++) {
            int a = getBackgroundColor(OUTLINE.x[i], OUTLINE.y[i]);
            int b = getBackgroundColor(OUTLINE.x[i + 1], OUTLINE.y[i + 1]);
            float light = (border >>> 24) / 255f;
            if (lit) {
                a = blendOver(a, getRingColor(i));
                b = blendOver(b, getRingColor(i + 1));
            }
            int outerA = mix(a, border, light) | a & 0xFF000000;
            int outerB = mix(b, border, light) | b & 0xFF000000;
            mesh.addQuad(OUTLINE.x[i], OUTLINE.y[i], outerA, OUTLINE.x(i, pixel), OUTLINE.y(i, pixel), outerA & 0xFFFFFF,
                    OUTLINE.x(i + 1, pixel), OUTLINE.y(i + 1, pixel), outerB & 0xFFFFFF, OUTLINE.x[i + 1], OUTLINE.y[i + 1], outerB);
            drawRing(i, -line, 0, border, border);
            drawRing(i, -line - pixel, -line, border & 0xFFFFFF, border);
        }
    }

    private void drawShadow() {
        for (int step = 0; step < 4; step++) {
            int near = argb(0x05070C, getPanelColor(3 * (4 - step) * (4 - step)));
            int far = argb(0x05070C, getPanelColor(3 * (3 - step) * (3 - step)));
            float from = step * 2.5f, to = from + 2.5f;
            float lower = step * 0.75f;
            for (int i = 0; i < RoundedOutline.COUNT; i++) {
                mesh.addQuad(OUTLINE.x(i, from), OUTLINE.y(i, from) + lower, near, OUTLINE.x(i, to), OUTLINE.y(i, to) + lower + 0.75f, far,
                        OUTLINE.x(i + 1, to), OUTLINE.y(i + 1, to) + lower + 0.75f, far, OUTLINE.x(i + 1, from),
                                OUTLINE.y(i + 1, from) + lower, near);
            }
        }
    }

    private int getBackgroundColor(float x, float y) {
        int tint = mix(0x121316, color, 0.035f);
        if (config.has(TooltipEffect.GLOW)) {
            boolean lively = foil && config.has(TooltipEffect.SHIMMER);
            float u = (x - left) / (right - left);
            float reach = Math.min(bottom - top, 110) * 0.75f;
            float rise = Mth.clamp(1 - (bottom - y) / reach, 0, 1);
            rise *= rise * (1.6f - 0.6f * rise);
            float strength = switch (tier) {
                case COMMON -> 0.24f;
                case UNCOMMON -> 0.32f;
                case EPIC, ANCIENT -> 0.46f;
                case LEGENDARY -> 0.55f;
                default -> 0.4f;
            } * config.amount * rise;
            int deep = darken(color);
            int turn = lively ? 28 : 16;
            float sway = lively ? 0.32f : 0.14f;
            tint = mix(tint, deep, strength * 0.75f * field(u, 0.6f + sway * cycle(lively ? 7000 : 19000, 0), 0.6f));
            tint = mix(tint, rotateHue(deep, turn), strength * 0.8f * field(u, 0.05f + sway * cycle(lively ? 9000 : 23000, 2), 0.5f));
            tint = mix(tint, rotateHue(deep, -turn), strength * 0.7f * field(u, 1 + sway * cycle(lively ? 5500 : 16000, 4), 0.45f));
        }
        for (var ripple : TooltipManager.getRipples()) {
            float reach = Mth.length(Math.max(ripple.x(), right - left - ripple.x()), Math.max(ripple.y(), bottom - top - ripple.y())) + 24;
            float size = Mth.clamp(reach / 150, 1, 2.5f);
            float age = (now - ripple.start()) / (TooltipManager.RIPPLE_TIME * size);
            if (age < 0 || age >= 1) continue;
            float dx = x - left - ripple.x();
            float dy = y - top - ripple.y();
            float front = (1 - Mth.square(1 - age)) * reach;
            float distance = Mth.sqrt(dx * dx + dy * dy) - front;
            float wide = (14 + 22 * age) * size;
            float light = distance > 0 ? falloff(distance / wide) : 0.35f + 0.65f * falloff(distance / wide);
            float strength = size > 1 ? 1 - age * age : Mth.square(1 - age);
            tint = mix(tint, ripple.color(), light * strength * 0.3f * config.amount);
        }
        return argb(tint, getPanelColor(246));
    }

    private float cycle(int period, float offset) {
        return config.animation ? Mth.sin(now % period / (float) period * Mth.TWO_PI + offset) : 0;
    }

    private static float field(float u, float center, float width) {
        return falloff((u - center) / width);
    }

    private static float falloff(float v) {
        return (float) Math.exp(-v * v);
    }

    private static int darken(int color) {
        int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
        float low = Math.min(r, Math.min(g, b)) * 0.75f;
        float scale = 215 / Math.max(1, Math.max(r, Math.max(g, b)) - low);
        return toChannel((r - low) * scale) << 16 | toChannel((g - low) * scale) << 8 | toChannel((b - low) * scale);
    }

    private static int rotateHue(int color, int degrees) {
        float cos = Mth.cos(degrees * Mth.DEG_TO_RAD);
        float same = cos + (1 - cos) / 3;
        float sin = Mth.sin(degrees * Mth.DEG_TO_RAD) * 0.57735f;
        float next = (1 - cos) / 3 - sin;
        float last = (1 - cos) / 3 + sin;
        int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
        return toChannel(r * same + g * next + b * last) << 16 | toChannel(r * last + g * same + b * next) << 8 | toChannel(r * next
                + g * last + b * same);
    }

    private static int toChannel(float value) {
        return Mth.clamp((int) value, 0, 255);
    }

    private void drawDungeons() {
        OUTLINE.set(left - 1, top - 1, right + 1, bottom + 1, 1);
        if (config.has(TooltipEffect.GLOW) && tier != Tier.COMMON) drawGlow(0.4f, 7);

        int frame = argb(0x050405, getPanelColor(255));
        mesh.fillRect(left, top - 1, right, top + 1, frame);
        mesh.fillRect(left, bottom - 1, right, bottom + 1, frame);
        mesh.fillRect(left - 1, top, left, bottom, frame);
        mesh.fillRect(right, top, right + 1, bottom, frame);
        mesh.fillRect(left, top + 1, left + 1, bottom - 1, frame);
        mesh.fillRect(right - 1, top + 1, right, bottom - 1, frame);
        mesh.fillVerticalGradient(left + 1, top + 1, right - 1, bottom - 1, argb(0x1D191C, getPanelColor(255)),
                argb(0x0E0C0E, getPanelColor(255)));

        drawTorchlight();
        drawLights(1);
        drawEmbers();

        int bright = argb(color, 255);
        int dark = argb(mix(0x050405, color, 0.4f), 255);
        mesh.fillRect(left + 1, top, right - 1, top + 1, bright);
        mesh.fillRect(left + 1, bottom - 1, right - 1, bottom, dark);
        mesh.fillVerticalGradient(left, top + 1, left + 1, bottom - 1, bright, dark);
        mesh.fillVerticalGradient(right - 1, top + 1, right, bottom - 1, bright, dark);

    }

    private void drawTorchlight() {
        boolean lit = config.has(TooltipEffect.GLOW);
        float flicker = 0;
        if (lit && config.animation) {
            float time = now % 1000000;
            flicker = (Mth.sin(time / 97) + 0.7f * Mth.sin(time / 163 + 1.3f) + 0.5f * Mth.sin(time / 53 + 4)) / 2.2f;
        }
        float strength = 1 + 0.12f * flicker * Math.min(config.amount, 1.6f);
        float band = Math.min(top + 22, bottom - 1);
        mesh.fillRect(left + 1, top + 1, right - 1, band, argb(color, getPanelColor((int) (150 * strength))), argb(color, 0),
                argb(color, 0), argb(color, getPanelColor((int) (25 * strength))));
        if (!lit) return;
        int warm = mix(color, 0xFF8A30, 0.7f);
        int pool = argb(warm, getPanelColor((int) (48 * strength * config.amount)));
        int none = argb(warm, 0);
        float deep = Math.max(top + 1, bottom - 1 - Math.min(14, (bottom - top) * 0.45f));
        float middle = (left + right) / 2;
        mesh.fillRect(left + 1, deep, middle, bottom - 1, none, none, pool, none);
        mesh.fillRect(middle, deep, right - 1, bottom - 1, none, pool, none, none);
    }

    private void drawEmbers() {
        if (!config.has(TooltipEffect.SPARKLES) || tier.sparkles == 0) return;
        boolean plain = tier == Tier.COMMON;
        int base = switch (tier) {
            case COMMON, UNCOMMON -> 0;
            case RARE -> 5;
            case EPIC -> 9;
            case ANCIENT -> 12;
            case LEGENDARY -> 15;
            case CURSED -> 10;
        };
        float width = right - left;
        float reach = (bottom - top) * 0.65f;
        int count = Math.round(base * config.amount);
        int hot = plain ? 0xE0AC88 : mix(color, 0xFFF0C0, 0.55f);
        int cool = plain ? 0x946450 : mix(darken(color), 0xE05018, 0.3f);
        for (int i = 0; i < count; i++) {
            float time = noise(i, 7);
            if (config.animation) time += now % 100000000 / (1700 + noise(i, 8) * 1600);
            long cycle = (long) time;
            float phase = time - cycle;
            long seed = cycle * 37 + i;
            float lane = (i + noise(seed, 9)) / count;
            float sway = Mth.sin(phase * (4 + noise(seed, 10) * 4) + noise(seed, 11) * Mth.TWO_PI) * 1.8f;
            int x = (int) left + Mth.clamp(Math.round(3 + lane * (width - 7) + sway), 2, (int) width - 4);
            int y = (int) bottom - 1 - Math.round(phase * reach * (0.75f + 0.25f * noise(seed, 12)));
            float fade = Math.min(1, phase * 8) * Math.min(1, (1 - phase) * 2.2f);
            int tint = argb(mix(hot, cool, phase * 1.2f), getPanelColor((int) ((plain ? 180 : 240) * fade)));
            float shape = noise(seed, 13);
            int wide = !plain && shape < 0.2f ? 2 : 1;
            int tall = !plain && shape > 0.75f ? 2 : 1;
            mesh.fillRect(x, y, x + wide, y + tall, tint);
        }
    }

    private void drawBedrock() {
        boolean plain = tier == Tier.COMMON;
        OUTLINE.set(left, top, right, bottom, 1);
        if (config.has(TooltipEffect.GLOW) && !plain) drawGlow(0.25f, 6);

        int edge = argb(0x0B0B0C, getPanelColor(255));
        mesh.fillRect(left, top - 1, right, top, edge);
        mesh.fillRect(left, bottom, right, bottom + 1, edge);
        mesh.fillRect(left - 1, top, left, bottom, edge);
        mesh.fillRect(right, top, right + 1, bottom, edge);
        mesh.fillRect(left, top, right, bottom, argb(0x313233, getPanelColor(248)));
        drawLights(1);

        mesh.fillRect(left, top, right, top + 1, argb(mix(color, 0xFFFFFF, 0.4f), getPanelColor(255)));
        mesh.fillRect(left, top + 1, right, top + 2, argb(color, getPanelColor(255)));
        mesh.fillRect(left, top + 2, right, top + 3, argb(mix(color, 0x000000, 0.35f), getPanelColor(255)));
        mesh.fillRect(left, top + 3, left + 1, bottom - 2, argb(0x5A5B5C, getPanelColor(255)));
        mesh.fillRect(right - 1, top + 3, right, bottom - 2, argb(0x48494A, getPanelColor(255)));
        mesh.fillRect(left, bottom - 2, right, bottom, argb(0x1E1E1F, getPanelColor(255)));
        if (plain) return;
        if (element == ItemElement.NONE || !config.has(TooltipEffect.WAVES)) drawBedrockEffects();
        drawBedrockEdges();
    }

    private void drawBedrockEdges() {
        int line = argb(mix(color, 0x000000, 0.3f), getPanelColor(255));
        mesh.fillRect(left, top + 3, left + 1, bottom - 2, line);
        mesh.fillRect(right - 1, top + 3, right, bottom - 2, line);
        mesh.fillRect(left, bottom - 2, right, bottom - 1, line);

        for (int corner = 0; corner < 4; corner++) {
            float x = corner % 2 == 0 ? left - 2 : right - 3, y = corner < 2 ? top - 2 : bottom - 3;
            mesh.fillRect(x, y, x + 5, y + 5, argb(0x0B0B0C, getPanelColor(255)));
            mesh.fillRect(x + 1, y + 1, x + 4, y + 4, argb(color, getPanelColor(255)));
            mesh.fillRect(x + 1, y + 1, x + 3, y + 2, argb(mix(color, 0xFFFFFF, 0.6f), getPanelColor(255)));
            mesh.fillRect(x + 1, y + 3, x + 4, y + 4, argb(mix(color, 0x000000, 0.35f), getPanelColor(255)));
        }
    }

    private void drawBedrockEffects() {
        float time = config.animation ? now % 6283185 / 1000f : 0;
        float wide = right - left, tall = bottom - top;
        if (config.has(TooltipEffect.GLOW)) {
            float pulse = 0.85f + 0.15f * Mth.sin(time * 2);
            mesh.fillVerticalGradient(left + 1, top + 3, right - 1, top + Math.min(22, tall - 3), argb(color, (int) (80 * pulse)),
                    argb(color, 0));
        }
        if (config.has(TooltipEffect.SPARKLES) && tier.sparkles > 0) {
            float climb = Math.min(34, tall - 8);
            for (int i = 0; i < Math.min(14, 4 + tier.sparkles); i++) {
                float way = Mth.frac(noise(i, 61) + time * (0.18f + noise(i, 62) * 0.22f));
                int size = noise(i, 63) < 0.3f ? 2 : 1;
                int x = (int) (left + 3 + Mth.frac(i * 0.618f + noise(i, 64) * 0.2f) * (wide - 8));
                int y = (int) (bottom - 3 - size - way * climb);
                float fade = Math.min(1, way * 6) * (1 - way);
                mesh.fillRect(x, y, x + size, y + size, argb(mix(color, 0xFFFFFF, noise(i, 65) * 0.5f), (int) (235 * fade)));
            }
        }
        if (!config.animation) return;
        float run = now % 2800 / 900f;
        if (run >= 1) return;
        float at = left - 14 + run * (wide + 28);
        float from = Math.max(left, at - 14), middle = Mth.clamp(at, left, right), to = Math.min(right, at + 14);
        if (middle > from) mesh.fillHorizontalGradient(from, top, middle, top + 3, argb(0xFFFFFF, 0), argb(0xFFFFFF, 220));
        if (to > middle) mesh.fillHorizontalGradient(middle, top, to, top + 3, argb(0xFFFFFF, 220), argb(0xFFFFFF, 0));
    }

    private static void drawInset(GuiMesh mesh, int x, int y, int width, int height, int frame) {
        mesh.fillRect(x, y, x + width, y + height, argb(frame, 255));
        mesh.fillRect(x + 1, y + 1, x + width - 1, y + height - 1, argb(0x1E1E1F, 255));
        mesh.fillRect(x + 1, y + height - 1, x + width - 1, y + height, argb(mix(frame, 0xFFFFFF, 0.35f), 255));
    }

    private static void drawBlockBar(GuiMesh mesh, int x, int y, int width, int height, int end, int fill) {
        drawInset(mesh, x, y, width, height, 0x0B0B0C);
        if (end <= x + 1) return;
        mesh.fillRect(x + 1, y + 1, end, y + height - 1, argb(fill, 255));
        mesh.fillRect(x + 1, y + 1, end, y + 2, argb(mix(fill, 0xFFFFFF, 0.45f), 255));
        mesh.fillRect(x + 1, y + height - 2, end, y + height - 1, argb(mix(fill, 0x000000, 0.3f), 255));
    }

    private void drawTwinkles() {
        if (!config.has(TooltipEffect.SPARKLES) || tier.rays == 0) return;
        for (int i = 0; i < (stars == 3 ? 12 : 7); i++) {
            float time = noise(i, 32);
            if (config.animation) time += now % 100000000 / (900 + noise(i, 31) * 900);
            long cycle = (long) time;
            float phase = time - cycle;
            float angle = noise(cycle * 13 + i, 33) * Mth.TWO_PI;
            float reach = 10 + noise(cycle * 13 + i, 34) * 5;
            int x = (int) Mth.clamp(focusX + Mth.cos(angle) * reach, left + 3, right - 4);
            int y = (int) Mth.clamp(focusY + Mth.sin(angle) * reach, Math.min(top + 3, focusY - 16), bottom - 4);
            float fade = Mth.sin(phase * Mth.PI);
            if (config.theme == TooltipTheme.ASTRA) {
                GlowShapes.drawStar(mesh, x + 0.5f, y + 0.5f, 1.5f + 2.5f * fade, mix(color, 0xFFFFFF, 0.6f), (int) (255 * fade));
                continue;
            }
            int arm = argb(mix(color, 0xFFFFFF, 0.45f), (int) (150 * fade));
            if (fade > 0.55f) {
                mesh.fillRect(x - 1, y, x + 2, y + 1, arm);
                mesh.fillRect(x, y - 1, x + 1, y + 2, arm);
            }
            mesh.fillRect(x, y, x + 1, y + 1, argb(mix(color, 0xFFFFFF, 0.85f), (int) (255 * fade)));
        }
    }

    private void drawJade() {
        int edge = color;
        color = edge == TooltipTheme.JADE.color(tier) ? TooltipTheme.ASTRA.color(tier) : edge;
        cornerRadius = 1;
        drawHalo();
        int back = argb(0x131313, getPanelColor(255));
        mesh.fillRect(left + 1, top, right - 1, top + 1, back);
        mesh.fillRect(left + 1, bottom - 1, right - 1, bottom, back);
        mesh.fillRect(left, top + 1, left + 1, bottom - 1, back);
        mesh.fillRect(right - 1, top + 1, right, bottom - 1, back);
        mesh.fillRect(left + 2, top + 2, right - 2, bottom - 2, back);
        drawLights(1);
        frame(argb(edge, getPanelColor(255)), argb(mix(0, edge, 0.643f), getPanelColor(255)));
    }

    private static final String[] CORNER = {"CCCC", "C..CCC", "C..C", "CCCC", ".C", ".C"};
    private static final String[][] CRESTS = {
            {"..............", "..............", "............KK", "...........KLL", "......KKKKKLLC", "KKKKKKCCCCCCGG", "......KKKKKDDC",
                    "...........KDD", "............KK"},
            {"..............", "......KKK.....", ".....KLLLKK..K", "......KCCLLKKL", ".......KKCCLKC", "KKKKKKCCCKKCCG", "......KKKDDKKD",
                    "..........KKKD", ".............K"},
            {"..............", ".KKK.........K", "KLLLKKK.....KL", ".KCLLLLKK..KLG", "..KKCCCLLKKLGG", "KKKKKKCCCCCCGC", "......KKKKKDCC",
                    "...........KDD", "............KK"},
            {"....K.........", "...KLK.......K", "...KLK..KK..KL", "...KCLKKLLKKLG", "....KCCLCCLLGG", "KKKKKCCCCCCCGC", ".....KKKDDCDCC",
                    "........KKKKDD", "............KK"},
            {"............K.", ".......K...KLK", "...K..KLK..KLL", "..KLKKCCLKKCLC", "..KCCLLCCLLLCG", "KKKKCCCCCCCGGG", "...KDDCDDCCCGC",
                    "....KKKKKDDDDD", ".........KKKKK"},
            {"K.............", "KLK......KKKKK", ".KCK....KLLLLL", ".KCCKKKKLCCCCC", "..KCCCCCLCKKCC", "KKKKKKCCCCKKCC", "......KKKCCCKC",
                    "........KKCKCK", "..........K.K."},
    };
    private static final String[] STUD = {".....", "....L", "..CCG", "....D", "....."};
    private static final String[] GEM = {"....L", "...CL", "CCCCG", "...DD", "....D"};

    private void drawVanilla() {
        int crest = switch (tier) {
            case ANCIENT, LEGENDARY -> 4;
            case CURSED -> 5;
            default -> tier.ordinal();
        };
        float origin = top + 4;
        if (headHeight >= 0) top = headHeight > 0 ? origin + headHeight - 4 : origin - 6;
        cornerRadius = 1;
        drawHalo();

        int dark = mix(0x1B1C24, color, crest == 0 ? 0.03f : 0.09f);
        int upper = argb(dark, getPanelColor(252));
        int lower = argb(mix(dark, color, crest == 0 ? 0.02f : 0.14f), getPanelColor(252));
        int rim = argb(0x08070B, getPanelColor(235));
        mesh.fillRect(left, top - 1, right, top, rim);
        mesh.fillRect(left, bottom, right, bottom + 1, rim);
        mesh.fillRect(left - 1, top, left, bottom, rim);
        mesh.fillRect(right, top, right + 1, bottom, rim);
        mesh.fillVerticalGradient(left, top, right, bottom, upper, lower);
        drawLights(1);

        int line = argb(mix(color, 0xFFFFFF, 0.12f), getPanelColor(255));
        int shade = argb(mix(color, 0x000000, 0.22f), getPanelColor(255));
        mesh.fillRect(left + 3, top + 1, right - 3, top + 2, line);
        mesh.fillRect(left + 3, bottom - 2, right - 3, bottom - 1, shade);
        mesh.fillVerticalGradient(left + 1, top + 3, left + 2, bottom - 3, line, shade);
        mesh.fillVerticalGradient(right - 2, top + 3, right - 1, bottom - 3, line, shade);
        for (int row = 0; row < CORNER.length; row++) {
            for (int column = 0; column < CORNER[row].length(); column++) {
                if (CORNER[row].charAt(column) != 'C') continue;
                mesh.fillRect(left + column, top + row, left + column + 1, top + row + 1, line);
                mesh.fillRect(right - column - 1, top + row, right - column, top + row + 1, line);
                mesh.fillRect(left + column, bottom - row - 1, left + column + 1, bottom - row, shade);
                mesh.fillRect(right - column - 1, bottom - row - 1, right - column, bottom - row, shade);
            }
        }

        float center = (left + right) / 2;
        if (headHeight > 0) drawMedallion(center, (int) origin, rim);
        if (hasModel && !noEffects) {
            focusX = center;
            focusY = headHeight > 0 ? origin + headHeight / 2f : top + 1;
            drawRays();
            drawTwinkles();
        }
        if (noEffects || right - left < 40) return;
        if (headHeight <= 0) drawPattern(CRESTS[crest], center, top - 4);
        drawPattern(crest < 2 ? STUD : GEM, center, bottom - 4);
    }

    private void drawPattern(String[] rows, float center, float y) {
        for (int row = 0; row < rows.length; row++) {
            int half = rows[row].length();
            float x = center - half + 0.5f;
            for (int column = 0; column < half * 2 - 1; column++) {
                int pixel = switch (rows[row].charAt(Math.min(column, half * 2 - 2 - column))) {
                    case 'K' -> 0x08070B;
                    case 'C' -> color;
                    case 'L' -> mix(color, 0xFFFFFF, 0.5f);
                    case 'D' -> mix(color, 0x000000, 0.4f);
                    case 'G' -> mix(color, 0xFFFFFF, 0.85f);
                    default -> -1;
                };
                if (pixel >= 0) mesh.fillRect(x + column, y + row, x + column + 1, y + row + 1, argb(pixel, getPanelColor(255)));
            }
        }
    }

    private void drawMedallion(float center, int y, int outline) {
        int width = headHeight > 30 ? headHeight + 2 : headHeight;
        float x = center - width / 2f;
        int line = argb(color, getPanelColor(255));
        int back = argb(mix(0x1B1C24, color, 0.14f), getPanelColor(250));
        mesh.fillRect(x + 3, y - 1, x + width - 3, y, outline);
        mesh.fillRect(x + 3, y + headHeight, x + width - 3, y + headHeight + 1, outline);
        for (int row = 0; row < headHeight; row++) {
            int cut = Math.max(0, Math.max(3 - row, 3 - (headHeight - 1 - row)));
            mesh.fillRect(x + cut - 1, y + row, x + width - cut + 1, y + row + 1, outline);
            mesh.fillRect(x + cut, y + row, x + width - cut, y + row + 1, line);
            if (row > 0 && row < headHeight - 1) mesh.fillRect(x + cut + 1, y + row, x + width - cut - 1, y + row + 1, back);
        }
    }

    private void frame(int upper, int lower) {
        mesh.fillRect(left + 1, top + 1, right - 1, top + 2, upper);
        mesh.fillRect(left + 1, bottom - 2, right - 1, bottom - 1, lower);
        mesh.fillVerticalGradient(left + 1, top + 2, left + 2, bottom - 2, upper, lower);
        mesh.fillVerticalGradient(right - 2, top + 2, right - 1, bottom - 2, upper, lower);
    }

    private void drawHalo() {
        if (!config.has(TooltipEffect.GLOW) || tier == Tier.COMMON) return;
        OUTLINE.set(left, top, right, bottom, cornerRadius);
        drawGlow(0.4f, 7);
    }

    private void drawLights(float frame) {
        float fromLeft = left, fromTop = top, fromRight = right, fromBottom = bottom, fromRound = cornerRadius;
        left += frame;
        top += frame;
        right -= frame;
        bottom -= frame;
        cornerRadius = Math.max(0, cornerRadius - frame);
        rim();
        if (config.theme != TooltipTheme.ASTRA || !config.has(TooltipEffect.GLOW)) drawShimmer();
        if (hasModel && config.theme != TooltipTheme.BEDROCK && (noEffects || config.theme != TooltipTheme.VANILLA)) {
            drawRays();
            drawTwinkles();
        }
        left = fromLeft;
        top = fromTop;
        right = fromRight;
        bottom = fromBottom;
        cornerRadius = fromRound;
    }

    private int getBrightColor() {
        return mix(color, darken(color), 0.7f);
    }

    private void rim() {
        boolean plain = tier == Tier.COMMON;
        if (!config.has(TooltipEffect.GLOW) || config.theme == TooltipTheme.ASTRA || plain || config.theme == TooltipTheme.BEDROCK) return;
        float strength = (plain ? 85 : 175) * Math.min(config.amount, 1.4f);
        float depth = Math.min(13, Math.min(right - left, bottom - top) * 0.2f);
        for (int side = 0; side < 4; side++) {
            int steps = Math.max(4, (int) ((side % 2 == 0 ? right - left : bottom - top) / 7));
            for (int i = 0; i < steps; i++) {
                for (int band = 0; band < RIM.length - 1; band++) {
                    float a = i / (float) steps, b = (i + 1) / (float) steps;
                    float near = band / (float) (RIM.length - 1), far = (band + 1) / (float) (RIM.length - 1);
                    float da = depth * swell(side, a), db = depth * swell(side, b);
                    mesh.addQuad(rimX(side, a, da * near), rimY(side, a, da * near), rim((side + a) / 4, band, strength),
                            rimX(side, a, da * far), rimY(side, a, da * far), rim((side + a) / 4, band + 1, strength),
                            rimX(side, b, db * far), rimY(side, b, db * far), rim((side + b) / 4, band + 1, strength),
                            rimX(side, b, db * near), rimY(side, b, db * near), rim((side + b) / 4, band, strength));
                }
            }
        }
    }

    private void drawGlowRing() {
        float depth = Math.min(cornerRadius, Math.min(13, Math.min(right - left, bottom - top) * 0.2f));
        for (int i = 0; i < RoundedOutline.COUNT; i++) {
            int a = getRingColor(i), b = getRingColor(i + 1);
            for (int band = 0; band < RIM.length - 1; band++) {
                float from = -depth * band / (RIM.length - 1), to = -depth * (band + 1) / (RIM.length - 1);
                mesh.addQuad(OUTLINE.x(i, from), OUTLINE.y(i, from), dim(a, RIM[band]), OUTLINE.x(i, to), OUTLINE.y(i, to),
                        dim(a, RIM[band + 1]),
                        OUTLINE.x(i + 1, to), OUTLINE.y(i + 1, to), dim(b, RIM[band + 1]), OUTLINE.x(i + 1, from), OUTLINE.y(i + 1, from),
                                dim(b, RIM[band]));
            }
        }
    }

    private int getRingColor(int i) {
        return rim(i / (float) RoundedOutline.COUNT, 0, 175 * Math.min(config.amount, 1.4f));
    }

    private static int dim(int color, float share) {
        return argb(color, (int) ((color >>> 24) * share));
    }

    private static int blendOver(int under, int light) {
        return mix(under, light, (light >>> 24) / 255f) | under & 0xFF000000;
    }

    private static final float[] RIM = {1, 0.56f, 0.25f, 0.07f, 0};

    private int rim(float around, int band, float strength) {
        float time = now % 6283185 / 1000f;
        float wander = 0.8f + 0.2f * Mth.sin(around * Mth.TWO_PI * 2 - time * 0.9f);
        return argb(getBrightColor(), getPanelColor((int) (strength * wander * RIM[band])));
    }

    private float swell(int side, float along) {
        float time = now % 6283185 / 1000f;
        return 1 + 0.45f * Mth.sin(along * Mth.PI) * Mth.sin(along * 7 + side * 2.1f + time * 0.6f);
    }

    private float rimX(int side, float along, float depth) {
        return switch (side) {
            case 0 -> Mth.lerp(along, left + depth, right - depth);
            case 1 -> right - depth;
            case 2 -> Mth.lerp(along, right - depth, left + depth);
            default -> left + depth;
        };
    }

    private float rimY(int side, float along, float depth) {
        return switch (side) {
            case 0 -> top + depth;
            case 1 -> Mth.lerp(along, top + depth, bottom - depth);
            case 2 -> bottom - depth;
            default -> Mth.lerp(along, bottom - depth, top + depth);
        };
    }

    private void drawGlow(float strength, float reach) {
        float pulse = 0.8f + 0.2f * Mth.sin(now % 60000 / 480f);
        if (tier == Tier.CURSED && noise(now / 90, 1) < 0.18f) pulse = 0.35f;
        int alpha = (int) Math.min(150 * strength * pulse * Math.min(config.amount, 1.6f), 255);
        int inner = argb(color, alpha);
        int middle = argb(color, alpha * 3 / 10);
        int outer = argb(color, 0);
        for (int i = 0; i < RoundedOutline.COUNT; i++) {
            drawRing(i, 0, reach * 0.4f, inner, middle);
            drawRing(i, reach * 0.4f, reach, middle, outer);
        }
    }

    private void drawRing(int i, float from, float to, int near, int far) {
        mesh.addQuad(OUTLINE.x(i, from), OUTLINE.y(i, from), near, OUTLINE.x(i, to), OUTLINE.y(i, to), far,
                OUTLINE.x(i + 1, to), OUTLINE.y(i + 1, to), far, OUTLINE.x(i + 1, from), OUTLINE.y(i + 1, from), near);
    }

    private void drawRays() {
        if (!config.has(TooltipEffect.RAYS) || tier.rays == 0) return;
        float time = now % 6283185 / 1000f;
        float strength = Math.min(config.amount, 1.6f);
        float age = config.animation ? TooltipManager.getAge() : 10000;
        float flash = age < 120 ? 0 : (float) Math.exp(-(age - 120) / 420f) * Math.min(1, (age - 120) / 90f);
        float start = Mth.clamp((age - 60) / 260f, 0, 1);
        int light = mix(color, 0xFFFFFF, 0.12f);
        float core = (13 + 9 * flash) * start;
        int middle = argb(light, (int) Math.min(255, (165 + 90 * flash) * strength));
        for (int i = 0; i < 24; i++) {
            float a = i * Mth.TWO_PI / 24, b = (i + 1) * Mth.TWO_PI / 24;
            float ax = Mth.cos(a), ay = Mth.sin(a), bx = Mth.cos(b), by = Mth.sin(b);
            int half = argb(light, (middle >>> 24) * 2 / 5);
            mesh.addTriangle(focusX, focusY, middle, focusX + ax * core * 0.5f, focusY + ay * core * 0.5f, half, focusX + bx * core * 0.5f,
                    focusY + by * core * 0.5f, half);
            mesh.addQuad(focusX + ax * core * 0.5f, focusY + ay * core * 0.5f, half, focusX + ax * core, focusY + ay * core, argb(light, 0),
                    focusX + bx * core, focusY + by * core, argb(light, 0), focusX + bx * core * 0.5f, focusY + by * core * 0.5f, half);
        }
        int beams = tier.rays + (stars == 3 ? 4 : 0);
        for (int i = 0; i < beams; i++) {
            float angle = time * 0.22f + i * Mth.TWO_PI / beams + 0.45f * Mth.sin(time * 0.35f + i * 2.4f);
            float shine = 0.55f + 0.45f * Mth.sin(time * (0.6f + noise(i, 2) * 0.5f) + i * 1.9f);
            float dx = Mth.cos(angle);
            float dy = Mth.sin(angle);
            float length = (24 + 14 * shine + 10 * flash) * start;
            if (dx > 0) length = Math.min(length, (right + 11 - focusX) / dx);
            if (dx < 0) length = Math.min(length, (left - 11 - focusX) / dx);
            if (dy > 0) length = Math.min(length, (bottom + 11 - focusY) / dy);
            if (dy < 0) length = Math.min(length, (Math.min(top, focusY - 12) - 11 - focusY) / dy);
            float wide = 2.6f + 1.6f * shine + 5 * flash;
            float peak = Math.min(255, (130 + 125 * shine + 90 * flash) * strength);
            for (int part = 0; part < 4; part++) {
                float from = part / 4f, to = (part + 1) / 4f;
                int near = argb(light, (int) (peak * (1 - from) * (1 - from * 0.4f)));
                int far = argb(light, (int) (peak * (1 - to) * (1 - to * 0.4f)));
                float w0 = wide * (0.6f + 0.6f * from), w1 = wide * (0.6f + 0.6f * to);
                float x0 = focusX + dx * length * from, y0 = focusY + dy * length * from;
                float x1 = focusX + dx * length * to, y1 = focusY + dy * length * to;
                for (int side = -1; side <= 1; side += 2) {
                    mesh.addQuad(x0, y0, near, x1, y1, far, x1 - dy * w1 * side, y1 + dx * w1 * side, argb(light, 0), x0 - dy * w0 * side,
                            y0 + dx * w0 * side, argb(light, 0));
                }
            }
        }
    }

    private void drawShimmer() {
        if (!config.has(TooltipEffect.SHIMMER) || tier == Tier.COMMON || !foil) return;
        int tint = mix(color, 0xFFFFFF, 0.55f);
        int light = argb(tint, (int) Math.min(60 * config.amount, 255));
        int none = argb(tint, 0);
        float height = bottom - top - 2;
        float sweep = left - 30 + now % 3600 / 1700f * (right - left + height * 0.5f + 60);
        int rows = Math.max(1, (int) height / (cornerRadius > 1 ? 1 : 2));
        float step = height / rows;
        for (int i = 0; i < rows; i++) {
            float x = sweep - i * step * 0.5f;
            float y = top + 1 + i * step;
            drawBand(x - 13, x, y, y + step, none, light);
            drawBand(x, x + 13, y, y + step, light, none);
        }
    }

    private void drawBand(float x0, float x1, float y0, float y1, int from, int to) {
        float middle = (y0 + y1) / 2;
        float near = Math.max(0, cornerRadius - Math.min(middle - top, bottom - middle));
        float in = 1 + cornerRadius - Mth.sqrt(Math.max(0, cornerRadius * cornerRadius - near * near));
        float a = Mth.clamp(x0, left + in, right - in);
        float b = Mth.clamp(x1, left + in, right - in);
        if (b <= a) return;
        int start = blend(from, to, (a - x0) / (x1 - x0));
        int end = blend(from, to, (b - x0) / (x1 - x0));
        mesh.fillHorizontalGradient(a, y0, b, y1, start, end);
    }

    private int getPanelColor(int alpha) {
        return (int) (alpha * config.opacity());
    }

    static int argb(int rgb, int alpha) {
        return Mth.clamp(alpha, 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    public static int mix(int from, int to, float delta) {
        delta = Mth.clamp(delta, 0, 1);
        int r = (int) Mth.lerp(delta, from >> 16 & 255, to >> 16 & 255);
        int g = (int) Mth.lerp(delta, from >> 8 & 255, to >> 8 & 255);
        int b = (int) Mth.lerp(delta, from & 255, to & 255);
        return r << 16 | g << 8 | b;
    }

    private static int blend(int from, int to, float delta) {
        return argb(mix(from, to, delta), (int) Mth.lerp(delta, from >>> 24, to >>> 24));
    }

    private static float noise(long seed, int salt) {
        long v = seed * 0x9E3779B97F4A7C15L + salt * 0xC2B2AE3D27D4EB4FL;
        v ^= v >>> 29;
        v *= 0xBF58476D1CE4E5B9L;
        v ^= v >>> 32;
        return (v >>> 40) / (float) (1 << 24);
    }
}
