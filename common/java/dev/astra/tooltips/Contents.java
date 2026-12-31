package dev.astra.tooltips;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Pictures for what an item holds: the inside of a shulker box, and what food fills. */
final class Contents {

    private static final int CELL = 18;

    // Where another mod already shows one of these, ours steps aside so it isn't on the card twice.
    private static final boolean BOXES_SHOWN = present("com/misterpemodder/shulkerboxtooltip/ShulkerBoxTooltipClient");
    private static final boolean FOOD_SHOWN = present("squeek/appleskin/client/TooltipOverlayHandler");

    private Contents() {}

    private static boolean present(String type) {
        return Contents.class.getClassLoader().getResource(type + ".class") != null;
    }

    static boolean has(ItemStack stack) {
        var config = Config.get();
        return food(config) && stack.has(DataComponents.FOOD) || boxes(config) && !items(stack).isEmpty();
    }

    private static boolean boxes(Config config) {
        return config.containers && !BOXES_SHOWN;
    }

    private static boolean food(Config config) {
        return config.foodInfo && !FOOD_SHOWN;
    }

    static List<ClientTooltipComponent> add(ItemStack stack, List<ClientTooltipComponent> lines) {
        var config = Config.get();
        var result = new ArrayList<>(lines);
        var items = items(stack);
        if (boxes(config) && !items.isEmpty()) {
            listed(stack, items, result);
            boolean shulker = stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock;
            var slots = new ArrayList<>(items);
            while (shulker && slots.size() < 27) slots.add(ItemStack.EMPTY);
            result.add(0, new Grid(List.copyOf(slots.subList(0, Math.min(54, slots.size())))));
        }
        var food = stack.get(DataComponents.FOOD);
        if (food(config) && food != null) result.add(0, new Food(food));
        return result;
    }

    /** Every slot up to the last one in use, or nothing for an empty box. */
    private static List<ItemStack> items(ItemStack stack) {
        var contents = stack.get(DataComponents.CONTAINER);
        if (contents == null) return List.of();
        var items = contents.allItemsCopyStream().collect(Collectors.toList());
        return items.stream().allMatch(ItemStack::isEmpty) ? List.of() : items;
    }

    /** The game's own list of the first few items says nothing the grid doesn't. */
    private static void listed(ItemStack stack, List<ItemStack> items, List<ClientTooltipComponent> lines) {
        var named = new ArrayList<String>();
        int rest = 0;
        for (var item : items) {
            if (item.isEmpty()) continue;
            if (named.size() < 5) named.add(Component.translatable("item.container.item_count", item.getHoverName(), item.getCount()).getString());
            else rest++;
        }
        if (rest > 0) named.add(Component.translatable("item.container.more_items", rest).getString());
        lines.removeIf(line -> line instanceof ClientTextTooltip text && named.remove(Tags.read(text)));
    }

    private record Grid(List<ItemStack> slots) implements ClientTooltipComponent {

        private int columns() {
            return Math.min(9, slots.size());
        }

        private int rows() {
            return (slots.size() + 8) / 9;
        }

        @Override
        public int getHeight(Font font) {
            return rows() * CELL + 3;
        }

        @Override
        public int getWidth(Font font) {
            return columns() * CELL;
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            Painter.cells(graphics, x, y, CELL, columns(), slots.size());
        }

        @Override
        public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
            // Items can't be see-through, so they wait for the card to be mostly there.
            if (Tooltips.alpha() < 0.6f) return;
            for (int i = 0; i < slots.size(); i++) {
                var item = slots.get(i);
                if (item.isEmpty()) continue;
                int left = x + i % 9 * CELL + 1, top = y + i / 9 * CELL + 1;
                graphics.fakeItem(item, left, top);
                graphics.itemDecorations(font, item, left, top);
            }
        }
    }

    private record Food(FoodProperties food) implements ClientTooltipComponent {

        private static final Identifier FULL = Identifier.withDefaultNamespace("hud/food_full");
        private static final Identifier HALF = Identifier.withDefaultNamespace("hud/food_half");
        private static final Identifier EMPTY = Identifier.withDefaultNamespace("hud/food_empty");
        // A golden drumstick. K is the outline, G the gold, L its shine and D its shade.
        private static final String[] GOLDEN = {
                "..KKKK...",
                ".KLLGGK..",
                ".KLGGGGK.",
                ".KGGGGGK.",
                "..KGGGDK.",
                "...KDDK..",
                "....KKKK.",
                "......KLK",
                ".......K.",
        };

        private static String saturation(FoodProperties food) {
            float value = food.saturation();
            return value == Math.round(value) ? Integer.toString(Math.round(value)) : String.format(Locale.ROOT, "%.1f", value);
        }

        private static int icons(float points) {
            return Math.clamp((int) Math.ceil(points / 2), 1, 10);
        }

        @Override
        public int getHeight(Font font) {
            return 22;
        }

        @Override
        public int getWidth(Font font) {
            return Math.max(icons(food.nutrition()) * 8 + 5 + font.width("+" + food.nutrition()),
                    icons(food.saturation()) * 8 + 5 + font.width("+" + saturation(food)));
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            // Hunger in the game's own drumsticks, and saturation under it in gold ones.
            row(graphics, font, x, y, food.nutrition(), Integer.toString(food.nutrition()), false, 0xFFD8B08C);
            row(graphics, font, x, y + 10, food.saturation(), saturation(food), true, 0xFFFFD84A);
        }

        private static void row(GuiGraphicsExtractor graphics, Font font, int x, int y, float points, String amount, boolean golden, int ink) {
            int count = icons(points);
            for (int i = 0; i < count; i++) {
                if (golden) {
                    golden(graphics, x + i * 8, y);
                    continue;
                }
                boolean half = points - i * 2 <= 1;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, EMPTY, x + i * 8, y, 9, 9, Tooltips.fade(0xFFFFFFFF));
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, half ? HALF : FULL, x + i * 8, y, 9, 9, Tooltips.fade(0xFFFFFFFF));
            }
            graphics.text(font, "+" + amount, x + count * 8 + 4, y + 1, Tooltips.fade(ink));
        }

        private static void golden(GuiGraphicsExtractor graphics, int x, int y) {
            for (int row = 0; row < GOLDEN.length; row++) {
                for (int column = 0; column < GOLDEN[row].length(); column++) {
                    int color = switch (GOLDEN[row].charAt(column)) {
                        case 'K' -> 0xFF3A2406;
                        case 'G' -> 0xFFF7C531;
                        case 'L' -> 0xFFFFF0A8;
                        case 'D' -> 0xFFC98A12;
                        default -> 0;
                    };
                    if (color != 0) graphics.fill(x + column, y + row, x + column + 1, y + row + 1, Tooltips.fade(color));
                }
            }
        }
    }
}
