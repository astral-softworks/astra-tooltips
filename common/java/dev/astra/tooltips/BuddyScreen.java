package dev.astra.tooltips;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/** A little pixel editor for a buddy of your own, with a card beside it that shows the result. */
public final class BuddyScreen extends Screen {

    // The palette's own letters first, then plain paints, then the eraser.
    private static final String BRUSHES = "BLDKPEW" + CozyArt.PAINTS + ".";
    private static final String[] NAMES = {"Fur", "Light fur", "Dark fur", "Outline", "Blush", "Eye (blinks)", "Glint",
            "Red", "Orange", "Yellow", "Green", "Blue", "Purple", "White", "Black", "Eraser"};
    private static final int SWATCH = 14;

    private final Screen parent;
    private String[] rows;
    private char brush = 'B';
    private int cell;
    private int left;
    private int top;
    private int swatches;
    private int card;

    public BuddyScreen(Screen parent) {
        super(Component.literal("Draw your buddy"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        var config = Config.get();
        rows = CozyArt.drawing(config);
        cell = Math.max(6, Math.min(12, Math.min((width - 180) / CozyArt.DRAWING_WIDTH, (height - 80) / CozyArt.DRAWING_HEIGHT)));
        int grid = CozyArt.DRAWING_WIDTH * cell;
        left = (width - grid - 10 - SWATCH * 2 - 2 - 16 - 110) / 2;
        top = 30;
        swatches = left + grid + 10;
        card = swatches + SWATCH * 2 + 2 + 16;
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

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int column = ((int) event.x() - swatches) / SWATCH, row = ((int) event.y() - top) / SWATCH;
        int index = row * 2 + column;
        if (event.x() >= swatches && column < 2 && event.y() >= top && index < BRUSHES.length()) {
            brush = BRUSHES.charAt(index);
            return true;
        }
        return paint(event) || super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return paint(event) || super.mouseDragged(event, dx, dy);
    }

    /** The right button always erases. */
    private boolean paint(MouseButtonEvent event) {
        if (event.x() < left || event.y() < top) return false;
        int column = ((int) event.x() - left) / cell, row = ((int) event.y() - top) / cell;
        if (column >= CozyArt.DRAWING_WIDTH || row >= CozyArt.DRAWING_HEIGHT) return false;
        var pixels = rows[row].toCharArray();
        pixels[column] = event.button() == 1 ? '.' : brush;
        var drawing = rows.clone();
        drawing[row] = new String(pixels);
        save(drawing);
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        var config = Config.get();
        graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);
        for (int row = 0; row < CozyArt.DRAWING_HEIGHT; row++) {
            for (int column = 0; column < CozyArt.DRAWING_WIDTH; column++) {
                int x = left + column * cell, y = top + row * cell;
                int color = CozyArt.color(config, rows[row].charAt(column));
                graphics.fill(x, y, x + cell, y + cell, color >= 0 ? 0xFF000000 | color : (row + column) % 2 == 0 ? 0x50000000 : 0x38000000);
            }
        }
        // The last two rows hang over the card's edge.
        int rim = top + (CozyArt.DRAWING_HEIGHT - 2) * cell;
        graphics.fill(left - 4, rim, left + CozyArt.DRAWING_WIDTH * cell + 4, rim + 1, 0xC0FFFFFF);
        for (int i = 0; i < BRUSHES.length(); i++) {
            int x = swatches + i % 2 * SWATCH, y = top + i / 2 * SWATCH;
            char letter = BRUSHES.charAt(i);
            graphics.fill(x, y, x + SWATCH - 1, y + SWATCH - 1, letter == brush ? 0xFFFFFFFF : 0xFF000000);
            int color = CozyArt.color(config, letter);
            graphics.fill(x + 2, y + 2, x + SWATCH - 3, y + SWATCH - 3, 0xFF000000 | (color >= 0 ? color : 0x3A3A40));
            if (letter == '.') graphics.text(font, "x", x + 4, y + 2, 0xFFFFFFFF);
            if (letter == 'E') graphics.text(font, "o", x + 4, y + 2, 0xFFFFFFFF);
        }
        var name = NAMES[BRUSHES.indexOf(brush)];
        graphics.text(font, name, left, top + CozyArt.DRAWING_HEIGHT * cell + 6, 0xFFFFFFFF);
        Reactions.forget();
        Painter.draw(graphics, Kind.COMMON, false, config.color(Kind.COMMON), card + 7, top + 40, 96, 26, 10, 10, 1, Util.getMillis());
        graphics.text(font, "Your buddy", card + 7, top + 49, 0xFF000000 | config.color(Cozy.Part.TITLE));
    }
}
