package dev.astra.tooltips;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Set;

/**
 * What an item is made of, or what it does. Rarity decides a card's color and this decides its shapes: icicles
 * for the cold, flames for fire and so on. Items are told apart by the words of their id, which covers most
 * modded ones too.
 */
enum Element {
    NONE(0),
    FROST(0xBFE9FF),
    FIRE(0xFF9A3C),
    WATER(0x63B8FF),
    NATURE(0x8FDB6B),
    ENDER(0xC986FF),
    CURSE(0xFF5F5F),
    MAGIC(0);

    /** The color of its shapes, or zero to take the card's. */
    final int color;

    Element(int color) {
        this.color = color;
    }

    private static final Set<String> CURSE_WORDS = Set.of("wither");
    private static final Set<String> ENDER_WORDS = Set.of("ender", "end", "dragon", "chorus", "shulker", "elytra", "purpur", "void");
    private static final Set<String> FROST_WORDS = Set.of("ice", "icy", "snow", "snowball", "frost", "frozen", "glacial", "cryo", "cryogenic", "blizzard");
    private static final Set<String> WATER_WORDS = Set.of("water", "prismarine", "nautilus", "trident", "sea", "kelp", "conduit", "turtle", "cod",
            "salmon", "fish", "pufferfish", "coral", "ink", "sponge", "axolotl", "tadpole", "fishing", "aqua");
    private static final Set<String> FIRE_WORDS = Set.of("fire", "flame", "blaze", "magma", "lava", "campfire", "torch", "inferno", "ember");
    private static final Set<String> NATURE_WORDS = Set.of("sapling", "leaves", "leaf", "seeds", "wheat", "flower", "moss", "vine", "vines", "fern",
            "grass", "azalea", "bamboo", "petals", "dandelion", "poppy", "tulip", "orchid", "rose", "lilac", "peony", "sunflower", "daisy",
            "allium", "bluet", "cornflower", "lily", "mushroom", "cactus", "roots", "propagule", "blossom");

    static Element of(ItemStack stack) {
        if (stack.isEmpty()) return NONE;
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet();
        if (enchantments.stream().anyMatch(v -> v.is(EnchantmentTags.CURSE))) return CURSE;
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        var words = id.split("_");
        if (has(words, CURSE_WORDS)) return CURSE;
        if (has(words, ENDER_WORDS)) return ENDER;
        if (has(words, FROST_WORDS)) return FROST;
        if (has(words, WATER_WORDS)) return WATER;
        if (has(words, FIRE_WORDS) || id.equals("flint_and_steel")) return FIRE;
        if (has(words, NATURE_WORDS)) return NATURE;
        for (var enchantment : enchantments) {
            var name = enchantment.unwrapKey().map(key -> key.identifier().getPath()).orElse("");
            switch (name) {
                case "frost_walker" -> {
                    return FROST;
                }
                case "fire_aspect", "flame" -> {
                    return FIRE;
                }
                case "riptide" -> {
                    return WATER;
                }
                default -> {
                }
            }
        }
        return stack.hasFoil() || !enchantments.isEmpty() ? MAGIC : NONE;
    }

    private static boolean has(String[] words, Set<String> among) {
        for (var word : words) if (among.contains(word)) return true;
        return false;
    }
}
