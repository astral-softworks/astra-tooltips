package dev.astra.tooltips;

import dev.astra.tooltips.mixin.GraphicsAccessor;
import dev.astra.tooltips.mixin.TextTooltipAccessor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Style;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientBundleTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Card implements ClientTooltipComponent {

    static final int BADGE = 24;
    private static final int SMALLEST = 40;
    // Text past this wraps, so that long lore does not stretch the card across the screen.
    private static final int WIDEST = 200;
    // Enhanced Vanilla: the bar and the room under it.
    private static final int BAR = 9;
    // Enhanced Vanilla: the title, the line under it, the tags and the room under them.
    private static final int HEADING = 27;

    // Legendary Tooltips centres the name with spaces for its own frame.
    private static final boolean CENTRED_ELSEWHERE =
            Card.class.getClassLoader().getResource("com/anthonyhilyard/legendarytooltips/LegendaryTooltips.class") != null;

    // What the card over a dropped item adds after the name, for the themes that write the name themselves.
    static String more = "";

    private final ItemStack stack;
    private final ClientTooltipComponent title;
    private final List<ClientTooltipComponent> body;
    private final Component label;
    private final int stars;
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
    private final int heading;
    private final int lead;
    private final int content;
    private final int height;
    private final int window;
    private final int overflow;

    private Card(ItemStack stack, List<ClientTooltipComponent> lines, Font font, Config config, boolean models, boolean brief) {
        this.stack = stack;
        int start = lines.size() > 2 && lines.get(1) instanceof ClientTextTooltip && lines.get(1).getWidth(font) == 0 ? 2 : 1;
        vanilla = config.theme == Theme.VANILLA;
        var rest = lines.subList(start, lines.size());
        var named = Tags.enchantments(stack, rest, config.enchantEffects, vanilla);
        boolean sigil = config.theme == Theme.SIGIL;
        var iconed = config.statIcons && !sigil ? Stats.icons(named) : named;
        // The hotbar card has no models and keeps to the item itself.
        var all = wrapped(models ? Contents.add(stack, iconed) : iconed, font);
        body = sigil ? Sigil.body(all, stack, font) : all;
        boolean hidden = brief || config.hideRarity.hides(stack.getItem() instanceof BlockItem);
        rarity = vanilla && !hidden ? Tags.rarity(Kind.of(stack)) : null;
        type = vanilla && !brief ? Tags.type(stack) : null;
        boolean cozy = config.theme == Theme.COZY;
        int ink = cozy ? config.color(Cozy.Part.TITLE) : 0xFFFFFF;
        // Names wear their rank's color, not the game's, so that the card says one thing. Jade's theme has no rank colors.
        boolean ranked = config.theme != Theme.JADE && !cozy && (Kind.of(stack) != Kind.COMMON || sigil);
        if (ranked) ink = Painter.mix(sigil ? Sigil.color(stack, Kind.of(stack)) : config.color(Kind.of(stack)), 0xFFFFFF, sigil ? 0.5f : 0.2f);
        int tint = ink;
        title = vanilla || cozy || ranked
                ? ClientTooltipComponent.create(stack.getStyledHoverName().copy().append(more).withStyle(style -> style.withColor(tint)).getVisualOrderText())
                : CENTRED_ELSEWHERE ? ClientTooltipComponent.create(stack.getStyledHoverName().copy().append(more).getVisualOrderText()) : lines.getFirst();
        var view = config.view();
        solid = models && (view == Config.View.MODEL || view == Config.View.SPLIT) && Preview.has(stack);
        icon = !vanilla && config.icon;
        boolean astra = config.theme == Theme.ASTRA || cozy;
        badge = config.theme == Theme.JADE ? 20 : BADGE;
        boolean bar = !astra && durability();
        // A bar sits with as much room above it as below.
        gap = sigil ? 20 : durability() ? 13 : astra ? 11 : config.theme == Theme.JADE ? 5 : 9;
        // Enchantments carry empty rows above their letters. The first line moves up by them, to start where plain text does.
        lead = !body.isEmpty() && body.getFirst().getHeight(font) == Letters.HEIGHT ? Letters.ABOVE : 0;
        stars = hidden ? 0 : Kind.stars(stack);
        label = config.theme == Theme.JADE || vanilla || hidden ? null
                // Sigil names what the item is; its colors already say the rank.
                : sigil ? Component.literal(Tags.type(stack).getString().toUpperCase(Locale.ROOT))
                : Component.translatable("astra_tooltips.rarity." + Kind.of(stack).id());
        int content = header(font);
        if (!body.isEmpty()) content += gap;
        else if (durability()) content += sigil ? 15 : gap / 2 + 3;
        content -= lead;
        for (var line : body) content += line.getHeight(font);
        // A bundle ends in empty rows of its own. What is left under its bar matches the room beside it.
        int tail = !body.isEmpty() && body.getLast() instanceof ClientBundleTooltip ? 3 - Painter.bundleInset() : 0;
        content -= tail;
        // A line of text carries empty rows under its letters, which would make the bottom look deeper than the top.
        if (!body.isEmpty()) content -= 1;
        else if (bar && config.theme == Theme.BEDROCK) content += 1;
        // Tooltips keep to the frame alone unless the item is asked for. The hotbar card always shows it.
        boolean bare = models && (view == Config.View.OFF || view == Config.View.SPLIT);
        head = !vanilla || bare ? 0 : solid ? 40 : 22;
        heading = type != null ? HEADING : durability() ? 16 : 9;
        if (vanilla) {
            // Keeps as much room under the last thing on the card as there is above the name.
            content = head + drop(head) + heading + (durability() ? BAR : 0);
            if (!body.isEmpty()) content += 2 - lead - tail;
            else if (heading == 9) content += 1;
            for (var line : body) content += line.getHeight(font);
        }

        int full = total(body, font);
        window = Math.min(full, Math.max(33, limit(config) - (content - full)));
        overflow = full - window;
        content -= overflow;

        boolean model = solid;
        boolean separate = model && view == Config.View.SPLIT;
        boolean centered = config.theme == Theme.DUNGEONS || config.theme == Theme.BEDROCK;
        modelHeight = vanilla && !separate ? head : Math.clamp(content, SMALLEST, Preview.HEIGHT);
        modelWidth = vanilla && !separate ? head : Preview.WIDTH * modelHeight / Preview.HEIGHT | (separate && centered ? 1 : 0);
        int padding = Painter.padX();
        side = model && (separate || !vanilla) ? modelWidth + (separate ? padding * 2 + 7 : sigil ? 9 : astra ? 4 : 2) : 0;
        split = separate ? side : 0;
        this.content = content;
        height = side > 0 ? Math.max(content, modelHeight) : content;
        inset = separate || vanilla ? 0 : (height - content) / 2;
    }

    private static List<ClientTooltipComponent> wrapped(List<ClientTooltipComponent> lines, Font font) {
        var result = new ArrayList<ClientTooltipComponent>();
        for (var line : lines) {
            if (!(line instanceof ClientTextTooltip) || line.getWidth(font) <= WIDEST) {
                result.add(line);
                continue;
            }
            var text = Component.empty();
            ((TextTooltipAccessor) line).astra$text().accept((index, style, point) -> {
                text.append(Component.literal(Character.toString(point)).withStyle(style));
                return true;
            });
            // Lines that carry on keep the indent of the first, as spell descriptions have.
            var string = text.getString();
            var indent = string.substring(0, string.length() - string.stripLeading().length());
            var parts = font.split(text, WIDEST - font.width(indent));
            for (int i = 0; i < parts.size(); i++) {
                result.add(ClientTooltipComponent.create(i == 0 ? parts.get(i) : FormattedCharSequence.composite(FormattedCharSequence.forward(indent, Style.EMPTY), parts.get(i))));
            }
        }
        return result;
    }

    private static int kind(int color) {
        return Painter.mix(color, 0x000000, 0.12f);
    }

    public static List<ClientTooltipComponent> wrap(ItemStack stack, List<ClientTooltipComponent> lines, Font font) {
        return wrap(stack, lines, font, true, false);
    }

    /** The hotbar card has no models, and is brief until it is asked for more. */
    static List<ClientTooltipComponent> wrap(ItemStack stack, List<ClientTooltipComponent> lines, Font font, boolean models, boolean brief) {
        var config = Config.get();
        if (stack.isEmpty() || lines.getFirst() instanceof Card) return lines;
        // Legendary Tooltips puts its own model and spacing among the lines, which would pass for the name.
        if (lines.stream().anyMatch(Card::foreign)) lines = lines.stream().filter(line -> !foreign(line)).toList();
        boolean plain = !config.icon && config.view() == Config.View.OFF && config.theme != Theme.VANILLA && config.theme != Theme.COZY && config.hideRarity == Config.HideRarity.NOTHING
                && !(config.theme != Theme.ASTRA && stack.isDamageableItem())
                && !(config.statIcons && stack.has(DataComponents.ATTRIBUTE_MODIFIERS) && !stack.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().isEmpty())
                && !(models && Contents.has(stack))
                && !(config.enchantEffects && !EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty());
        if (plain && total(lines, font) <= limit(config)) return lines;
        return List.of(new Card(stack, List.copyOf(lines), font, config, models, brief));
    }

    private static boolean foreign(ClientTooltipComponent line) {
        return line.getClass().getName().startsWith("com.anthonyhilyard.legendarytooltips.");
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

    ItemStack stack() {
        return stack;
    }

    int overflow() {
        return overflow;
    }

    boolean solid() {
        return solid;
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

    /** Whether the panel itself carries the item, rather than a slot on it. */
    boolean staged() {
        return side > 0 || vanilla;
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
            if (label != null) width = Math.max(width, font.width(label) + Tags.starsWidth(stars) + (Config.get().theme == Theme.SIGIL ? 12 : 0));
            // Jade has no slot, so its item needs no more room on the left than the name gets on the right.
            width += badge + space() + (Config.get().theme == Theme.JADE ? 2 : 0);
        }
        if (vanilla) width = Math.max(width, Math.max(head + 4, 72));
        for (var line : body) width = Math.max(width, line.getWidth(font));
        if (type != null) width = Math.max(width, tags(font));
        if (Config.get().theme == Theme.SIGIL) width = Math.max(width, 104);
        if (Config.get().theme != Theme.DUNGEONS && Config.get().theme != Theme.BEDROCK) return width + side;
        return split > 0 ? (width | 1) + side : width + side | 1;
    }

    @Override
    public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        boolean sigil = Config.get().theme == Theme.SIGIL;
        if (side > 0 && sigil) Sigil.stage(graphics, stack, x, y + lift(), modelWidth, modelHeight, Tooltips.color(), Tooltips.alpha());
        else if (side > 0) Painter.stage(graphics, x, y + lift(), modelWidth, modelHeight, Tooltips.color(), Tooltips.alpha());
        x += side;
        y += inset;
        int width = getWidth(font) - side;
        if (vanilla) {
            banner(graphics, font, x, y, width);
            return;
        }
        if (icon) {
            if (sigil) Sigil.slot(graphics, stack, x, y, Tooltips.color(), Tooltips.alpha());
            else Painter.slot(graphics, x, y, Tooltips.color(), Tooltips.alpha());
            if (side == 0 && !Tooltips.old() && !sigil) {
                int room = Painter.padX();
                Painter.about(stack);
                Painter.shine(graphics, Kind.of(stack), Tooltips.color(), x + badge / 2f, y + badge / 2f, x - room, y - room, x + width + room, y + content + room, Tooltips.alpha(), Tooltips.now());
            }
            int text = x + badge + space();
            int middle = y + badge / 2;
            title.extractText(graphics, font, text, label == null ? middle - 4 : sigil ? y + 2 : middle - 9);
            if (label != null && sigil) Sigil.tag(graphics, font, stack, label, text, y + 14);
            else if (label != null) graphics.text(font, label, text, middle + 1, 0xFF000000 | Painter.mix(Tooltips.color(), 0xB8B8C4, Config.get().theme == Theme.BEDROCK && Kind.of(stack) == Kind.COMMON ? 0.8f : 0.45f));
            if (label != null) Tags.stars(graphics, stars, text + font.width(label) + (sigil ? 14 : 3), middle + (sigil ? 4 : 2));
        } else {
            title.extractText(graphics, font, x, y);
        }
        if (body.isEmpty() && !durability()) return;
        y += header(font);
        var theme = Config.get().theme;
        if (sigil) {
            Sigil.rule(graphics, stack, x, y + 13, width, durability() ? Tooltips.level() : 1, Tooltips.color(), Tooltips.alpha());
        } else if (durability() && theme != Theme.ASTRA && theme != Theme.COZY) {
            Painter.durability(graphics, x, y + gap / 2 - 2, width, Kind.of(stack), Tooltips.color(), Tooltips.alpha());
        } else {
            Painter.divider(graphics, x, y + gap / 2, width, Tooltips.color(), Tooltips.alpha());
        }
        y += gap - lead;
        lines(graphics, font, x, y, width, false);
    }

    private void lines(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, boolean centered) {
        float scroll = overflow > 0 ? Tooltips.scrolled() : 0;
        if (overflow > 0) {
            Mesh.clip(graphics, x - 1, y, x + width + 1, y + window);
            graphics.pose().pushMatrix();
            graphics.pose().translate(0, -scroll);
        }
        int room = Config.get().theme == Theme.ASTRA || Config.get().theme == Theme.COZY || vanilla ? 6 : 2;
        Letters.bounds(x - room, x + width + room);
        int line = y;
        for (var part : body) {
            if (part instanceof Sigil.Rule) Sigil.rule(graphics, stack, x, line + 3, width, 1, Tooltips.color(), Tooltips.alpha());
            part.extractText(graphics, font, centered ? x + (width - part.getWidth(font)) / 2 : x, line);
            line += part.getHeight(font);
        }
        if (overflow <= 0) return;
        graphics.pose().popMatrix();
        Mesh.unclip(graphics);
        // The bar sits on the frame, so it goes along while the frame is still on its way to this card's size.
        float left = x + width + 1 + Tooltips.stretchX(), track = Math.max(6, window + Tooltips.stretchY());
        float thumb = Math.max(6, Tooltips.snap(track * window / (window + overflow)));
        float top = y + Tooltips.snap((track - thumb) * Math.clamp(scroll / overflow, 0, 1));
        var bar = new Mesh(graphics.pose(), new ScreenRectangle((int) left, y, 2, (int) Math.ceil(track)), Tooltips.alpha());
        bar.rect(left, y, left + 1, y + track, 0x30FFFFFF);
        bar.rect(left, top, left + 1, top + thumb, 0xFF000000 | Painter.mix(Tooltips.color(), 0xFFFFFF, 0.3f));
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(bar);
    }

    private void images(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height, boolean centered) {
        if (Tooltips.closing()) return;
        float scroll = overflow > 0 ? Tooltips.scrolled() : 0;
        if (overflow > 0) {
            Mesh.clip(graphics, x - 1, y, x + width + 1, y + window);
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
        Mesh.unclip(graphics);
    }

    /** The room the rarity tag takes in front of the type tag. */
    private int badge(Font font) {
        return rarity == null ? 0 : Tags.width(font, rarity, Tags.rarityIcon(Kind.of(stack)), stars) + 4;
    }

    private int tags(Font font) {
        return badge(font) + Tags.width(font, type, Tags.typeIcon(type));
    }

    private void banner(GuiGraphicsExtractor graphics, Font font, int x, int y, int width) {
        y += shownHead() + drop(shownHead());
        title.extractText(graphics, font, x + (width - title.getWidth(font)) / 2, y);
        if (heading > 9) Painter.divider(graphics, x - 3, y + 11, width + 6, Tooltips.color(), Tooltips.alpha());
        if (type != null) {
            // Both tags share one row, centered under the name.
            int left = x + (width - tags(font)) / 2;
            if (rarity != null) Tags.draw(graphics, font, rarity, left, y + 14, kind(Tooltips.color()), Tags.rarityIcon(Kind.of(stack)), stars);
            Tags.draw(graphics, font, type, left + badge(font), y + 14, Tags.typeColor(type), Tags.typeIcon(type));
        }
        y += heading;
        if (durability()) {
            Painter.durability(graphics, x, y, width, Kind.of(stack), Tooltips.color(), Tooltips.alpha());
            y += BAR;
        }
        lines(graphics, font, x, y - lead, width, false);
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
        y += header(font) + gap - lead;
        images(graphics, font, x, y, width - side, height, false);
    }

    private void pictures(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height) {
        width = getWidth(font) - side;
        int shown = shownHead();
        if (head > 0 && shown > 0) {
            if (solid) Preview.draw(graphics, x + (width - shown) / 2, y, shown, shown, previewPop(), Util.getMillis());
            else item(graphics, x + width / 2f, y + shown / 2f, itemPop());
        }
        y += shown + drop(shown) + heading + (durability() ? BAR : 0) - lead;
        images(graphics, font, x, y, width, height, false);
    }

    /** Keeps the name clear of the item above the card, or of the ornament on its top edge. */
    private static int drop(int head) {
        return head > 0 ? 4 : 2;
    }

    private int shownHead() {
        return Math.max(0, head + Tooltips.headShift());
    }

    private float itemPop() {
        if (!Config.get().popup) return Tooltips.still() * Tooltips.turn();
        // The item on its way out only shrinks, the one coming in bounces into place.
        return Tooltips.old() ? Tooltips.turn() : Tooltips.pop(0, 300);
    }

    private float previewPop() {
        return (Config.get().popup ? Tooltips.pop(60, 380) : Tooltips.still()) * Tooltips.take();
    }

    private void item(GuiGraphicsExtractor graphics, float x, float y, float scale) {
        var theme = Config.get().theme;
        // The pop may not push the item out of its frame.
        if (theme == Theme.DUNGEONS || theme == Theme.BEDROCK) scale = Math.min(scale, 1.05f);
        if (scale <= 0.04f) return;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale * Tooltips.flip(), scale);
        graphics.fakeItem(stack, -8, -8);
        pose.popMatrix();
    }

    private boolean durability() {
        var theme = Config.get().theme;
        // Astra and Cozy draw it as part of the header next to the icon, the others wherever the card has its divider.
        return stack.isDamageableItem() && (icon || theme != Theme.ASTRA && theme != Theme.COZY);
    }

    private int space() {
        return Config.get().theme == Theme.ASTRA || Config.get().theme == Theme.COZY ? 7 : Config.get().theme == Theme.SIGIL ? 10 : 5;
    }

    private int lift() {
        if (split > 0 || vanilla) return 0;
        return Math.min((height - modelHeight) / 2, 8);
    }

    private int header(Font font) {
        return icon ? badge : title.getHeight(font) - 1;
    }
}
