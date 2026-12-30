package dev.astra.tooltips;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

/** A settings screen laid out like the game's own: tabs on top, options on the left, a real card on the right. */
abstract class TabbedScreen extends Screen {

    private static final int FOOTER = 33;
    private static final int GAP = 12;

    private enum Sample {
        SWORD("Sword"),
        BLOCK("Block"),
        ARMOR("Armor"),
        CURSED("Cursed");

        private final String title;

        Sample(String title) {
            this.title = title;
        }
    }

    protected final Screen parent;
    /** The width of the options. */
    protected int column;
    private int left;
    private int sampleWidth;
    private List<Page> pages;
    private TabManager tabs;
    private TabNavigationBar bar;
    private int selected;
    // Options that only do something under a condition.
    private final Map<AbstractWidget, BooleanSupplier> conditions = new LinkedHashMap<>();
    private final Map<Sample, ItemStack> stacks = new EnumMap<>(Sample.class);
    private final Tooltips.Look look = new Tooltips.Look();
    private Sample sample = Sample.SWORD;

    TabbedScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    protected abstract List<Page> pages();

    @Override
    protected void init() {
        if (tabs != null) selected = Math.max(0, pages.indexOf(tabs.getCurrentTab()));
        conditions.clear();
        column = Math.clamp(width / 2 - 16, 150, 200);
        sampleWidth = Math.min(220, width - column - GAP - 16);
        left = (width - column - GAP - sampleWidth) / 2;

        pages = pages();
        tabs = new TabManager(this::addRenderableWidget, this::removeWidget);
        bar = TabNavigationBar.builder(tabs, width).addTabs(pages.toArray(Page[]::new)).build();
        addRenderableWidget(bar);
        bar.updateWidth(width);
        int top = bar.getRectangle().bottom();
        tabs.setTabArea(new ScreenRectangle(0, top, width, height - FOOTER - top));
        bar.selectTab(selected, false);

        var button = addRenderableWidget(CycleButton.<Sample>builder(v -> Component.literal(v.title), sample)
                .withValues(Sample.values())
                .create(left + column + GAP + (sampleWidth - 120) / 2, height - FOOTER - 24, 120, 20, Component.literal("Item"), (widget, v) -> {
                    sample = v;
                    look.changed = Util.getMillis();
                }));
        button.active = minecraft.level != null;

        var footer = new HeaderAndFooterLayout(this, top, FOOTER);
        footer.addToFooter(Button.builder(CommonComponents.GUI_DONE, v -> onClose()).width(200).build());
        footer.visitWidgets(this::addRenderableWidget);
        footer.arrangeElements();
    }

    @Override
    protected void setInitialFocus() {
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return bar.keyPressed(event) || super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Config.get().save();
        minecraft.setScreen(parent);
    }

    @Override
    protected void extractMenuBackground(GuiGraphicsExtractor graphics) {
        int top = bar.getRectangle().bottom();
        graphics.blit(RenderPipelines.GUI_TEXTURED, CreateWorldScreen.TAB_HEADER_BACKGROUND, 0, 0, 0, 0, width, top, 16, 16);
        extractMenuBackground(graphics, 0, top, width, height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        conditions.forEach((widget, condition) -> widget.active = condition.getAsBoolean());
        super.extractRenderState(graphics, mouseX, mouseY, a);
        graphics.blit(RenderPipelines.GUI_TEXTURED, FOOTER_SEPARATOR, 0, height - FOOTER - 2, 0, 0, width, 2, 32, 2);
        sample(graphics);
    }

    protected <T extends AbstractWidget> T when(T widget, BooleanSupplier condition) {
        conditions.put(widget, condition);
        return widget;
    }

    protected static Tooltip tip(String text) {
        return text == null ? null : Tooltip.create(Component.literal(text));
    }

    protected <T> CycleButton<T> cycle(String name, T value, List<T> values, Function<T, String> title, String tip, Consumer<T> change) {
        var tooltip = tip(tip);
        return CycleButton.<T>builder(v -> Component.literal(title.apply(v)), value)
                .withValues(values)
                .withTooltip(v -> tooltip)
                .create(0, 0, column, 20, Component.literal(name), (button, v) -> change.accept(v));
    }

    protected CycleButton<Boolean> onOff(String name, boolean value, String tip, Consumer<Boolean> change) {
        var tooltip = tip(tip);
        return CycleButton.onOffBuilder(value)
                .withTooltip(v -> tooltip)
                .create(0, 0, column, 20, Component.literal(name), (button, v) -> change.accept(v));
    }

    /** A name, a patch of the current color and the box to type a new one in. */
    protected LinearLayout colorRow(String name, int height, java.util.function.IntSupplier color, Consumer<String> change) {
        var row = LinearLayout.horizontal().spacing(4);
        row.addChild(new StringWidget(column - 56 - height - 8, height, Component.literal(name), font));
        row.addChild(new Swatch(height, color));
        var box = new EditBox(font, 56, height, Component.literal(name));
        box.setMaxLength(7);
        box.setValue(String.format("%06X", color.getAsInt()));
        box.setTooltip(tip("A hex color, like FF8800."));
        box.setResponder(v -> {
            if (v.matches("#?[0-9a-fA-F]{6}")) change.accept(v.replace("#", "").toUpperCase(java.util.Locale.ROOT));
        });
        row.addChild(box);
        return row;
    }

    private ItemStack stack(Sample sample) {
        return stacks.computeIfAbsent(sample, v -> switch (v) {
            case SWORD -> {
                var sword = enchanted(new ItemStack(Items.DIAMOND_SWORD), Enchantments.SHARPNESS, 5, Enchantments.LOOTING, 3);
                sword.setDamageValue(400);
                yield sword;
            }
            case BLOCK -> new ItemStack(Items.STONE);
            case ARMOR -> enchanted(new ItemStack(Items.DIAMOND_CHESTPLATE), Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 3);
            case CURSED -> enchanted(new ItemStack(Items.DIAMOND_PICKAXE), Enchantments.EFFICIENCY, 4, Enchantments.VANISHING_CURSE, 1);
        });
    }

    private ItemStack enchanted(ItemStack stack, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> first, int level,
                                net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> second, int other) {
        var all = minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        stack.enchant(all.getOrThrow(first), level);
        stack.enchant(all.getOrThrow(second), other);
        return stack;
    }

    private void sample(GuiGraphicsExtractor graphics) {
        int x = left + column + GAP;
        int y = bar.getRectangle().bottom() + 4;
        int boxHeight = height - FOOTER - 28 - y;
        // Items only know what they are once a world is loaded.
        if (minecraft.level == null) {
            graphics.centeredText(font, "Join a world to see a sample", x + sampleWidth / 2, y + boxHeight / 2, 0xFFA0A0A0);
            return;
        }
        var config = Config.get();
        var stack = stack(sample);
        List<ClientTooltipComponent> lines = Screen.getTooltipFromItem(minecraft, stack).stream()
                .map(v -> ClientTooltipComponent.create(v.getVisualOrderText())).toList();
        if (config.enabled) lines = Card.wrap(stack, lines, font);
        int cardWidth = 0;
        int cardHeight = lines.size() == 1 ? -2 : 0;
        for (var line : lines) {
            cardWidth = Math.max(cardWidth, line.getWidth(font));
            cardHeight += line.getHeight(font);
        }
        // Room for the frame and for what sits on its edges.
        int side = Painter.padX() + 4;
        int above = Painter.padY() + (config.theme == Theme.COZY && config.cozyBuddy != Cozy.Buddy.NONE ? 14 : 6);
        int below = Painter.padY() + 5;
        float scale = Math.min(1, Math.min(sampleWidth / (float) (cardWidth + side * 2), boxHeight / (float) (cardHeight + above + below)));
        // Shrunk by whole screen pixels where that costs little, so that the lettering stays even.
        float pixels = minecraft.getWindow().getGuiScale();
        float even = Mth.floor(scale * pixels) / pixels;
        if (even > scale * 0.85f) scale = even;

        graphics.nextStratum();
        Mesh.clip(graphics, x, y, x + sampleWidth, y + boxHeight);
        graphics.pose().pushMatrix();
        graphics.pose().translate(Tooltips.snap(x + (sampleWidth - cardWidth * scale) / 2),
                Tooltips.snap(y + (boxHeight - (cardHeight + above + below) * scale) / 2 + above * scale));
        graphics.pose().scale(scale, scale);
        if (config.enabled) {
            var kind = Kind.of(stack);
            look.kind = kind;
            look.foil = Kind.foil(stack);
            look.color = look.oldColor = config.color(kind);
            look.alpha = 1;
            look.level = stack.isDamageableItem() ? 1 - stack.getDamageValue() / (float) stack.getMaxDamage() : 1;
            look.swing = stack.isDamageableItem() ? 1 : 0;
            Tooltips.overlay(graphics, look, lines, font, 0, 0, cardWidth, cardHeight, cardWidth, cardHeight, Util.getMillis());
        } else {
            TooltipRenderUtil.extractTooltipBackground(graphics, 0, 0, cardWidth, cardHeight, null);
            int line = 0;
            for (int i = 0; i < lines.size(); i++) {
                lines.get(i).extractText(graphics, font, 0, line);
                line += lines.get(i).getHeight(font) + (i == 0 ? 2 : 0);
            }
        }
        graphics.pose().popMatrix();
        Mesh.unclip(graphics);
    }

    /** One tab of options, stacked in the left column. */
    protected final class Page extends GridLayoutTab {

        private int row;

        Page(String title) {
            super(Component.literal(title));
        }

        void add(net.minecraft.client.gui.layouts.LayoutElement element) {
            layout.addChild(element, row++, 0);
        }

        @Override
        public void doLayout(ScreenRectangle area) {
            layout.rowSpacing(4).arrangeElements();
            // Closer together when the screen is too low for the usual gap.
            if (layout.getHeight() > area.height() - 8) layout.rowSpacing(2).arrangeElements();
            layout.setPosition(left, area.top() + Math.max(1, Math.min(8, (area.height() - layout.getHeight()) / 2)));
        }
    }

    private static final class Swatch extends AbstractWidget {

        private final java.util.function.IntSupplier color;

        private Swatch(int size, java.util.function.IntSupplier color) {
            super(0, 0, size, size, Component.empty());
            this.color = color;
            active = false;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            graphics.fill(getX(), getY(), getRight(), getBottom(), 0xFFA0A0A0);
            graphics.fill(getX() + 1, getY() + 1, getRight() - 1, getBottom() - 1, 0xFF000000 | color.getAsInt());
        }

        @Override
        protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) {
        }
    }
}
