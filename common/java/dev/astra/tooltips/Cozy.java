package dev.astra.tooltips;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Everything that can be picked in the Cozy theme. */
public final class Cozy {

    public enum Part {
        BACKGROUND("Background"),
        BORDER("Border"),
        OUTLINE("Outline"),
        STITCHES("Stitches"),
        TITLE("Item name"),
        BUDDY("Buddy"),
        BLUSH("Blush"),
        BITS("Floaties"),
        DURABILITY("Durability");

        public final String title;

        Part(String title) {
            this.title = title;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Palette {
        COCOA("Cocoa", 0x3B2A27, 0xD9A274, 0x1E1311, 0x8F6A55, 0xFFF0DC, 0xF2B66D, 0xF28C9A, 0xF59AAA, 0x9BCB6C),
        STRAWBERRY("Strawberry milk", 0x4A2635, 0xF7A8BC, 0x24101A, 0xC9738C, 0xFFE9EF, 0xFFF1E6, 0xFF8FA8, 0xFF7F9F, 0xFF9DB5),
        MATCHA("Matcha", 0x27352A, 0xA9C98A, 0x121A13, 0x6E8C62, 0xF3F7DF, 0xF4EAD2, 0xE9A0A0, 0xC4E39A, 0xB4D67E),
        BLUEBERRY("Blueberry night", 0x252A46, 0x99A6E8, 0x10121F, 0x5F6AA8, 0xEEF0FF, 0xC9CCE0, 0xF0A0C8, 0xFFE08A, 0x8FB4FF);

        public final String title;
        private final int[] colors;

        Palette(String title, int... colors) {
            this.title = title;
            this.colors = colors;
        }

        public int color(Part part) {
            return colors[part.ordinal()];
        }

        /** The colors as they are written in the config file. */
        public Map<String, String> colors() {
            var map = new LinkedHashMap<String, String>();
            for (var part : Part.values()) map.put(part.id(), String.format("%06X", color(part)));
            return map;
        }

        static Palette of(Config config) {
            for (var palette : values()) {
                boolean same = true;
                for (var part : Part.values()) same &= config.color(part) == palette.color(part);
                if (same) return palette;
            }
            return null;
        }
    }

    public enum Buddy {
        CAT("Cat"),
        PUPPY("Puppy"),
        BUNNY("cncbunni"),
        CAPYBARA("Capybara"),
        AXOLOTL("Axolotl"),
        BEAR("Bear"),
        FROG("Frog"),
        CUSTOM("My drawing"),
        NONE("None");

        public final String title;

        Buddy(String title) {
            this.title = title;
        }
    }

    public enum Bits {
        HEARTS("Hearts"),
        STARS("Stars"),
        LEAVES("Leaves"),
        NONE("None");

        public final String title;

        Bits(String title) {
            this.title = title;
        }
    }

    private Cozy() {}
}
