package dev.astra.tooltips;

import java.util.Locale;

public enum TooltipEffect {
    GLOW,
    WAVES,
    SPARKLES,
    RAYS,
    SHIMMER;

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    boolean builtInto(TooltipTheme theme) {
        boolean ornate = theme == TooltipTheme.DUNGEONS || theme == TooltipTheme.BEDROCK;
        if (this == WAVES) return ornate || theme == TooltipTheme.VANILLA;
        return ornate || theme == TooltipTheme.ASTRA;
    }
}
