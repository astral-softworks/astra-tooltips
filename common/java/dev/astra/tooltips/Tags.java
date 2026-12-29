package dev.astra.tooltips;

import dev.astra.tooltips.mixin.TextTooltipAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class Tags {

    static final int HEIGHT = 9;
    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final String[] GLYPHS = {
            "010101111101101", "110101110101110", "011100100100011", "110101101101110", "111100110100111",
            "111100110100100", "011100101101011", "101101111101101", "111010010010111", "001001001101010",
            "101101110101101", "100100100100111", "101111111101101", "110101101101101", "010101101101010",
            "110101110100100", "010101101110011", "110101110101101", "011100010001110", "111010010010010",
            "101101101101111", "101101101101010", "101101111111101", "101101010101101", "101101010010010",
            "111001010100111",
            "111101101101111", "010110010010111", "110001010100111", "110001010001110", "101101111001001",
            "111100110001110", "011100111101111", "111001010010010", "111101111101111", "111101111001110"};
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    static List<ClientTooltipComponent> enchantments(ItemStack stack, List<ClientTooltipComponent> lines) {
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        var result = new ArrayList<>(lines);
        for (int i = 0; i < result.size(); i++) {
            if (!(result.get(i) instanceof ClientTextTooltip line)) continue;
            var text = new StringBuilder();
            ((TextTooltipAccessor) line).astra$text().accept((index, style, point) -> {
                text.appendCodePoint(point);
                return true;
            });
            for (var entry : enchantments.entrySet()) {
                var holder = entry.getKey();
                int level = entry.getIntValue();
                if (level == 1 && holder.value().getMaxLevel() == 1) continue;
                var full = Enchantment.getFullname(holder, level);
                if (!full.getString().contentEquals(text)) continue;
                var name = holder.value().description().copy().withStyle(full.getStyle());
                result.set(i, new Level(name, level));
                break;
            }
        }
        return result;
    }

    static Component rarity(ItemStack stack, Kind kind) {
        return Component.translatable("astra_tooltips.rarity." + (kind == Kind.CURSED ? "cursed" : stack.getRarity().getSerializedName()));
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

    static int width(Font font, Component label) {
        var text = label.getString().toUpperCase(Locale.ROOT);
        return (pixel(text) ? text.length() * 4 - 1 : font.width(label)) + 4;
    }

    static void draw(GuiGraphicsExtractor graphics, Font font, Component label, int x, int y, int color) {
        int width = width(font, label);
        int back = Tooltips.fade(0xFF000000 | color);
        graphics.fill(x + 1, y, x + width - 1, y + HEIGHT, back);
        graphics.fill(x, y + 1, x + 1, y + HEIGHT - 1, back);
        graphics.fill(x + width - 1, y + 1, x + width, y + HEIGHT - 1, back);
        var text = label.getString().toUpperCase(Locale.ROOT);
        if (!pixel(text)) {
            graphics.text(font, label, x + 2, y, 0xFFFFFFFF, false);
            return;
        }
        int white = Tooltips.fade(0xFFFFFFFF);
        for (int i = 0; i < text.length(); i++) {
            int index = LETTERS.indexOf(text.charAt(i));
            if (index < 0) continue;
            for (int p = 0; p < 15; p++) {
                if (GLYPHS[index].charAt(p) != '1') continue;
                int px = x + 2 + i * 4 + p % 3;
                int py = y + 2 + p / 3;
                graphics.fill(px, py, px + 1, py + 1, white);
            }
        }
    }

    private static boolean pixel(String text) {
        return text.chars().allMatch(v -> v == ' ' || LETTERS.indexOf(v) >= 0);
    }

    private record Level(Component name, int level) implements ClientTooltipComponent {

        private Component number() {
            return Component.literal(level > 0 && level < ROMAN.length ? ROMAN[level] : Integer.toString(level));
        }

        @Override
        public int getHeight(Font font) {
            return 11;
        }

        @Override
        public int getWidth(Font font) {
            return font.width(name) + 4 + width(font, number());
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            graphics.text(font, name, x, y + 1, 0xFFFFFFFF);
            int color = level >= 5 ? 0xD63A3F : level == 4 ? 0x8E4BD0 : level == 3 ? 0x3A62D8 : 0x43A53C;
            draw(graphics, font, number(), x + font.width(name) + 4, y, color);
        }
    }
}
