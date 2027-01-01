package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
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
    private float focusX;
    private float focusY;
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
    private static boolean stage;

    static void shape(int value) {
        head = value;
    }

    /** Lets the next panel shine around its item. An item in a slot does that itself, over the slot. */
    static void stage() {
        stage = true;
    }

    /** Leaves the buddy off the next panel, for panels that are not an item's main card. */
    static void bare() {
        bare = true;
    }

    private static Element element = Element.NONE;
    // Three stars put on a bigger show.
    private static int stars;
    // Something that glides gives the Cozy buddy wings.
    private static boolean winged;

    /** Says what the next panel is about, which shapes it. */
    static void about(ItemStack stack) {
        element = Element.of(stack);
        stars = Kind.stars(stack);
        winged = stack.has(DataComponents.GLIDER);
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
        // The springs that glide the card can carry a size below nothing for a moment.
        width = Math.max(0, width);
        height = Math.max(0, height);
        int padX = padX();
        int padY = padY();
        // Items made of something in particular are dressed up in the game's own art, on the themes made of pixels.
        boolean scenery = config.has(Effect.WAVES) && config.theme != Theme.ASTRA && config.theme != Theme.JADE;
        float seconds = config.animation ? now % 6283185 / 1000f : 0;
        var area = new ScreenRectangle(x - padX - MARGIN, y - padY - MARGIN, (int) width + padX * 2 + 1 + MARGIN * 2, (int) height + padY * 2 + 1 + MARGIN * 2);
        Mesh mesh = new Mesh(graphics.pose(), area, alpha);
        var painter = new Painter(mesh, config, kind, foil, color, x - padX, y - padY, x + width + padX, y + height + padY, x + focusX, y + focusY, now);
        switch (config.theme) {
            case ASTRA -> painter.astra();
            case DUNGEONS -> painter.dungeons();
            case BEDROCK -> painter.bedrock();
            case JADE -> painter.jade();
            case VANILLA -> painter.vanilla();
            case SIGIL -> painter.sigil(seconds);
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
                CozyArt.panel(mesh, config, kind, color, x - padX, y - padY, across, down, bare, winged, now, () -> cozy.lights(2));
                painter = cozy;
            }
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
        boolean plain = bare;
        head = -1;
        bare = false;
        stage = false;
        ornaments(graphics, config, kind, color, x - padX, y - padY, x + width + padX, y + height + padY, alpha, now);
        if (!plain && scenery) Scenery.over(graphics, element, x - padX, y - padY, x + width + padX, y + height + padY, alpha * config.opacity(), seconds);
        if (!plain) glitter(graphics, config, kind, foil, color, x - padX, y - padY, x + width + padX, y + height + padY, alpha, now);
        element = Element.NONE;
        stars = 0;
        winged = false;
    }

    public static void slot(GuiGraphicsExtractor graphics, int x, int y, int color, float alpha) {
        var theme = Config.get().theme;
        if (theme == Theme.ASTRA) badge(graphics, x, y, color, alpha);
        else if (theme == Theme.COZY) CozyArt.slot(graphics, x, y, color, alpha);
        else if (theme == Theme.SIGIL) sigil(graphics, x, y, color, alpha);
        else if (theme == Theme.BEDROCK) {
            var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x, y, Card.BADGE, Card.BADGE), alpha);
            inset(mesh, x, y, Card.BADGE, Card.BADGE, mix(color, 0x000000, 0.2f));
            ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
        } else if (theme == Theme.DUNGEONS) sprite(graphics, theme, "slot", x, y, Card.BADGE, Card.BADGE, color, alpha);
    }

    /** The beams and stars around an item in its slot, given the card's sides so that they stay near it. */
    static void shine(GuiGraphicsExtractor graphics, Kind kind, int color, float x, float y, float left, float top, float right, float bottom, float alpha, long now) {
        var config = Config.get();
        // Soft beams smear across Bedrock's flat panels.
        if (config.theme == Theme.BEDROCK) {
            element = Element.NONE;
            stars = 0;
            return;
        }
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle((int) left - MARGIN, (int) top - MARGIN, (int) (right - left) + MARGIN * 2, (int) (bottom - top) + MARGIN * 2), alpha);
        if (config.theme == Theme.JADE && color == Theme.JADE.color(kind)) color = Theme.ASTRA.color(kind);
        var painter = new Painter(mesh, config, kind, false, color, left, top, right, bottom, x, y, now);
        painter.rays();
        painter.twinkles();
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
        element = Element.NONE;
        stars = 0;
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
        if (theme == Theme.SIGIL) {
            // Two rules that stop short of a small cross in the middle.
            var rules = new Mesh(graphics.pose(), new ScreenRectangle(x, y - 2, width, 5), alpha);
            int middle = x + width / 2;
            rules.horizontal(x, y, middle - 5, y + 1, argb(color, 40), argb(color, 170));
            rules.horizontal(middle + 5, y, x + width, y + 1, argb(color, 170), argb(color, 40));
            cross(rules, middle, y, 1, argb(mix(color, 0xFFFFFF, 0.4f), 255));
            ((GraphicsAccessor) graphics).astra$state().addGuiElement(rules);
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
        if (theme == Theme.BEDROCK) {
            var groove = new Mesh(graphics.pose(), new ScreenRectangle(x, y, width, 2), alpha);
            groove.rect(x, y, x + width, y + 1, argb(0x1E1E1F, 255));
            groove.rect(x, y + 1, x + width, y + 2, argb(0x5A5B5C, 255));
            ((GraphicsAccessor) graphics).astra$state().addGuiElement(groove);
            return;
        }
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
        if (theme == Theme.SIGIL) {
            var rule = new Mesh(graphics.pose(), new ScreenRectangle(x, y, width, 5), alpha);
            rule.rect(x, y + 2, x + width, y + 3, argb(color, 70));
            rule.rect(x, y + 2, x + Math.round(width * level), y + 3, argb(mix(fill, 0xFFFFFF, 0.2f), 255));
            cross(rule, x + Math.round((width - 1) * level), y + 2, 2, argb(0xFFFFFF, 255));
            ((GraphicsAccessor) graphics).astra$state().addGuiElement(rule);
            return;
        }
        if (theme == Theme.BEDROCK) {
            var bar = new Mesh(graphics.pose(), new ScreenRectangle(x, y, width, 5), alpha);
            block(bar, x, y, width, 5, x + 1 + Math.max(1, Math.round((width - 2) * level)), fill);
            ((GraphicsAccessor) graphics).astra$state().addGuiElement(bar);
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
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 1, y - 1, width + 2, 15), alpha);
        int end = level <= 0 ? x : x + 1 + Math.max(1, Math.round((width - 2) * level));
        if (theme == Theme.ASTRA) {
            round(mesh, x, y, x + width, y + 13, 6.5f, argb(mix(fill, 0xFFFFFF, 0.5f), 34));
            // Never narrower than it is tall, so that it stays round.
            if (level > 0) round(mesh, x + 1.5f, y + 1.5f, x + 1.5f + Math.max(10, (width - 3) * level), y + 11.5f, 5, argb(mix(fill, 0x000000, 0.12f), 215));
        } else if (theme == Theme.COZY) {
            CozyArt.bar(mesh, x, y, width, 13, end, fill);
        } else if (theme == Theme.BEDROCK) {
            block(mesh, x, y, width, 13, end, fill);
        } else {
            framed(mesh, x, y, width, 13, frame(theme), end, fill, theme != Theme.JADE, theme == Theme.DUNGEONS ? 8 : 0);
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static int accent(Theme theme, Kind kind, int color) {
        // Jade's own dark grey would not show on its track.
        if (theme == Theme.JADE && color == Theme.JADE.color(kind)) color = mix(Theme.ASTRA.color(kind), 0x000000, 0.2f);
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
            case SIGIL -> 0xE8665A;
            case COZY -> 0xE06A52;
        };
    }

    /** The empty slots of a container, nine to a row. */
    static void cells(GuiGraphicsExtractor graphics, int x, int y, int size, int columns, int count) {
        var theme = Config.get().theme;
        int color = Tooltips.color();
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 1, y - 1, columns * size + 2, (count + 8) / 9 * size + 2), Tooltips.alpha());
        for (int i = 0; i < count; i++) {
            int left = x + i % 9 * size, top = y + i / 9 * size;
            switch (theme) {
                case ASTRA -> round(mesh, left + 0.5f, top + 0.5f, left + size - 0.5f, top + size - 0.5f, 5, argb(mix(color, 0xFFFFFF, 0.55f), 26));
                case COZY -> CozyArt.tile(mesh, Config.get(), left, top, size, color, false);
                case JADE -> tile(mesh, left, top, size, size, argb(0x383838, 255), argb(0x1C1C1C, 255));
                case DUNGEONS -> tile(mesh, left, top, size, size, argb(0x6B645C, 255), argb(0x17141A, 255));
                case BEDROCK -> inset(mesh, left, top, size, size, 0x0B0B0C);
                case SIGIL -> tile(mesh, left, top, size, size, argb(mix(0x0A0C10, color, 0.45f), 255), argb(0x0A0C10, 255));
                case VANILLA -> tile(mesh, left, top, size, size, argb(mix(0x201C22, color, 0.3f), 255), argb(0x1A161D, 255));
            }
        }
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    /** Goes behind the item in a bundle. */
    public static void bundleSlot(GuiGraphicsExtractor graphics, int x, int y, boolean selected) {
        var theme = Config.get().theme;
        float alpha = Tooltips.alpha();
        int color = Tooltips.color();
        if (theme == Theme.DUNGEONS) sprite(graphics, theme, "slot", x, y, 24, 24, color, alpha);
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 1, y - 1, 26, 26), alpha);
        switch (theme) {
            case ASTRA -> round(mesh, x + 1, y + 1, x + 23, y + 23, 7, argb(mix(color, 0xFFFFFF, 0.55f), selected ? 75 : 24));
            case DUNGEONS -> {
                if (selected) mesh.rect(x + 3, y + 3, x + 21, y + 21, argb(mix(color, 0xFFFFFF, 0.5f), 90));
            }
            case BEDROCK -> {
                inset(mesh, x + 1, y + 1, 22, 22, 0x0B0B0C);
                if (selected) mesh.rect(x + 3, y + 3, x + 21, y + 21, argb(0xFFFFFF, 60));
            }
            case JADE -> tile(mesh, x + 1, y + 1, 22, 22, argb(0x383838, 255), argb(selected ? 0x3C3C3C : 0x1C1C1C, 255));
            case SIGIL -> tile(mesh, x + 1, y + 1, 22, 22, argb(mix(0x0A0C10, color, selected ? 0.9f : 0.45f), 255), argb(0x0A0C10, 255));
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
            case SIGIL, VANILLA -> border(mesh, x + 1, y + 1, 22, 22, argb(mix(color, 0xFFFFFF, 0.4f), 255));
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
        if (config.has(Effect.GLOW) && kind.ordinal() >= Kind.EPIC.ordinal()) {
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

    // A twinkle in the game's own particle art: a dot, a small plus, then the shaded star of a glow squid.
    private static final Identifier[] TWINKLE = {
            Identifier.withDefaultNamespace("textures/particle/glitter_0.png"),
            Identifier.withDefaultNamespace("textures/particle/glitter_1.png"),
            Identifier.withDefaultNamespace("textures/particle/glow.png")};

    private static int glints(Config config, Kind kind, boolean foil) {
        if (!config.has(Effect.SPARKLES) || kind.sparkles == 0 || config.amount <= 0) return 0;
        return Math.max(3, Math.round((foil ? Math.max(kind.sparkles, 8) : kind.sparkles) * (stars == 3 ? 0.75f : 0.45f) * config.amount));
    }

    /**
     * Glitter around the edge of the card, clear of the text. Each one opens through the particle's frames,
     * closes again while drifting up a little, and comes back somewhere else.
     */
    private static void glitter(GuiGraphicsExtractor graphics, Config config, Kind kind, boolean foil, int color,
                                float left, float top, float right, float bottom, float alpha, long now) {
        int count = glints(config, kind, foil);
        float width = right - left, height = bottom - top;
        for (int i = 0; i < count; i++) {
            float time = noise(i, 4);
            if (config.animation) time += now % 100000000 / (1500 + noise(i, 3) * 1100);
            long seed = (long) time * 31 + i;
            float phase = (time - (long) time) / 0.7f;
            if (phase >= 1) continue;
            // Spread along the edges in their own stretches, so that they don't bunch up.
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
            glint(graphics, color, x, y - phase * 4, phase, noise(seed, 7), alpha);
        }
    }

    /** One twinkle centered on a point: on the pixel themes just the game's own art, with no glow behind it. */
    private static void glint(GuiGraphicsExtractor graphics, int color, float x, float y, float phase, float size, float alpha) {
        float open = Mth.sin(phase * Mth.PI);
        if (Config.get().theme == Theme.ASTRA) {
            var mesh = new Mesh(graphics.pose(), new ScreenRectangle((int) x - 8, (int) y - 8, 17, 17), alpha);
            Glow.star(mesh, x, y, (2.5f + 3.5f * size) * open, mix(color, 0xFFFFFF, 0.65f), (int) (255 * Math.min(1, open * 2)));
            ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
            return;
        }
        int frame = open > 0.65f && size > 0.3f ? 2 : open > 0.3f ? 1 : 0;
        graphics.pose().pushMatrix();
        // The art's middle pixel is its fifth, not its corner between four.
        graphics.pose().translate(x - 4.5f, y - 4.5f);
        int tint = argb(mix(color, 0xFFFFFF, 0.65f), (int) (255 * Math.min(1, open * 2) * alpha));
        graphics.blit(RenderPipelines.GUI_TEXTURED, TWINKLE[frame], 0, 0, 0, 0, 8, 8, 8, 8, tint);
        graphics.pose().popMatrix();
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

    static void round(Mesh mesh, float left, float top, float right, float bottom, float radius, int color) {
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
    static void edge(Mesh mesh, float left, float top, float right, float bottom, float radius, int color) {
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

        lights(1);

        // The light on the inside follows the same outline as the border, which smooths its edge.
        boolean lit = config.has(Effect.GLOW) && kind != Kind.COMMON;
        if (lit) glowRing();
        float pixel = Tooltips.pixel();
        float line = Math.max(pixel, 0.5f);
        int border = argb(mix(color, 0xFFFFFF, 0.45f), panel(55));
        for (int i = 0; i < Outline.COUNT; i++) {
            int a = atmosphere(OUTLINE.x[i], OUTLINE.y[i]);
            int b = atmosphere(OUTLINE.x[i + 1], OUTLINE.y[i + 1]);
            float light = (border >>> 24) / 255f;
            if (lit) {
                a = over(a, ringLight(i));
                b = over(b, ringLight(i + 1));
            }
            int outerA = mix(a, border, light) | a & 0xFF000000;
            int outerB = mix(b, border, light) | b & 0xFF000000;
            mesh.quad(OUTLINE.x[i], OUTLINE.y[i], outerA, OUTLINE.x(i, pixel), OUTLINE.y(i, pixel), outerA & 0xFFFFFF,
                    OUTLINE.x(i + 1, pixel), OUTLINE.y(i + 1, pixel), outerB & 0xFFFFFF, OUTLINE.x[i + 1], OUTLINE.y[i + 1], outerB);
            ring(i, -line, 0, border, border);
            ring(i, -line - pixel, -line, border & 0xFFFFFF, border);
        }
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
                case EPIC, ANCIENT -> 0.46f;
                case LEGENDARY -> 0.55f;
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
        if (config.has(Effect.GLOW) && kind != Kind.COMMON) glow(0.4f, 7);

        int frame = argb(0x050405, panel(255));
        mesh.rect(left, top - 1, right, top + 1, frame);
        mesh.rect(left, bottom - 1, right, bottom + 1, frame);
        mesh.rect(left - 1, top, left, bottom, frame);
        mesh.rect(right, top, right + 1, bottom, frame);
        mesh.rect(left, top + 1, left + 1, bottom - 1, frame);
        mesh.rect(right - 1, top + 1, right, bottom - 1, frame);
        mesh.vertical(left + 1, top + 1, right - 1, bottom - 1, argb(0x1D191C, panel(255)), argb(0x0E0C0E, panel(255)));

        torchlight();
        lights(1);
        embers();

        int bright = argb(color, 255);
        int dark = argb(mix(0x050405, color, 0.4f), 255);
        mesh.rect(left + 1, top, right - 1, top + 1, bright);
        mesh.rect(left + 1, bottom - 1, right - 1, bottom, dark);
        mesh.vertical(left, top + 1, left + 1, bottom - 1, bright, dark);
        mesh.vertical(right - 1, top + 1, right, bottom - 1, bright, dark);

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
        if (!config.has(Effect.SPARKLES) || kind.sparkles == 0) return;
        boolean plain = kind == Kind.COMMON;
        int base = switch (kind) {
            case COMMON, UNCOMMON -> 0;
            case RARE -> 5;
            case EPIC -> 9;
            case ANCIENT -> 12;
            case LEGENDARY -> 15;
            case CURSED -> 10;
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

    /** The flat, bevelled grey of the Bedrock Edition's menus, with the rank as a stripe along the top. */
    private void bedrock() {
        boolean plain = kind == Kind.COMMON;
        OUTLINE.set(left, top, right, bottom, 1);
        if (config.has(Effect.GLOW) && !plain) glow(0.25f, 6);

        int edge = argb(0x0B0B0C, panel(255));
        mesh.rect(left, top - 1, right, top, edge);
        mesh.rect(left, bottom, right, bottom + 1, edge);
        mesh.rect(left - 1, top, left, bottom, edge);
        mesh.rect(right, top, right + 1, bottom, edge);
        mesh.rect(left, top, right, bottom, argb(0x313233, panel(248)));
        lights(1);

        // Lit from above and standing on a thick lip, as their buttons do.
        mesh.rect(left, top, right, top + 1, argb(mix(color, 0xFFFFFF, 0.4f), panel(255)));
        mesh.rect(left, top + 1, right, top + 2, argb(color, panel(255)));
        mesh.rect(left, top + 2, right, top + 3, argb(mix(color, 0x000000, 0.35f), panel(255)));
        mesh.rect(left, top + 3, left + 1, bottom - 2, argb(0x5A5B5C, panel(255)));
        mesh.rect(right - 1, top + 3, right, bottom - 2, argb(0x48494A, panel(255)));
        mesh.rect(left, bottom - 2, right, bottom, argb(0x1E1E1F, panel(255)));
        if (plain) return;
        // A card made of something in particular already has that to show, so its middle is left to it.
        if (element == Element.NONE || !config.has(Effect.WAVES)) bedrockLife();
        bedrockEdges();
    }

    /** The rank's color carried round the frame: a thin line and a stud on each corner. */
    private void bedrockEdges() {
        int line = argb(mix(color, 0x000000, 0.3f), panel(255));
        mesh.rect(left, top + 3, left + 1, bottom - 2, line);
        mesh.rect(right - 1, top + 3, right, bottom - 2, line);
        mesh.rect(left, bottom - 2, right, bottom - 1, line);

        for (int corner = 0; corner < 4; corner++) {
            float x = corner % 2 == 0 ? left - 2 : right - 3, y = corner < 2 ? top - 2 : bottom - 3;
            mesh.rect(x, y, x + 5, y + 5, argb(0x0B0B0C, panel(255)));
            mesh.rect(x + 1, y + 1, x + 4, y + 4, argb(color, panel(255)));
            mesh.rect(x + 1, y + 1, x + 3, y + 2, argb(mix(color, 0xFFFFFF, 0.6f), panel(255)));
            mesh.rect(x + 1, y + 3, x + 4, y + 4, argb(mix(color, 0x000000, 0.35f), panel(255)));
        }
    }

    /** The stripe's light falling into the panel, a glint that runs along it, and square motes rising from the foot. */
    private void bedrockLife() {
        float time = config.animation ? now % 6283185 / 1000f : 0;
        float wide = right - left, tall = bottom - top;
        if (config.has(Effect.GLOW)) {
            float pulse = 0.85f + 0.15f * Mth.sin(time * 2);
            mesh.vertical(left + 1, top + 3, right - 1, top + Math.min(22, tall - 3), argb(color, (int) (80 * pulse)), argb(color, 0));
        }
        if (config.has(Effect.SPARKLES) && kind.sparkles > 0) {
            float climb = Math.min(34, tall - 8);
            for (int i = 0; i < Math.min(14, 4 + kind.sparkles); i++) {
                float way = Mth.frac(noise(i, 61) + time * (0.18f + noise(i, 62) * 0.22f));
                int size = noise(i, 63) < 0.3f ? 2 : 1;
                int x = (int) (left + 3 + Mth.frac(i * 0.618f + noise(i, 64) * 0.2f) * (wide - 8));
                int y = (int) (bottom - 3 - size - way * climb);
                float fade = Math.min(1, way * 6) * (1 - way);
                mesh.rect(x, y, x + size, y + size, argb(mix(color, 0xFFFFFF, noise(i, 65) * 0.5f), (int) (235 * fade)));
            }
        }
        if (!config.animation) return;
        float run = now % 2800 / 900f;
        if (run >= 1) return;
        float at = left - 14 + run * (wide + 28);
        float from = Math.max(left, at - 14), middle = Mth.clamp(at, left, right), to = Math.min(right, at + 14);
        if (middle > from) mesh.horizontal(from, top, middle, top + 3, argb(0xFFFFFF, 0), argb(0xFFFFFF, 220));
        if (to > middle) mesh.horizontal(middle, top, to, top + 3, argb(0xFFFFFF, 220), argb(0xFFFFFF, 0));
    }

    /** A square pressed into the panel, the shape of every slot and bar in this theme. */
    private static void inset(Mesh mesh, int x, int y, int width, int height, int frame) {
        mesh.rect(x, y, x + width, y + height, argb(frame, 255));
        mesh.rect(x + 1, y + 1, x + width - 1, y + height - 1, argb(0x1E1E1F, 255));
        mesh.rect(x + 1, y + height - 1, x + width - 1, y + height, argb(mix(frame, 0xFFFFFF, 0.35f), 255));
    }

    private static void block(Mesh mesh, int x, int y, int width, int height, int end, int fill) {
        inset(mesh, x, y, width, height, 0x0B0B0C);
        if (end <= x + 1) return;
        mesh.rect(x + 1, y + 1, end, y + height - 1, argb(fill, 255));
        mesh.rect(x + 1, y + 1, end, y + 2, argb(mix(fill, 0xFFFFFF, 0.45f), 255));
        mesh.rect(x + 1, y + height - 2, end, y + height - 1, argb(mix(fill, 0x000000, 0.3f), 255));
    }

    /** Little stars that come and go around the item. */
    private void twinkles() {
        if (!config.has(Effect.SPARKLES) || kind.rays == 0) return;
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
            if (config.theme == Theme.ASTRA) {
                Glow.star(mesh, x + 0.5f, y + 0.5f, 1.5f + 2.5f * fade, mix(color, 0xFFFFFF, 0.6f), (int) (255 * fade));
                continue;
            }
            int arm = argb(mix(color, 0xFFFFFF, 0.45f), (int) (150 * fade));
            if (fade > 0.55f) {
                mesh.rect(x - 1, y, x + 2, y + 1, arm);
                mesh.rect(x, y - 1, x + 1, y + 2, arm);
            }
            mesh.rect(x, y, x + 1, y + 1, argb(mix(color, 0xFFFFFF, 0.85f), (int) (255 * fade)));
        }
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
        lights(1);
        frame(argb(edge, panel(255)), argb(mix(0, edge, 0.643f), panel(255)));
    }

    // Sigil's art, drawn pixel by pixel. The sprig takes a plus's place on plants.
    private static final String[] PLUS = {"..#..", "..#..", "#####", "..#..", "..#.."};
    private static final String[] SPRIG = {"##...", ".##..", "...##", "....#", "....."};
    private static final String[] STEM = {"..#..", "..#..", "..#..", "..#..", "..#.."};
    private static final String[] VINE = {
            "...#...", "...#...", "...##..", "...#.##", "...####", "...#...", "...#...",
            "...#...", "..##...", "##.#...", "####...", "...#...", "...#...", "...#...",
    };
    private static final String[] FLAKE = {
            "....#....", ".#..#..#.", "..#.#.#..", "...###...", "####.####", "...###...", "..#.#.#..", ".#..#..#.", "....#....",
    };
    private static final String[] TRIANGLE = {"....#....", "...#.#...", "...#.#...", "..#...#..", "..#...#..", ".#.....#.", "#########"};
    private static final String[] FLOWER = {".#.", "#.#", ".#."};

    /** Sigil's second color: the rank's, turned round the wheel and deepened, for the inner frame and the shadows. */
    private static int under(int color) {
        return mix((color << 8 & 0xFFFF00) | (color >> 16 & 0xFF), 0x000000, 0.55f);
    }

    private void sigil(float seconds) {
        mesh.vertical(left, top, right, bottom, argb(mix(0x07080D, color, 0.13f), panel(250)), argb(mix(0x07080D, color, 0.05f), panel(250)));
        pattern(seconds);
        int x = Math.round(left), y = Math.round(top), width = Math.round(right) - x, height = Math.round(bottom) - y;
        border(mesh, x + 1, y + 1, width - 2, height - 2, argb(under(color), 255));
        border(mesh, x, y, width, height, argb(color, 255));
        int count = Math.max(2, width / 36);
        boolean plant = element == Element.NATURE;
        for (int i = 0; i < count; i++) {
            int at = x + Math.round(width * (i + 0.5f) / count) - 2;
            for (int edge : new int[]{y - 1, y + height - 4}) {
                CozyArt.picture(mesh, plant ? SPRIG : PLUS, at + 1, edge + 1, argb(under(color), 255));
                CozyArt.picture(mesh, plant ? SPRIG : PLUS, at, edge, argb(mix(color, 0xFFFFFF, 0.45f + 0.3f * Mth.sin(seconds * 2 + i * 1.7f)), 255));
                if (plant) CozyArt.picture(mesh, STEM, at, edge, argb(0xD8606A, 255));
            }
        }
    }

    private void pattern(float seconds) {
        int x = Math.round(left) + 4, y = Math.round(top) + 5, width = Math.round(right - left) - 8, height = Math.round(bottom - top) - 10;
        if (width < 20 || height < 20) return;
        if (element == Element.NATURE) {
            for (int vine = 0; vine < 3; vine++) {
                int at = x + Math.round(width * (0.4f + vine * 0.22f));
                for (int row = 0; row + VINE.length <= height; row += VINE.length) {
                    CozyArt.picture(mesh, VINE, at + Math.round(Mth.sin(seconds + vine + row * 0.1f)), y + row, argb(mix(0x2E8B34, color, 0.25f), 110 - vine * 15));
                }
            }
            return;
        }
        var art = element == Element.FROST ? FLAKE : element == Element.FIRE || element == Element.WATER ? PLUS : TRIANGLE;
        int tint = element == Element.FIRE ? 0xFF8A3C : element == Element.WATER ? 0x5AA8FF : mix(color, 0xFFFFFF, 0.2f);
        for (int i = 0; i < 6; i++) {
            float way = Mth.frac(i * 0.381f + seconds * (element == Element.FROST || element == Element.WATER ? 0.03f : -0.025f) * (1 + i % 3 * 0.3f));
            int alpha = (int) (60 * Math.min(1, Math.min(way, 1 - way) * 6));
            if (alpha < 8) continue;
            CozyArt.picture(mesh, art, x + Math.round((width - 9) * Mth.frac(i * 0.618f + 0.3f)), y + Math.round((height - 9) * way), argb(tint, alpha));
        }
    }

    private static void cross(Mesh mesh, float x, float y, int arm, int color) {
        mesh.rect(x - arm, y, x + arm + 1, y + 1, color);
        mesh.rect(x, y - arm, x + 1, y, color);
        mesh.rect(x, y + 1, x + 1, y + arm + 1, color);
    }

    /** The item sits in a dark diamond, with something of its own moving round it. */
    private static void sigil(GuiGraphicsExtractor graphics, int x, int y, int color, float alpha) {
        var mesh = new Mesh(graphics.pose(), new ScreenRectangle(x - 7, y - 7, Card.BADGE + 14, Card.BADGE + 14), alpha);
        float seconds = Config.get().animation ? Tooltips.now() % 6283185 / 1000f : 0;
        int cx = x + 12, cy = y + 12;
        var about = Element.of(Tooltips.stack());
        var kind = Kind.of(Tooltips.stack());
        for (int row = -12; row <= 12; row++) {
            mesh.rect(cx - (12 - Math.abs(row)), cy + row, cx + (12 - Math.abs(row)) + 1, cy + row + 1, argb(mix(0x05060A, color, 0.17f), 235));
        }
        if (about == Element.NATURE) {
            // A vine winds round the frame and flowers at its tip, over and over.
            int length = (int) (seconds * 14 % 44);
            for (int i = 0; i < length; i++) {
                float turn = -Mth.HALF_PI + i * 0.09f;
                int px = cx + Math.round(Mth.cos(turn) * (13 + i % 5 / 4)), py = cy + Math.round(Mth.sin(turn) * 13);
                mesh.rect(px, py, px + 1, py + 1, argb(0x49C455, 255));
                if (i % 9 == 5) cross(mesh, px + 1, py - 1, 1, argb(0x6FE06A, 220));
            }
            CozyArt.picture(mesh, FLOWER, cx - 2, cy - 15, argb(0xF07888, 255));
        } else if (kind.rays > 0) {
            // Two rings of dots, turning against each other.
            for (int ring = 0; ring < 2; ring++) {
                for (int i = 0; i < 18 + ring * 6; i++) {
                    float turn = i * Mth.TWO_PI / (18 + ring * 6) + seconds * (ring == 0 ? 0.5f : -0.35f);
                    int px = cx + Math.round(Mth.cos(turn) * (13 + ring * 4)), py = cy + Math.round(Mth.sin(turn) * (13 + ring * 4));
                    mesh.rect(px, py, px + 1, py + 1, argb(color, i % 3 == 0 ? 200 : 90));
                }
            }
        } else {
            // Two triangles turning into a star and out of it.
            for (int triangle = 0; triangle < 2; triangle++) {
                float turn = -Mth.HALF_PI + triangle * Mth.PI + seconds * (triangle == 0 ? 0.6f : -0.6f);
                for (int side = 0; side < 3; side++) {
                    float a = turn + side * Mth.TWO_PI / 3, b = turn + (side + 1) * Mth.TWO_PI / 3;
                    for (int i = 0; i < 26; i++) {
                        int px = cx + Math.round(Mth.lerp(i / 26f, Mth.cos(a), Mth.cos(b)) * 16), py = cy + Math.round(Mth.lerp(i / 26f, Mth.sin(a), Mth.sin(b)) * 16);
                        mesh.rect(px, py, px + 1, py + 1, argb(triangle == 0 ? color : under(color) | 0x404040, 110));
                    }
                }
            }
        }
        diamond(mesh, cx, cy, 12, argb(mix(color, 0xFFFFFF, 0.3f), 255));
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static void diamond(Mesh mesh, int x, int y, int radius, int color) {
        for (int d = 0; d < radius; d++) {
            mesh.rect(x + d, y - radius + d, x + d + 1, y - radius + d + 1, color);
            mesh.rect(x + radius - d, y + d, x + radius - d + 1, y + d + 1, color);
            mesh.rect(x - d, y + radius - d, x - d + 1, y + radius - d + 1, color);
            mesh.rect(x - radius + d, y - d, x - radius + d + 1, y - d + 1, color);
        }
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
    // Smaller ones for the bottom edge, with the line through their third row. No outline: under the card it reads as a stray second border.
    private static final String[] STUD = {".....", "....L", "..CCG", "....D", "....."};
    private static final String[] GEM = {"....L", "...CL", "CCCCG", "...DD", "....D"};

    private void vanilla() {
        // Which of the drawn ornaments to wear; the two highest rungs share the grandest.
        int tier = switch (kind) {
            case ANCIENT, LEGENDARY -> 4;
            case CURSED -> 5;
            default -> kind.ordinal();
        };
        float origin = top + 4;
        if (head >= 0) top = head > 0 ? origin + head - 4 : origin - 6;
        round = 1;
        halo();

        int dark = mix(0x1B1C24, color, tier == 0 ? 0.03f : 0.09f);
        int upper = argb(dark, panel(252));
        int lower = argb(mix(dark, color, tier == 0 ? 0.02f : 0.14f), panel(252));
        int rim = argb(0x08070B, panel(235));
        mesh.rect(left, top - 1, right, top, rim);
        mesh.rect(left, bottom, right, bottom + 1, rim);
        mesh.rect(left - 1, top, left, bottom, rim);
        mesh.rect(right, top, right + 1, bottom, rim);
        mesh.vertical(left, top, right, bottom, upper, lower);
        lights(1);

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

        float center = (left + right) / 2;
        if (head > 0) medallion(center, (int) origin, rim);
        if (stage && !bare) {
            // The item sits above the card, or stands behind the ornament on its edge.
            focusX = center;
            focusY = head > 0 ? origin + head / 2f : top + 1;
            rays();
            twinkles();
        }
        if (bare || right - left < 40) return;
        if (head <= 0) stamp(CRESTS[tier], center, top - 4);
        stamp(tier < 2 ? STUD : GEM, center, bottom - 4);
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
        glow(0.4f, 7);
    }

    /** The effects that live on the panel, kept inside a frame of the given thickness. */
    private void lights(float frame) {
        float fromLeft = left, fromTop = top, fromRight = right, fromBottom = bottom, fromRound = round;
        left += frame;
        top += frame;
        right -= frame;
        bottom -= frame;
        round = Math.max(0, round - frame);
        rim();
        // With Astra's glow on, shimmer shows as the glow coming alive instead.
        if (config.theme != Theme.ASTRA || !config.has(Effect.GLOW)) shimmer();
        if (stage && config.theme != Theme.BEDROCK && (bare || config.theme != Theme.VANILLA)) {
            rays();
            twinkles();
        }
        left = fromLeft;
        top = fromTop;
        right = fromRight;
        bottom = fromBottom;
        round = fromRound;
    }

    /** The card's color for wide washes of light, richer so that pale colors don't turn to milk. */
    private int rich() {
        return mix(color, deepen(color), 0.7f);
    }

    /** Light in the card's color that lies along the inside of its frame, deeper in some places than in others. */
    private void rim() {
        boolean plain = kind == Kind.COMMON;
        // Astra bends it around its corners by itself.
        if (!config.has(Effect.GLOW) || config.theme == Theme.ASTRA || plain || config.theme == Theme.BEDROCK) return;
        float strength = (plain ? 85 : 175) * Math.min(config.amount, 1.4f);
        float depth = Math.min(13, Math.min(right - left, bottom - top) * 0.2f);
        for (int side = 0; side < 4; side++) {
            int steps = Math.max(4, (int) ((side % 2 == 0 ? right - left : bottom - top) / 7));
            for (int i = 0; i < steps; i++) {
                for (int band = 0; band < RIM.length - 1; band++) {
                    float a = i / (float) steps, b = (i + 1) / (float) steps;
                    float near = band / (float) (RIM.length - 1), far = (band + 1) / (float) (RIM.length - 1);
                    float da = depth * swell(side, a), db = depth * swell(side, b);
                    mesh.quad(rimX(side, a, da * near), rimY(side, a, da * near), rim((side + a) / 4, band, strength),
                            rimX(side, a, da * far), rimY(side, a, da * far), rim((side + a) / 4, band + 1, strength),
                            rimX(side, b, db * far), rimY(side, b, db * far), rim((side + b) / 4, band + 1, strength),
                            rimX(side, b, db * near), rimY(side, b, db * near), rim((side + b) / 4, band, strength));
                }
            }
        }
    }

    /** The same light for a card with round corners, which leave it only as much room as they are round. */
    private void glowRing() {
        float depth = Math.min(round, Math.min(13, Math.min(right - left, bottom - top) * 0.2f));
        for (int i = 0; i < Outline.COUNT; i++) {
            int a = ringLight(i), b = ringLight(i + 1);
            for (int band = 0; band < RIM.length - 1; band++) {
                float from = -depth * band / (RIM.length - 1), to = -depth * (band + 1) / (RIM.length - 1);
                mesh.quad(OUTLINE.x(i, from), OUTLINE.y(i, from), dim(a, RIM[band]), OUTLINE.x(i, to), OUTLINE.y(i, to), dim(a, RIM[band + 1]),
                        OUTLINE.x(i + 1, to), OUTLINE.y(i + 1, to), dim(b, RIM[band + 1]), OUTLINE.x(i + 1, from), OUTLINE.y(i + 1, from), dim(b, RIM[band]));
            }
        }
    }

    private int ringLight(int i) {
        return rim(i / (float) Outline.COUNT, 0, 175 * Math.min(config.amount, 1.4f));
    }

    private static int dim(int color, float share) {
        return argb(color, (int) ((color >>> 24) * share));
    }

    /** One color laid over another, which keeps its own alpha. */
    private static int over(int under, int light) {
        return mix(under, light, (light >>> 24) / 255f) | under & 0xFF000000;
    }

    // How the light along the frame dies away towards the middle.
    private static final float[] RIM = {1, 0.56f, 0.25f, 0.07f, 0};

    private int rim(float around, int band, float strength) {
        float time = now % 6283185 / 1000f;
        float wander = 0.8f + 0.2f * Mth.sin(around * Mth.TWO_PI * 2 - time * 0.9f);
        return argb(rich(), panel((int) (strength * wander * RIM[band])));
    }

    /** The sides meet at the same depth in the corners, and only wander in between. */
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

    /** Soft beams that turn slowly behind the item, over a flash when the card has just appeared. */
    private void rays() {
        if (!config.has(Effect.RAYS) || kind.rays == 0) return;
        float time = now % 6283185 / 1000f;
        float strength = Math.min(config.amount, 1.6f);
        float age = config.animation ? Tooltips.age() : 10000;
        float flash = age < 120 ? 0 : (float) Math.exp(-(age - 120) / 420f) * Math.min(1, (age - 120) / 90f);
        float start = Mth.clamp((age - 60) / 260f, 0, 1);
        int light = mix(color, 0xFFFFFF, 0.12f);
        float core = (13 + 9 * flash) * start;
        int middle = argb(light, (int) Math.min(255, (165 + 90 * flash) * strength));
        for (int i = 0; i < 24; i++) {
            float a = i * Mth.TWO_PI / 24, b = (i + 1) * Mth.TWO_PI / 24;
            float ax = Mth.cos(a), ay = Mth.sin(a), bx = Mth.cos(b), by = Mth.sin(b);
            int half = argb(light, (middle >>> 24) * 2 / 5);
            mesh.triangle(focusX, focusY, middle, focusX + ax * core * 0.5f, focusY + ay * core * 0.5f, half, focusX + bx * core * 0.5f, focusY + by * core * 0.5f, half);
            mesh.quad(focusX + ax * core * 0.5f, focusY + ay * core * 0.5f, half, focusX + ax * core, focusY + ay * core, argb(light, 0),
                    focusX + bx * core, focusY + by * core, argb(light, 0), focusX + bx * core * 0.5f, focusY + by * core * 0.5f, half);
        }
        int beams = kind.rays + (stars == 3 ? 4 : 0);
        for (int i = 0; i < beams; i++) {
            float angle = time * 0.22f + i * Mth.TWO_PI / beams + 0.45f * Mth.sin(time * 0.35f + i * 2.4f);
            float shine = 0.55f + 0.45f * Mth.sin(time * (0.6f + noise(i, 2) * 0.5f) + i * 1.9f);
            float dx = Mth.cos(angle);
            float dy = Mth.sin(angle);
            float length = (24 + 14 * shine + 10 * flash) * start;
            // They may slip out past the frame a little, but not fly off the card.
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
                    mesh.quad(x0, y0, near, x1, y1, far, x1 - dy * w1 * side, y1 + dx * w1 * side, argb(light, 0), x0 - dy * w0 * side, y0 + dx * w0 * side, argb(light, 0));
                }
            }
        }
    }

    /** A soft slanted band of light that passes over enchanted items. */
    private void shimmer() {
        if (!config.has(Effect.SHIMMER) || kind == Kind.COMMON || !foil) return;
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

    private int panel(int alpha) {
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
