package dev.astra.tooltips;

import dev.astra.tooltips.mixin.gui.ClientTextTooltipAccessor;
import dev.astra.tooltips.mixin.gui.GuiGraphicsExtractorAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientBundleTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TooltipCard implements ClientTooltipComponent {

    static final int ICON_SIZE = 24;
    private static final int MIN_MODEL_HEIGHT = 40;
    private static final int MAX_LINE_WIDTH = 200;
    private static final int DURABILITY_HEIGHT = 9;
    private static final int TITLE_HEIGHT = 27;

    private static final boolean LEGENDARY_TOOLTIPS_LOADED =
            TooltipCard.class.getClassLoader().getResource("com/anthonyhilyard/legendarytooltips/LegendaryTooltips.class") != null;

    static String titleSuffix = "";

    private final ItemStack stack;
    private final ClientTooltipComponent title;
    private final List<ClientTooltipComponent> bodyLines;
    private final Component rarityLabel;
    private final int stars;
    private final Component rarity;
    private final Component itemType;
    private final boolean showIcon;
    private final int modelWidth;
    private final int modelHeight;
    private final int modelSpace;
    private final int iconSize;
    private final int titleGap;
    private final int topInset;
    private final int splitOffset;
    private final boolean showModel;
    private final boolean vanilla;
    private final int headHeight;
    private final int titleHeight;
    private final int leadingSpace;
    private final int contentHeight;
    private final int height;
    private final int visibleHeight;
    private final int overflow;

    private TooltipCard(ItemStack stack, List<ClientTooltipComponent> lines, Font font, Config config, boolean models, boolean brief) {
        this.stack = stack;
        int start = lines.size() > 2 && lines.get(1) instanceof ClientTextTooltip && lines.get(1).getWidth(font) == 0 ? 2 : 1;
        vanilla = config.theme == TooltipTheme.VANILLA;
        var rest = lines.subList(start, lines.size());
        var named = TooltipTags.styleEnchantments(stack, rest, config.enchantEffects, vanilla);
        boolean sigil = config.theme == TooltipTheme.SIGIL;
        var iconed = config.statIcons && !sigil ? StatIcons.replaceWithIcons(named) : named;
        var all = wrapLines(models ? ContainerPreview.addPreview(stack, iconed) : iconed, font);
        bodyLines = sigil ? SigilTheme.styleLines(all, stack, font) : all;
        boolean hidden = brief || config.hideRarity.hides(stack.getItem() instanceof BlockItem);
        rarity = vanilla && !hidden ? TooltipTags.getRarityLabel(Tier.of(stack)) : null;
        itemType = vanilla && !brief ? TooltipTags.getTypeLabel(stack) : null;
        boolean cozy = config.theme == TooltipTheme.COZY;
        int titleColor = cozy ? config.color(Cozy.Part.TITLE) : 0xFFFFFF;
        boolean ranked = config.theme != TooltipTheme.JADE && !cozy && (Tier.of(stack) != Tier.COMMON || sigil);
        if (ranked) titleColor = TooltipRenderer.mix(sigil ? SigilTheme.getColor(stack, Tier.of(stack)) : config.color(Tier.of(stack)),
                0xFFFFFF, sigil ? 0.5f : 0.2f);
        int tint = titleColor;
        title = vanilla || cozy || ranked
                ? ClientTooltipComponent.create(stack.getStyledHoverName().copy().append(titleSuffix).withStyle(style -> style.withColor(tint)).getVisualOrderText())
                : LEGENDARY_TOOLTIPS_LOADED ? ClientTooltipComponent.create(stack.getStyledHoverName().copy().append(titleSuffix).getVisualOrderText()) : lines.getFirst();
        var view = config.view();
        showModel = models && (view == Config.View.MODEL || view == Config.View.SPLIT) && ModelPreview.hasModel(stack);
        showIcon = !vanilla && config.icon;
        boolean astra = config.theme == TooltipTheme.ASTRA || cozy;
        iconSize = config.theme == TooltipTheme.JADE ? 20 : ICON_SIZE;
        boolean bar = !astra && hasDurabilityBar();
        titleGap = sigil ? 20 : hasDurabilityBar() ? 13 : astra ? 11 : config.theme == TooltipTheme.JADE ? 5 : 9;
        leadingSpace = !bodyLines.isEmpty() && bodyLines.getFirst().getHeight(font) == AnimatedText.HEIGHT ? AnimatedText.ABOVE : 0;
        stars = hidden ? 0 : Tier.getStars(stack);
        rarityLabel = config.theme == TooltipTheme.JADE || vanilla || hidden ? null
                : sigil ? Component.literal(TooltipTags.getTypeLabel(stack).getString().toUpperCase(Locale.ROOT))
                : Component.translatable("astra_tooltips.rarity." + Tier.of(stack).id());
        int content = getHeaderHeight(font);
        if (!bodyLines.isEmpty()) content += titleGap;
        else if (hasDurabilityBar()) content += sigil ? 15 : titleGap / 2 + 3;
        content -= leadingSpace;
        for (var line : bodyLines) content += line.getHeight(font);
        int tail = !bodyLines.isEmpty() && bodyLines.getLast() instanceof ClientBundleTooltip ? 3 - TooltipRenderer.getBundleInset() : 0;
        content -= tail;
        if (!bodyLines.isEmpty()) content -= 1;
        else if (bar && config.theme == TooltipTheme.BEDROCK) content += 1;
        boolean hideModel = models && (view == Config.View.OFF || view == Config.View.SPLIT);
        headHeight = !vanilla || hideModel ? 0 : showModel ? 40 : 22;
        titleHeight = itemType != null ? TITLE_HEIGHT : hasDurabilityBar() ? 16 : 9;
        if (vanilla) {
            content = headHeight + getHeadGap(headHeight) + titleHeight + (hasDurabilityBar() ? DURABILITY_HEIGHT : 0);
            if (!bodyLines.isEmpty()) content += 2 - leadingSpace - tail;
            else if (titleHeight == 9) content += 1;
            for (var line : bodyLines) content += line.getHeight(font);
        }

        int full = getTotalHeight(bodyLines, font);
        visibleHeight = Math.min(full, Math.max(33, getMaxHeight(config) - (content - full)));
        overflow = full - visibleHeight;
        content -= overflow;

        boolean model = showModel;
        boolean separate = model && view == Config.View.SPLIT;
        boolean centered = config.theme == TooltipTheme.DUNGEONS || config.theme == TooltipTheme.BEDROCK;
        modelHeight = vanilla && !separate ? headHeight : Math.clamp(content, MIN_MODEL_HEIGHT, ModelPreview.HEIGHT);
        modelWidth = vanilla && !separate ? headHeight
                : ModelPreview.WIDTH * modelHeight / ModelPreview.HEIGHT | (separate && centered ? 1 : 0);
        int padding = TooltipRenderer.getPaddingX();
        modelSpace = model && (separate || !vanilla) ? modelWidth + (separate ? padding * 2 + 7 : sigil ? 9 : astra ? 4 : 2) : 0;
        splitOffset = separate ? modelSpace : 0;
        this.contentHeight = content;
        height = modelSpace > 0 ? Math.max(content, modelHeight) : content;
        topInset = separate || vanilla ? 0 : (height - content) / 2;
    }

    private static List<ClientTooltipComponent> wrapLines(List<ClientTooltipComponent> lines, Font font) {
        var result = new ArrayList<ClientTooltipComponent>();
        for (var line : lines) {
            if (!(line instanceof ClientTextTooltip) || line.getWidth(font) <= MAX_LINE_WIDTH) {
                result.add(line);
                continue;
            }
            var text = Component.empty();
            ((ClientTextTooltipAccessor) line).astra$text().accept((index, style, point) -> {
                text.append(Component.literal(Character.toString(point)).withStyle(style));
                return true;
            });
            var string = text.getString();
            var indent = string.substring(0, string.length() - string.stripLeading().length());
            var parts = font.split(text, MAX_LINE_WIDTH - font.width(indent));
            for (int i = 0; i < parts.size(); i++) {
                result.add(ClientTooltipComponent.create(i == 0 ? parts.get(i)
                        : FormattedCharSequence.composite(FormattedCharSequence.forward(indent, Style.EMPTY), parts.get(i))));
            }
        }
        return result;
    }

    private static int getTagColor(int color) {
        return TooltipRenderer.mix(color, 0x000000, 0.12f);
    }

    public static List<ClientTooltipComponent> wrap(ItemStack stack, List<ClientTooltipComponent> lines, Font font) {
        return wrap(stack, lines, font, true, false);
    }

    static List<ClientTooltipComponent> wrap(ItemStack stack, List<ClientTooltipComponent> lines, Font font, boolean models,
            boolean brief) {
        var config = Config.get();
        if (stack.isEmpty() || lines.getFirst() instanceof TooltipCard) return lines;
        if (lines.stream().anyMatch(TooltipCard::isForeignLine)) lines = lines.stream().filter(line -> !isForeignLine(line)).toList();
        boolean plain = !config.icon && config.view() == Config.View.OFF && config.theme != TooltipTheme.VANILLA
                && config.theme != TooltipTheme.COZY && config.hideRarity == Config.HideRarity.NOTHING
                && !(config.theme != TooltipTheme.ASTRA && stack.isDamageableItem())
                && !(config.statIcons && stack.has(DataComponents.ATTRIBUTE_MODIFIERS)
                        && !stack.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().isEmpty())
                && !(models && ContainerPreview.hasPreview(stack))
                && !(config.enchantEffects && !EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty());
        if (plain && getTotalHeight(lines, font) <= getMaxHeight(config)) return lines;
        return List.of(new TooltipCard(stack, List.copyOf(lines), font, config, models, brief));
    }

    private static boolean isForeignLine(ClientTooltipComponent line) {
        return line.getClass().getName().startsWith("com.anthonyhilyard.legendarytooltips.");
    }

    private static int getTotalHeight(List<ClientTooltipComponent> lines, Font font) {
        int height = 0;
        for (var line : lines) height += line.getHeight(font);
        return height;
    }

    private static int getMaxHeight(Config config) {
        int screen = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        return Math.min(Math.round(screen * config.maxHeight), screen - 28);
    }

    ItemStack getStack() {
        return stack;
    }

    int getOverflow() {
        return overflow;
    }

    boolean hasModel() {
        return showModel;
    }

    int getSplitOffset() {
        return splitOffset;
    }

    int getHeadHeight() {
        return headHeight;
    }

    int getContentHeight() {
        return contentHeight;
    }

    int getModelWidth() {
        return modelWidth;
    }

    int getModelHeight() {
        return modelHeight;
    }

    boolean hasModelArea() {
        return modelSpace > 0 || vanilla;
    }

    public int getFocusX() {
        return modelSpace > 0 ? modelWidth / 2 : iconSize / 2;
    }

    public int getFocusY() {
        return modelSpace > 0 ? getModelOffset() + modelHeight / 2 : iconSize / 2;
    }

    @Override
    public int getHeight(Font font) {
        return height + 2;
    }

    @Override
    public int getWidth(Font font) {
        int width = title.getWidth(font);
        if (showIcon) {
            if (rarityLabel != null) width = Math.max(width,
                    font.width(rarityLabel) + TooltipTags.getStarsWidth(stars) + (Config.get().theme == TooltipTheme.SIGIL ? 12 : 0));
            width += iconSize + getIconGap() + (Config.get().theme == TooltipTheme.JADE ? 2 : 0);
        }
        if (vanilla) width = Math.max(width, Math.max(headHeight + 4, 72));
        for (var line : bodyLines) width = Math.max(width, line.getWidth(font));
        if (itemType != null) width = Math.max(width, getTagsWidth(font));
        if (Config.get().theme == TooltipTheme.SIGIL) width = Math.max(width, 104);
        if (Config.get().theme != TooltipTheme.DUNGEONS && Config.get().theme != TooltipTheme.BEDROCK) return width + modelSpace;
        return splitOffset > 0 ? (width | 1) + modelSpace : width + modelSpace | 1;
    }

    @Override
    public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        boolean sigil = Config.get().theme == TooltipTheme.SIGIL;
        if (modelSpace > 0 && sigil) SigilTheme.drawModelBackground(graphics, stack, x, y + getModelOffset(), modelWidth, modelHeight,
                TooltipManager.getColor(), TooltipManager.getAlpha());
        else if (modelSpace > 0) TooltipRenderer.drawModelBackground(graphics, x, y + getModelOffset(), modelWidth, modelHeight,
                TooltipManager.getColor(), TooltipManager.getAlpha());
        x += modelSpace;
        y += topInset;
        int width = getWidth(font) - modelSpace;
        if (vanilla) {
            drawVanillaText(graphics, font, x, y, width);
            return;
        }
        if (showIcon) {
            if (sigil) SigilTheme.drawSlot(graphics, stack, x, y, TooltipManager.getColor(), TooltipManager.getAlpha());
            else TooltipRenderer.drawSlot(graphics, x, y, TooltipManager.getColor(), TooltipManager.getAlpha());
            if (modelSpace == 0 && !TooltipManager.isDrawingPrevious() && !sigil) {
                int room = TooltipRenderer.getPaddingX();
                TooltipRenderer.setItem(stack);
                TooltipRenderer.drawItemShine(graphics, Tier.of(stack), TooltipManager.getColor(), x + iconSize / 2f, y + iconSize / 2f,
                        x - room, y - room, x + width + room, y + contentHeight + room, TooltipManager.getAlpha(),
                        TooltipManager.getTime());
            }
            int text = x + iconSize + getIconGap();
            int middle = y + iconSize / 2;
            title.extractText(graphics, font, text, rarityLabel == null ? middle - 4 : sigil ? y + 2 : middle - 9);
            if (rarityLabel != null && sigil) SigilTheme.drawTag(graphics, font, stack, rarityLabel, text, y + 14);
            else if (rarityLabel != null) graphics.text(font, rarityLabel, text, middle + 1,
                    0xFF000000 | TooltipRenderer.mix(TooltipManager.getColor(), 0xB8B8C4, Config.get().theme == TooltipTheme.BEDROCK
                    && Tier.of(stack) == Tier.COMMON ? 0.8f : 0.45f));
            if (rarityLabel != null) TooltipTags.drawStars(graphics, stars, text + font.width(rarityLabel) + (sigil ? 14 : 3),
                    middle + (sigil ? 4 : 2));
        } else {
            title.extractText(graphics, font, x, y);
        }
        if (bodyLines.isEmpty() && !hasDurabilityBar()) return;
        y += getHeaderHeight(font);
        var theme = Config.get().theme;
        if (sigil) {
            SigilTheme.drawDivider(graphics, stack, x, y + 13, width, hasDurabilityBar() ? TooltipManager.getDurability() : 1,
                    TooltipManager.getColor(), TooltipManager.getAlpha());
        } else if (hasDurabilityBar() && theme != TooltipTheme.ASTRA && theme != TooltipTheme.COZY) {
            TooltipRenderer.drawDurabilityBar(graphics, x, y + titleGap / 2 - 2, width, Tier.of(stack), TooltipManager.getColor(),
                    TooltipManager.getAlpha());
        } else {
            TooltipRenderer.drawDivider(graphics, x, y + titleGap / 2, width, TooltipManager.getColor(), TooltipManager.getAlpha());
        }
        y += titleGap - leadingSpace;
        drawLines(graphics, font, x, y, width, false);
    }

    private void drawLines(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, boolean centered) {
        float scroll = overflow > 0 ? TooltipManager.getScroll() : 0;
        if (overflow > 0) {
            GuiMesh.pushClip(graphics, x - 1, y, x + width + 1, y + visibleHeight);
            graphics.pose().pushMatrix();
            graphics.pose().translate(0, -scroll);
        }
        int room = Config.get().theme == TooltipTheme.ASTRA || Config.get().theme == TooltipTheme.COZY || vanilla ? 6 : 2;
        AnimatedText.setBounds(x - room, x + width + room);
        int line = y;
        for (var part : bodyLines) {
            if (part instanceof SigilTheme.DividerLine) SigilTheme.drawDivider(graphics, stack, x, line + 3, width, 1,
                    TooltipManager.getColor(), TooltipManager.getAlpha());
            part.extractText(graphics, font, centered ? x + (width - part.getWidth(font)) / 2 : x, line);
            line += part.getHeight(font);
        }
        if (overflow <= 0) return;
        graphics.pose().popMatrix();
        GuiMesh.popClip(graphics);
        float left = x + width + 1 + TooltipManager.getStretchX(), track = Math.max(6, visibleHeight + TooltipManager.getStretchY());
        float thumb = Math.max(6, TooltipManager.snapToPixel(track * visibleHeight / (visibleHeight + overflow)));
        float top = y + TooltipManager.snapToPixel((track - thumb) * Math.clamp(scroll / overflow, 0, 1));
        var bar = new GuiMesh(graphics.pose(), new ScreenRectangle((int) left, y, 2, (int) Math.ceil(track)), TooltipManager.getAlpha());
        bar.fillRect(left, y, left + 1, y + track, 0x30FFFFFF);
        bar.fillRect(left, top, left + 1, top + thumb, 0xFF000000 | TooltipRenderer.mix(TooltipManager.getColor(), 0xFFFFFF, 0.3f));
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(bar);
    }

    private void drawImages(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height, boolean centered) {
        if (TooltipManager.isClosing()) return;
        float scroll = overflow > 0 ? TooltipManager.getScroll() : 0;
        if (overflow > 0) {
            GuiMesh.pushClip(graphics, x - 1, y, x + width + 1, y + visibleHeight);
            graphics.pose().pushMatrix();
            graphics.pose().translate(0, -scroll);
        }
        int line = y;
        for (var part : bodyLines) {
            part.extractImage(font, centered ? x + (width - part.getWidth(font)) / 2 : x, line, width, height, graphics);
            line += part.getHeight(font);
        }
        if (overflow <= 0) return;
        graphics.pose().popMatrix();
        GuiMesh.popClip(graphics);
    }

    private int getRarityTagWidth(Font font) {
        return rarity == null ? 0 : TooltipTags.getWidth(font, rarity, TooltipTags.getRarityIcon(Tier.of(stack)), stars) + 4;
    }

    private int getTagsWidth(Font font) {
        return getRarityTagWidth(font) + TooltipTags.getWidth(font, itemType, TooltipTags.getTypeIcon(itemType));
    }

    private void drawVanillaText(GuiGraphicsExtractor graphics, Font font, int x, int y, int width) {
        y += getVisibleHeadHeight() + getHeadGap(getVisibleHeadHeight());
        title.extractText(graphics, font, x + (width - title.getWidth(font)) / 2, y);
        if (titleHeight > 9) TooltipRenderer.drawDivider(graphics, x - 3, y + 11, width + 6, TooltipManager.getColor(),
                TooltipManager.getAlpha());
        if (itemType != null) {
            int left = x + (width - getTagsWidth(font)) / 2;
            if (rarity != null) TooltipTags.draw(graphics, font, rarity, left, y + 14, getTagColor(TooltipManager.getColor()),
                    TooltipTags.getRarityIcon(Tier.of(stack)), stars);
            TooltipTags.draw(graphics, font, itemType, left + getRarityTagWidth(font), y + 14, TooltipTags.getTypeColor(itemType),
                    TooltipTags.getTypeIcon(itemType));
        }
        y += titleHeight;
        if (hasDurabilityBar()) {
            TooltipRenderer.drawDurabilityBar(graphics, x, y, width, Tier.of(stack), TooltipManager.getColor(), TooltipManager.getAlpha());
            y += DURABILITY_HEIGHT;
        }
        drawLines(graphics, font, x, y - leadingSpace, width, false);
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        if (modelSpace > 0) ModelPreview.draw(graphics, x, y + getModelOffset(), modelWidth, modelHeight, getModelScale(),
                Util.getMillis());
        x += modelSpace;
        y += topInset;
        if (vanilla) {
            drawVanillaImages(graphics, font, x, y, width - modelSpace, height);
            return;
        }
        if (showIcon) drawItem(graphics, x + iconSize / 2f, y + iconSize / 2f, getItemScale());
        y += getHeaderHeight(font) + titleGap - leadingSpace;
        drawImages(graphics, font, x, y, width - modelSpace, height, false);
    }

    private void drawVanillaImages(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height) {
        width = getWidth(font) - modelSpace;
        int shown = getVisibleHeadHeight();
        if (headHeight > 0 && shown > 0) {
            if (showModel) ModelPreview.draw(graphics, x + (width - shown) / 2, y, shown, shown, getModelScale(), Util.getMillis());
            else drawItem(graphics, x + width / 2f, y + shown / 2f, getItemScale());
        }
        y += shown + getHeadGap(shown) + titleHeight + (hasDurabilityBar() ? DURABILITY_HEIGHT : 0) - leadingSpace;
        drawImages(graphics, font, x, y, width, height, false);
    }

    private static int getHeadGap(int head) {
        return head > 0 ? 4 : 2;
    }

    private int getVisibleHeadHeight() {
        return Math.max(0, headHeight + TooltipManager.getHeadShift());
    }

    private float getItemScale() {
        if (!Config.get().popup) return TooltipManager.getCloseScale() * TooltipManager.getItemScale();
        return TooltipManager.isDrawingPrevious() ? TooltipManager.getItemScale() : TooltipManager.getPopScale(0, 300);
    }

    private float getModelScale() {
        return (Config.get().popup ? TooltipManager.getPopScale(60, 380) : TooltipManager.getCloseScale()) * TooltipManager.getModelScale();
    }

    private void drawItem(GuiGraphicsExtractor graphics, float x, float y, float scale) {
        var theme = Config.get().theme;
        if (theme == TooltipTheme.DUNGEONS || theme == TooltipTheme.BEDROCK) scale = Math.min(scale, 1.05f);
        if (scale <= 0.04f) return;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale * TooltipManager.getFlipScale(), scale);
        graphics.fakeItem(stack, -8, -8);
        pose.popMatrix();
    }

    private boolean hasDurabilityBar() {
        var theme = Config.get().theme;
        return stack.isDamageableItem() && (showIcon || theme != TooltipTheme.ASTRA && theme != TooltipTheme.COZY);
    }

    private int getIconGap() {
        return Config.get().theme == TooltipTheme.ASTRA || Config.get().theme == TooltipTheme.COZY ? 7
                : Config.get().theme == TooltipTheme.SIGIL ? 10 : 5;
    }

    private int getModelOffset() {
        if (splitOffset > 0 || vanilla) return 0;
        return Math.min((height - modelHeight) / 2, 8);
    }

    private int getHeaderHeight(Font font) {
        return showIcon ? iconSize : title.getHeight(font) - 1;
    }
}
