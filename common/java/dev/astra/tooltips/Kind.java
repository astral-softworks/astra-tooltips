package dev.astra.tooltips;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Locale;
import java.util.Set;

/**
 * The mod's own ladder of rarities, from Common up to Legendary, with cursed items set apart. What an item is
 * made of puts it on a rung, and good enchantments can lift it, but never past Epic: Ancient is netherite's,
 * and Legendary is for the few things there is nothing above.
 */
public enum Kind {
    COMMON(0, 0),
    UNCOMMON(0, 0),
    RARE(5, 0),
    EPIC(10, 4),
    ANCIENT(14, 5),
    LEGENDARY(18, 7),
    CURSED(10, 4);

    public final int sparkles;
    public final int rays;

    Kind(int sparkles, int rays) {
        this.sparkles = sparkles;
        this.rays = rays;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Some plain items, like end crystals, glint without being anything special. Those get no enchanted effects. */
    public static boolean foil(ItemStack stack) {
        return stack.hasFoil() && of(stack) != COMMON;
    }

    private static final Set<String> LEGENDARY_ITEMS = Set.of("dragon_egg", "elytra", "nether_star", "beacon", "enchanted_golden_apple", "mace", "heavy_core");
    private static final Set<String> EPIC_ITEMS = Set.of("totem_of_undying", "trident", "heart_of_the_sea", "conduit", "dragon_head", "wither_skeleton_skull");

    public static Kind of(ItemStack stack) {
        if (stack.isEmpty()) return COMMON;
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        // Each enchantment counts by how close it is to its highest level.
        float strength = 0;
        for (var entry : enchantments.entrySet()) {
            if (entry.getKey().is(EnchantmentTags.CURSE)) return CURSED;
            strength += Math.min(1, entry.getIntValue() / (float) entry.getKey().value().getMaxLevel());
        }
        var made = material(stack);
        var lifted = strength >= 4 ? EPIC : strength >= 2 ? RARE : strength > 0 ? UNCOMMON : COMMON;
        return made.ordinal() >= lifted.ordinal() ? made : lifted;
    }

    /** The rung an item stands on before any enchanting. */
    private static Kind material(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (LEGENDARY_ITEMS.contains(id)) return LEGENDARY;
        if (id.contains("netherite") && !id.endsWith("smithing_template") || id.equals("ancient_debris")) return ANCIENT;
        if (EPIC_ITEMS.contains(id)) return EPIC;
        if (id.startsWith("diamond") || id.startsWith("emerald") || id.endsWith("shulker_box")) return RARE;
        if (id.startsWith("iron_") || id.startsWith("golden_") || id.startsWith("gold_")) return UNCOMMON;
        // Everything else, modded things among them, goes by what the game says it was born as.
        Rarity born = stack.getOrDefault(DataComponents.RARITY, Rarity.COMMON);
        return switch (born) {
            case COMMON -> COMMON;
            case UNCOMMON -> UNCOMMON;
            case RARE -> RARE;
            case EPIC -> EPIC;
        };
    }
}
