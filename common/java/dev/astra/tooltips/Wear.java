package dev.astra.tooltips;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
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
        // Astra is smooth and glassy, so it fractures in hairlines where the pixel themes crack in blocks.
        boolean glass = Config.get().theme == Theme.ASTRA;
        if (glass) count = 1 + Math.round(worn * 4);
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
            if (glass) {
                fracture(mesh, random, side, left, top, right, bottom, along, worn);
                continue;
            }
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

    /** A break in glass, running in from a point on the rim. */
    private static void fracture(Mesh mesh, Random random, int side, int left, int top, int right, int bottom, int along, float worn) {
        float x = side < 2 ? left + along : side == 2 ? left + 0.5f : right - 0.5f;
        float y = side == 0 ? top + 0.5f : side == 1 ? bottom - 0.5f : top + along;
        float inward = switch (side) {
            case 0 -> Mth.HALF_PI;
            case 1 -> -Mth.HALF_PI;
            case 2 -> 0;
            default -> Mth.PI;
        };
        // One long fissure that wanders off at a slant, and on a worn item a short one hugging the rim.
        float slant = (random.nextBoolean() ? 1 : -1) * (0.35f + random.nextFloat() * 0.45f);
        fissure(mesh, random, x, y, inward + slant, 8 + worn * 14, worn, left, top, right, bottom);
        if (worn > 0.45f) fissure(mesh, random, x, y, inward - Math.signum(slant) * 1.3f, 5 + worn * 6, 0, left, top, right, bottom);
    }

    private static void fissure(Mesh mesh, Random random, float x, float y, float angle, float reach, float worn, int left, int top, int right, int bottom) {
        int parts = 6;
        for (int part = 0; part < parts; part++) {
            // Short crooked steps that zigzag around the way it is heading.
            float bend = angle + (part % 2 == 0 ? 1 : -1) * (0.15f + random.nextFloat() * 0.55f);
            float step = reach / parts * (0.6f + random.nextFloat() * 0.8f);
            float nx = Math.clamp(x + Mth.cos(bend) * step, left + 0.5f, right - 0.5f);
            float ny = Math.clamp(y + Mth.sin(bend) * step, top + 0.5f, bottom - 0.5f);
            float wide = 0.6f * (1 - part / (float) parts);
            hair(mesh, x, y, nx, ny, wide, wide - 0.1f, 165 - part * 22);
            if (worn > 0.3f && (part == 1 || part == 3 && worn > 0.7f)) {
                float off = angle + (part == 1 ? 0.95f : -0.95f);
                float length = reach * (0.18f + random.nextFloat() * 0.14f);
                float mx = Math.clamp(nx + Mth.cos(off) * length * 0.55f, left + 0.5f, right - 0.5f);
                float my = Math.clamp(ny + Mth.sin(off) * length * 0.55f, top + 0.5f, bottom - 0.5f);
                hair(mesh, nx, ny, mx, my, 0.25f, 0.15f, 100);
                hair(mesh, mx, my, Math.clamp(mx + Mth.cos(off + 0.5f) * length * 0.45f, left + 0.5f, right - 0.5f),
                        Math.clamp(my + Mth.sin(off + 0.5f) * length * 0.45f, top + 0.5f, bottom - 0.5f), 0.15f, 0.03f, 70);
            }
            x = nx;
            y = ny;
        }
    }

    /** A smooth tapering line with soft sides, and a dark one beside it for depth. */
    private static void hair(Mesh mesh, float x0, float y0, float x1, float y1, float from, float to, int alpha) {
        float length = Mth.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0));
        if (length < 0.01f) return;
        float ux = -(y1 - y0) / length, uy = (x1 - x0) / length;
        stroke(mesh, x0 + 0.6f, y0 + 0.6f, x1 + 0.6f, y1 + 0.6f, ux, uy, from, to, alpha / 2 << 24);
        stroke(mesh, x0, y0, x1, y1, ux, uy, from, to, alpha << 24 | 0xE4EEFF);
    }

    private static void stroke(Mesh mesh, float x0, float y0, float x1, float y1, float ux, float uy, float from, float to, int color) {
        float soft = Tooltips.pixel();
        int none = color & 0xFFFFFF;
        float a = from / 2, b = Math.max(0, to) / 2;
        mesh.quad(x0 - ux * a, y0 - uy * a, color, x1 - ux * b, y1 - uy * b, color, x1 + ux * b, y1 + uy * b, color, x0 + ux * a, y0 + uy * a, color);
        for (int way = -1; way <= 1; way += 2) {
            mesh.quad(x0 + ux * a * way, y0 + uy * a * way, color, x1 + ux * b * way, y1 + uy * b * way, color,
                    x1 + ux * (b + soft) * way, y1 + uy * (b + soft) * way, none, x0 + ux * (a + soft) * way, y0 + uy * (a + soft) * way, none);
        }
    }

    private static void pixel(Mesh mesh, int side, int left, int top, int right, int bottom, int along, int in, int color) {
        int x = side < 2 ? left + along : side == 2 ? left + in : right - 1 - in;
        int y = side == 0 ? top + in : side == 1 ? bottom - 1 - in : top + along;
        mesh.rect(x, y, x + 1, y + 1, color);
    }
}
