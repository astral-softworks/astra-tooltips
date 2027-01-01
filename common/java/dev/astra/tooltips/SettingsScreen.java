package dev.astra.tooltips;

import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class SettingsScreen extends TabbedScreen {

    private AbstractWidget themeButton;
    private boolean themeChanged;

    public SettingsScreen(Screen parent) {
        super(Component.literal("Astra Tooltips"), parent);
    }

    @Override
    protected void init() {
        super.init();
        // Changing the theme rebuilds the screen, which shouldn't lose the keyboard its place.
        if (themeChanged && minecraft.getLastInputType().isKeyboard()) setFocused(themeButton);
        themeChanged = false;
    }

    @Override
    protected List<Page> pages() {
        return List.of(look(), effects(), colors(), extras(), general());
    }

    private Page look() {
        var config = Config.get();
        var page = new Page("Look");
        boolean vanilla = config.theme == Theme.VANILLA;
        themeButton = cycle("Theme", config.theme, List.of(Theme.values()), v -> v.title, "The style of the card; effects, colors and opacity are saved for each one.", v -> {
            config.theme = v;
            themeChanged = true;
            rebuildWidgets();
        });
        page.add(enabled(themeButton));
        page.add(enabled(cycle("Preview", config.view(), vanilla ? List.of(Config.View.values()) : List.of(Config.View.MODEL, Config.View.SPLIT, Config.View.OFF), v -> v.title, vanilla
                ? "3D puts a model of wearables above the card and the flat item for the rest, 3D split puts the model beside it, 2D always shows the flat item."
                : "3D models show for armor, saddles, heads and other wearables, beside the card or with 3D split in a panel of their own.", config::view)));
        page.add(when(onOff("Item icon", config.icon, vanilla ? "Enhanced Vanilla shows the item through Preview instead." : "The item's picture beside its name.", v -> config.icon = v),
                () -> config.enabled && !vanilla));
        page.add(enabled(slider("Opacity", config.opacity(), 0.2f, 1f, "How solid the card's background is.", config::opacity)));
        if (config.theme == Theme.COZY) {
            page.add(enabled(Button.builder(Component.literal("Customize Cozy..."), v -> minecraft.setScreen(new CozyScreen(this)))
                    .tooltip(tip("Palette, buddy, decorations and Cozy's own colors."))
                    .width(column).build()));
        } else if (config.theme == Theme.ASTRA) {
            page.add(enabled(onOff("Wavy line", config.wavy, "The durability line under the name is wavy on items that wear out.", v -> config.wavy = v)));
        }
        return page;
    }

    private Page effects() {
        var config = Config.get();
        var page = new Page("Effects");
        page.add(enabled(onOff("Animation", config.animation, "Fading, sliding and moving letters; the effects below keep moving without it.", v -> config.animation = v)));
        page.add(when(onOff("Pop", config.popup, "The item flips and bounces into place when its card appears. Needs Animation.", v -> config.popup = v),
                () -> config.enabled && config.animation));
        page.add(effect("Glow", Effect.GLOW, "Colored light along the inside of the card's frame."));
        page.add(effect("Item effects", Effect.WAVES, "Snow on cold items, flames on fiery ones and so on, in the game's own art."));
        page.add(effect("Sparkles", Effect.SPARKLES, "Glitter around the card and the item of items above common, more the rarer they are."));
        page.add(effect("Light rays", Effect.RAYS, "Soft beams behind rare, epic and enchanted items, with a flash as the card opens."));
        page.add(effect("Shimmer", Effect.SHIMMER, config.theme == Theme.ASTRA
                ? "Enchanted items only: their glow moves more, or without Glow a band of light sweeps across."
                : "A band of light that sweeps across enchanted items."));
        // Besides the switches above, it sets how strong Astra's ripple is and how many floaties Cozy has.
        page.add(when(slider("Effect strength", config.amount, 0f, 2f, "How strong all of the effects above are.", v -> config.amount = v),
                () -> config.enabled && (Arrays.stream(Effect.values()).anyMatch(config::has)
                        || config.theme == Theme.ASTRA && config.animation
                        || config.theme == Theme.COZY && config.cozyFloaties != Cozy.Bits.NONE)));
        return page;
    }

    private Page colors() {
        var config = Config.get();
        var page = new Page("Colors");
        for (var kind : Kind.values()) {
            page.add(colorRow(name(kind), 20, () -> config.color(kind), v -> {
                if (Integer.parseInt(v, 16) == config.theme.color(kind)) config.colors.remove(config.key(kind));
                else config.colors.put(config.key(kind), v);
            }));
        }
        page.add(when(Button.builder(Component.literal("Reset " + config.theme.title + " colors"), v -> {
            for (var kind : Kind.values()) config.colors.remove(config.key(kind));
            rebuildWidgets();
        }).width(column).build(), () -> Arrays.stream(Kind.values()).anyMatch(v -> config.colors.containsKey(config.key(v)))));
        return page;
    }

    private Page extras() {
        var config = Config.get();
        var page = new Page("Extras");
        page.add(when(onOff("Buddy reactions", config.reactions, "Cozy's buddy sniffs food, hides from explosives, wears a helmet for armor, cries over a nearly broken item and dozes off.", v -> config.reactions = v),
                () -> config.enabled && config.theme == Theme.COZY && config.cozyBuddy != Cozy.Buddy.NONE));
        page.add(when(onOff("JoJo references", config.jojo, "Cozy's buddy stops time in a little bubble over a clock, and gets menacing over netherite swords and axes, maces and tridents.", v -> config.jojo = v),
                () -> config.enabled && config.theme == Theme.COZY && config.cozyBuddy != Cozy.Buddy.NONE));
        page.add(enabled(onOff("Box preview", config.containers, "Shows what is inside shulker boxes and other containers you carry.", v -> config.containers = v)));
        page.add(enabled(onOff("Loot beams", config.lootBeams, "A beam over rare, epic, enchanted and cursed items lying around. Aim at one to see its card.", v -> config.lootBeams = v)));
        if (JadePanel.PRESENT) page.add(enabled(onOff("Jade box", config.jadeLook, "Jade's box gets your theme's panel, and steps aside for the card on a dropped item.", v -> config.jadeLook = v)));
        page.add(enabled(onOff("Gear compare", config.compare, "Shows the armor or tool you are using beside the one you hover, and what differs.", v -> config.compare = v)));
        page.add(enabled(onOff("Food info", config.foodInfo, "Hunger and saturation as icons on anything you can eat.", v -> config.foodInfo = v)));
        page.add(when(onOff("First-find burst", config.reveal, "The first time you look at a rare item, its card lights up and throws sparks. Needs Animation.", v -> config.reveal = v),
                () -> config.enabled && config.animation));
        page.add(when(Button.builder(Component.literal("Forget found items"), v -> Finds.forget())
                .tooltip(tip("Every rare item is greeted again."))
                .width(column).build(), Finds::any));
        return page;
    }

    private Page general() {
        var config = Config.get();
        var page = new Page("General");
        page.add(onOff("Custom tooltips", config.enabled, "Off shows the game's own tooltips.", v -> config.enabled = v));
        page.add(enabled(onOff("Hotbar card", config.hotbar, "A card above the hotbar when you switch items; hold Shift for more.", v -> config.hotbar = v)));
        page.add(enabled(slider("Max height", config.maxHeight, 0.3f, 1f, "How much of the screen's height a card may take before you have to scroll it.", v -> config.maxHeight = v)));
        boolean jade = config.theme == Theme.JADE;
        page.add(when(cycle("Rarity label", config.hideRarity, List.of(Config.HideRarity.values()), v -> v.title,
                jade ? "Jade never names the rarity." : "The rarity written on the card; outside Enhanced Vanilla it needs Item icon.", v -> config.hideRarity = v),
                () -> config.enabled && !jade && (config.theme == Theme.VANILLA || config.icon)));
        page.add(enabled(onOff("Enchantment effects", config.enchantEffects, "Gives enchantment names their own colors and little animations.", v -> config.enchantEffects = v)));
        page.add(enabled(onOff("Stat icons", config.statIcons, "Small pictures in front of lines like attack damage and armor.", v -> config.statIcons = v)));
        var codes = LinearLayout.horizontal().spacing(4);
        codes.addChild(Button.builder(Component.literal("Copy my look"), button -> {
            minecraft.keyboardHandler.setClipboard(Share.code(Config.get()));
            button.setMessage(Component.literal("Copied!"));
        }).tooltip(tip("Puts a code for your theme, colors and buddy on the clipboard, to send to a friend.")).width((column - 4) / 2).build());
        codes.addChild(Button.builder(Component.literal("Paste a look"), button -> {
            if (Share.apply(minecraft.keyboardHandler.getClipboard())) rebuildWidgets();
            else button.setMessage(Component.literal("No code there"));
        }).tooltip(tip("Copy a friend's code first. It replaces your theme and colors, and your drawn buddy if the code has one.")).width((column - 4) / 2).build());
        page.add(codes);
        return page;
    }

    private <T extends AbstractWidget> T enabled(T widget) {
        BooleanSupplier on = () -> Config.get().enabled;
        return when(widget, on);
    }

    private AbstractWidget effect(String name, Effect effect, String tip) {
        return enabled(onOff(name, Config.get().has(effect), tip, v -> Config.get().set(effect, v)));
    }

    private Slider slider(String name, float value, float min, float max, String tip, Consumer<Float> change) {
        var slider = new Slider(column, name, value, min, max, change);
        slider.setTooltip(tip(tip));
        return slider;
    }

    private static String name(Kind kind) {
        return kind.name().charAt(0) + kind.id().substring(1);
    }

    private static final class Slider extends AbstractSliderButton {

        private final String name;
        private final float min;
        private final float max;
        private final Consumer<Float> change;

        private Slider(int width, String name, float value, float min, float max, Consumer<Float> change) {
            super(0, 0, width, 20, Component.empty(), (value - min) / (max - min));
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
