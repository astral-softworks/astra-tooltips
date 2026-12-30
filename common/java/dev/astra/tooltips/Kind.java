package dev.astra.tooltips;

import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Locale;

public enum Kind {
    COMMON(0, 0),
    UNCOMMON(6, 0),
    RARE(10, 5),
    EPIC(16, 6),
    ENCHANTED(10, 4),
    CURSED(12, 4);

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

    public static Kind of(ItemStack stack) {
        if (stack.isEmpty()) return COMMON;
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        if (enchantments.keySet().stream().anyMatch(v -> v.is(EnchantmentTags.CURSE))) return CURSED;
        return switch (stack.getRarity()) {
            case COMMON -> enchantments.isEmpty() ? COMMON : ENCHANTED;
            case UNCOMMON -> UNCOMMON;
            case RARE -> RARE;
            case EPIC -> Config.get().theme == Theme.VANILLA && stack.hasFoil() ? ENCHANTED : EPIC;
        };
    }
}
