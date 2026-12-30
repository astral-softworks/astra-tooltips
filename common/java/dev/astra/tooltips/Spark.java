package dev.astra.tooltips;

import net.minecraft.resources.Identifier;

/**
 * One of the game's own particles, read from its textures, so resource packs change it too.
 * It either plays its frames once in its life or keeps a random one.
 */
record Spark(String name, int first, int frames, int size, int sheet, boolean plays, Tint tint) {

    enum Tint { OWN, STRAND, PALE }

    static final Spark CRIT = one("critical_hit", Tint.PALE);
    static final Spark MAGIC_CRIT = one("enchanted_hit", Tint.PALE);
    static final Spark FLAME = one("flame", Tint.OWN);
    static final Spark LAVA = one("lava", Tint.OWN);
    static final Spark SOUL_FLAME = one("soul_fire_flame", Tint.OWN);
    static final Spark SOUL = new Spark("soul_", 0, 11, 16, 16, true, Tint.OWN);
    static final Spark SCULK = new Spark("sculk_charge_", 0, 7, 16, 16, true, Tint.OWN);
    static final Spark SCULK_POP = new Spark("sculk_charge_pop_", 0, 4, 16, 16, true, Tint.OWN);
    static final Spark BUBBLE = one("bubble", Tint.OWN);
    static final Spark BUBBLE_POP = new Spark("bubble_pop_", 0, 5, 16, 16, true, Tint.OWN);
    static final Spark SPLASH = new Spark("splash_", 0, 4, 8, 8, false, Tint.OWN);
    static final Spark DROP = one("drip_fall", Tint.STRAND);
    static final Spark GLINT = one("glint", Tint.OWN);
    static final Spark GLITTER = new Spark("glitter_", 0, 8, 8, 8, true, Tint.STRAND);
    static final Spark GLOW = one("glow", Tint.STRAND);
    static final Spark ELECTRIC = new Spark("spark_", 0, 8, 8, 8, true, Tint.PALE);
    static final Spark PUFF = new Spark("generic_", 0, 8, 8, 8, true, Tint.PALE);
    static final Spark PETAL = new Spark("cherry_", 0, 12, 3, 3, false, Tint.PALE);
    static final Spark LEAF = new Spark("leaf_", 0, 12, 5, 5, false, Tint.PALE);
    static final Spark SWIRL = new Spark("effect_", 0, 8, 8, 8, true, Tint.STRAND);
    static final Spark HEART = one("damage", Tint.OWN);
    static final Spark BUG = one("infested", Tint.PALE);
    static final Spark SMALL_GUST = new Spark("small_gust_", 0, 7, 8, 8, true, Tint.OWN);
    static final Spark GUST = new Spark("gust_", 0, 12, 32, 32, true, Tint.OWN);
    static final Spark SWEEP = new Spark("sweep_", 0, 8, 32, 32, true, Tint.OWN);
    static final Spark EXPLOSION = new Spark("explosion_", 0, 16, 32, 32, true, Tint.OWN);
    static final Spark RUNE = new Spark("sga_", -1, 26, 8, 8, false, Tint.STRAND);
    static final Spark ORB = new Spark("textures/entity/experience/experience_orb.png", 0, 11, 16, 64, false, Tint.STRAND);

    private static Spark one(String name, Tint tint) {
        return new Spark(name, 0, 1, 8, 8, false, tint);
    }

    Identifier texture(int frame) {
        if (sheet != size) return Identifier.withDefaultNamespace(name);
        var file = first < 0 ? name + (char) ('a' + frame) : name.endsWith("_") ? name + (first + frame) : name;
        return Identifier.withDefaultNamespace("textures/particle/" + file + ".png");
    }

    /** The particle that comes loose from an enchantment's strand. */
    static Spark of(String id) {
        return switch (id) {
            case "fire_aspect", "flame" -> FLAME;
            case "fire_protection" -> LAVA;
            case "protection", "breach" -> MAGIC_CRIT;
            case "sharpness", "sweeping_edge", "power", "piercing", "quick_charge", "lunge", "projectile_protection" -> CRIT;
            case "respiration", "depth_strider", "lure" -> BUBBLE;
            case "aqua_affinity", "riptide", "impaling", "luck_of_the_sea" -> SPLASH;
            case "soul_speed" -> SOUL_FLAME;
            case "swift_sneak" -> SCULK;
            case "feather_falling" -> PETAL;
            case "thorns" -> LEAF;
            case "fortune" -> GLINT;
            case "mending" -> ORB;
            case "channeling", "multishot", "unbreaking" -> ELECTRIC;
            case "wind_burst" -> SMALL_GUST;
            case "smite", "loyalty" -> GLOW;
            case "bane_of_arthropods" -> BUG;
            case "binding_curse" -> HEART;
            case "blast_protection", "knockback", "punch", "density", "efficiency", "vanishing_curse" -> PUFF;
            case "looting", "frost_walker", "silk_touch" -> GLITTER;
            default -> RUNE;
        };
    }
}
