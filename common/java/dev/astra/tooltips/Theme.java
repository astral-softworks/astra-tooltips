package dev.astra.tooltips;

public enum Theme {
    ASTRA("Astra", 0xA9B4C6, 0x7FE08A, 0x6FB8FF, 0xC98BFF, 0xD98563, 0xFFD45E, 0xEC6A70),
    DUNGEONS("Dungeons", 0x9C948A, 0x5FD13C, 0x35A8F0, 0xB45BFF, 0xC8603A, 0xFFAE20, 0xE8342A),
    BEDROCK("Bedrock", 0x2B0A63, 0x2E9E3A, 0x2470C0, 0xB034B4, 0x8A4A30, 0xC89010, 0xB02030),
    JADE("Jade", 0x383838, 0x383838, 0x383838, 0x383838, 0x383838, 0x383838, 0x383838),
    VANILLA("Enhanced Vanilla", 0xB0B0B0, 0x6BD23A, 0x4C7DF5, 0x9A55F5, 0xB86A48, 0xF5AE1E, 0xE0263C),
    COZY("Cozy", 0xE8C9A0, 0xA8D88A, 0x8FCBE8, 0xCBA8F0, 0xE0A080, 0xF2D070, 0xE8776A);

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
