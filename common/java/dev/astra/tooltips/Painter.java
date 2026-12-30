package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

import java.util.Locale;

public final class Painter {

    private static final int MARGIN = 20;
    private static final float WAVE = Mth.TWO_PI / 15;
    private static final Outline OUTLINE = new Outline();

    private final Mesh mesh;
    private final Config config;
    private final Kind kind;
    private final boolean foil;
    private int color;
    private float left;
    private float top;
    private float right;
    private float bottom;
    private final float focusX;
    private final float focusY;
    private final long now;
    // How round the corners are, so that effects stay inside them.
    private float round;

    private Painter(Mesh mesh, Config config, Kind kind, boolean foil, int color, float left, float top, float right, float bottom, float focusX, float focusY, long now) {
        this.mesh = mesh;
        this.config = config;
        this.kind = kind;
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

    private static int head = -1;
    private static boolean bare;

    static void shape(int value) {
        head = value;
    }

    /** Leaves the buddy off the next panel, for panels that are not an item's main card. */
    static void bare() {
        bare = true;
    }

    /** The room between the contents and the panel's sides. */
    static int padX() {
        var config = Config.get();
        return switch (config.theme) {
            case JADE -> 4;
            // Stitches need a lane of their own.
            case COZY -> config.cozyStitched ? 9 : 7;
            default -> 7;
        };
    }

    /** The same above and below. Enhanced Vanilla adds the rest itself. */
    static int padY() {
        return Config.get().theme == Theme.VANILLA ? 4 : padX();
    }

    public static void draw(GuiGraphicsExtractor graphics, Kind kind, boolean foil, int color, int x, int y, float width, float height, int focusX, int focusY, float alpha, long now) {
        var config = Config.get();
        int padX = padX();
        int padY = padY();
        var area = new ScreenRectangle(x - padX - MARGIN, y - padY - MARGIN, (int) width + padX * 2 + 1 + MARGIN * 2, (int) height + padY * 2 + 1 + MARGIN * 2);
        Mesh mesh = new Mesh(graphics.pose(), area, alpha);
        var painter = new Painter(mesh, config, kind, foil, color, x - padX, y - padY, x + width + padX, y + height + padY, x + focusX, y + focusY, now);
        switch (config.theme) {
            case ASTRA -> painter.astra();
            case DUNGEONS -> painter.dungeons();
            case BEDROCK -> painter.bedrock();
            case JADE -> painter.jade();
            case VANILLA -> painter.vanilla();
            case COZY -> {
                int across = Math.round(width) + padX * 2;
                int down = Math.round(height) + padY * 2;
                graphics.pose().pushMatrix();
                graphics.pose().translate(x - padX, y - padY);
                graphics.pose().scale((width + padX * 2) / across, (height + padY * 2) / down);
                graphics.pose().translate(padX - x, padY - y);
                mesh = new Mesh(graphics.pose(), area, alpha);
                graphics.pose().popMatrix();
                var cozy = new Painter(mesh, config, kind, foil, color, x - padX, y - padY, x + width + padX, y + height + padY, x + focusX, y + focusY, now);
                cozy.round = config.cozyRound ? 3 : 1;
                cozy.halo();
                CozyArt.panel(mesh, config, kind, color, x - padX, y - padY, across, down, bare, now, () -> cozy.lights(2, true));
                cozy.sparkles();
                painter = cozy;
            }
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
        head = -1;
        bare = false;
        ornaments(graphics, config, kind, color, x - padX, y - padY, x + width + padX, y + height + padY, alpha, now);
    }

    public static void slot(GuiGraphicsExtractor graphics, int x, int y, int color, float alpha) {
        var theme = Config.get().theme;
        if (theme == Theme.ASTRA) badge(graphics, x, y, color, alpha);
        else if (theme == Theme.COZY) CozyArt.slot(graphics, x, y, color, alpha);
        else if (theme != Theme.JADE && theme != Theme.VANILLA) sprite(graphics, theme, "slot", x, y, Card.BADGE, Card.BADGE, color, alpha);
    }

    public static void divider(GuiGraphicsExtractor graphics, int x, int y, int width, int color, float alpha) {
        var theme = Config.get().theme;
        if (theme == Theme.JADE) return;
        if (theme == Theme.ASTRA) {
            wave(graphics, x, y, width, color, alpha);
            return;
        }
        if (theme == Theme.COZY) {
            CozyArt.divider(graphics, x, y, width, alpha);
            return;
        }
        if (theme == Theme.VANILLA) {
            // Brightest in the middle, fading out to both sides.
            var fading = new Mesh(graphics.pose(), new ScreenRectangle(x, y, width, 1), alpha);
            int middle = x + width / 2;
            fading.horizontal(x, y, middle, y + 1, argb(color, 0), argb(color, 230));
            fading.horizontal(middle, y, x + width, y + 1, argb(color, 230), argb(color, 0));
            ((GraphicsAccessor) graphics).astra$state().addGuiElement(fading);
            return;
        }
        if (theme == Theme.BEDROCK) color = mix(color, 0xFFD060, 0.5f);
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y, width, 1), alpha);
        mesh.horizontal(x, y, x + width, y + 1, argb(color, 170), argb(color, 0));
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    /** A small pixel bar for the themes without a line of their own, green when new and red when nearly broken. */
    public static void durability(GuiGraphicsExtractor graphics, int x, int y, int width, Kind kind, int color, float alpha) {
        var theme = Config.get().theme;
        float level = Tooltips.level();
        // The same colors as the bar under a worn item in the inventory.
        int fill = Mth.hsvToRgb(level / 3, 0.8f, 0.95f) & 0xFFFFFF;
        if (theme == Theme.BEDROCK) {
            int end = x + 2 + Math.round((width - 4) * level);
            gilded(graphics, x, y, width, 3, kind, color, fill, Math.max(end, x + 4), alpha);
            return;
        }
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y, width, 5), alpha);
        int end = x + 1 + Math.max(1, Math.round((width - 2) * level));
        // Dungeons splits its bar into blocks.
        framed(mesh, x, y, width, 5, frame(theme), end, fill, true, theme == Theme.DUNGEONS ? 7 : 0);
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static int frame(Theme theme) {
        return theme == Theme.JADE ? 0x383838 : 0x050405;
    }

    /** A framed bar with cut corners, filled up to the end. */
    private static void framed(Mesh mesh, int x, int y, int width, int height, int frame, int end, int fill, boolean shaded, int step) {
        tile(mesh, x, y, width, height, argb(frame, 255), argb(0x201C22, 255));
        if (end > x + 1) {
            mesh.rect(x + 1, y + 1, end, y + height - 1, argb(fill, 255));
            if (shaded) {
                mesh.rect(x + 1, y + 1, end, y + 2, argb(mix(fill, 0xFFFFFF, 0.4f), 255));
                mesh.rect(x + 1, y + height - 2, end, y + height - 1, argb(mix(fill, 0x000000, 0.3f), 255));
            }
        }
        if (step <= 0) return;
        for (int notch = x + 8; notch < x + width - 3; notch += step) mesh.rect(notch, y + 1, notch + 1, y + height - 1, argb(frame, 255));
    }

    private static void tile(Mesh mesh, int x, int y, int width, int height, int frame, int back) {
        border(mesh, x, y, width, height, frame);
        mesh.rect(x + 1, y + 1, x + width - 1, y + height - 1, back);
    }

    private static void border(Mesh mesh, int x, int y, int width, int height, int color) {
        mesh.rect(x + 1, y, x + width - 1, y + 1, color);
        mesh.rect(x + 1, y + height - 1, x + width - 1, y + height, color);
        mesh.rect(x, y + 1, x + 1, y + height - 1, color);
        mesh.rect(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    /** Bedrock's bar has pointed ends and wears the same trim and dark outline as the card's ornaments. */
    private static void gilded(GuiGraphicsExtractor graphics, int x, int y, int width, int rows, Kind kind, int color, int fill, int end, float alpha) {
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y - 1, width, rows + 4), alpha);
        int trim = kind == Kind.COMMON ? mix(color, 0xFFFFFF, 0.45f) : trim(kind, color);
        int light = argb(trim, 255);
        int shade = argb(mix(trim, 0x000000, 0.35f), 255);
        int outline = argb(0x0A0610, 255);
        for (int row = 0; row < rows; row++) {
            // How far in from the tips each row of the inside starts.
            int in = 2 + Math.abs(row - rows / 2);
            int left = x + in;
            int right = x + width - in;
            int line = y + 1 + row;
            mesh.rect(left - 2, line, left - 1, line + 1, outline);
            mesh.rect(right + 1, line, right + 2, line + 1, outline);
            mesh.rect(left - 1, line, left, line + 1, light);
            mesh.rect(right, line, right + 1, line + 1, light);
            mesh.rect(left, line, right, line + 1, argb(mix(color, 0x100110, 0.8f), 255));
            int shown = Math.min(end, right);
            mesh.rect(left, line, shown, line + 1, argb(row == 0 ? mix(fill, 0xFFFFFF, 0.45f) : row == rows - 1 ? mix(fill, 0x000000, 0.3f) : fill, 255));
        }
        int tip = x + 2 + rows / 2;
        int far = x + width - 2 - rows / 2;
        mesh.rect(tip, y - 1, far, y, outline);
        mesh.rect(tip, y, far, y + 1, light);
        mesh.rect(tip, y + rows + 1, far, y + rows + 2, shade);
        mesh.rect(tip, y + rows + 2, far, y + rows + 3, outline);
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    /** How far a bundle's slots and bar stay in from the sides of its grid. Dungeons and Bedrock reach right to them. */
    static int bundleInset() {
        var theme = Config.get().theme;
        return theme == Theme.DUNGEONS || theme == Theme.BEDROCK ? 0 : 1;
    }

    /** A bundle's fullness, 13 tall and as wide as its slots. */
    public static void bundleBar(GuiGraphicsExtractor graphics, int x, int y, float level) {
        var theme = Config.get().theme;
        var kind = Kind.of(Tooltips.stack());
        float alpha = Tooltips.alpha();
        boolean full = level >= 1;
        level = Math.min(level, 1);
        int color = Tooltips.color();
        int fill = full ? fullColor(theme) : accent(theme, kind, color);
        x += bundleInset();
        int width = 96 - bundleInset() * 2;
        if (theme == Theme.BEDROCK) {
            int end = level <= 0 ? x : Math.max(x + 2 + Math.round((width - 4) * level), x + 8);
            gilded(graphics, x, y + 1, width, 9, kind, color, fill, end, alpha);
            return;
        }
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 1, y - 1, width + 2, 15), alpha);
        int end = level <= 0 ? x : x + 1 + Math.max(1, Math.round((width - 2) * level));
        if (theme == Theme.ASTRA) {
            round(mesh, x, y, x + width, y + 13, 6.5f, argb(mix(fill, 0xFFFFFF, 0.5f), 34));
            // Never narrower than it is tall, so that it stays round.
            if (level > 0) round(mesh, x + 1.5f, y + 1.5f, x + 1.5f + Math.max(10, (width - 3) * level), y + 11.5f, 5, argb(mix(fill, 0x000000, 0.12f), 215));
        } else if (theme == Theme.COZY) {
            CozyArt.bar(mesh, x, y, width, 13, end, fill);
        } else {
            framed(mesh, x, y, width, 13, frame(theme), end, fill, theme != Theme.JADE, theme == Theme.DUNGEONS ? 8 : 0);
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static int accent(Theme theme, Kind kind, int color) {
        // Jade's own dark grey would not show on its track.
        if (theme == Theme.JADE && color == Theme.JADE.color(kind)) color = mix(Theme.ASTRA.color(kind), 0x000000, 0.2f);
        if (theme == Theme.BEDROCK && kind == Kind.COMMON) color = mix(color, 0xC0A0FF, 0.4f);
        // Green is what durability looks like, so green rarities turn teal here.
        int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
        return g > r * 1.15f && g > b * 1.15f ? mix(color, 0x2FA8E0, 0.65f) : color;
    }

    private static int fullColor(Theme theme) {
        return switch (theme) {
            case ASTRA -> 0xF27A62;
            case DUNGEONS -> 0xD9481E;
            case BEDROCK -> 0xC93A2C;
            case JADE -> 0xC8552D;
            case VANILLA -> 0xE0572A;
            case COZY -> 0xE06A52;
        };
    }

    /** Goes behind the item in a bundle. */
    public static void bundleSlot(GuiGraphicsExtractor graphics, int x, int y, boolean selected) {
        var theme = Config.get().theme;
        float alpha = Tooltips.alpha();
        int color = Tooltips.color();
        if (theme == Theme.DUNGEONS || theme == Theme.BEDROCK) sprite(graphics, theme, "slot", x, y, 24, 24, color, alpha);
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 1, y - 1, 26, 26), alpha);
        switch (theme) {
            case ASTRA -> round(mesh, x + 1, y + 1, x + 23, y + 23, 7, argb(mix(color, 0xFFFFFF, 0.55f), selected ? 75 : 24));
            case DUNGEONS, BEDROCK -> {
                if (selected) mesh.rect(x + 3, y + 3, x + 21, y + 21, argb(mix(color, 0xFFFFFF, 0.5f), 90));
            }
            case JADE -> tile(mesh, x + 1, y + 1, 22, 22, argb(0x383838, 255), argb(selected ? 0x3C3C3C : 0x1C1C1C, 255));
            case VANILLA -> tile(mesh, x + 1, y + 1, 22, 22, argb(mix(0x201C22, color, 0.3f), 255), argb(selected ? mix(0x201C22, color, 0.35f) : 0x1A161D, 255));
            case COZY -> CozyArt.tile(mesh, Config.get(), x + 1, y + 1, 22, color, selected);
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    /** Rings the selected slot over its item, leaving the count readable. */
    public static void bundleSelection(GuiGraphicsExtractor graphics, int x, int y) {
        var theme = Config.get().theme;
        int color = Tooltips.color();
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 1, y - 1, 26, 26), Tooltips.alpha());
        switch (theme) {
            case ASTRA -> edge(mesh, x + 1, y + 1, x + 23, y + 23, 7, argb(mix(color, 0xFFFFFF, 0.45f), 235));
            case DUNGEONS, BEDROCK -> border(mesh, x, y, 24, 24, argb(0xFFFFFF, 255));
            case JADE -> border(mesh, x + 1, y + 1, 22, 22, argb(0xE0E0E0, 255));
            case VANILLA -> border(mesh, x + 1, y + 1, 22, 22, argb(mix(color, 0xFFFFFF, 0.4f), 255));
            case COZY -> border(mesh, x + 1, y + 1, 22, 22, argb(Config.get().color(Cozy.Part.TITLE), 255));
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    public static void stage(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color, float alpha) {
        var theme = Config.get().theme;
        if (theme != Theme.DUNGEONS && theme != Theme.BEDROCK) return;
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y, width, height), alpha);
        float cx = x + width / 2f;
        float cy = y + height / 2f;
        int inner = argb(color, 70);
        int none = argb(color, 0);
        for (int i = 0; i < 24; i++) {
            float a = i * Mth.TWO_PI / 24;
            float b = (i + 1) * Mth.TWO_PI / 24;
            float rx = width / 2f;
            float ry = Math.min(height, 58) / 2f;
            mesh.triangle(cx, cy, inner, cx + Mth.cos(a) * rx, cy + Mth.sin(a) * ry, none, cx + Mth.cos(b) * rx, cy + Mth.sin(b) * ry, none);
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static void ornaments(GuiGraphicsExtractor graphics, Config config, Kind kind, int color, float left, float top, float right, float bottom, float alpha, long now) {
        var theme = config.theme;
        if (theme == Theme.DUNGEONS) {
            sprite(graphics, theme, "corner_top_left", left - 2, top - 2, 9, 9, color, alpha);
            sprite(graphics, theme, "corner_top_right", right - 7, top - 2, 9, 9, color, alpha);
            sprite(graphics, theme, "corner_bottom_left", left - 2, bottom - 7, 9, 9, color, alpha);
            sprite(graphics, theme, "corner_bottom_right", right - 7, bottom - 7, 9, 9, color, alpha);
            float pulse = config.animation ? 0.5f - 0.5f * Mth.cos(now % 2600 / 2600f * Mth.TWO_PI) : 0;
            int gem = mix(color, 0xFFFFFF, 0.45f * pulse * Math.min(config.amount, 1));
            sprite(graphics, theme, "gem", (left + right) / 2 - 4.5f, top - 6, 9, 9, gem, alpha);
            if (config.animation) gleam(graphics, config, kind, color, left, top, right, alpha, now);
        }
        if (theme == Theme.BEDROCK && kind != Kind.COMMON) {
            int trim = trim(kind, color);
            sprite(graphics, theme, "corner_top_left", left - 2, top - 2, 10, 10, trim, alpha);
            sprite(graphics, theme, "corner_top_right", right - 8, top - 2, 10, 10, trim, alpha);
            sprite(graphics, theme, "corner_bottom_left", left - 2, bottom - 8, 10, 10, trim, alpha);
            sprite(graphics, theme, "corner_bottom_right", right - 8, bottom - 8, 10, 10, trim, alpha);
            if (right - left > 56) {
                float x = (left + right) / 2 - 13.5f;
                sprite(graphics, theme, "crest_top", x, top - 5, 27, 8, trim, alpha);
                sprite(graphics, theme, "crest_bottom", x, bottom - 3, 27, 8, trim, alpha);
            }
        }
    }

    /** The glint across Dungeons' gem, and now and then a run of light from it along the top of the frame into both corners. */
    private static void gleam(GuiGraphicsExtractor graphics, Config config, Kind kind, int color, float left, float top, float right, float alpha, long now) {
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle((int) left - 3, (int) top - 7, (int) (right - left) + 7, 16), alpha);
        float middle = (left + right) / 2;
        int light = mix(color, 0xFFFFFF, 0.75f);
        // One slanted line of the gem's face at a time.
        int glint = (int) (now % 3700 / 45) - 3;
        for (int dx = -3; dx <= 3; dx++) {
            int dy = glint - dx;
            if (Math.abs(dx) + Math.abs(dy) <= 3) {
                float x = middle - 0.5f + dx, y = top - 2 + dy;
                mesh.rect(x, y, x + 1, y + 1, argb(0xFFFFFF, (int) (255 * Math.min(config.amount, 1))));
            }
        }
        if (config.has(Effect.GLOW) && kind.ordinal() >= Kind.RARE.ordinal()) {
            float strength = Math.min(config.amount, 1.4f) * config.opacity();
            int time = (int) (now % 5600);
            float half = (right - left) / 2;
            if (time < 600) {
                float head = 4 + time / 600f * (half - 5);
                for (int i = 0; i < 10; i++) {
                    float at = head - i;
                    if (at < 4 || at > half - 5) continue;
                    int tint = argb(light, (int) (255 * (1 - i / 10f) * strength));
                    mesh.rect(middle + at, top, middle + at + 1, top + 1, tint);
                    mesh.rect(middle - at - 1, top, middle - at, top + 1, tint);
                }
            } else if (time < 1100) {
                int tint = argb(light, (int) (230 * Mth.square((1100 - time) / 500f) * strength));
                // The bright pixels of the two top corner pieces.
                mesh.rect(left - 1, top - 1, left + 4, top, tint);
                mesh.rect(left - 1, top, left, top + 5, tint);
                mesh.rect(right - 4, top - 1, right + 1, top, tint);
                mesh.rect(right, top, right + 1, top + 5, tint);
            }
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static void sprite(GuiGraphicsExtractor graphics, Theme theme, String name, float x, float y, int width, int height, int color, float alpha) {
        var id = Identifier.fromNamespaceAndPath("astra_tooltips", theme.name().toLowerCase(Locale.ROOT) + "/" + name);
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, id, 0, 0, width, height, argb(color, (int) (255 * alpha)));
        graphics.pose().popMatrix();
    }

    private static void badge(GuiGraphicsExtractor graphics, int x, int y, int color, float alpha) {
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 1, y - 1, Card.BADGE + 2, Card.BADGE + 2), alpha);
        round(mesh, x, y, x + Card.BADGE, y + Card.BADGE, Card.BADGE / 2f, argb(mix(color, 0xFFFFFF, 0.55f), 30));
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static void round(Mesh mesh, float left, float top, float right, float bottom, float radius, int color) {
        OUTLINE.set(left, top, right, bottom, radius);
        float cx = (left + right) / 2;
        float cy = (top + bottom) / 2;
        float pixel = Tooltips.pixel();
        int none = color & 0xFFFFFF;
        for (int i = 0; i < Outline.COUNT; i++) {
            mesh.triangle(cx, cy, color, OUTLINE.x[i], OUTLINE.y[i], color, OUTLINE.x[i + 1], OUTLINE.y[i + 1], color);
            mesh.quad(OUTLINE.x[i], OUTLINE.y[i], color, OUTLINE.x(i, pixel), OUTLINE.y(i, pixel), none,
                    OUTLINE.x(i + 1, pixel), OUTLINE.y(i + 1, pixel), none, OUTLINE.x[i + 1], OUTLINE.y[i + 1], color);
        }
    }

    /** A smooth one unit ring just inside the rounded rectangle. */
    private static void edge(Mesh mesh, float left, float top, float right, float bottom, float radius, int color) {
        OUTLINE.set(left, top, right, bottom, radius);
        float pixel = Tooltips.pixel();
        for (int i = 0; i < Outline.COUNT; i++) {
            float[] at = {-1 - pixel, -1, 0, pixel};
            for (int band = 0; band < 3; band++) {
                int near = band == 0 ? color & 0xFFFFFF : color;
                int far = band == 2 ? color & 0xFFFFFF : color;
                mesh.quad(OUTLINE.x(i, at[band]), OUTLINE.y(i, at[band]), near, OUTLINE.x(i, at[band + 1]), OUTLINE.y(i, at[band + 1]), far,
                        OUTLINE.x(i + 1, at[band + 1]), OUTLINE.y(i + 1, at[band + 1]), far, OUTLINE.x(i + 1, at[band]), OUTLINE.y(i + 1, at[band]), near);
            }
        }
    }

    private static void wave(GuiGraphicsExtractor graphics, int x, int y, int width, int color, float alpha) {
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 1, y - 4, width + 2, 9), alpha);
        float level = Tooltips.level();
        float end = x + 1 + (width - 2) * level;
        float phase = Config.get().animation ? Util.getMillis() % 2400 / 2400f * Mth.TWO_PI : 0;
        float swing = Tooltips.swing();
        int track = mix(color, 0xFFFFFF, 0.5f);
        int fill = mix(track, mix(0xFF5A4F, color, (level - 0.15f) * 20), swing);
        line(mesh, x + 1, end, y + 0.5f, 0.6f + 0.25f * swing, Config.get().wavy ? swing * 1.6f : 0, phase, argb(fill, (int) (50 + 205 * swing)));
        float rest = end + 4 * swing;
        if (rest < x + width - 1) line(mesh, rest, x + width - 1, y + 0.5f, 0.6f, 0, 0, argb(track, 50));
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static void line(Mesh mesh, float from, float to, float y, float radius, float swing, float phase, int color) {
        float feather = Tooltips.pixel();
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
                mesh.quad(lastX - lastNx * radius, lastY - lastNy * radius, color, lastX + lastNx * radius, lastY + lastNy * radius, color,
                        x + nx * radius, cy + ny * radius, color, x - nx * radius, cy - ny * radius, color);
                for (int side = -1; side <= 1; side += 2) {
                    mesh.quad(lastX + lastNx * radius * side, lastY + lastNy * radius * side, color, lastX + lastNx * r * side, lastY + lastNy * r * side, none,
                            x + nx * r * side, cy + ny * r * side, none, x + nx * radius * side, cy + ny * radius * side, color);
                }
            }
            if (i == 0) cap(mesh, x, cy, -ny, nx, radius, feather, color);
            if (i == steps) cap(mesh, x, cy, ny, -nx, radius, feather, color);
            lastX = x;
            lastY = cy;
            lastNx = nx;
            lastNy = ny;
        }
    }

    private static void cap(Mesh mesh, float x, float y, float dx, float dy, float radius, float feather, int color) {
        float r = radius + feather;
        int none = color & 0xFFFFFF;
        for (int i = 0; i < 8; i++) {
            float a = Mth.PI * (i / 8f - 0.5f);
            float b = Mth.PI * ((i + 1) / 8f - 0.5f);
            float ax = dx * Mth.cos(a) - dy * Mth.sin(a), ay = dy * Mth.cos(a) + dx * Mth.sin(a);
            float bx = dx * Mth.cos(b) - dy * Mth.sin(b), by = dy * Mth.cos(b) + dx * Mth.sin(b);
            mesh.triangle(x, y, color, x + ax * radius, y + ay * radius, color, x + bx * radius, y + by * radius, color);
            mesh.quad(x + ax * radius, y + ay * radius, color, x + ax * r, y + ay * r, none, x + bx * r, y + by * r, none, x + bx * radius, y + by * radius, color);
        }
    }

    private void astra() {
        float radius = Math.min(10, (bottom - top) / 2);
        round = radius;
        OUTLINE.set(left, top, right, bottom, radius);
        shadow();

        int middle = Math.max(1, Mth.ceil((bottom - top - radius * 2) / 6));
        int rows = Outline.CORNER * 2 + middle;
        int columns = Math.max(4, Mth.ceil((right - left) / 8));
        int[] above = new int[columns + 1];
        int[] below = new int[columns + 1];
        float lastY = top;
        float lastInset = radius;
        for (int row = 0; row <= rows; row++) {
            int corner = Math.min(row, rows - row);
            float inset = 0;
            float y = top + radius + (bottom - top - radius * 2) * (row - Outline.CORNER) / middle;
            if (corner < Outline.CORNER) {
                float angle = Mth.HALF_PI * corner / Outline.CORNER;
                inset = radius * (1 - Mth.sin(angle));
                float drop = radius * (1 - Mth.cos(angle));
                y = row == corner ? top + drop : bottom - drop;
            }
            float width = right - left - inset * 2;
            for (int i = 0; i <= columns; i++) below[i] = atmosphere(left + inset + width * i / columns, y);
            float lastWidth = right - left - lastInset * 2;
            for (int i = 0; row > 0 && i < columns; i++) {
                mesh.quad(left + lastInset + lastWidth * i / columns, lastY, above[i], left + inset + width * i / columns, y, below[i],
                        left + inset + width * (i + 1) / columns, y, below[i + 1], left + lastInset + lastWidth * (i + 1) / columns, lastY, above[i + 1]);
            }
            var swap = above;
            above = below;
            below = swap;
            lastY = y;
            lastInset = inset;
        }

        // With the glow on, shimmer shows as the glow coming alive. Without it, as a band of light.
        lights(2, !config.has(Effect.GLOW));

        float pixel = Tooltips.pixel();
        float line = Math.max(pixel, 0.5f);
        int border = argb(mix(color, 0xFFFFFF, 0.45f), panel(55));
        for (int i = 0; i < Outline.COUNT; i++) {
            int a = atmosphere(OUTLINE.x[i], OUTLINE.y[i]);
            int b = atmosphere(OUTLINE.x[i + 1], OUTLINE.y[i + 1]);
            float light = (border >>> 24) / 255f;
            int outerA = mix(a, border, light) | a & 0xFF000000;
            int outerB = mix(b, border, light) | b & 0xFF000000;
            mesh.quad(OUTLINE.x[i], OUTLINE.y[i], outerA, OUTLINE.x(i, pixel), OUTLINE.y(i, pixel), outerA & 0xFFFFFF,
                    OUTLINE.x(i + 1, pixel), OUTLINE.y(i + 1, pixel), outerB & 0xFFFFFF, OUTLINE.x[i + 1], OUTLINE.y[i + 1], outerB);
            ring(i, -line, 0, border, border);
            ring(i, -line - pixel, -line, border & 0xFFFFFF, border);
        }
        sparkles();
    }

    private void shadow() {
        for (int step = 0; step < 4; step++) {
            int near = argb(0x05070C, panel(3 * (4 - step) * (4 - step)));
            int far = argb(0x05070C, panel(3 * (3 - step) * (3 - step)));
            float from = step * 2.5f, to = from + 2.5f;
            float lower = step * 0.75f;
            for (int i = 0; i < Outline.COUNT; i++) {
                mesh.quad(OUTLINE.x(i, from), OUTLINE.y(i, from) + lower, near, OUTLINE.x(i, to), OUTLINE.y(i, to) + lower + 0.75f, far,
                        OUTLINE.x(i + 1, to), OUTLINE.y(i + 1, to) + lower + 0.75f, far, OUTLINE.x(i + 1, from), OUTLINE.y(i + 1, from) + lower, near);
            }
        }
    }

    private int atmosphere(float x, float y) {
        int tint = mix(0x121316, color, 0.035f);
        if (config.has(Effect.GLOW)) {
            boolean lively = foil && config.has(Effect.SHIMMER);
            float u = (x - left) / (right - left);
            float reach = Math.min(bottom - top, 110) * 0.75f;
            float rise = Mth.clamp(1 - (bottom - y) / reach, 0, 1);
            rise *= rise * (1.6f - 0.6f * rise);
            float strength = switch (kind) {
                case COMMON -> 0.24f;
                case UNCOMMON -> 0.32f;
                case EPIC -> 0.46f;
                default -> 0.4f;
            } * config.amount * rise;
            int deep = deepen(color);
            int turn = lively ? 28 : 16;
            float sway = lively ? 0.32f : 0.14f;
            tint = mix(tint, deep, strength * 0.75f * field(u, 0.6f + sway * cycle(lively ? 7000 : 19000, 0), 0.6f));
            tint = mix(tint, rotate(deep, turn), strength * 0.8f * field(u, 0.05f + sway * cycle(lively ? 9000 : 23000, 2), 0.5f));
            tint = mix(tint, rotate(deep, -turn), strength * 0.7f * field(u, 1 + sway * cycle(lively ? 5500 : 16000, 4), 0.45f));
        }
        for (var ripple : Tooltips.ripples()) {
            float reach = Mth.length(Math.max(ripple.x(), right - left - ripple.x()), Math.max(ripple.y(), bottom - top - ripple.y())) + 24;
            float size = Mth.clamp(reach / 150, 1, 2.5f);
            float age = (now - ripple.start()) / (Tooltips.RIPPLE * size);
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
        return argb(tint, panel(246));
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

    private static int deepen(int color) {
        int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
        float low = Math.min(r, Math.min(g, b)) * 0.75f;
        float scale = 215 / Math.max(1, Math.max(r, Math.max(g, b)) - low);
        return channel((r - low) * scale) << 16 | channel((g - low) * scale) << 8 | channel((b - low) * scale);
    }

    private static int rotate(int color, int degrees) {
        float cos = Mth.cos(degrees * Mth.DEG_TO_RAD);
        float same = cos + (1 - cos) / 3;
        float sin = Mth.sin(degrees * Mth.DEG_TO_RAD) * 0.57735f;
        float next = (1 - cos) / 3 - sin;
        float last = (1 - cos) / 3 + sin;
        int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
        return channel(r * same + g * next + b * last) << 16 | channel(r * last + g * same + b * next) << 8 | channel(r * next + g * last + b * same);
    }

    private static int channel(float value) {
        return Mth.clamp((int) value, 0, 255);
    }

    private void dungeons() {
        OUTLINE.set(left - 1, top - 1, right + 1, bottom + 1, 1);
        if (config.has(Effect.GLOW) && kind != Kind.COMMON) glow(0.7f, 7);

        int frame = argb(0x050405, panel(255));
        mesh.rect(left, top - 1, right, top + 1, frame);
        mesh.rect(left, bottom - 1, right, bottom + 1, frame);
        mesh.rect(left - 1, top, left, bottom, frame);
        mesh.rect(right, top, right + 1, bottom, frame);
        mesh.rect(left, top + 1, left + 1, bottom - 1, frame);
        mesh.rect(right - 1, top + 1, right, bottom - 1, frame);
        mesh.vertical(left + 1, top + 1, right - 1, bottom - 1, argb(0x1D191C, panel(255)), argb(0x0E0C0E, panel(255)));

        torchlight();
        rays(focusX, focusY);
        shimmer();
        embers();

        int bright = argb(color, 255);
        int dark = argb(mix(0x050405, color, 0.4f), 255);
        mesh.rect(left + 1, top, right - 1, top + 1, bright);
        mesh.rect(left + 1, bottom - 1, right - 1, bottom, dark);
        mesh.vertical(left, top + 1, left + 1, bottom - 1, bright, dark);
        mesh.vertical(right - 1, top + 1, right, bottom - 1, bright, dark);

        sparkles();
    }

    /** The card's color falls from the top like a torch's light, with a little of its warmth pooling at the bottom. */
    private void torchlight() {
        boolean lit = config.has(Effect.GLOW);
        float flicker = 0;
        if (lit && config.animation) {
            float time = now % 1000000;
            flicker = (Mth.sin(time / 97) + 0.7f * Mth.sin(time / 163 + 1.3f) + 0.5f * Mth.sin(time / 53 + 4)) / 2.2f;
        }
        float strength = 1 + 0.12f * flicker * Math.min(config.amount, 1.6f);
        float band = Math.min(top + 22, bottom - 1);
        mesh.rect(left + 1, top + 1, right - 1, band, argb(color, panel((int) (150 * strength))), argb(color, 0), argb(color, 0), argb(color, panel((int) (25 * strength))));
        if (!lit) return;
        int warm = mix(color, 0xFF8A30, 0.7f);
        int pool = argb(warm, panel((int) (48 * strength * config.amount)));
        int none = argb(warm, 0);
        float deep = Math.max(top + 1, bottom - 1 - Math.min(14, (bottom - top) * 0.45f));
        float middle = (left + right) / 2;
        mesh.rect(left + 1, deep, middle, bottom - 1, none, none, pool, none);
        mesh.rect(middle, deep, right - 1, bottom - 1, none, pool, none, none);
    }

    /** Sparks off the torch, drifting up from behind the bottom of the frame and burning out before the upper third. */
    private void embers() {
        if (!config.has(Effect.SPARKLES)) return;
        boolean plain = kind == Kind.COMMON;
        int base = switch (kind) {
            case COMMON -> 3;
            case UNCOMMON -> 6;
            case EPIC -> 13;
            default -> 10;
        };
        float width = right - left;
        float reach = (bottom - top) * 0.65f;
        int count = Math.round(base * config.amount * Mth.clamp(width / 120, 0.7f, 1.4f));
        int hot = plain ? 0xE0AC88 : mix(color, 0xFFF0C0, 0.55f);
        int cool = plain ? 0x946450 : mix(deepen(color), 0xE05018, 0.3f);
        for (int i = 0; i < count; i++) {
            float time = noise(i, 7);
            if (config.animation) time += now % 100000000 / (1700 + noise(i, 8) * 1600);
            long cycle = (long) time;
            float phase = time - cycle;
            long seed = cycle * 37 + i;
            // Spread out in their own lanes, so that they never bunch up.
            float lane = (i + noise(seed, 9)) / count;
            float sway = Mth.sin(phase * (4 + noise(seed, 10) * 4) + noise(seed, 11) * Mth.TWO_PI) * 1.8f;
            int x = (int) left + Mth.clamp(Math.round(3 + lane * (width - 7) + sway), 2, (int) width - 4);
            int y = (int) bottom - 1 - Math.round(phase * reach * (0.75f + 0.25f * noise(seed, 12)));
            float fade = Math.min(1, phase * 8) * Math.min(1, (1 - phase) * 2.2f);
            int tint = argb(mix(hot, cool, phase * 1.2f), panel((int) ((plain ? 180 : 240) * fade)));
            float shape = noise(seed, 13);
            int wide = !plain && shape < 0.2f ? 2 : 1;
            int tall = !plain && shape > 0.75f ? 2 : 1;
            mesh.rect(x, y, x + wide, y + tall, tint);
        }
    }

    private void bedrock() {
        boolean plain = kind == Kind.COMMON;
        OUTLINE.set(left, top, right, bottom, 1);
        if (config.has(Effect.GLOW) && !plain) glow(0.9f, 10);

        int back = argb(mix(0x100110, color, 0.06f), panel(244));
        mesh.rect(left + 1, top, right - 1, top + 1, back);
        mesh.rect(left + 1, bottom - 1, right - 1, bottom, back);
        mesh.rect(left, top + 1, right, bottom - 1, back);

        if (config.has(Effect.GLOW)) aura(plain ? 0.5f : 1);
        int trim = trim(kind, color);
        if (config.has(Effect.RAYS) && !plain) {
            ribbon(trim, 0, 6200);
            ribbon(mix(color, 0xFFFFFF, 0.2f), 1, 7900);
        }
        rays(focusX, focusY);
        shimmer();

        if (plain) {
            int line = argb(color, panel(255));
            frame(line, line);
        } else {
            gild(argb(trim, panel(255)), argb(color, panel(255)));
        }
        if (config.has(Effect.SPARKLES) && !plain) {
            glints(trim);
            twinkles();
        }
        sparkles();
    }

    private void aura(float strength) {
        int columns = Math.max(2, (int) (right - left) / 8);
        int rows = Math.max(2, (int) (bottom - top) / 8);
        float w = (right - left - 2) / columns;
        float h = (bottom - top - 2) / rows;
        float[] above = new float[columns + 1];
        float[] below = new float[columns + 1];
        for (int row = 0; row <= rows; row++) {
            float y = top + 1 + row * h;
            for (int i = 0; i <= columns; i++) below[i] = haze(left + 1 + i * w, y) * strength;
            for (int i = 0; row > 0 && i < columns; i++) {
                float x = left + 1 + i * w;
                mesh.rect(x, y - h, x + w, y, tint(above[i]), tint(below[i]), tint(below[i + 1]), tint(above[i + 1]));
            }
            var swap = above;
            above = below;
            below = swap;
        }
    }

    private float haze(float x, float y) {
        float time = now % 6283185 / 1000f;
        x -= left;
        y -= top;
        float edge = Math.min(Math.min(x, right - left - x), Math.min(y, bottom - top - y));
        float rim = Mth.square(1 - Math.min(edge / 20, 1)) * (0.75f + 0.25f * Mth.sin(x * 0.035f - y * 0.05f - time));
        float cloud = 0.5f + 0.5f * Mth.sin(x * 0.03f + 1.8f * Mth.sin(y * 0.05f + time) + time);
        return rim * 165 + cloud * cloud * 34;
    }

    private int tint(float strength) {
        return argb(color, (int) (strength * config.amount * config.opacity()));
    }

    private void ribbon(int tint, int index, int period) {
        float time = now % 6283185 / 1000f;
        float head = now % period / (float) period * 2.2f - 0.1f;
        float width = right - left - 2;
        float height = bottom - top - 4;
        int points = Math.max(30, (int) Math.max(width, height) / 4);
        float thick = Mth.clamp(height / 55, 1, 2.8f);
        float sweep = Math.min(height, 80);
        float lastX = 0, lastY = 0, lastSize = 0;
        int lastColor = 0;
        for (int i = 0; i <= points; i++) {
            float along = i / (float) points;
            float place = index == 0 ? along : 1 - along;
            float behind = head - place;
            float light = behind < 0 ? Math.max(0, 1 + behind * 12) : Math.max(0, 1 - behind * 1.1f);
            light *= Math.min(1, Math.min(along, 1 - along) * 8);
            float x = left + 1 + along * width;
            float wave = Mth.sin(along * 4.2f + time + index * 2.4f) * 0.3f + Mth.sin(along * 7.5f - time * 2 + index) * 0.1f;
            float y = top + 2 + height * (index == 0 ? 0.66f : 0.36f) + wave * sweep;
            float size = (3 + 7 * Mth.square(Mth.sin(along * 5 + time + index))) * thick;
            int shade = argb(tint, (int) (105 * light * Math.min(config.amount, 2)));
            if (i > 0 && (shade | lastColor) >>> 24 != 0) {
                strip(lastX, lastY, lastSize, lastColor, x, y, size, shade);
                strip(lastX, lastY, -lastSize * 0.5f, lastColor, x, y, -size * 0.5f, shade);
            }
            lastX = x;
            lastY = y;
            lastSize = size;
            lastColor = shade;
        }
    }

    private void strip(float x0, float y0, float size0, int c0, float x1, float y1, float size1, int c1) {
        mesh.quad(x0, inside(y0), c0, x1, inside(y1), c1, x1, inside(y1 + size1), c1 & 0xFFFFFF, x0, inside(y0 + size0), c0 & 0xFFFFFF);
    }

    private float inside(float y) {
        return Mth.clamp(y, top + 2, bottom - 2);
    }

    private void glints(int tint) {
        int count = (int) (4 * config.amount);
        float grow = Mth.clamp((bottom - top) / 70, 1, 2);
        float length = 13 * grow;
        float slope = 0.32f;
        float width = right - left - 4;
        for (int i = 0; i < count; i++) {
            float time = now % 100000000 / (1500 + noise(i, 21) * 1800) + noise(i, 22);
            long cycle = (long) time;
            float head = (time - cycle) * (width + length);
            float start = top + 4 + noise(cycle * 17 + i, 24) * Math.max(1, bottom - top - 8 - width * slope);
            float from = Math.max(0, head - length);
            float to = Math.min(width, Math.min(head, (bottom - 2 - start) / slope));
            if (to <= from) continue;
            float thin = 0.4f * grow * (from - head + length) / length;
            float thick = 0.4f * grow * (to - head + length) / length;
            int back = argb(tint, (int) (170 * (from - head + length) / length));
            int front = argb(mix(tint, 0xFFFFFF, 0.6f), (int) (170 * (to - head + length) / length));
            float x0 = left + 2 + from, y0 = start + from * slope;
            float x1 = left + 2 + to, y1 = start + to * slope;
            mesh.quad(x0, y0 - thin, back, x0, y0 + thin, back, x1, y1 + thick, front, x1, y1 - thick, front);
        }
    }

    private void twinkles() {
        for (int i = 0; i < 7; i++) {
            float time = now % 100000000 / (900 + noise(i, 31) * 900) + noise(i, 32);
            long cycle = (long) time;
            float phase = time - cycle;
            float angle = noise(cycle * 13 + i, 33) * Mth.TWO_PI;
            float reach = 10 + noise(cycle * 13 + i, 34) * 5;
            int x = (int) Mth.clamp(focusX + Mth.cos(angle) * reach, left + 3, right - 4);
            int y = (int) Mth.clamp(focusY + Mth.sin(angle) * reach, top + 3, bottom - 4);
            float fade = Mth.sin(phase * Mth.PI);
            int arm = argb(mix(color, 0xFFFFFF, 0.45f), (int) (150 * fade));
            if (fade > 0.55f) {
                mesh.rect(x - 1, y, x + 2, y + 1, arm);
                mesh.rect(x, y - 1, x + 1, y + 2, arm);
            }
            mesh.rect(x, y, x + 1, y + 1, argb(mix(color, 0xFFFFFF, 0.85f), (int) (255 * fade)));
        }
    }

    private void gild(int corner, int middle) {
        float cx = (left + right) / 2;
        float cy = (top + bottom) / 2;
        for (int i = 0; i < 2; i++) {
            float y = i == 0 ? top + 1 : bottom - 2;
            mesh.horizontal(left + 1, y, cx, y + 1, corner, middle);
            mesh.horizontal(cx, y, right - 1, y + 1, middle, corner);
            float x = i == 0 ? left + 1 : right - 2;
            mesh.vertical(x, top + 2, x + 1, cy, corner, middle);
            mesh.vertical(x, cy, x + 1, bottom - 2, middle, corner);
        }
    }

    private static int trim(Kind kind, int color) {
        return switch (kind) {
            case RARE -> mix(color, 0xFFFFFF, 0.68f);
            case CURSED -> mix(color, 0xFFB060, 0.7f);
            case ENCHANTED -> mix(color, 0xFFFFFF, 0.65f);
            default -> 0xFFD060;
        };
    }

    private void jade() {
        // Jade's own color is a dark grey that effects would vanish into.
        int edge = color;
        // While it is that grey, they borrow Astra's color for the rarity, which also tells the rarities apart.
        color = edge == Theme.JADE.color(kind) ? Theme.ASTRA.color(kind) : edge;
        round = 1;
        halo();
        int back = argb(0x131313, panel(255));
        mesh.rect(left + 1, top, right - 1, top + 1, back);
        mesh.rect(left + 1, bottom - 1, right - 1, bottom, back);
        mesh.rect(left, top + 1, left + 1, bottom - 1, back);
        mesh.rect(right - 1, top + 1, right, bottom - 1, back);
        mesh.rect(left + 2, top + 2, right - 2, bottom - 2, back);
        lights(1, true);
        frame(argb(edge, panel(255)), argb(mix(0, edge, 0.643f), panel(255)));
        sparkles();
    }

    // Corner of the Enhanced Vanilla frame, a small square knot the lines run into. Mirrored for the other three.
    private static final String[] CORNER = {"CCCC", "C..CCC", "C..C", "CCCC", ".C", ".C"};
    // Ornaments on the top edge, one per kind, given as their left half and middle column. The frame line runs
    // through their sixth row. K outline, C kind color, L light, D shade, G gem.
    private static final String[][] CRESTS = {
            {"..............", "..............", "............KK", "...........KLL", "......KKKKKLLC", "KKKKKKCCCCCCGG", "......KKKKKDDC", "...........KDD", "............KK"},
            {"..............", "......KKK.....", ".....KLLLKK..K", "......KCCLLKKL", ".......KKCCLKC", "KKKKKKCCCKKCCG", "......KKKDDKKD", "..........KKKD", ".............K"},
            {"..............", ".KKK.........K", "KLLLKKK.....KL", ".KCLLLLKK..KLG", "..KKCCCLLKKLGG", "KKKKKKCCCCCCGC", "......KKKKKDCC", "...........KDD", "............KK"},
            {"....K.........", "...KLK.......K", "...KLK..KK..KL", "...KCLKKLLKKLG", "....KCCLCCLLGG", "KKKKKCCCCCCCGC", ".....KKKDDCDCC", "........KKKKDD", "............KK"},
            {"............K.", ".......K...KLK", "...K..KLK..KLL", "..KLKKCCLKKCLC", "..KCCLLCCLLLCG", "KKKKCCCCCCCGGG", "...KDDCDDCCCGC", "....KKKKKDDDDD", ".........KKKKK"},
            {"K.............", "KLK......KKKKK", ".KCK....KLLLLL", ".KCCKKKKLCCCCC", "..KCCCCCLCKKCC", "KKKKKKCCCCKKCC", "......KKKCCCKC", "........KKCKCK", "..........K.K."},
    };
    // Smaller ones for the bottom edge, with the line through their third row.
    private static final String[][] FEET = {
            {".........", "........K", "KKKKKKKCG", "........K", "........."},
            {".........", "...KKKKKK", "KKKCLCKCG", "...KKKKDD", "......KKK"},
            {"..KKK....", "..KLLKKKK", "KKKCCCLCG", "..KDDKKDD", "..KKK..KK"},
            {".........", ".KK.KKKKK", "KKCCCCLCG", ".KKCKCKDC", "..K.K.KKK"},
            {"...K...KK", "KKCLKKKLL", "KKKCCCCGG", "..KKDCCDD", "....KKKKK"},
            {".........", ".KKKKKKKK", "KKKCKCCCC", "..K.KKKKC", ".......KK"},
    };

    private void vanilla() {
        int tier = kind.ordinal();
        float origin = top + 4;
        if (head >= 0) top = head > 0 ? origin + head - 4 : origin - 6;
        round = 1;
        halo();

        int dark = mix(0x1B1C24, color, tier == 0 ? 0.03f : 0.09f);
        int upper = argb(dark, panel(240));
        int lower = argb(mix(dark, color, tier == 0 ? 0.02f : 0.14f), panel(240));
        int rim = argb(0x08070B, panel(235));
        mesh.rect(left, top - 1, right, top, rim);
        mesh.rect(left, bottom, right, bottom + 1, rim);
        mesh.rect(left - 1, top, left, bottom, rim);
        mesh.rect(right, top, right + 1, bottom, rim);
        mesh.vertical(left, top, right, bottom, upper, lower);
        lights(1, true);

        int line = argb(mix(color, 0xFFFFFF, 0.12f), panel(255));
        int shade = argb(mix(color, 0x000000, 0.22f), panel(255));
        mesh.rect(left + 3, top + 1, right - 3, top + 2, line);
        mesh.rect(left + 3, bottom - 2, right - 3, bottom - 1, shade);
        mesh.vertical(left + 1, top + 3, left + 2, bottom - 3, line, shade);
        mesh.vertical(right - 2, top + 3, right - 1, bottom - 3, line, shade);
        for (int row = 0; row < CORNER.length; row++) {
            for (int column = 0; column < CORNER[row].length(); column++) {
                if (CORNER[row].charAt(column) != 'C') continue;
                mesh.rect(left + column, top + row, left + column + 1, top + row + 1, line);
                mesh.rect(right - column - 1, top + row, right - column, top + row + 1, line);
                mesh.rect(left + column, bottom - row - 1, left + column + 1, bottom - row, shade);
                mesh.rect(right - column - 1, bottom - row - 1, right - column, bottom - row, shade);
            }
        }

        sparkles();
        float center = (left + right) / 2;
        if (head > 0) medallion(center, (int) origin, rim);
        if (bare || right - left < 40) return;
        if (head <= 0) stamp(CRESTS[tier], center, top - 4);
        stamp(FEET[tier], center, bottom - 4);
    }

    private void stamp(String[] rows, float center, float y) {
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
                if (pixel >= 0) mesh.rect(x + column, y + row, x + column + 1, y + row + 1, argb(pixel, panel(255)));
            }
        }
    }

    private void medallion(float center, int y, int outline) {
        int width = head > 30 ? head + 2 : head;
        float x = center - width / 2f;
        int line = argb(color, panel(255));
        int back = argb(mix(0x1B1C24, color, 0.14f), panel(250));
        mesh.rect(x + 3, y - 1, x + width - 3, y, outline);
        mesh.rect(x + 3, y + head, x + width - 3, y + head + 1, outline);
        for (int row = 0; row < head; row++) {
            int cut = Math.max(0, Math.max(3 - row, 3 - (head - 1 - row)));
            mesh.rect(x + cut - 1, y + row, x + width - cut + 1, y + row + 1, outline);
            mesh.rect(x + cut, y + row, x + width - cut, y + row + 1, line);
            if (row > 0 && row < head - 1) mesh.rect(x + cut + 1, y + row, x + width - cut - 1, y + row + 1, back);
        }
    }

    private void frame(int upper, int lower) {
        mesh.rect(left + 1, top + 1, right - 1, top + 2, upper);
        mesh.rect(left + 1, bottom - 2, right - 1, bottom - 1, lower);
        mesh.vertical(left + 1, top + 2, left + 2, bottom - 2, upper, lower);
        mesh.vertical(right - 2, top + 2, right - 1, bottom - 2, upper, lower);
    }

    /** The outer glow of the themes that were drawn without one. Plain items stay plain. */
    private void halo() {
        if (!config.has(Effect.GLOW) || kind == Kind.COMMON) return;
        OUTLINE.set(left, top, right, bottom, round);
        glow(0.85f, 7);
    }

    /** Rays and shimmer, kept inside a frame of the given thickness. */
    private void lights(float frame, boolean band) {
        float fromLeft = left, fromTop = top, fromRight = right, fromBottom = bottom;
        left += frame;
        top += frame;
        right -= frame;
        bottom -= frame;
        rays(focusX, focusY);
        if (band) shimmer();
        left = fromLeft;
        top = fromTop;
        right = fromRight;
        bottom = fromBottom;
    }

    private void glow(float strength, float reach) {
        float pulse = 0.8f + 0.2f * Mth.sin(now % 60000 / 480f);
        if (kind == Kind.CURSED && noise(now / 90, 1) < 0.18f) pulse = 0.35f;
        int alpha = (int) Math.min(150 * strength * pulse * Math.min(config.amount, 1.6f), 255);
        int inner = argb(color, alpha);
        int middle = argb(color, alpha * 3 / 10);
        int outer = argb(color, 0);
        for (int i = 0; i < Outline.COUNT; i++) {
            ring(i, 0, reach * 0.4f, inner, middle);
            ring(i, reach * 0.4f, reach, middle, outer);
        }
    }

    private void ring(int i, float from, float to, int near, int far) {
        mesh.quad(OUTLINE.x(i, from), OUTLINE.y(i, from), near, OUTLINE.x(i, to), OUTLINE.y(i, to), far,
                OUTLINE.x(i + 1, to), OUTLINE.y(i + 1, to), far, OUTLINE.x(i + 1, from), OUTLINE.y(i + 1, from), near);
    }

    private void rays(float x, float y) {
        if (!config.has(Effect.RAYS) || kind.rays == 0) return;
        for (int i = 0; i < kind.rays; i++) {
            float direction = (i & 1) == 0 ? 1 : -0.6f;
            float angle = now % 1000000 / 3200f * direction + i * Mth.TWO_PI / kind.rays;
            float dx = Mth.cos(angle);
            float dy = Mth.sin(angle);
            float length = 26 + noise(i, 2) * 26;
            float full = length;
            if (dx > 0) length = Math.min(length, (right - 3 - x) / dx);
            if (dx < 0) length = Math.min(length, (left + 1 - x) / dx);
            if (dy > 0) length = Math.min(length, (bottom - 3 - y) / dy);
            if (dy < 0) length = Math.min(length, (top + 1 - y) / dy);
            float ex = x + dx * length;
            float ey = y + dy * length;
            float spread = length * 0.13f;
            float shine = Math.min(1, length / full + 0.25f);
            int near = argb(mix(color, 0xFFFFFF, 0.25f), (int) Math.min(120 * shine * config.amount, 255));
            int none = argb(color, 0);
            mesh.triangle(x, y, near, ex, ey, none, ex - dy * spread, ey + dx * spread, none);
            mesh.triangle(x, y, near, ex, ey, none, ex + dy * spread, ey - dx * spread, none);
        }
    }

    private void shimmer() {
        if (!config.has(Effect.SHIMMER) || !foil) return;
        int tint = mix(color, 0xFFFFFF, 0.55f);
        int light = argb(tint, (int) Math.min(60 * config.amount, 255));
        int none = argb(tint, 0);
        float height = bottom - top - 2;
        float sweep = left - 30 + now % 3600 / 1700f * (right - left + height * 0.5f + 60);
        // Thinner slices where a round corner would otherwise cut the light into steps.
        int rows = Math.max(1, (int) height / (round > 1 ? 1 : 2));
        float step = height / rows;
        for (int i = 0; i < rows; i++) {
            float x = sweep - i * step * 0.5f;
            float y = top + 1 + i * step;
            band(x - 13, x, y, y + step, none, light);
            band(x, x + 13, y, y + step, light, none);
        }
    }

    private void band(float x0, float x1, float y0, float y1, int from, int to) {
        // Near a rounded corner the row is shorter than the card.
        float middle = (y0 + y1) / 2;
        float near = Math.max(0, round - Math.min(middle - top, bottom - middle));
        float in = 1 + round - Mth.sqrt(Math.max(0, round * round - near * near));
        float a = Mth.clamp(x0, left + in, right - in);
        float b = Mth.clamp(x1, left + in, right - in);
        if (b <= a) return;
        int start = blend(from, to, (a - x0) / (x1 - x0));
        int end = blend(from, to, (b - x0) / (x1 - x0));
        mesh.horizontal(a, y0, b, y1, start, end);
    }

    private void sparkles() {
        if (!config.has(Effect.SPARKLES)) return;
        int count = (int) ((foil ? Math.max(kind.sparkles, 8) : kind.sparkles) * config.amount);
        // Dungeons has its embers too.
        if (config.theme == Theme.DUNGEONS) count = (count + 2) / 3;
        float width = right - left;
        float height = bottom - top;
        for (int i = 0; i < count; i++) {
            float time = now % 100000000 / 10f / (110 + noise(i, 3) * 120) + noise(i, 4);
            long cycle = (long) time;
            float phase = time - cycle;
            float along = noise(cycle * 31 + i, 5) * (width + height) * 2;
            float x = right;
            float y = top + along - width * 2 - height;
            if (along < width) {
                x = left + along;
                y = top;
            } else if (along < width * 2) {
                x = left + along - width;
                y = bottom;
            } else if (along < width * 2 + height) {
                x = left;
                y = top + along - width * 2;
            }

            // Rounded corners have nothing to sit on at their very tip.
            if (y == top || y == bottom) x = Mth.clamp(x, left + round, right - round);
            else y = Mth.clamp(y, top + round, bottom - round);

            float fade = Mth.sin(phase * Mth.PI);
            int tint = argb(color, (int) (255 * fade));
            int core = argb(mix(color, 0xFFFFFF, 0.8f), (int) (255 * fade));
            if (kind == Kind.CURSED) {
                y += phase * phase * 13;
                mesh.vertical(x, y - 3, x + 1, y + 1, argb(color, 0), tint);
                continue;
            }

            y -= phase * 10;
            int px = (int) x;
            int py = (int) y;
            mesh.rect(px, py, px + 1, py + 1, i % 3 == 0 ? core : tint);
        }
    }

    private int panel(int alpha) {
        return (int) (alpha * config.opacity());
    }

    private static int argb(int rgb, int alpha) {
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
