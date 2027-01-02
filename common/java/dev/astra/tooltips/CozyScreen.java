package dev.astra.tooltips;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class CozyScreen extends TabbedScreen {

    private static final int ROW = 18;
    private CycleButton<Optional<Cozy.Palette>> palette;

    public CozyScreen(Screen parent) {
        super(Component.literal("Cozy theme"), parent);
    }

    @Override
    protected List<Page> createPages() {
        return List.of(createStylePage(), createColorsPage());
    }

    private Page createStylePage() {
        var config = Config.get();
        var page = new Page("Cozy");
        var tooltip = createTooltip("A ready-made set for all of Cozy's colors.");
        palette = CycleButton.<Optional<Cozy.Palette>>builder(v -> Component.literal(v.map(p -> p.title).orElse("Custom")),
                Optional.ofNullable(Cozy.Palette.of(config)))
                .withValues(Arrays.stream(Cozy.Palette.values()).map(Optional::of).toList())
                .withTooltip(v -> tooltip)
                .create(0, 0, column, ROW, Component.literal("Palette"), (button, v) -> v.ifPresent(p -> {
                    config.cozyColors = p.colors();
                    rebuildWidgets();
                }));
        page.add(palette);
        var buddy = createCycleButton("Buddy", config.cozyBuddy, List.of(Cozy.Buddy.values()), v -> v.title,
                "A small animal on the card's top edge.", v -> config.cozyBuddy = v);
        buddy.setHeight(ROW);
        buddy.setWidth(column - 44);
        var pair = LinearLayout.horizontal().spacing(4);
        pair.addChild(buddy);
        pair.addChild(Button.builder(Component.literal("Draw"), v -> minecraft.setScreen(new BuddyScreen(this)))
                .tooltip(createTooltip("Draw your own buddy, pixel by pixel."))
                .bounds(0, 0, 40, ROW).build());
        page.add(pair);
        addRow(page, createCycleButton("Floaties", config.cozyFloaties, List.of(Cozy.Bits.values()), v -> v.title,
                "Small shapes drifting up inside the card; Effect strength sets how many.", v -> config.cozyFloaties = v));
        addToggle(page, "Round corners", config.cozyRound, null, v -> config.cozyRound = v);
        addToggle(page, "Stitches", config.cozyStitched, "A sewn seam inside the frame.", v -> config.cozyStitched = v);
        addToggle(page, "Shine", config.cozyShine, "A soft band of light that crosses the card.", v -> config.cozyShine = v);
        addToggle(page, "Rarity ring", config.cozyRing, "A ring in the rarity color around items above common.", v -> config.cozyRing = v);
        addToggle(page, "Shadow", config.cozyShadow, null, v -> config.cozyShadow = v);
        addToggle(page, "Corner heart", config.cozyHeart, "A heart in the rarity color on the top left corner.", v -> config.cozyHeart = v);
        return page;
    }

    private Page createColorsPage() {
        var config = Config.get();
        var page = new Page("Colors");
        for (var part : Cozy.Part.values()) {
            page.add(createColorRow(part.title, ROW, () -> config.color(part), v -> {
                config.cozyColors.put(part.id(), v);
                palette.setValue(Optional.ofNullable(Cozy.Palette.of(config)));
            }));
        }
        return page;
    }

    private void addToggle(Page page, String name, boolean value, String tip, Consumer<Boolean> change) {
        addRow(page, createToggle(name, value, tip, change));
    }

    private void addRow(Page page, CycleButton<?> button) {
        button.setHeight(ROW);
        page.add(button);
    }
}
