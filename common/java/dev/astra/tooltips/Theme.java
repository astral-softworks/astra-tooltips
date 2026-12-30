package dev.astra.tooltips;

public enum Theme {
    ASTRA("Astra", 0x8AB4F8, 0xF5D76E, 0x7FDDF7, 0xE79BFF, 0xB4B0FF, 0xEC8078),
    DUNGEONS("Dungeons", 0x9C948A, 0x5FD13C, 0xFF8A2A, 0xC65BFF, 0xD070FF, 0xE8342A),
    BEDROCK("Bedrock", 0x2B0A63, 0xB99A1C, 0x24A6B8, 0xB034B4, 0x6A35D0, 0xB02030),
    JADE("Jade", 0x383838, 0x383838, 0x383838, 0x383838, 0x383838, 0x383838),
    VANILLA("Enhanced Vanilla", 0xB0B0B0, 0x6BD23A, 0x4C7DF5, 0x9A55F5, 0xF5AE1E, 0xE0263C),
    COZY("Cozy", 0xE8C9A0, 0xA8D88A, 0x8FCBE8, 0xF0A6D0, 0xBBA8F0, 0xE8776A);

    public final String title;
    private final int[] colors;

    Theme(String title, int... colors) {
        this.title = title;
        this.colors = colors;
    }

    public int color(Kind kind) {
        return colors[kind.ordinal()];
    }
}
