package dev.astra.tooltips;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/** How one enchantment shows itself: an item as its emblem, a color, a move for the emblem and lights around it. */
record Charm(ItemStack emblem, int color, Move move, Air air) {

    // The shield item looks like a door at this size, so it is drawn instead.
    private static final String[] SHIELD = {
            "ooooooooooo",
            "oLLLLwmmmmo",
            "oLLLLwmmmmo",
            "oLLLLwmmmmo",
            "owwwwwwwwwo",
            "ommmmwddddo",
            "ommmmwddddo",
            "ommmmwddddo",
            ".ommmwdddo.",
            ".ommmwdddo.",
            "..ommwddo..",
            "...omwdo...",
            "....ooo....",
    };

    /** Draws the emblem as a 16 by 16 icon around the origin. */
    void draw(GuiGraphicsExtractor graphics) {
        if (!emblem.is(Items.SHIELD)) {
            graphics.fakeItem(emblem, -8, -8);
            return;
        }
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.scale(1.2f, 1.2f);
        pose.translate(-5.5f, -6.5f);
        for (int row = 0; row < SHIELD.length; row++) {
            for (int from = 0, to; from < 11; from = to) {
                char pixel = SHIELD[row].charAt(from);
                for (to = from + 1; to < 11 && SHIELD[row].charAt(to) == pixel; ) to++;
                int shade = switch (pixel) {
                    case 'o' -> 0xFF102040;
                    case 'L' -> 0xFF8CC4FF;
                    case 'm' -> 0xFF4C84E0;
                    case 'd' -> 0xFF2C58A8;
                    case 'w' -> 0xFFE8F4FF;
                    default -> 0;
                };
                if (shade != 0) graphics.fill(from, row, to, row + 1, shade);
            }
        }
        pose.popMatrix();
    }

    /** What the emblem does on the beat. */
    enum Move { STRIKE, SWING, FLOAT, SPIN, SHAKE, DASH, PULSE }

    /** What the lights in the panel do. */
    enum Air { RISE, FALL, HOVER, GATHER, BURST, GUST, WAVES }

    private static final Map<String, Charm> CHARMS = new HashMap<>();

    static Charm of(String id) {
        return CHARMS.computeIfAbsent(id, Charm::create);
    }

    private static Charm create(String id) {
        return switch (id) {
            case "protection" -> charm("shield", 0x6CA8FF, Move.PULSE, Air.HOVER);
            case "fire_protection" -> charm("magma_cream", 0xFF9A3C, Move.PULSE, Air.FALL);
            case "blast_protection" -> charm("tnt", 0xFF7A50, Move.SHAKE, Air.BURST);
            case "projectile_protection" -> charm("arrow", 0xD8C8A0, Move.DASH, Air.GUST);
            case "feather_falling" -> charm("feather", 0xE8F0FF, Move.FLOAT, Air.FALL);
            case "respiration" -> charm("pufferfish", 0x8CDCFF, Move.FLOAT, Air.RISE);
            case "aqua_affinity" -> charm("heart_of_the_sea", 0x3C9CFF, Move.FLOAT, Air.WAVES);
            case "depth_strider" -> charm("nautilus_shell", 0x48C0E0, Move.FLOAT, Air.WAVES);
            case "frost_walker" -> charm("blue_ice", 0xA8E4FF, Move.PULSE, Air.FALL);
            case "soul_speed" -> charm("soul_lantern", 0x40E0E0, Move.FLOAT, Air.RISE);
            case "swift_sneak" -> charm("echo_shard", 0x20B8B0, Move.FLOAT, Air.HOVER);
            case "thorns" -> charm("cactus", 0x78D850, Move.SHAKE, Air.BURST);
            case "sharpness" -> charm("diamond_sword", 0xB8E8FF, Move.SWING, Air.BURST);
            case "smite" -> charm("zombie_head", 0xFFE070, Move.SHAKE, Air.RISE);
            case "bane_of_arthropods" -> charm("spider_eye", 0xD05070, Move.SHAKE, Air.HOVER);
            case "knockback" -> charm("piston", 0xE0D8C8, Move.DASH, Air.GUST);
            case "fire_aspect" -> charm("blaze_powder", 0xFF8420, Move.FLOAT, Air.RISE);
            case "looting" -> charm("gold_ingot", 0xFFCC40, Move.PULSE, Air.FALL);
            case "sweeping_edge" -> charm("golden_sword", 0xFFF0C0, Move.SWING, Air.GUST);
            case "efficiency" -> charm("golden_pickaxe", 0xFFE060, Move.SWING, Air.GUST);
            case "silk_touch" -> charm("grass_block", 0xC8F0B8, Move.FLOAT, Air.HOVER);
            case "unbreaking" -> charm("anvil", 0xFFB860, Move.STRIKE, Air.BURST);
            case "fortune" -> charm("emerald", 0x40F098, Move.PULSE, Air.RISE);
            case "power" -> charm("bow", 0xFF7CA8, Move.SHAKE, Air.GATHER);
            case "punch" -> charm("slime_ball", 0x90E878, Move.DASH, Air.BURST);
            case "flame" -> charm("fire_charge", 0xFFA030, Move.SPIN, Air.RISE);
            case "infinity" -> charm("ender_eye", 0x80E8B0, Move.SPIN, Air.GATHER);
            case "loyalty" -> charm("lead", 0xD8B890, Move.SWING, Air.GATHER);
            case "impaling" -> charm("prismarine_shard", 0x68D8C0, Move.STRIKE, Air.RISE);
            case "riptide" -> charm("trident", 0x50C0F0, Move.SPIN, Air.WAVES);
            case "channeling" -> charm("lightning_rod", 0xA8D0FF, Move.SHAKE, Air.BURST);
            case "multishot" -> charm("firework_rocket", 0xFF8890, Move.DASH, Air.BURST);
            case "piercing" -> charm("spectral_arrow", 0xFFE870, Move.DASH, Air.GUST);
            case "quick_charge" -> charm("crossbow", 0xFFC060, Move.SHAKE, Air.GATHER);
            case "mending" -> charm("experience_bottle", 0xA0FF50, Move.FLOAT, Air.GATHER);
            case "luck_of_the_sea" -> charm("tropical_fish", 0xFFA860, Move.SWING, Air.WAVES);
            case "lure" -> charm("fishing_rod", 0x80C8FF, Move.SWING, Air.WAVES);
            case "density" -> charm("heavy_core", 0xA8A8D0, Move.STRIKE, Air.FALL);
            case "breach" -> charm("mace", 0xC0A8F0, Move.STRIKE, Air.BURST);
            case "wind_burst" -> charm("wind_charge", 0xD0F0FF, Move.SPIN, Air.GUST);
            case "lunge" -> charm("iron_spear", 0xF0E0B8, Move.DASH, Air.GUST);
            case "binding_curse" -> charm("iron_chain", 0xE83848, Move.SHAKE, Air.GATHER);
            case "vanishing_curse" -> charm("ender_pearl", 0xB060F0, Move.SPIN, Air.RISE);
            // Enchantments added by other mods share the book, in a color of their own.
            default -> charm("enchanted_book", net.minecraft.util.Mth.hsvToRgb(Math.floorMod(id.hashCode(), 360) / 360f, 0.5f, 1), Move.FLOAT, Air.HOVER);
        };
    }

    private static Charm charm(String item, int color, Move move, Air air) {
        return new Charm(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(item))), color & 0xFFFFFF, move, air);
    }
}
