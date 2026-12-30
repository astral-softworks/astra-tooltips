package dev.astra.tooltips;

import dev.astra.tooltips.mixin.TextTooltipAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Puts a small icon in front of the lines that list an item's stats. */
final class Stats {

    // What vanilla writes in front of the stat's name: " 8 ", "+2 " or "-10% ".
    private static final Pattern AMOUNT = Pattern.compile("\\s*[+\\-]?([0-9]+(?:[.,][0-9]+)?)%?\\s+(.+)");

    static List<ClientTooltipComponent> icons(List<ClientTooltipComponent> lines) {
        var result = new ArrayList<>(lines);
        for (int i = 0; i < result.size(); i++) {
            if (!(result.get(i) instanceof ClientTextTooltip line)) continue;
            var text = ((TextTooltipAccessor) line).astra$text();
            var read = new StringBuilder();
            text.accept((index, style, point) -> {
                read.appendCodePoint(point);
                return true;
            });
            var match = AMOUNT.matcher(read);
            if (!match.matches()) continue;
            var icon = icon(match.group(2), Float.parseFloat(match.group(1).replace(',', '.')));
            if (icon != null) result.set(i, new Stat(Identifier.fromNamespaceAndPath("astra_tooltips", "stat/" + icon), trim(text)));
        }
        return result;
    }

    private static String icon(String name, float amount) {
        for (var attribute : BuiltInRegistries.ATTRIBUTE) {
            if (!Component.translatable(attribute.getDescriptionId()).getString().equals(name)) continue;
            var id = BuiltInRegistries.ATTRIBUTE.getKey(attribute).getPath();
            return switch (id) {
                case "attack_damage", "sweeping_damage_ratio" -> "attack_damage";
                case "attack_speed" -> amount >= 1.6f ? "fast_attack" : "slow_attack";
                case "armor" -> "armor";
                case "armor_toughness" -> "toughness";
                case "knockback_resistance", "explosion_knockback_resistance", "attack_knockback" -> "knockback_resist";
                case "max_health", "max_absorption" -> "health";
                case "movement_speed", "sneaking_speed", "water_movement_efficiency", "movement_efficiency", "step_height",
                     "jump_strength", "safe_fall_distance", "fall_damage_multiplier" -> "move_speed";
                case "block_break_speed", "mining_efficiency", "submerged_mining_speed", "block_interaction_range" -> "mining_speed";
                case "entity_interaction_range" -> "ranged_damage";
                case "burning_time" -> "fire_damage";
                case "luck" -> "luck";
                default -> null;
            };
        }
        return null;
    }

    /** Drops the space vanilla indents some stats with, so that every icon lines up. */
    private static FormattedCharSequence trim(FormattedCharSequence text) {
        return sink -> {
            boolean[] started = {false};
            return text.accept((index, style, point) -> {
                if (!started[0] && point == ' ') return true;
                started[0] = true;
                return sink.accept(index, style, point);
            });
        };
    }

    private record Stat(Identifier icon, FormattedCharSequence text) implements ClientTooltipComponent {

        @Override
        public int getHeight(Font font) {
            return 10;
        }

        @Override
        public int getWidth(Font font) {
            return 12 + font.width(text);
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon, x, y - 1, 9, 9, Tooltips.fade(0xFFFFFFFF));
            graphics.text(font, text, x + 12, y, Tooltips.fade(0xFFFFFFFF));
        }
    }
}
