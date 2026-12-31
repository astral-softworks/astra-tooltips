package dev.astra.tooltips;

import java.util.Locale;

/** The effects every theme can wear. Each theme remembers its own switches and starts with the ones it was drawn with. */
public enum Effect {
    GLOW,
    WAVES,
    SPARKLES,
    RAYS,
    SHIMMER;

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    boolean builtInto(Theme theme) {
        boolean ornate = theme == Theme.DUNGEONS || theme == Theme.BEDROCK;
        // The item scenery is Minecraft art, so it goes with the themes that look like the game.
        if (this == WAVES) return ornate || theme == Theme.VANILLA;
        return ornate || theme == Theme.ASTRA;
    }
}
