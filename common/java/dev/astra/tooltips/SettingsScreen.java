package dev.astra.tooltips;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LinearLayout;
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
        if (themeChanged && minecraft.getLastInputType().isKeyboard()) setFocused(themeButton);
        themeChanged = false;
    }

    @Override
    protected List<Page> createPages() {
        return List.of(createLookPage(), createEffectsPage(), createColorsPage(), createExtrasPage(), createGeneralPage());
    }

    private Page createLookPage() {
        var config = Config.get();
        var page = new Page("Look");
        boolean vanilla = config.theme == TooltipTheme.VANILLA;
        themeButton = createCycleButton("Theme", config.theme, List.of(TooltipTheme.values()), v -> v.title,
                "The style of the card; effects, colors and opacity are saved for each one.", v -> {
            config.theme = v;
            themeChanged = true;
            rebuildWidgets();
        });
        page.add(activeWhenEnabled(themeButton));
        page.add(activeWhenEnabled(createCycleButton("Preview", config.view(), vanilla ? List.of(Config.View.values())
                : List.of(Config.View.MODEL, Config.View.SPLIT, Config.View.OFF), v -> v.title, vanilla
                ? "3D puts a model of wearables above the card and the flat item for the rest, 3D split puts the model beside it, 2D always shows the flat item."
                : "3D models show for armor, saddles, heads and other wearables, beside the card or with 3D split in a panel of their own.",
                        config::view)));
        page.add(activeWhen(createToggle("Item icon", config.icon, vanilla ? "Enhanced Vanilla shows the item through Preview instead."
                : "The item's picture beside its name.", v -> config.icon = v),
                () -> config.enabled && !vanilla));
        page.add(activeWhenEnabled(createSlider("Opacity", config.opacity(), 0.2f, 1f, "How solid the card's background is.",
                config::opacity)));
        if (config.theme == TooltipTheme.COZY) {
            page.add(activeWhenEnabled(Button.builder(Component.literal("Customize Cozy..."),
                    v -> minecraft.setScreen(new CozyScreen(this)))
                    .tooltip(createTooltip("Palette, buddy, decorations and Cozy's own colors."))
                    .width(column).build()));
        } else if (config.theme == TooltipTheme.ASTRA) {
            page.add(activeWhenEnabled(createToggle("Wavy line", config.wavy,
                    "The durability line under the name is wavy on items that wear out.", v -> config.wavy = v)));
        }
        return page;
    }

    private Page createEffectsPage() {
        var config = Config.get();
        var page = new Page("Effects");
        page.add(activeWhenEnabled(createToggle("Animation", config.animation,
                "Fading, sliding and moving letters; the effects below keep moving without it.", v -> config.animation = v)));
        page.add(activeWhen(createToggle("Pop", config.popup,
                "The item flips and bounces into place when its card appears. Needs Animation.", v -> config.popup = v),
                () -> config.enabled && config.animation));
        page.add(createEffectToggle("Glow", TooltipEffect.GLOW, "Colored light along the inside of the card's frame."));
        page.add(createEffectToggle("Item effects", TooltipEffect.WAVES,
                "Snow on cold items, flames on fiery ones and so on, in the game's own art."));
        page.add(createEffectToggle("Sparkles", TooltipEffect.SPARKLES,
                "Glitter around the card and the item of items above common, more the rarer they are."));
        page.add(createEffectToggle("Light rays", TooltipEffect.RAYS,
                "Soft beams behind rare, epic and enchanted items, with a flash as the card opens."));
        page.add(createEffectToggle("Shimmer", TooltipEffect.SHIMMER, config.theme == TooltipTheme.ASTRA
                ? "Enchanted items only: their glow moves more, or without Glow a band of light sweeps across."
                : "A band of light that sweeps across enchanted items."));
        page.add(activeWhen(createSlider("Effect strength", config.amount, 0f, 2f, "How strong all of the effects above are.",
                v -> config.amount = v),
                () -> config.enabled && (Arrays.stream(TooltipEffect.values()).anyMatch(config::has)
                        || config.theme == TooltipTheme.ASTRA && config.animation
                        || config.theme == TooltipTheme.COZY && config.cozyFloaties != Cozy.Bits.NONE)));
        return page;
    }

    private Page createColorsPage() {
        var config = Config.get();
        var page = new Page("Colors");
        for (var tier : Tier.values()) {
            page.add(createColorRow(getDisplayName(tier), 20, () -> config.color(tier), v -> {
                if (Integer.parseInt(v, 16) == config.theme.color(tier)) config.colors.remove(config.key(tier));
                else config.colors.put(config.key(tier), v);
            }));
        }
        page.add(activeWhen(Button.builder(Component.literal("Reset " + config.theme.title + " colors"), v -> {
            for (var tier : Tier.values()) config.colors.remove(config.key(tier));
            rebuildWidgets();
        }).width(column).build(), () -> Arrays.stream(Tier.values()).anyMatch(v -> config.colors.containsKey(config.key(v)))));
        return page;
    }

    private Page createExtrasPage() {
        var config = Config.get();
        var page = new Page("Extras");
        page.add(activeWhen(createToggle("Buddy reactions", config.reactions,
                "Cozy's buddy sniffs food, hides from explosives, wears a helmet for armor, cries over a nearly broken item and dozes off.",
                v -> config.reactions = v),
                () -> config.enabled && config.theme == TooltipTheme.COZY && config.cozyBuddy != Cozy.Buddy.NONE));
        page.add(activeWhen(createToggle("JoJo references", config.jojo,
                "Cozy's buddy stops time in a little bubble over a clock, and gets menacing over Legendary and Ancient items.",
                v -> config.jojo = v),
                () -> config.enabled && config.theme == TooltipTheme.COZY && config.cozyBuddy != Cozy.Buddy.NONE));
        page.add(activeWhenEnabled(createToggle("Box preview", config.containers,
                "Shows what is inside shulker boxes and other containers you carry.", v -> config.containers = v)));
        page.add(activeWhenEnabled(createToggle("Loot beams", config.lootBeams,
                "A beam over rare, epic, enchanted and cursed items lying around. Aim at one to see its card.",
                v -> config.lootBeams = v)));
        if (JadeIntegration.PRESENT) page.add(activeWhenEnabled(createToggle("Jade box", config.jadeLook,
                "Jade's box gets your theme's panel, and steps aside for the card on a dropped item.", v -> config.jadeLook = v)));
        page.add(activeWhenEnabled(createToggle("Gear compare", config.compare,
                "Shows the armor or tool you are using beside the one you hover, and what differs.", v -> config.compare = v)));
        page.add(activeWhenEnabled(createToggle("Food info", config.foodInfo, "Hunger and saturation as icons on anything you can eat.",
                v -> config.foodInfo = v)));
        page.add(activeWhen(createToggle("First-find burst", config.reveal,
                "The first time you look at a rare item, its card lights up and throws sparks. Needs Animation.", v -> config.reveal = v),
                () -> config.enabled && config.animation));
        page.add(activeWhen(Button.builder(Component.literal("Forget found items"), v -> FoundItems.clear())
                .tooltip(createTooltip("Every rare item is greeted again."))
                .width(column).build(), FoundItems::hasAny));
        return page;
    }

    private Page createGeneralPage() {
        var config = Config.get();
        var page = new Page("General");
        page.add(createToggle("Custom tooltips", config.enabled, "Off shows the game's own tooltips.", v -> config.enabled = v));
        page.add(activeWhenEnabled(createToggle("Hotbar card", config.hotbar,
                "A card above the hotbar when you switch items; hold Shift for more.", v -> config.hotbar = v)));
        page.add(activeWhenEnabled(createSlider("Max height", config.maxHeight, 0.3f, 1f,
                "How much of the screen's height a card may take before you have to scroll it.", v -> config.maxHeight = v)));
        boolean jade = config.theme == TooltipTheme.JADE;
        page.add(activeWhen(createCycleButton("Rarity label", config.hideRarity, List.of(Config.HideRarity.values()), v -> v.title,
                jade ? "Jade never names the rarity." : "The rarity written on the card; outside Enhanced Vanilla it needs Item icon.",
                        v -> config.hideRarity = v),
                () -> config.enabled && !jade && (config.theme == TooltipTheme.VANILLA || config.icon)));
        page.add(activeWhenEnabled(createToggle("Enchantment effects", config.enchantEffects,
                "Gives enchantment names their own colors and little animations.", v -> config.enchantEffects = v)));
        page.add(activeWhenEnabled(createToggle("Stat icons", config.statIcons,
                "Small pictures in front of lines like attack damage and armor.", v -> config.statIcons = v)));
        var codes = LinearLayout.horizontal().spacing(4);
        codes.addChild(Button.builder(Component.literal("Copy my look"), button -> {
            minecraft.keyboardHandler.setClipboard(ShareCodes.encode(Config.get()));
            button.setMessage(Component.literal("Copied!"));
        }).tooltip(createTooltip("Puts a code for your theme, colors and buddy on the clipboard, to send to a friend.")).width((column - 4) / 2).build());
        codes.addChild(Button.builder(Component.literal("Paste a look"), button -> {
            if (ShareCodes.decode(minecraft.keyboardHandler.getClipboard())) rebuildWidgets();
            else button.setMessage(Component.literal("No code there"));
        }).tooltip(createTooltip("Copy a friend's code first. It replaces your theme and colors, and your drawn buddy if the code has one.")).width((column - 4) / 2).build());
        page.add(codes);
        return page;
    }

    private <T extends AbstractWidget> T activeWhenEnabled(T widget) {
        BooleanSupplier on = () -> Config.get().enabled;
        return activeWhen(widget, on);
    }

    private AbstractWidget createEffectToggle(String name, TooltipEffect effect, String tip) {
        return activeWhenEnabled(createToggle(name, Config.get().has(effect), tip, v -> Config.get().set(effect, v)));
    }

    private Slider createSlider(String name, float value, float min, float max, String tip, Consumer<Float> change) {
        var slider = new Slider(column, name, value, min, max, change);
        slider.setTooltip(createTooltip(tip));
        return slider;
    }

    private static String getDisplayName(Tier tier) {
        return tier.name().charAt(0) + tier.id().substring(1);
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
