package dev.astra.tooltips;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class Card implements ClientTooltipComponent {

    static final int BADGE = 24;
    private static final int SMALLEST = 40;

    private final ItemStack stack;
    private final ClientTooltipComponent title;
    private final List<ClientTooltipComponent> body;
    private final Component label;
    private final Component rarity;
    private final Component type;
    private final boolean icon;
    private final int modelWidth;
    private final int modelHeight;
    private final int side;
    private final int badge;
    private final int gap;
    private final int inset;
    private final int split;
    private final boolean solid;
    private final boolean vanilla;
    private final int head;
    private final int content;
    private final int height;

    private Card(ItemStack stack, List<ClientTooltipComponent> lines, Font font, Config config) {
        this.stack = stack;
        int start = lines.size() > 2 && lines.get(1) instanceof ClientTextTooltip && lines.get(1).getWidth(font) == 0 ? 2 : 1;
        vanilla = config.theme == Theme.VANILLA;
        var rest = lines.subList(start, lines.size());
        body = vanilla ? Tags.enchantments(stack, Minecraft.getInstance().hasShiftDown() ? rest : Tags.withoutStats(rest)) : rest;
        rarity = vanilla ? Tags.rarity(stack, Kind.of(stack)) : null;
        type = vanilla ? Tags.type(stack) : null;
        title = vanilla
                ? ClientTooltipComponent.create(stack.getStyledHoverName().copy().withStyle(style -> style.withColor(0xFFFFFF)).getVisualOrderText())
                : lines.getFirst();
        solid = config.preview && !config.flat && Preview.has(stack);
        icon = !vanilla && config.icon;
        boolean astra = config.theme == Theme.ASTRA;
        badge = astra ? BADGE : 20;
        gap = astra ? 11 : 5;
        label = config.theme == Theme.JADE || vanilla ? null : Component.translatable("astra_tooltips.rarity." + stack.getRarity().getSerializedName());
        int content = header(font);
        if (!body.isEmpty()) content += gap;
        else if (durability()) content += gap / 2 + 2;
        for (var line : body) content += line.getHeight(font);
        head = !vanilla || !config.preview || solid && config.separate ? 0 : solid ? 40 : 22;
        if (vanilla) {
            content = (head > 0 ? head : -2) + 20 + Tags.height();
            for (var line : body) content += line.getHeight(font);
        }

        boolean model = solid;
        boolean separate = model && config.separate;
        boolean centered = config.theme == Theme.DUNGEONS || config.theme == Theme.BEDROCK;
        modelHeight = vanilla && !separate ? head : Math.clamp(content, SMALLEST, Preview.HEIGHT);
        modelWidth = vanilla && !separate ? head : Preview.WIDTH * modelHeight / Preview.HEIGHT | (separate && centered ? 1 : 0);
        int padding = astra || vanilla ? 7 : 4;
        side = model && (separate || !vanilla) ? modelWidth + (separate ? padding * 2 + 7 : astra ? 7 : 4) : 0;
        split = separate ? side : 0;
        this.content = content;
        height = side > 0 ? Math.max(content, modelHeight) : content;
        inset = separate || vanilla ? 0 : (height - content) / 2;
    }

    private static int kind(int color) {
        return Painter.mix(color, 0x000000, 0.12f);
    }

    public static List<ClientTooltipComponent> wrap(ItemStack stack, List<ClientTooltipComponent> lines, Font font) {
        var config = Config.get();
        if (stack.isEmpty() || !config.icon && !config.preview && config.theme != Theme.VANILLA) return lines;
        if (lines.getFirst() instanceof Card) return lines;
        return List.of(new Card(stack, List.copyOf(lines), font, config));
    }

    int split() {
        return split;
    }

    int head() {
        return head;
    }

    int content() {
        return content;
    }

    int modelWidth() {
        return modelWidth;
    }

    int modelHeight() {
        return modelHeight;
    }

    public int focusX() {
        return side > 0 ? modelWidth / 2 : badge / 2;
    }

    public int focusY() {
        return side > 0 ? lift() + modelHeight / 2 : badge / 2;
    }

    @Override
    public int getHeight(Font font) {
        return height + 2;
    }

    @Override
    public int getWidth(Font font) {
        int width = title.getWidth(font);
        if (icon) {
            if (label != null) width = Math.max(width, font.width(label));
            width += badge + space();
        }
        if (vanilla) width = Math.max(width + 8, Math.max(head + 4, 48));
        for (var line : body) width = Math.max(width, line.getWidth(font));
        if (rarity != null) width = Math.max(width, Tags.width(font, rarity) + 2 + Tags.width(font, type));
        if (Config.get().theme != Theme.DUNGEONS && Config.get().theme != Theme.BEDROCK) return width + side;
        return split > 0 ? (width | 1) + side : width + side | 1;
    }

    @Override
    public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        if (side > 0) Painter.stage(graphics, x, y + lift(), modelWidth, modelHeight, Tooltips.color(), Tooltips.alpha());
        x += side;
        y += inset;
        int width = getWidth(font) - side;
        if (vanilla) {
            banner(graphics, font, x, y, width);
            return;
        }
        if (icon) {
            Painter.slot(graphics, x, y, Tooltips.color(), Tooltips.alpha());
            int text = x + badge + space();
            int middle = y + badge / 2;
            title.extractText(graphics, font, text, label == null ? middle - 4 : middle - 9);
            if (label != null) graphics.text(font, label, text, middle + 1, 0xFF000000 | Painter.mix(Tooltips.color(), 0xB8B8C4, 0.45f));
        } else {
            title.extractText(graphics, font, x, y);
        }
        if (body.isEmpty() && !durability()) return;
        y += header(font);
        Painter.divider(graphics, x, y + gap / 2, width, Tooltips.color(), Tooltips.alpha());
        y += gap;
        for (var line : body) {
            line.extractText(graphics, font, x, y);
            y += line.getHeight(font);
        }
    }

    private void banner(GuiGraphicsExtractor graphics, Font font, int x, int y, int width) {
        y += head > 0 ? head : -2;
        title.extractText(graphics, font, x + (width - title.getWidth(font)) / 2, y + 4);
        y += 19;
        for (var line : body) {
            line.extractText(graphics, font, x + (width - line.getWidth(font)) / 2, y);
            y += line.getHeight(font);
        }
        int first = Tags.width(font, rarity);
        int left = x + (width - first - 2 - Tags.width(font, type)) / 2;
        Tags.draw(graphics, font, rarity, left, y + 1, kind(Tooltips.color()));
        Tags.draw(graphics, font, type, left + first + 2, y + 1, 0x3A3450);
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        if (side > 0) Preview.draw(graphics, x, y + lift(), modelWidth, modelHeight, previewPop(), Util.getMillis());
        x += side;
        y += inset;
        if (vanilla) {
            pictures(graphics, font, x, y, width - side, height);
            return;
        }
        if (icon) item(graphics, x + badge / 2f, y + badge / 2f, Tooltips.pop(0, 300));
        y += header(font) + gap;
        for (var line : body) {
            if (!Tooltips.closing()) line.extractImage(font, x, y, width - side, height, graphics);
            y += line.getHeight(font);
        }
    }

    private void pictures(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height) {
        width = getWidth(font) - side;
        if (head > 0) {
            if (solid) Preview.draw(graphics, x + (width - head) / 2, y, head, head, previewPop(), Util.getMillis());
            else item(graphics, x + width / 2, y + head / 2, Config.get().popup ? Tooltips.pop(0, 300) : Tooltips.still());
        }
        y += (head > 0 ? head : -2) + 19;
        for (var line : body) {
            if (!Tooltips.closing()) line.extractImage(font, x + (width - line.getWidth(font)) / 2, y, width, height, graphics);
            y += line.getHeight(font);
        }
    }

    private float previewPop() {
        return Config.get().popup ? Tooltips.pop(60, 380) : Tooltips.still();
    }

    private void item(GuiGraphicsExtractor graphics, float x, float y, float scale) {
        if (scale <= 0.04f) return;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        graphics.fakeItem(stack, -8, -8);
        pose.popMatrix();
    }

    private boolean durability() {
        return Config.get().theme == Theme.ASTRA && icon && stack.isDamageableItem();
    }

    private int space() {
        return badge == BADGE ? 7 : 5;
    }

    private int lift() {
        if (split > 0 || vanilla) return 0;
        return Math.min((height - modelHeight) / 2, 8);
    }

    private int header(Font font) {
        return icon ? badge : title.getHeight(font) - 1;
    }
}
