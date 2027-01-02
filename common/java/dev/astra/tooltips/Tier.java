package dev.astra.tooltips;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Locale;
import java.util.Set;

public enum Tier {
    COMMON(0, 0),
    UNCOMMON(0, 0),
    RARE(5, 0),
    EPIC(10, 4),
    ANCIENT(14, 5),
    LEGENDARY(18, 7),
    CURSED(10, 4);

    public final int sparkles;
    public final int rays;

    Tier(int sparkles, int rays) {
        this.sparkles = sparkles;
        this.rays = rays;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static boolean hasFoil(ItemStack stack) {
        return stack.hasFoil() && of(stack) != COMMON;
    }

    private static final Set<String> LEGENDARY_ITEMS = Set.of("dragon_egg", "elytra", "nether_star", "beacon", "enchanted_golden_apple",
            "mace", "heavy_core");
    private static final Set<String> EPIC_ITEMS = Set.of("totem_of_undying", "trident", "heart_of_the_sea", "conduit", "dragon_head",
            "wither_skeleton_skull");

    public static Tier of(ItemStack stack) {
        if (stack.isEmpty()) return COMMON;
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        if (enchantments.keySet().stream().anyMatch(v -> v.is(EnchantmentTags.CURSE))) return CURSED;
        var strength = getEnchantmentStrength(stack);
        var base = getBaseTier(stack);
        var enchanted = strength >= 4 ? EPIC : strength >= 2 ? RARE : strength > 0 ? UNCOMMON : COMMON;
        return base.ordinal() >= enchanted.ordinal() ? base : enchanted;
    }

    public static int getStars(ItemStack stack) {
        var strength = getEnchantmentStrength(stack);
        return strength >= 4 ? 3 : strength >= 2 ? 2 : strength > 0 ? 1 : 0;
    }

    private static float getEnchantmentStrength(ItemStack stack) {
        float strength = 0;
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            if (entry.getKey().is(EnchantmentTags.CURSE)) continue;
            strength += Math.min(1, entry.getIntValue() / (float) entry.getKey().value().getMaxLevel());
        }
        return strength;
    }

    private static Tier getBaseTier(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (LEGENDARY_ITEMS.contains(id)) return LEGENDARY;
        if (id.contains("netherite") && !id.endsWith("smithing_template") || id.equals("ancient_debris")) return ANCIENT;
        if (EPIC_ITEMS.contains(id)) return EPIC;
        if (id.startsWith("diamond") || id.startsWith("emerald") || id.endsWith("shulker_box")) return RARE;
        if (id.startsWith("iron_") || id.startsWith("golden_") || id.startsWith("gold_")) return UNCOMMON;
        Rarity rarity = stack.getOrDefault(DataComponents.RARITY, Rarity.COMMON);
        return switch (rarity) {
            case COMMON -> COMMON;
            case UNCOMMON -> UNCOMMON;
            case RARE -> RARE;
            case EPIC -> EPIC;
        };
    }
}
