package dev.astra.tooltips;

import dev.astra.tooltips.mixin.TextTooltipAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.FormattedCharSequence;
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

    // Little 5 by 5 pictures in front of a tag's word.
    private static final String SWORD = "...## ..### #.#.. .#... #.#..";
    private static final String CHEST = "#...# ##### .###. .###. .###.";
    private static final String PICK = ".###. #.#.# ..#.. ..#.. ..#..";
    private static final String APPLE = "..#.. .#.#. ##### ##### .###.";
    private static final String CUBE = "##### #...# #...# #...# #####";
    private static final String GEM = "..#.. .###. ##### .###. ..#..";
    private static final String STAR = "..#.. ##### .###. .#.#. #...#";
    private static final String SKULL = ".###. #.#.# ##### .###. .#.#.";

    static String rarityIcon(Kind kind) {
        return kind == Kind.LEGENDARY ? STAR : kind == Kind.ANCIENT ? GEM : kind == Kind.CURSED ? SKULL : null;
    }

    private static String key(Component type) {
        var text = type.getContents() instanceof TranslatableContents value ? value.getKey() : "";
        return text.substring(text.lastIndexOf('.') + 1);
    }

    static String typeIcon(Component type) {
        return switch (key(type)) {
            case "weapon" -> SWORD;
            case "armor" -> CHEST;
            case "tool" -> PICK;
            case "food" -> APPLE;
            case "block" -> CUBE;
            default -> GEM;
        };
    }

    static int typeColor(Component type) {
        return switch (key(type)) {
            case "weapon" -> 0xD0503C;
            case "armor" -> 0x3C86C8;
            case "tool" -> 0xE8921E;
            case "food" -> 0x5E9E2E;
            case "block" -> 0x7A6A5C;
            default -> 0x7A5AB8;
        };
    }

    /** Gives the names of enchantments their own look, and big levels in the vanilla theme. */
    static List<ClientTooltipComponent> enchantments(ItemStack stack, List<ClientTooltipComponent> lines, boolean styled, boolean vanilla) {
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
                var id = styled ? EnchantText.id(holder) : null;
                if (vanilla && (level != 1 || holder.value().getMaxLevel() != 1)) {
                    result.set(i, new Level(id, holder.value().description().copy().withStyle(full.getStyle()).getVisualOrderText(), level));
                } else if (styled) {
                    result.set(i, new Styled(id, ((TextTooltipAccessor) line).astra$text()));
                }
                break;
            }
        }
        return result;
    }

    static Component rarity(Kind kind) {
        return Component.translatable("astra_tooltips.rarity." + kind.id());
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

    static String read(ClientTextTooltip line) {
        var text = new StringBuilder();
        ((TextTooltipAccessor) line).astra$text().accept((index, style, point) -> {
            text.appendCodePoint(point);
            return true;
        });
        return text.toString();
    }

    static int width(Font font, Component label, String icon) {
        return width(font, label, icon, 0);
    }

    static int width(Font font, Component label, String icon, int stars) {
        var text = label.getString().toUpperCase(Locale.ROOT);
        return (pixel(text) ? measure(text) + 6 : font.width(label) + 4) + (icon == null ? 0 : 7) + starsWidth(stars);
    }

    /** The room a row of enchantment stars takes. */
    static int starsWidth(int stars) {
        return stars == 0 ? 0 : stars * 6 + 2;
    }

    /** A row of little gold stars, five units high, with their shadow. */
    static void stars(GuiGraphicsExtractor graphics, int stars, int x, int y) {
        stars(graphics, stars, x, y, 0xFFD75E);
    }

    private static void stars(GuiGraphicsExtractor graphics, int stars, int x, int y, int color) {
        for (int i = 0; i < stars; i++) {
            picture(graphics, STAR, x + i * 6, y + 1, 0x3A2600);
            picture(graphics, STAR, x + i * 6, y, color);
        }
    }

    private static String glyph(char letter) {
        return GLYPHS[LETTERS.indexOf(letter)];
    }

    private static int measure(String text) {
        int width = Math.max(0, text.length() - 1);
        for (int i = 0; i < text.length(); i++) width += text.charAt(i) == ' ' ? 3 : glyph(text.charAt(i)).indexOf(' ');
        return width;
    }

    static void draw(GuiGraphicsExtractor graphics, Font font, Component label, int x, int y, int color, String icon) {
        draw(graphics, font, label, x, y, color, icon, 0);
    }

    static void draw(GuiGraphicsExtractor graphics, Font font, Component label, int x, int y, int color, String icon, int stars) {
        var text = label.getString().toUpperCase(Locale.ROOT);
        boolean pixel = pixel(text);
        int width = width(font, label, icon, stars);
        int start = icon == null ? 0 : 7;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        fill(graphics, 1, 0, width - 1, 1, Painter.mix(color, 0xFFFFFF, 0.3f));
        fill(graphics, 0, 1, width, 8, color);
        fill(graphics, 1, 8, width - 1, 9, Painter.mix(color, 0x000000, 0.45f));
        fill(graphics, 0, 7, 1, 8, Painter.mix(color, 0x000000, 0.3f));
        fill(graphics, width - 1, 7, width, 8, Painter.mix(color, 0x000000, 0.3f));
        if (icon != null) {
            picture(graphics, icon, 3, 3, Painter.mix(color, 0x000000, 0.5f));
            picture(graphics, icon, 3, 2, 0xFFFFFF);
        }
        if (!pixel) {
            graphics.text(font, label, start + 2, 0, 0xFFFFFFFF, false);
        } else {
            letters(graphics, text, start + 3, 3, Painter.mix(color, 0x000000, 0.5f));
            letters(graphics, text, start + 3, 2, 0xFFFFFF);
        }
        stars(graphics, stars, width - starsWidth(stars) - 1, 2, 0xFFF4B8);
        graphics.pose().popMatrix();
    }

    private static void picture(GuiGraphicsExtractor graphics, String picture, int x, int y, int color) {
        var rows = picture.split(" ");
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                if (rows[row].charAt(column) == '#') fill(graphics, x + column, y + row, x + column + 1, y + row + 1, color);
            }
        }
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

    private record Styled(String id, FormattedCharSequence text) implements ClientTooltipComponent {

        @Override
        public int getHeight(Font font) {
            return Letters.HEIGHT;
        }

        @Override
        public int getWidth(Font font) {
            return font.width(text);
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            EnchantText.draw(graphics, font, id, text, x, y + Letters.ABOVE);
        }
    }

    private record Level(String id, FormattedCharSequence name, int level) implements ClientTooltipComponent {

        private Component number() {
            return Component.literal(level > 0 && level < ROMAN.length ? ROMAN[level] : Integer.toString(level));
        }

        @Override
        public int getHeight(Font font) {
            return id == null ? 11 : Letters.HEIGHT;
        }

        @Override
        public int getWidth(Font font) {
            return font.width(name) + 4 + font.width(number());
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            if (id != null) y += Letters.ABOVE;
            if (id == null) graphics.text(font, name, x, y, 0xFFFFFFFF);
            else EnchantText.draw(graphics, font, id, name, x, y);
            graphics.text(font, number(), x + font.width(name) + 4, y, 0xFF000000 | Painter.mix(Tooltips.color(), 0xFFFFFF, 0.45f));
        }
    }
}
