package dev.astra.tooltips;

import net.minecraft.util.Mth;

/** One enchantment as a strand of light: its two colors, the way it moves, and its strength from the level. */
record Strand(int color, int tip, Nature nature, float power) {

    /**
     * What sets a strand apart inside the shared current.
     * veil: which way its light spreads, up (-1), down (1) or both (0), and how far.
     * speed: how fast light runs along it. swell: how far it strays from the current. lift: where its sparks go.
     */
    enum Nature {
        FIRE(-1, 1.25f, 0.8f, 0.8f, -1),
        SOUL(-1, 1, 0.45f, 1.2f, -0.7f),
        WATER(1, 1, 0.4f, 1.5f, -0.5f),
        FROST(1, 0.9f, 0.3f, 0.7f, 0.8f),
        WIND(0, 0.6f, 1.5f, 1.1f, 0),
        BLADE(0, 0.45f, 1.1f, 0.8f, 0.3f),
        WARD(0, 0.9f, 0.5f, 0.6f, 0),
        IMPACT(1, 0.9f, 0.6f, 0.7f, 1),
        FORTUNE(-1, 0.8f, 0.5f, 1, -0.4f),
        STORM(0, 0.6f, 1, 0.9f, 0.4f),
        CURSE(1, 1, 0.35f, 0.9f, 0.5f);

        final int veil;
        final float reach;
        final float speed;
        final float swell;
        final float lift;

        Nature(int veil, float reach, float speed, float swell, float lift) {
            this.veil = veil;
            this.reach = reach;
            this.speed = speed;
            this.swell = swell;
            this.lift = lift;
        }
    }

    static Strand of(String id, float power) {
        return switch (id) {
            case "protection" -> new Strand(0x4C8CFF, 0xB8DCFF, Nature.WARD, power);
            case "fire_protection" -> new Strand(0xFF8438, 0xFFD890, Nature.WARD, power);
            case "blast_protection" -> new Strand(0xE86048, 0xFFC090, Nature.WARD, power);
            case "projectile_protection" -> new Strand(0xB0A8E0, 0xF0E8FF, Nature.WARD, power);
            case "unbreaking" -> new Strand(0xC89058, 0xFFE0A8, Nature.WARD, power);
            case "thorns" -> new Strand(0x58C048, 0xC8F080, Nature.IMPACT, power);
            case "feather_falling" -> new Strand(0xC0D0F0, 0xFFFFFF, Nature.WIND, power);
            case "respiration" -> new Strand(0x58C8F0, 0xE0F8FF, Nature.WATER, power);
            case "aqua_affinity" -> new Strand(0x2888F0, 0x80E0FF, Nature.WATER, power);
            case "depth_strider" -> new Strand(0x2070D0, 0x58D0E0, Nature.WATER, power);
            case "riptide" -> new Strand(0x30A8E8, 0xB0F4FF, Nature.WATER, power);
            case "impaling" -> new Strand(0x40B8A0, 0xB0F8E0, Nature.WATER, power);
            case "luck_of_the_sea" -> new Strand(0x30C0B0, 0xFFE088, Nature.FORTUNE, power);
            case "lure" -> new Strand(0x4898E8, 0xA8F0D8, Nature.WATER, power);
            case "frost_walker" -> new Strand(0x78C8FF, 0xF0FCFF, Nature.FROST, power);
            case "soul_speed" -> new Strand(0x20C8D0, 0xA0FFF8, Nature.SOUL, power);
            case "swift_sneak" -> new Strand(0x108890, 0x40E8D8, Nature.SOUL, power);
            case "sharpness" -> new Strand(0x88C8F0, 0xFFFFFF, Nature.BLADE, power);
            case "smite" -> new Strand(0xFFD050, 0xFFFAD8, Nature.BLADE, power);
            case "bane_of_arthropods" -> new Strand(0xB83860, 0xFF98B0, Nature.BLADE, power);
            case "sweeping_edge" -> new Strand(0xE8D8B0, 0xFFFFFF, Nature.BLADE, power);
            case "piercing" -> new Strand(0xF0C850, 0xFFF8C8, Nature.BLADE, power);
            case "knockback" -> new Strand(0xD0B890, 0xFFF4E0, Nature.IMPACT, power);
            case "punch" -> new Strand(0x80D870, 0xE0FFC8, Nature.IMPACT, power);
            case "density" -> new Strand(0x7878C0, 0xD0D0FF, Nature.IMPACT, power);
            case "breach" -> new Strand(0xA078E8, 0xE8D0FF, Nature.IMPACT, power);
            case "power" -> new Strand(0xF05080, 0xFFC0D0, Nature.IMPACT, power);
            case "fire_aspect" -> new Strand(0xFF6418, 0xFFD050, Nature.FIRE, power);
            case "flame" -> new Strand(0xFF8820, 0xFFE880, Nature.FIRE, power);
            case "looting" -> new Strand(0xF0B020, 0xFFF0A0, Nature.FORTUNE, power);
            case "fortune" -> new Strand(0x28D880, 0xC0FFE0, Nature.FORTUNE, power);
            case "mending" -> new Strand(0x80E030, 0xF0FF90, Nature.FORTUNE, power);
            case "silk_touch" -> new Strand(0xE0B8E8, 0xFFFFFF, Nature.FORTUNE, power);
            case "infinity" -> new Strand(0x7858E8, 0x90F0D0, Nature.SOUL, power);
            case "loyalty" -> new Strand(0x5888E0, 0xF0D8A0, Nature.SOUL, power);
            case "efficiency" -> new Strand(0xF0C838, 0xFFFFD0, Nature.WIND, power);
            case "quick_charge" -> new Strand(0xF09840, 0xFFF0B0, Nature.WIND, power);
            case "multishot" -> new Strand(0xF07078, 0xFFE0A0, Nature.WIND, power);
            case "wind_burst" -> new Strand(0xA0D8F0, 0xFFFFFF, Nature.WIND, power);
            case "lunge" -> new Strand(0xD8C8A0, 0xFFFFFF, Nature.WIND, power);
            case "channeling" -> new Strand(0x7098FF, 0xF0F4FF, Nature.STORM, power);
            case "binding_curse" -> new Strand(0xD02038, 0xFF8078, Nature.CURSE, power);
            case "vanishing_curse" -> new Strand(0x8830D8, 0xE088FF, Nature.CURSE, power);
            default -> {
                // Enchantments from other mods get a color and a nature of their own from their name.
                int hash = id.hashCode();
                float hue = Math.floorMod(hash, 360) / 360f;
                var natures = Nature.values();
                yield new Strand(Mth.hsvToRgb(hue, 0.65f, 0.95f) & 0xFFFFFF, Mth.hsvToRgb(hue, 0.25f, 1) & 0xFFFFFF,
                        natures[Math.floorMod(hash >> 8, natures.length - 1)], power);
            }
        };
    }
}
