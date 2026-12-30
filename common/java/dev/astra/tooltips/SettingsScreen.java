package dev.astra.tooltips;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.util.function.Consumer;

public final class SettingsScreen extends Screen {

    private static final int ROW = 21;
    private final Screen parent;
    private int start;

    public SettingsScreen(Screen parent) {
        super(Component.literal("Astra Tooltips"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        var config = Config.get();
        start = Math.max(4, width / 2 - 204);
        int y = 26;
        addRenderableWidget(CycleButton.<Theme>builder(v -> Component.literal(v.title), config.theme)
                .withValues(Theme.values())
                .create(start, y, 126, 20, Component.literal("Theme"), (button, v) -> {
                    config.theme = v;
                    rebuildWidgets();
                }));
        addRenderableWidget(CycleButton.onOffBuilder(config.enabled)
                .create(width - 134, 2, 130, 20, Component.literal("Custom tooltips"), (button, v) -> config.enabled = v));
        addRenderableWidget(CycleButton.onOffBuilder(config.enchantEffects)
                .create(4, 2, 130, 20, Component.literal("Enchant effects"), (button, v) -> config.enchantEffects = v));
        toggle(1, "Animation", config.animation, v -> config.animation = v);
        effect(2, "Glow", Effect.GLOW);
        effect(3, "Sparkles", Effect.SPARKLES);
        effect(4, "Light rays", Effect.RAYS);
        effect(5, "Shimmer", Effect.SHIMMER);
        // What only one theme has sits apart from the switches they all share.
        if (config.theme == Theme.COZY) {
            addRenderableWidget(Button.builder(Component.literal("Customize cozy..."), v -> minecraft.setScreen(new CozyScreen(this)))
                    .bounds(start + 272, y + ROW * 7, 126, 20).build());
        } else if (config.theme == Theme.ASTRA) {
            addRenderableWidget(CycleButton.onOffBuilder(config.wavy)
                    .create(start + 272, y + ROW * 7, 126, 20, Component.literal("Wavy line"), (button, v) -> config.wavy = v));
        }
        addRenderableWidget(new Slider(start, y + ROW * 6, "Opacity", config.opacity, 0.2f, 1f, v -> config.opacity = v));
        addRenderableWidget(new Slider(start, y + ROW * 7, "Effects", config.amount, 0f, 2f, v -> config.amount = v));

        // Enhanced Vanilla has no icon beside the name, but can carry the item above the card.
        if (config.theme == Theme.VANILLA) toggle(8, "Item on top", config.vanillaItem, v -> config.vanillaItem = v);
        else toggle(8, "Item icon", config.icon, v -> config.icon = v);
        addRenderableWidget(CycleButton.<String>builder(Component::literal, !config.preview ? "Off" : config.flat ? "2D" : config.separate ? "3D split" : "3D")
                .withValues("3D", "3D split", "2D", "Off")
                .create(start + 136, y + ROW * 6, 110, 20, Component.literal("Preview"), (button, v) -> {
                    config.preview = !v.equals("Off");
                    config.flat = v.equals("2D");
                    config.separate = v.equals("3D split");
                }));
        addRenderableWidget(CycleButton.onOffBuilder(config.popup)
                .create(start + 136, y + ROW * 7, 110, 20, Component.literal("Pop animation"), (button, v) -> config.popup = v));

        addRenderableWidget(CycleButton.onOffBuilder(config.statIcons)
                .create(start + 272, y + ROW * 8, 126, 20, Component.literal("Stat icons"), (button, v) -> config.statIcons = v));

        addRenderableWidget(new Slider(start, y + ROW * 9, "Max height", config.maxHeight, 0.3f, 1f, v -> config.maxHeight = v));
        addRenderableWidget(CycleButton.<Config.HideRarity>builder(v -> Component.literal(v.title), config.hideRarity)
                .withValues(Config.HideRarity.values())
                .create(start + 136, y + ROW * 9, 126, 20, Component.literal("Hide rarity"), (button, v) -> config.hideRarity = v));
        addRenderableWidget(CycleButton.onOffBuilder(config.hotbar)
                .create(start + 272, y + ROW * 9, 126, 20, Component.literal("Hotbar card"), (button, v) -> config.hotbar = v));

        for (var kind : Kind.values()) {
            var box = new EditBox(font, start + 192, y + ROW * kind.ordinal(), 54, 20, Component.literal(kind.id()));
            box.setMaxLength(7);
            box.setValue(String.format("%06X", config.color(kind)));
            box.setResponder(v -> {
                if (!v.matches("#?[0-9a-fA-F]{6}")) return;
                if (Integer.parseInt(v.replace("#", ""), 16) == config.theme.color(kind)) config.colors.remove(config.key(kind));
                else config.colors.put(config.key(kind), v);
            });
            addRenderableWidget(box);
        }
        addRenderableWidget(Button.builder(Component.literal("Reset"), v -> {
            config.colors.clear();
            rebuildWidgets();
        }).bounds(start + 136, y + ROW * 8, 54, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, v -> onClose()).bounds(start + 192, y + ROW * 8, 54, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);
        for (var kind : Kind.values()) {
            int y = 26 + ROW * kind.ordinal();
            graphics.text(font, name(kind), start + 136, y + 6, 0xFFFFFFFF);
            boolean foil = kind == Kind.ENCHANTED;
            Painter.shape(0);
            Painter.bare();
            // Every theme gets the same small card, whatever its padding is, with room for ornaments in between.
            int top = 28 + 25 * kind.ordinal();
            int padX = Painter.padX(), padY = Painter.padY();
            Painter.draw(graphics, kind, foil, Config.get().color(kind), start + 264 + padX, top + padY, 138 - padX * 2, 17 - padY * 2, 6, 4, 1f, Util.getMillis());
            graphics.text(font, name(kind) + " item", start + 272, top + 5, 0xFFFFFFFF);
        }
    }

    @Override
    public void onClose() {
        Config.get().save();
        minecraft.setScreen(parent);
    }

    private void effect(int row, String name, Effect effect) {
        toggle(row, name, Config.get().has(effect), v -> Config.get().set(effect, v));
    }

    private AbstractWidget toggle(int row, String name, boolean value, Consumer<Boolean> change) {
        return addRenderableWidget(CycleButton.onOffBuilder(value)
                .create(start, 26 + ROW * row, 126, 20, Component.literal(name), (widget, v) -> change.accept(v)));
    }

    private static String name(Kind kind) {
        return kind.name().charAt(0) + kind.id().substring(1);
    }

    private static final class Slider extends AbstractSliderButton {

        private final String name;
        private final float min;
        private final float max;
        private final Consumer<Float> change;

        private Slider(int x, int y, String name, float value, float min, float max, Consumer<Float> change) {
            super(x, y, 126, 20, Component.empty(), (value - min) / (max - min));
            this.name = name;
            this.min = min;
            this.max = max;
            this.change = change;
            updateMessage();
        }

        private float amount() {
            return min + (float) value * (max - min);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(name + ": " + Math.round(amount() * 100) + "%"));
        }

        @Override
        protected void applyValue() {
            change.accept(amount());
        }
    }
}
