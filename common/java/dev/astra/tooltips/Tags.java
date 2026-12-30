package dev.astra.tooltips;

import dev.astra.tooltips.mixin.TextTooltipAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

final class Tags {

    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String[] GLYPHS = {
            ".###. #...# ##### #...# #...#", "####. #...# ####. #...# ####.", ".#### #.... #.... #.... .####",
            "####. #...# #...# #...# ####.", "##### #.... ####. #.... #####", "##### #.... ####. #.... #....",
            ".#### #.... #..## #...# .###.", "#...# #...# ##### #...# #...#", "### .#. .#. .#. ###",
            "..### ...#. ...#. #..#. .##..", "#...# #..#. ###.. #..#. #...#", "#.... #.... #.... #.... #####",
            "#...# ##.## #.#.# #...# #...#", "#...# ##..# #.#.# #..## #...#", ".###. #...# #...# #...# .###.",
            "####. #...# ####. #.... #....", ".###. #...# #.#.# #..#. .##.#", "####. #...# ####. #..#. #...#",
            ".#### #.... .###. ....# ####.", "##### ..#.. ..#.. ..#.. ..#..", "#...# #...# #...# #...# .###.",
            "#...# #...# .#.#. .#.#. ..#..", "#...# #...# #.#.# ##.## #...#", "#...# .#.#. ..#.. .#.#. #...#",
            "#...# .#.#. ..#.. ..#.. ..#..", "##### ...#. ..#.. .#... #####"};
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    static int height() {
        return 9;
    }

    /** Gives every enchantment that has a strand of light the color of that strand, and big levels in the vanilla theme. */
    static List<ClientTooltipComponent> enchantments(ItemStack stack, List<ClientTooltipComponent> lines, List<Strand> strands, boolean vanilla) {
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        var result = new ArrayList<>(lines);
        for (int i = 0; i < result.size(); i++) {
            if (!(result.get(i) instanceof ClientTextTooltip line)) continue;
            var text = read(line);
            for (var entry : enchantments.entrySet()) {
                var holder = entry.getKey();
                int level = entry.getIntValue();
                var full = Enchantment.getFullname(holder, level);
                if (!full.getString().equals(text)) continue;
                int strand = 0;
                while (strand < strands.size() && !strands.get(strand).id().equals(Effects.id(holder))) strand++;
                boolean flows = strand < strands.size();
                if (vanilla && (level != 1 || holder.value().getMaxLevel() != 1)) {
                    var name = holder.value().description().copy().withStyle(full.getStyle()).getVisualOrderText();
                    result.set(i, new Level(flows ? flowing(name, strands.get(strand), strand) : name, level));
                } else if (flows) {
                    result.set(i, new Flowing(flowing(((TextTooltipAccessor) line).astra$text(), strands.get(strand), strand)));
                }
                break;
            }
        }
        return result;
    }

    // The colors are looked up while the text is drawn, so they move.
    private static FormattedCharSequence flowing(FormattedCharSequence text, Strand strand, int k) {
        return sink -> {
            int[] letter = {0};
            return text.accept((index, style, point) -> sink.accept(index, style.withColor(strand.letter(letter[0]++, k)), point));
        };
    }

    static Component rarity(ItemStack stack, Kind kind) {
        String name = switch (kind) {
            case CURSED -> "cursed";
            case ENCHANTED -> "legendary";
            default -> stack.getRarity().getSerializedName();
        };
        return Component.translatable("astra_tooltips.rarity." + name);
    }

    static Component type(ItemStack stack) {
        var equippable = stack.get(DataComponents.EQUIPPABLE);
        String type = "item";
        if (equippable != null && equippable.slot().getType() != EquipmentSlot.Type.HAND) type = "armor";
        else if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES) || stack.is(Items.SHEARS)) type = "tool";
        else if (stack.has(DataComponents.WEAPON) || stack.is(Items.BOW) || stack.is(Items.CROSSBOW) || stack.is(Items.TRIDENT)) type = "weapon";
        else if (stack.has(DataComponents.FOOD)) type = "food";
        else if (stack.getItem() instanceof BlockItem) type = "block";
        return Component.translatable("astra_tooltips.type." + type);
    }

    static List<ClientTooltipComponent> withoutStats(List<ClientTooltipComponent> lines) {
        var headers = new HashSet<String>();
        for (var group : EquipmentSlotGroup.values()) headers.add(Component.translatable("item.modifiers." + group.getSerializedName()).getString());
        var result = new ArrayList<ClientTooltipComponent>();
        boolean stats = false;
        for (var line : lines) {
            var text = line instanceof ClientTextTooltip value ? read(value) : null;
            if (text != null && headers.contains(text)) {
                stats = true;
                if (!result.isEmpty() && result.getLast() instanceof ClientTextTooltip last && read(last).isEmpty()) result.removeLast();
                continue;
            }
            if (stats && text != null && (text.startsWith(" ") || text.startsWith("+") || text.startsWith("-"))) continue;
            stats = false;
            result.add(line);
        }
        return result;
    }

    private static String read(ClientTextTooltip line) {
        var text = new StringBuilder();
        ((TextTooltipAccessor) line).astra$text().accept((index, style, point) -> {
            text.appendCodePoint(point);
            return true;
        });
        return text.toString();
    }

    static int width(Font font, Component label) {
        var text = label.getString().toUpperCase(Locale.ROOT);
        return pixel(text) ? measure(text) + 6 : font.width(label) + 4;
    }

    private static String glyph(char letter) {
        return GLYPHS[LETTERS.indexOf(letter)];
    }

    private static int measure(String text) {
        int width = Math.max(0, text.length() - 1);
        for (int i = 0; i < text.length(); i++) width += text.charAt(i) == ' ' ? 3 : glyph(text.charAt(i)).indexOf(' ');
        return width;
    }

    static void draw(GuiGraphicsExtractor graphics, Font font, Component label, int x, int y, int color) {
        var text = label.getString().toUpperCase(Locale.ROOT);
        boolean pixel = pixel(text);
        int width = pixel ? measure(text) + 6 : font.width(label) + 4;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        fill(graphics, 1, 0, width - 1, 1, Painter.mix(color, 0xFFFFFF, 0.3f));
        fill(graphics, 0, 1, width, 8, color);
        fill(graphics, 1, 8, width - 1, 9, Painter.mix(color, 0x000000, 0.45f));
        fill(graphics, 0, 7, 1, 8, Painter.mix(color, 0x000000, 0.3f));
        fill(graphics, width - 1, 7, width, 8, Painter.mix(color, 0x000000, 0.3f));
        if (!pixel) {
            graphics.text(font, label, 2, 0, 0xFFFFFFFF, false);
        } else {
            letters(graphics, text, 3, 3, Painter.mix(color, 0x000000, 0.5f));
            letters(graphics, text, 3, 2, 0xFFFFFF);
        }
        graphics.pose().popMatrix();
    }

    private static void letters(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        for (int i = 0; i < text.length(); i++) {
            if (i > 0) x++;
            if (text.charAt(i) == ' ') {
                x += 3;
                continue;
            }
            var rows = glyph(text.charAt(i)).split(" ");
            for (int row = 0; row < rows.length; row++) {
                for (int column = 0; column < rows[row].length(); column++) {
                    if (rows[row].charAt(column) == '#') fill(graphics, x + column, y + row, x + column + 1, y + row + 1, color);
                }
            }
            x += rows[0].length();
        }
    }

    private static void fill(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int color) {
        graphics.fill(left, top, right, bottom, Tooltips.fade(0xFF000000 | color));
    }

    private static boolean pixel(String text) {
        return text.chars().allMatch(v -> v == ' ' || v >= 'A' && v <= 'Z');
    }

    private record Flowing(FormattedCharSequence text) implements ClientTooltipComponent {

        @Override
        public int getHeight(Font font) {
            return 10;
        }

        @Override
        public int getWidth(Font font) {
            return font.width(text);
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            graphics.text(font, text, x, y, 0xFFFFFFFF);
        }
    }

    private record Level(FormattedCharSequence name, int level) implements ClientTooltipComponent {

        private Component number() {
            return Component.literal(level > 0 && level < ROMAN.length ? ROMAN[level] : Integer.toString(level));
        }

        @Override
        public int getHeight(Font font) {
            return 11;
        }

        @Override
        public int getWidth(Font font) {
            return font.width(name) + 4 + font.width(number());
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            graphics.text(font, name, x, y, 0xFFFFFFFF);
            graphics.text(font, number(), x + font.width(name) + 4, y, 0xFF000000 | Painter.mix(Tooltips.color(), 0xFFFFFF, 0.45f));
        }
    }
}
