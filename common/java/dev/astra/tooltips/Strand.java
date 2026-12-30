package dev.astra.tooltips;

import net.minecraft.util.Mth;
import net.minecraft.util.Util;

import java.util.List;

/** One enchantment as a strand of light: its two colors, the way it moves, and its strength from the level. */
record Strand(String id, int color, int tip, Nature nature, float power) {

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

    /** How bright the light running along the strand is at a point, from 0 to 1. The enchantment's name shows it too. */
    float run(float u, float time, int k) {
        float run = 0.5f + 0.5f * Mth.sin(u * 6.5f - time * nature.speed * 5 + k * 2.1f);
        return run * run;
    }

    /** The color of one letter in the enchantment's name. */
    int letter(int index, int k) {
        float time = Config.get().animation ? (Util.getMillis() % 3_600_000) / 1000f : 0.6f;
        return Painter.mix(Painter.mix(color, tip, 0.35f), tip, 0.75f * run(index / 22f, time, k));
    }

    /** This strand with its color moved away from those already on the item, so each can be told apart. */
    Strand apart(List<Strand> others) {
        float[] own = hsv(color);
        float hue = own[0];
        for (int tries = 0; tries < 8; tries++) {
            boolean clash = false;
            for (var other : others) {
                float[] taken = hsv(other.color);
                // A pale color never gets mixed up with a strong one.
                if (Math.abs(taken[1] - own[1]) > 0.35f || Math.min(taken[1], own[1]) < 0.15f) continue;
                float away = Mth.positiveModulo(hue - taken[0] + 0.5f, 1) - 0.5f;
                if (Math.abs(away) >= 0.11f) continue;
                hue = Mth.positiveModulo(taken[0] + (tries < 4 == away >= 0 ? 0.125f : -0.125f), 1);
                clash = true;
            }
            if (!clash) break;
        }
        if (hue == own[0]) return this;
        return new Strand(id, Mth.hsvToRgb(hue, own[1], own[2]) & 0xFFFFFF, Mth.hsvToRgb(hue, 0.3f, 1) & 0xFFFFFF, nature, power);
    }

    private static float[] hsv(int color) {
        return java.awt.Color.RGBtoHSB(color >> 16 & 255, color >> 8 & 255, color & 255, null);
    }

    static Strand of(String id, float power) {
        return switch (id) {
            case "protection" -> new Strand(id, 0x4C8CFF, 0xB8DCFF, Nature.WARD, power);
            case "fire_protection" -> new Strand(id, 0xFF8438, 0xFFD890, Nature.WARD, power);
            case "blast_protection" -> new Strand(id, 0xE86048, 0xFFC090, Nature.WARD, power);
            case "projectile_protection" -> new Strand(id, 0xB0A8E0, 0xF0E8FF, Nature.WARD, power);
            case "unbreaking" -> new Strand(id, 0xC89058, 0xFFE0A8, Nature.WARD, power);
            case "thorns" -> new Strand(id, 0x58C048, 0xC8F080, Nature.IMPACT, power);
            case "feather_falling" -> new Strand(id, 0xC0D0F0, 0xFFFFFF, Nature.WIND, power);
            case "respiration" -> new Strand(id, 0x58C8F0, 0xE0F8FF, Nature.WATER, power);
            case "aqua_affinity" -> new Strand(id, 0x2888F0, 0x80E0FF, Nature.WATER, power);
            case "depth_strider" -> new Strand(id, 0x2070D0, 0x58D0E0, Nature.WATER, power);
            case "riptide" -> new Strand(id, 0x30A8E8, 0xB0F4FF, Nature.WATER, power);
            case "impaling" -> new Strand(id, 0x40B8A0, 0xB0F8E0, Nature.WATER, power);
            case "luck_of_the_sea" -> new Strand(id, 0x30C0B0, 0xFFE088, Nature.FORTUNE, power);
            case "lure" -> new Strand(id, 0x4898E8, 0xA8F0D8, Nature.WATER, power);
            case "frost_walker" -> new Strand(id, 0x78C8FF, 0xF0FCFF, Nature.FROST, power);
            case "soul_speed" -> new Strand(id, 0x20C8D0, 0xA0FFF8, Nature.SOUL, power);
            case "swift_sneak" -> new Strand(id, 0x108890, 0x40E8D8, Nature.SOUL, power);
            case "sharpness" -> new Strand(id, 0x88C8F0, 0xFFFFFF, Nature.BLADE, power);
            case "smite" -> new Strand(id, 0xFFD050, 0xFFFAD8, Nature.BLADE, power);
            case "bane_of_arthropods" -> new Strand(id, 0xB83860, 0xFF98B0, Nature.BLADE, power);
            case "sweeping_edge" -> new Strand(id, 0xE8D8B0, 0xFFFFFF, Nature.BLADE, power);
            case "piercing" -> new Strand(id, 0xF0C850, 0xFFF8C8, Nature.BLADE, power);
            case "knockback" -> new Strand(id, 0xD0B890, 0xFFF4E0, Nature.IMPACT, power);
            case "punch" -> new Strand(id, 0x80D870, 0xE0FFC8, Nature.IMPACT, power);
            case "density" -> new Strand(id, 0x7878C0, 0xD0D0FF, Nature.IMPACT, power);
            case "breach" -> new Strand(id, 0xA078E8, 0xE8D0FF, Nature.IMPACT, power);
            case "power" -> new Strand(id, 0xF05080, 0xFFC0D0, Nature.IMPACT, power);
            case "fire_aspect" -> new Strand(id, 0xFF6418, 0xFFD050, Nature.FIRE, power);
            case "flame" -> new Strand(id, 0xFF8820, 0xFFE880, Nature.FIRE, power);
            case "looting" -> new Strand(id, 0xF0B020, 0xFFF0A0, Nature.FORTUNE, power);
            case "fortune" -> new Strand(id, 0x28D880, 0xC0FFE0, Nature.FORTUNE, power);
            case "mending" -> new Strand(id, 0x68E020, 0xC8FF80, Nature.FORTUNE, power);
            case "silk_touch" -> new Strand(id, 0xE0B8E8, 0xFFFFFF, Nature.FORTUNE, power);
            case "infinity" -> new Strand(id, 0x7858E8, 0x90F0D0, Nature.SOUL, power);
            case "loyalty" -> new Strand(id, 0x5888E0, 0xF0D8A0, Nature.SOUL, power);
            case "efficiency" -> new Strand(id, 0xF0C838, 0xFFFFD0, Nature.WIND, power);
            case "quick_charge" -> new Strand(id, 0xF09840, 0xFFF0B0, Nature.WIND, power);
            case "multishot" -> new Strand(id, 0xF07078, 0xFFE0A0, Nature.WIND, power);
            case "wind_burst" -> new Strand(id, 0xA0D8F0, 0xFFFFFF, Nature.WIND, power);
            case "lunge" -> new Strand(id, 0xD8C8A0, 0xFFFFFF, Nature.WIND, power);
            case "channeling" -> new Strand(id, 0x7098FF, 0xF0F4FF, Nature.STORM, power);
            case "binding_curse" -> new Strand(id, 0xD02038, 0xFF8078, Nature.CURSE, power);
            case "vanishing_curse" -> new Strand(id, 0x8830D8, 0xE088FF, Nature.CURSE, power);
            default -> {
                // Enchantments from other mods get a color and a nature of their own from their name.
                int hash = id.hashCode();
                float hue = Math.floorMod(hash, 360) / 360f;
                var natures = Nature.values();
                yield new Strand(id, Mth.hsvToRgb(hue, 0.65f, 0.95f) & 0xFFFFFF, Mth.hsvToRgb(hue, 0.25f, 1) & 0xFFFFFF,
                        natures[Math.floorMod(hash >> 8, natures.length - 1)], power);
            }
        };
    }
}
