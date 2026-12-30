package dev.astra.tooltips;

import net.minecraft.util.Mth;

/** The colors of one enchantment's name and how fast light runs through its letters. */
record EnchantColors(int color, int tip, float speed) {

    int letter(int index, float time) {
        float run = 0.5f + 0.5f * Mth.sin(index * 0.3f - time * speed * 5);
        return Painter.mix(Painter.mix(color, tip, 0.35f), tip, 0.75f * run * run);
    }

    /** The colors of a letter from top to bottom. */
    int[] shades() {
        return new int[] {Painter.mix(tip, 0xFFFFFF, 0.45f), Painter.mix(tip, color, 0.25f), Painter.mix(tip, color, 0.7f), Painter.mix(color, 0x000000, 0.1f)};
    }

    static EnchantColors of(String id) {
        return switch (id) {
            case "protection" -> new EnchantColors(0x4C8CFF, 0xB8DCFF, 0.5f);
            case "fire_protection" -> new EnchantColors(0xFF8438, 0xFFD890, 0.5f);
            case "blast_protection" -> new EnchantColors(0xE86048, 0xFFC090, 0.5f);
            case "projectile_protection" -> new EnchantColors(0xB0A8E0, 0xF0E8FF, 0.5f);
            case "unbreaking" -> new EnchantColors(0xC89058, 0xFFE0A8, 0.5f);
            case "thorns" -> new EnchantColors(0x58C048, 0xC8F080, 0.6f);
            case "feather_falling" -> new EnchantColors(0xC0D0F0, 0xFFFFFF, 1.5f);
            case "respiration" -> new EnchantColors(0x58C8F0, 0xE0F8FF, 0.4f);
            case "aqua_affinity" -> new EnchantColors(0x2888F0, 0x80E0FF, 0.4f);
            case "depth_strider" -> new EnchantColors(0x2070D0, 0x58D0E0, 0.4f);
            case "riptide" -> new EnchantColors(0x30A8E8, 0xB0F4FF, 0.4f);
            case "impaling" -> new EnchantColors(0x40B8A0, 0xB0F8E0, 0.4f);
            case "luck_of_the_sea" -> new EnchantColors(0x30C0B0, 0xFFE088, 0.5f);
            case "lure" -> new EnchantColors(0x4898E8, 0xA8F0D8, 0.4f);
            case "frost_walker" -> new EnchantColors(0x78C8FF, 0xF0FCFF, 0.3f);
            case "soul_speed" -> new EnchantColors(0x20C8D0, 0xA0FFF8, 0.45f);
            case "swift_sneak" -> new EnchantColors(0x108890, 0x40E8D8, 0.45f);
            case "sharpness" -> new EnchantColors(0x88C8F0, 0xFFFFFF, 1.1f);
            case "smite" -> new EnchantColors(0xFFD050, 0xFFFAD8, 1.1f);
            case "bane_of_arthropods" -> new EnchantColors(0xB83860, 0xFF98B0, 1.1f);
            case "sweeping_edge" -> new EnchantColors(0xE8D8B0, 0xFFFFFF, 1.1f);
            case "piercing" -> new EnchantColors(0xF0C850, 0xFFF8C8, 1.1f);
            case "knockback" -> new EnchantColors(0xD0B890, 0xFFF4E0, 0.6f);
            case "punch" -> new EnchantColors(0x80D870, 0xE0FFC8, 0.6f);
            case "density" -> new EnchantColors(0x7878C0, 0xD0D0FF, 0.6f);
            case "breach" -> new EnchantColors(0xA078E8, 0xE8D0FF, 0.6f);
            case "power" -> new EnchantColors(0xF05080, 0xFFC0D0, 0.6f);
            case "fire_aspect" -> new EnchantColors(0xFF6418, 0xFFD050, 0.8f);
            case "flame" -> new EnchantColors(0xFF8820, 0xFFE880, 0.8f);
            case "looting" -> new EnchantColors(0xF0B020, 0xFFF0A0, 0.5f);
            case "fortune" -> new EnchantColors(0x28D880, 0xC0FFE0, 0.5f);
            case "mending" -> new EnchantColors(0x68E020, 0xC8FF80, 0.5f);
            case "silk_touch" -> new EnchantColors(0xE0B8E8, 0xFFFFFF, 0.5f);
            case "infinity" -> new EnchantColors(0x7858E8, 0x90F0D0, 0.45f);
            case "loyalty" -> new EnchantColors(0x5888E0, 0xF0D8A0, 0.45f);
            case "efficiency" -> new EnchantColors(0xF0C838, 0xFFFFD0, 1.5f);
            case "quick_charge" -> new EnchantColors(0xF09840, 0xFFF0B0, 1.5f);
            case "multishot" -> new EnchantColors(0xF07078, 0xFFE0A0, 1.5f);
            case "wind_burst" -> new EnchantColors(0xA0D8F0, 0xFFFFFF, 1.5f);
            case "lunge" -> new EnchantColors(0xD8C8A0, 0xFFFFFF, 1.5f);
            case "channeling" -> new EnchantColors(0x7098FF, 0xF0F4FF, 1);
            case "binding_curse" -> new EnchantColors(0xD02038, 0xFF8078, 0.35f);
            case "vanishing_curse" -> new EnchantColors(0x8830D8, 0xE088FF, 0.35f);
            default -> {
                // Enchantments from other mods get a color of their own from their name.
                float hue = Math.floorMod(id.hashCode(), 360) / 360f;
                yield new EnchantColors(Mth.hsvToRgb(hue, 0.65f, 0.95f) & 0xFFFFFF, Mth.hsvToRgb(hue, 0.25f, 1) & 0xFFFFFF, 0.6f);
            }
        };
    }
}
