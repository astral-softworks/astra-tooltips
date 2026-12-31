package dev.astra.tooltips;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A little pixel editor for a buddy of your own, with a card beside it that shows the result. */
public final class BuddyScreen extends Screen {

    // The colors that follow Cozy's own, then the eraser.
    private static final String FOLLOWING = "BLDKPEW.";
    private static final String[] NAMES = {"Fur", "Light fur", "Dark fur", "Outline", "Blush", "Eye (blinks)", "Glint", "Eraser"};
    private static final int[] PRESETS = {
            0xFFFFFF, 0xC9C9D1, 0x8E8E99, 0x55555F, 0x1B1B1F, 0x4A2E22, 0x7A4A2E, 0xB5764A,
            0x8C1C2B, 0xE5484D, 0xF28C28, 0xF7A93B, 0xF7D154, 0xFCEFA1, 0xE8B98F, 0xFFD9C2,
            0x1F5C3A, 0x2F9E58, 0x5DBB63, 0xB4E36B, 0x17807E, 0x3FC1C9, 0xA6E8EA, 0xD9F6F2,
            0x23357A, 0x4C8DF5, 0x8FC2FF, 0x5B3A9E, 0x9B6BDF, 0xD3B6F5, 0xE4579B, 0xFFB3CF};
    private static final int SWATCH = 11;
    private static final int PANEL = SWATCH * 8;
    private static final int SHADES = 40;
    private static final int HUES = 8;

    private enum Drag { NONE, PAINT, SHADE, HUE }

    private final Screen parent;
    private String[] rows;
    private char brush = 'B';
    // A color of one's own choosing, used instead of the brush's letter when not negative.
    private int mixed = -1;
    private float hue = 0.95f;
    private float saturation = 0.6f;
    private float value = 0.95f;
    private Drag drag = Drag.NONE;
    private int lastColumn;
    private int lastRow;
    private int cell;
    private int left;
    private int top;
    private int panel;

    public BuddyScreen(Screen parent) {
        super(Component.literal("Draw your buddy"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        var config = Config.get();
        rows = CozyArt.drawing(config);
        cell = Mth.clamp(Math.min((width - PANEL - 28) / CozyArt.DRAWING_WIDTH, (height - 72) / CozyArt.DRAWING_HEIGHT), 6, 14);
        int grid = CozyArt.DRAWING_WIDTH * cell;
        left = (width - grid - 14 - PANEL) / 2;
        top = 26;
        panel = left + grid + 14;
        var starts = new ArrayList<>(List.of(Cozy.Buddy.values()));
        starts.remove(Cozy.Buddy.CUSTOM);
        int y = height - 26;
        addRenderableWidget(CycleButton.<Cozy.Buddy>builder(v -> Component.literal(v == Cozy.Buddy.NONE ? "Blank" : v.title), Cozy.Buddy.CAT)
                .withValues(starts)
                .create(width / 2 - 155, y, 150, 20, Component.literal("Start over from"), (button, v) -> save(CozyArt.template(v).toArray(String[]::new))));
        addRenderableWidget(Button.builder(Component.literal("Done"), v -> onClose()).bounds(width / 2 + 5, y, 150, 20).build());
    }

    @Override
    public void onClose() {
        Config.get().save();
        minecraft.setScreen(parent);
    }

    private void save(String[] drawing) {
        rows = drawing;
        var config = Config.get();
        config.cozyDrawing = new ArrayList<>(List.of(drawing));
        config.cozyBuddy = Cozy.Buddy.CUSTOM;
    }

    private int followingTop() {
        return top + 44;
    }

    private int presetsTop() {
        return followingTop() + SWATCH + 4;
    }

    private int shadesTop() {
        return presetsTop() + SWATCH * 4 + 4;
    }

    private int huesTop() {
        return shadesTop() + SHADES + 3;
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && y >= top && x < left + width && y < top + height;
    }

    /** The column and row under the pointer, or null off the grid. */
    private int[] pixel(double x, double y) {
        if (!inside(x, y, left, top, CozyArt.DRAWING_WIDTH * cell, CozyArt.DRAWING_HEIGHT * cell)) return null;
        return new int[]{((int) x - left) / cell, ((int) y - top) / cell};
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double x = event.x(), y = event.y();
        drag = Drag.NONE;
        if (inside(x, y, panel, followingTop(), PANEL, SWATCH)) {
            brush = FOLLOWING.charAt(((int) x - panel) / SWATCH);
            mixed = -1;
            return true;
        }
        if (inside(x, y, panel, presetsTop(), PANEL, SWATCH * 4)) {
            choose(PRESETS[((int) y - presetsTop()) / SWATCH * 8 + ((int) x - panel) / SWATCH]);
            return true;
        }
        if (inside(x, y, panel, shadesTop(), PANEL, SHADES)) drag = Drag.SHADE;
        else if (inside(x, y, panel, huesTop(), PANEL, HUES)) drag = Drag.HUE;
        else if (pixel(x, y) != null) drag = Drag.PAINT;
        else return super.mouseClicked(event, doubled);
        var at = pixel(x, y);
        if (at != null) {
            lastColumn = at[0];
            lastRow = at[1];
        }
        drag(event);
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (drag == Drag.NONE) return super.mouseDragged(event, dx, dy);
        drag(event);
        return true;
    }

    private void drag(MouseButtonEvent event) {
        if (drag == Drag.PAINT) {
            var at = pixel(event.x(), event.y());
            if (at == null) return;
            // A quick stroke skips pixels between two reports of the mouse, so the line is filled in.
            int steps = Math.max(1, Math.max(Math.abs(at[0] - lastColumn), Math.abs(at[1] - lastRow)));
            for (int i = 0; i <= steps; i++) {
                paint(Math.round(Mth.lerp(i / (float) steps, lastColumn, at[0])), Math.round(Mth.lerp(i / (float) steps, lastRow, at[1])), event.button() == 1);
            }
            lastColumn = at[0];
            lastRow = at[1];
            return;
        }
        float across = Mth.clamp((float) (event.x() - panel) / (PANEL - 1), 0, 1);
        if (drag == Drag.HUE) hue = across;
        else {
            saturation = across;
            value = 1 - Mth.clamp((float) (event.y() - shadesTop()) / (SHADES - 1), 0, 1);
        }
        mixed = Mth.hsvToRgb(Math.min(hue, 0.999f), saturation, value) & 0xFFFFFF;
    }

    /** Takes a ready color, and shows where it sits among all the others. */
    private void choose(int color) {
        mixed = color;
        float r = (color >> 16 & 0xFF) / 255f, g = (color >> 8 & 0xFF) / 255f, b = (color & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b)), spread = max - Math.min(r, Math.min(g, b));
        value = max;
        saturation = max == 0 ? 0 : spread / max;
        if (spread == 0) return;
        float sixth = max == r ? (g - b) / spread : max == g ? (b - r) / spread + 2 : (r - g) / spread + 4;
        hue = (sixth / 6 + 1) % 1;
    }

    /** The right button always erases. */
    private void paint(int column, int row, boolean erase) {
        var config = Config.get();
        char letter = erase ? '.' : mixed >= 0 ? CozyArt.letter(config, rows, mixed) : brush;
        var pixels = rows[row].toCharArray();
        pixels[column] = letter;
        var drawing = rows.clone();
        drawing[row] = new String(pixels);
        save(drawing);
    }

    private static void frame(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y + 1, x + 1, y + height - 1, color);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    /** A white ring inside a black one, which shows on any color. */
    private static void ring(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        frame(graphics, x - 1, y - 1, width + 2, height + 2, 0xFF000000);
        frame(graphics, x, y, width, height, 0xFFFFFFFF);
    }

    private void swatch(GuiGraphicsExtractor graphics, int x, int y, int color) {
        graphics.fill(x, y, x + SWATCH, y + SWATCH, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + SWATCH - 1, y + SWATCH - 1, 0xFF000000 | color);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        var config = Config.get();
        graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);
        int wide = CozyArt.DRAWING_WIDTH * cell, tall = CozyArt.DRAWING_HEIGHT * cell;
        // What shows between the cells is the grid.
        graphics.fill(left - 1, top - 1, left + wide + 1, top + tall + 1, 0xFF82828E);
        for (int row = 0; row < CozyArt.DRAWING_HEIGHT; row++) {
            for (int column = 0; column < CozyArt.DRAWING_WIDTH; column++) {
                int x = left + column * cell, y = top + row * cell;
                int color = CozyArt.color(config, rows[row].charAt(column));
                graphics.fill(x, y, x + cell - 1, y + cell - 1, color >= 0 ? 0xFF000000 | color : (row + column) % 2 == 0 ? 0xFF34343C : 0xFF2A2A31);
            }
        }
        // The last two rows hang over the card's edge.
        int rim = top + (CozyArt.DRAWING_HEIGHT - 2) * cell - 1;
        graphics.fill(left - 5, rim, left + wide + 5, rim + 1, 0xFFFFD54A);

        var over = drag == Drag.NONE || drag == Drag.PAINT ? pixel(mouseX, mouseY) : null;
        if (over != null) {
            int x = left + over[0] * cell, y = top + over[1] * cell;
            int color = mixed >= 0 ? mixed : CozyArt.color(config, brush);
            if (color >= 0) graphics.fill(x, y, x + cell - 1, y + cell - 1, 0xFF000000 | color);
            ring(graphics, x - 1, y - 1, cell + 1, cell + 1);
        }

        for (int i = 0; i < FOLLOWING.length(); i++) {
            int x = panel + i * SWATCH, y = followingTop();
            char letter = FOLLOWING.charAt(i);
            int color = CozyArt.color(config, letter);
            swatch(graphics, x, y, color >= 0 ? color : 0x3A3A40);
            if (letter == '.') graphics.text(font, "x", x + 3, y + 1, 0xFFFFFFFF);
            if (letter == 'E') graphics.text(font, "o", x + 3, y + 1, 0xFFFFFFFF);
        }
        for (int i = 0; i < PRESETS.length; i++) swatch(graphics, panel + i % 8 * SWATCH, presetsTop() + i / 8 * SWATCH, PRESETS[i]);
        for (int x = 0; x < PANEL; x++) {
            float across = x / (PANEL - 1f);
            graphics.fillGradient(panel + x, shadesTop(), panel + x + 1, shadesTop() + SHADES,
                    0xFF000000 | Mth.hsvToRgb(Math.min(hue, 0.999f), across, 1), 0xFF000000);
            graphics.fill(panel + x, huesTop(), panel + x + 1, huesTop() + HUES, 0xFF000000 | Mth.hsvToRgb(Math.min(across, 0.999f), 0.85f, 1));
        }
        ring(graphics, panel + Math.round(saturation * (PANEL - 1)) - 2, shadesTop() + Math.round((1 - value) * (SHADES - 1)) - 2, 5, 5);
        ring(graphics, panel + Math.round(hue * (PANEL - 1)) - 1, huesTop(), 3, HUES);

        // Which color is in hand.
        if (mixed < 0) ring(graphics, panel + FOLLOWING.indexOf(brush) * SWATCH, followingTop(), SWATCH, SWATCH);
        else for (int i = 0; i < PRESETS.length; i++) {
            if (PRESETS[i] == mixed) ring(graphics, panel + i % 8 * SWATCH, presetsTop() + i / 8 * SWATCH, SWATCH, SWATCH);
        }
        if (inside(mouseX, mouseY, panel, followingTop(), PANEL, SWATCH)) {
            frame(graphics, panel + (mouseX - panel) / SWATCH * SWATCH, followingTop(), SWATCH, SWATCH, 0xFFFFFFFF);
        } else if (inside(mouseX, mouseY, panel, presetsTop(), PANEL, SWATCH * 4)) {
            frame(graphics, panel + (mouseX - panel) / SWATCH * SWATCH, presetsTop() + (mouseY - presetsTop()) / SWATCH * SWATCH, SWATCH, SWATCH, 0xFFFFFFFF);
        }

        var name = mixed >= 0 ? String.format(Locale.ROOT, "Color #%06X", mixed) : NAMES[FOLLOWING.indexOf(brush)];
        if (inside(mouseX, mouseY, panel, followingTop(), PANEL, SWATCH)) name = NAMES[(mouseX - panel) / SWATCH];
        graphics.text(font, name, left, top + tall + 6, 0xFFFFFFFF);

        Reactions.forget();
        Painter.draw(graphics, Kind.COMMON, false, config.color(Kind.COMMON), panel + 6, top + 16, PANEL - 12, 20, 10, 10, 1, Util.getMillis());
        graphics.centeredText(font, "Your buddy", panel + PANEL / 2, top + 22, 0xFF000000 | config.color(Cozy.Part.TITLE));
    }
}
