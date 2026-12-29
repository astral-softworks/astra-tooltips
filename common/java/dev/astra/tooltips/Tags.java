package dev.astra.tooltips;

import dev.astra.tooltips.mixin.TextTooltipAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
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
    private static final String SERIF_V = "##.## .#.#. .#.#. ..#.. ..#..";
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private static int scale() {
        return Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
    }

    private static int unit() {
        return Math.max(1, Math.round(scale() * 2 / 3f));
    }

    private static int units(int gui) {
        return Mth.ceil(gui * unit() / (float) scale());
    }

    static int height() {
        return units(9);
    }

    static List<ClientTooltipComponent> enchantments(ItemStack stack, List<ClientTooltipComponent> lines) {
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        var result = new ArrayList<>(lines);
        for (int i = 0; i < result.size(); i++) {
            if (!(result.get(i) instanceof ClientTextTooltip line)) continue;
            var text = read(line);
            for (var entry : enchantments.entrySet()) {
                var holder = entry.getKey();
                int level = entry.getIntValue();
                if (level == 1 && holder.value().getMaxLevel() == 1) continue;
                var full = Enchantment.getFullname(holder, level);
                if (!full.getString().equals(text)) continue;
                var name = holder.value().description().copy().withStyle(full.getStyle());
                result.set(i, new Level(name, level));
                break;
            }
        }
        return result;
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
        return width(font, label, false);
    }

    private static int width(Font font, Component label, boolean numeral) {
        var text = label.getString().toUpperCase(Locale.ROOT);
        if (!pixel(text)) return font.width(label) + 4;
        return numeral ? measure(text, true) + 4 : units(measure(text, false) + 6);
    }

    private static String glyph(char letter, boolean numeral) {
        return numeral && letter == 'V' ? SERIF_V : GLYPHS[LETTERS.indexOf(letter)];
    }

    private static int gap(String text, int i, boolean numeral) {
        return numeral && text.charAt(i - 1) == 'I' && text.charAt(i) == 'I' ? -1 : 1;
    }

    private static int measure(String text, boolean numeral) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            if (i > 0) width += gap(text, i, numeral);
            width += text.charAt(i) == ' ' ? 3 : glyph(text.charAt(i), numeral).indexOf(' ');
        }
        return width;
    }

    static void draw(GuiGraphicsExtractor graphics, Font font, Component label, int x, int y, int color) {
        draw(graphics, font, label, x, y, color, false);
    }

    private static void draw(GuiGraphicsExtractor graphics, Font font, Component label, int x, int y, int color, boolean numeral) {
        var text = label.getString().toUpperCase(Locale.ROOT);
        boolean pixel = pixel(text);
        float size = pixel && !numeral ? unit() / (float) scale() : 1;
        int measured = pixel ? measure(text, numeral) : font.width(label);
        int pad = pixel && !numeral ? 3 : 2;
        int width = measured + pad * 2;
        int base = numeral ? 7 : 8;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(size, size);
        fill(graphics, 1, 0, width - 1, 1, Painter.mix(color, 0xFFFFFF, 0.3f));
        fill(graphics, 0, 1, width, base, color);
        fill(graphics, 1, base, width - 1, base + 1, Painter.mix(color, 0x000000, 0.45f));
        fill(graphics, 0, base - 1, 1, base, Painter.mix(color, 0x000000, 0.3f));
        fill(graphics, width - 1, base - 1, width, base, Painter.mix(color, 0x000000, 0.3f));
        if (!pixel) {
            graphics.text(font, label, 2, 0, 0xFFFFFFFF, false);
        } else {
            int top = numeral ? 1 : 2;
            letters(graphics, text, numeral, pad, top + 1, Painter.mix(color, 0x000000, 0.5f));
            letters(graphics, text, numeral, pad, top, 0xFFFFFF);
        }
        graphics.pose().popMatrix();
    }

    private static void letters(GuiGraphicsExtractor graphics, String text, boolean numeral, int x, int y, int color) {
        for (int i = 0; i < text.length(); i++) {
            if (i > 0) x += gap(text, i, numeral);
            if (text.charAt(i) == ' ') {
                x += 3;
                continue;
            }
            var rows = glyph(text.charAt(i), numeral).split(" ");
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

    private record Level(Component name, int level) implements ClientTooltipComponent {

        private Component number() {
            return Component.literal(level > 0 && level < ROMAN.length ? ROMAN[level] : Integer.toString(level));
        }

        @Override
        public int getHeight(Font font) {
            return 10;
        }

        @Override
        public int getWidth(Font font) {
            return font.width(name) + 3 + width(font, number(), true);
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            graphics.text(font, name, x, y + 1, 0xFFFFFFFF);
            int color = level >= 5 ? 0xE0303A : level == 4 ? 0x9A55F5 : level == 3 ? 0x3F6BE8 : 0x4FB82E;
            draw(graphics, font, number(), x + font.width(name) + 3, y + 1, color, true);
        }
    }
}
