package dev.astra.tooltips;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.util.Optional;
import java.util.function.Consumer;

/** The Cozy theme's own settings, with a card that changes as you type. */
public final class CozyScreen extends Screen {

    private static final int ROW = 21;
    private static final int TOP = 26;
    private final Screen parent;
    private int start;

    public CozyScreen(Screen parent) {
        super(Component.literal("Cozy theme"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        var config = Config.get();
        start = Math.max(4, width / 2 - 204);
        var palette = Cozy.Palette.of(config);
        addRenderableWidget(CycleButton.<Optional<Cozy.Palette>>builder(v -> Component.literal(v.map(p -> p.title).orElse("Custom")), Optional.ofNullable(palette))
                .withValues(java.util.Arrays.stream(Cozy.Palette.values()).map(Optional::of).toList())
                .displayOnlyValue()
                .create(start, TOP, 136, 20, Component.literal("Palette"), (button, v) -> v.ifPresent(p -> {
                    config.cozyColors = p.colors();
                    rebuildWidgets();
                })));
        addRenderableWidget(CycleButton.<Cozy.Buddy>builder(v -> Component.literal(v.title), config.cozyBuddy)
                .withValues(Cozy.Buddy.values())
                .create(start, TOP + ROW, 136, 20, Component.literal("Buddy"), (button, v) -> config.cozyBuddy = v));
        addRenderableWidget(CycleButton.<Cozy.Bits>builder(v -> Component.literal(v.title), config.cozyFloaties)
                .withValues(Cozy.Bits.values())
                .create(start, TOP + ROW * 2, 136, 20, Component.literal("Floaties"), (button, v) -> config.cozyFloaties = v));
        addRenderableWidget(CycleButton.onOffBuilder(config.cozyRound)
                .create(start, TOP + ROW * 3, 136, 20, Component.literal("Round corners"), (button, v) -> config.cozyRound = v));
        addRenderableWidget(CycleButton.onOffBuilder(config.cozyStitched)
                .create(start, TOP + ROW * 4, 136, 20, Component.literal("Stitches"), (button, v) -> config.cozyStitched = v));
        toggle(5, "Shine", config.cozyShine, v -> config.cozyShine = v);
        toggle(6, "Rarity ring", config.cozyRing, v -> config.cozyRing = v);
        toggle(7, "Shadow", config.cozyShadow, v -> config.cozyShadow = v);
        toggle(8, "Corner heart", config.cozyHeart, v -> config.cozyHeart = v);
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, v -> onClose()).bounds(start, TOP + ROW * 9, 136, 20).build());

        for (var part : Cozy.Part.values()) {
            var box = new EditBox(font, start + 208, TOP + ROW * part.ordinal(), 54, 20, Component.literal(part.title));
            box.setMaxLength(7);
            box.setValue(String.format("%06X", config.color(part)));
            box.setResponder(v -> {
                if (v.matches("#?[0-9a-fA-F]{6}")) config.cozyColors.put(part.id(), v.replace("#", "").toUpperCase(java.util.Locale.ROOT));
            });
            addRenderableWidget(box);
        }
    }

    private void toggle(int row, String name, boolean value, Consumer<Boolean> change) {
        addRenderableWidget(CycleButton.onOffBuilder(value)
                .create(start, TOP + ROW * row, 136, 20, Component.literal(name), (button, v) -> change.accept(v)));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        var config = Config.get();
        graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);
        for (var part : Cozy.Part.values()) graphics.text(font, part.title, start + 144, TOP + ROW * part.ordinal() + 6, 0xFFFFFFFF);

        int x = start + 279;
        int y = TOP + 22;
        int color = config.color(Kind.RARE);
        Painter.draw(graphics, Kind.RARE, false, color, x, y, 112, 50, 12, 12, 1f, Util.getMillis());
        Painter.slot(graphics, x, y, color, 1f);
        graphics.text(font, "♥", x + 9, y + 8, 0xFF000000 | config.color(Cozy.Part.BITS));
        graphics.text(font, "Warm Cookie", x + 31, y + 3, 0xFF000000 | config.color(Cozy.Part.TITLE));
        graphics.text(font, "Rare", x + 31, y + 13, 0xFF000000 | color);
        graphics.fill(x, y + 30, x + 112, y + 31, 0xFF000000 | config.color(Cozy.Part.STITCHES));
        graphics.text(font, "Still warm.", x, y + 38, 0xFFAAAAAA);
    }

    @Override
    public void onClose() {
        Config.get().save();
        minecraft.setScreen(parent);
    }
}
