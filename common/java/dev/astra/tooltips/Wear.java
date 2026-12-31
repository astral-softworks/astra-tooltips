package dev.astra.tooltips;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.Random;

/** Cracks in a card's frame that spread as its item wears out, and are gone once it is repaired. */
final class Wear {

    private static final int DARK = 0xE0000000;
    private static final int LIT = 0x55FFFFFF;

    private static float damage;
    private static long seed;

    private Wear() {}

    static void look(ItemStack stack) {
        forget();
        if (!Config.get().cracks || !stack.isDamageableItem()) return;
        damage = stack.getDamageValue() / (float) stack.getMaxDamage();
        seed = BuiltInRegistries.ITEM.getKey(stack.getItem()).hashCode();
    }

    static void forget() {
        damage = 0;
    }

    static void draw(Mesh mesh, int left, int top, int right, int bottom) {
        int width = right - left, height = bottom - top;
        if (damage < 0.2f || width < 30 || height < 20) return;
        float worn = Math.min(1, (damage - 0.2f) / 0.75f);
        int count = 1 + Math.round(worn * 7);
        for (int i = 0; i < count; i++) {
            // Each crack has its own numbers, so new ones join without moving the old.
            var random = new Random(seed * 31 + i * 1009L);
            random.nextInt();
            int side = (int) Math.floorMod(seed + i * 3, 4L);
            boolean flat = side < 2;
            int span = flat ? width : height;
            // Rounded corners stay clear, or a crack would start beside the card.
            int clear = Math.min(10, span / 3);
            int along = clear + random.nextInt(Math.max(1, span - clear * 2));
            int length = 3 + Math.round(worn * 6) + random.nextInt(3);
            int lean = random.nextBoolean() ? 1 : -1;
            for (int step = 0; step < length; step++) {
                if (step > 0 && random.nextInt(3) > 0) along += random.nextInt(4) == 0 ? -lean : lean;
                along = Math.clamp(along, 4, span - 5);
                pixel(mesh, side, left, top, right, bottom, along, step, DARK);
                pixel(mesh, side, left, top, right, bottom, along + 1, step, LIT);
                // Wide at the edge, and forked halfway on a badly worn item.
                if (step < 2 && worn > 0.4f) pixel(mesh, side, left, top, right, bottom, along - 1, step, DARK);
                if (worn > 0.55f && step >= length / 2) pixel(mesh, side, left, top, right, bottom, along - lean * (step - length / 2 + 1), step, DARK);
            }
        }
    }

    private static void pixel(Mesh mesh, int side, int left, int top, int right, int bottom, int along, int in, int color) {
        int x = side < 2 ? left + along : side == 2 ? left + in : right - 1 - in;
        int y = side == 0 ? top + in : side == 1 ? bottom - 1 - in : top + along;
        mesh.rect(x, y, x + 1, y + 1, color);
    }
}
