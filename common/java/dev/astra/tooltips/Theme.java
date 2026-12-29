package dev.astra.tooltips;

public enum Theme {
    ASTRA("Astra", 0x8AB4F8, 0xF5D76E, 0x7FDDF7, 0xE79BFF, 0xB4B0FF, 0xEC8078),
    DUNGEONS("Dungeons", 0x9C948A, 0x5FD13C, 0xFF8A2A, 0xC65BFF, 0xD070FF, 0xE8342A),
    BEDROCK("Bedrock", 0x2B0A63, 0xB99A1C, 0x24A6B8, 0xB034B4, 0x6A35D0, 0xB02030),
    JADE("Jade", 0x383838, 0x383838, 0x383838, 0x383838, 0x383838, 0x383838),
    CREATE("Create", 0x9BA197, 0xE3C23F, 0x48C4CC, 0xD65BD6, 0x9F86E8, 0xD9483B);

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
