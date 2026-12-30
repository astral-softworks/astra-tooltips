package dev.astra.tooltips;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.List;

public final class Card implements ClientTooltipComponent {

    static final int BADGE = 24;
    private static final int SMALLEST = 40;

    private final ItemStack stack;
    private final List<Strand> effects;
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
    private final int window;
    private final int overflow;
    private final int clear;
    private final List<Spot> spots;
    private int extra;

    private Card(ItemStack stack, List<ClientTooltipComponent> lines, Font font, Config config, boolean models) {
        this.stack = stack;
        effects = config.enchantEffects ? Effects.of(stack) : List.of();
        int start = lines.size() > 2 && lines.get(1) instanceof ClientTextTooltip && lines.get(1).getWidth(font) == 0 ? 2 : 1;
        vanilla = config.theme == Theme.VANILLA;
        var rest = lines.subList(start, lines.size());
        body = Tags.enchantments(stack, vanilla && !Minecraft.getInstance().hasShiftDown() ? Tags.withoutStats(rest) : rest, effects, vanilla);
        boolean hidden = config.hideRarity.hides(stack.getItem() instanceof BlockItem);
        rarity = vanilla && !hidden ? Tags.rarity(stack, Kind.of(stack)) : null;
        type = vanilla ? Tags.type(stack) : null;
        title = vanilla
                ? ClientTooltipComponent.create(stack.getStyledHoverName().copy().withStyle(style -> style.withColor(0xFFFFFF)).getVisualOrderText())
                : lines.getFirst();
        solid = models && config.preview && !config.flat && Preview.has(stack);
        icon = !vanilla && config.icon;
        boolean astra = config.theme == Theme.ASTRA;
        badge = astra ? BADGE : 20;
        gap = astra ? 11 : 5;
        label = config.theme == Theme.JADE || vanilla || hidden ? null : Component.translatable("astra_tooltips.rarity." + stack.getRarity().getSerializedName());
        int content = header(font);
        if (!body.isEmpty()) content += gap;
        else if (durability()) content += gap / 2 + 2;
        for (var line : body) content += line.getHeight(font);
        head = !vanilla || !config.preview || solid && config.separate ? 0 : solid ? 40 : 22;
        if (vanilla) {
            content = (head > 0 ? head : -2) + 20 + Tags.height();
            for (var line : body) content += line.getHeight(font);
        }

        int full = total(body, font);
        window = Math.min(full, Math.max(33, limit(config) - (content - full)));
        overflow = full - window;
        content -= overflow;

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
        clear = vanilla ? 0 : inset + header(font) + gap;
        spots = findSpots(font);
    }

    private static int kind(int color) {
        return Painter.mix(color, 0x000000, 0.12f);
    }

    public static List<ClientTooltipComponent> wrap(ItemStack stack, List<ClientTooltipComponent> lines, Font font) {
        return wrap(stack, lines, font, true);
    }

    static List<ClientTooltipComponent> wrap(ItemStack stack, List<ClientTooltipComponent> lines, Font font, boolean models) {
        var config = Config.get();
        if (stack.isEmpty() || lines.getFirst() instanceof Card) return lines;
        boolean plain = !config.icon && !config.preview && config.theme != Theme.VANILLA && config.hideRarity == Config.HideRarity.NOTHING
                && !(config.enchantEffects && !EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty());
        if (plain && total(lines, font) <= limit(config)) return lines;
        return List.of(new Card(stack, List.copyOf(lines), font, config, models));
    }

    private static int total(List<ClientTooltipComponent> lines, Font font) {
        int height = 0;
        for (var line : lines) height += line.getHeight(font);
        return height;
    }

    private static int limit(Config config) {
        int screen = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        return Math.min(Math.round(screen * config.maxHeight), screen - 28);
    }

    List<Strand> effects() {
        return effects;
    }

    /** A place without text for one enchantment's scene, by its center and measured from the text's left edge. */
    record Spot(float x, float y, int size) {
    }

    List<Spot> spots() {
        return spots;
    }

    // One free place for each scene, all as big as possible. A crowded card grows a little to make room.
    private List<Spot> findSpots(Font font) {
        int count = effects.size();
        if (count == 0) return List.of();
        for (extra = 0; extra <= (vanilla ? 48 : 28); extra += 4) {
            for (int size = 28; size >= 18; size -= 2) {
                var found = place(font, size, count);
                if (found.size() == count) return found;
            }
        }
        extra = 0;
        var best = List.<Spot>of();
        for (int size = 22; size >= 14; size -= 2) {
            var found = place(font, size, count);
            if (found.size() > best.size()) best = found;
        }
        return best;
    }

    private List<Spot> place(Font font, int size, int count) {
        int width = getWidth(font) - side;
        int top = vanilla ? (head > 0 ? head : -2) + 19 : clear;
        // The tags below the lines count as one more line.
        int room = window + (vanilla ? 11 : 0);
        var found = new ArrayList<Spot>();
        for (int column = 0; column < width && found.size() < count; column += 2) {
            for (int from = -3; from <= room - size + 3 && found.size() < count; from++) {
                int taken = 0;
                int line = 0;
                for (var part : body) {
                    int next = line + part.getHeight(font);
                    // Scrolling moves every line past the place.
                    if (overflow > 0 || line < from + size - 2 && next > from + 3) taken = Math.max(taken, part.getWidth(font));
                    line = next;
                }
                if (vanilla && window < from + size - 1) taken = Math.max(taken, tags(font));
                float right = width + 3 - column - size / 2f;
                float middle = top + from + size / 2f;
                float edge = vanilla ? (width + taken) / 2f : taken;
                if (right - size / 2f < edge + 2) continue;
                if (free(found, right, middle, size)) found.add(new Spot(right, middle, size));
                // Centered text leaves the same room on the left.
                if (vanilla && found.size() < count && free(found, width - right, middle, size)) found.add(new Spot(width - right, middle, size));
            }
        }
        return found;
    }

    private static boolean free(List<Spot> taken, float x, float y, int size) {
        for (var spot : taken) if (Math.abs(spot.x - x) < size && Math.abs(spot.y - y) < size) return false;
        return true;
    }

    /** Where the lines below the title start. */
    int clear() {
        return clear;
    }

    int overflow() {
        return overflow;
    }

    int side() {
        return side;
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
        if (vanilla) width = Math.max(width, tags(font));
        width += extra;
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
        lines(graphics, font, x, y, width, false);
    }

    private void lines(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, boolean centered) {
        float scroll = overflow > 0 ? Tooltips.scrolled() : 0;
        if (overflow > 0) {
            graphics.enableScissor(x - 1, y, x + width + 1, y + window);
            graphics.pose().pushMatrix();
            graphics.pose().translate(0, -scroll);
        }
        int line = y;
        for (var part : body) {
            part.extractText(graphics, font, centered ? x + (width - part.getWidth(font)) / 2 : x, line);
            line += part.getHeight(font);
        }
        if (overflow <= 0) return;
        graphics.pose().popMatrix();
        graphics.disableScissor();
        int thumb = Math.max(6, window * window / (window + overflow));
        int top = y + Math.round((window - thumb) * Math.clamp(scroll / overflow, 0, 1));
        graphics.fill(x + width + 1, y, x + width + 2, y + window, Tooltips.fade(0x30FFFFFF));
        graphics.fill(x + width + 1, top, x + width + 2, top + thumb, Tooltips.fade(0xFF000000 | Painter.mix(Tooltips.color(), 0xFFFFFF, 0.3f)));
    }

    private void images(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height, boolean centered) {
        if (Tooltips.closing()) return;
        float scroll = overflow > 0 ? Tooltips.scrolled() : 0;
        if (overflow > 0) {
            graphics.enableScissor(x - 1, y, x + width + 1, y + window);
            graphics.pose().pushMatrix();
            graphics.pose().translate(0, -scroll);
        }
        int line = y;
        for (var part : body) {
            part.extractImage(font, centered ? x + (width - part.getWidth(font)) / 2 : x, line, width, height, graphics);
            line += part.getHeight(font);
        }
        if (overflow <= 0) return;
        graphics.pose().popMatrix();
        graphics.disableScissor();
    }

    private int tags(Font font) {
        return Tags.width(font, type) + (rarity == null ? 0 : Tags.width(font, rarity) + 2);
    }

    private void banner(GuiGraphicsExtractor graphics, Font font, int x, int y, int width) {
        int shown = shownHead();
        y += shown > 0 ? shown : -2;
        title.extractText(graphics, font, x + (width - title.getWidth(font)) / 2, y + 4);
        y += 19;
        lines(graphics, font, x, y, width, true);
        y += window;
        int left = x + (width - tags(font)) / 2;
        if (rarity != null) {
            Tags.draw(graphics, font, rarity, left, y + 1, kind(Tooltips.color()));
            left += Tags.width(font, rarity) + 2;
        }
        Tags.draw(graphics, font, type, left, y + 1, 0x3A3450);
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
        if (icon) item(graphics, x + badge / 2f, y + badge / 2f, itemPop());
        y += header(font) + gap;
        images(graphics, font, x, y, width - side, height, false);
    }

    private void pictures(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height) {
        width = getWidth(font) - side;
        int shown = shownHead();
        if (head > 0 && shown > 0) {
            if (solid) Preview.draw(graphics, x + (width - shown) / 2, y, shown, shown, previewPop(), Util.getMillis());
            else item(graphics, x + width / 2, y + shown / 2, itemPop());
        }
        y += (shown > 0 ? shown : -2) + 19;
        images(graphics, font, x, y, width, height, true);
    }

    private int shownHead() {
        return Math.max(0, head + Tooltips.headShift());
    }

    private float itemPop() {
        return Config.get().popup ? Tooltips.pop(0, 300) : Tooltips.still();
    }

    private float previewPop() {
        return Config.get().popup ? Tooltips.pop(60, 380) : Tooltips.still();
    }

    private void item(GuiGraphicsExtractor graphics, float x, float y, float scale) {
        var theme = Config.get().theme;
        if (theme == Theme.DUNGEONS || theme == Theme.BEDROCK) scale = Math.min(scale, 1.05f) * 0.75f;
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
