package dev.astra.tooltips;

import net.minecraft.util.Mth;

import java.util.Arrays;

/** A small picture with one cell for each pixel of the interface, so effects are made of the same pixels as the game's textures. */
final class Raster {

    // How many steps light fades in. Few steps give it the flat bands of pixel art.
    private static final float STEPS = 12;

    private static float[] inside = new float[0];
    private static float insideWidth;
    private static float insideHeight;
    private static float insideRadius;

    final int width;
    final int height;
    private final int[] colors;
    private final float[] alphas;

    Raster(float w, float h, float radius) {
        width = Math.max(1, (int) Math.ceil(w));
        height = Math.max(1, (int) Math.ceil(h));
        colors = new int[width * height];
        alphas = new float[width * height];
        if (inside.length != width * height || insideWidth != w || insideHeight != h || insideRadius != radius) {
            inside = new float[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) inside[y * width + x] = distance(x + 0.5f, y + 0.5f, w, h, radius);
            }
            insideWidth = w;
            insideHeight = h;
            insideRadius = radius;
        }
    }

    static float distance(float x, float y, float w, float h, float radius) {
        float qx = Math.abs(x - w / 2) - (w / 2 - radius), qy = Math.abs(y - h / 2) - (h / 2 - radius);
        return radius - Mth.length(Math.max(qx, 0), Math.max(qy, 0)) - Math.min(Math.max(qx, qy), 0);
    }

    /** Puts a color on a pixel, unless it lies outside the panel's outline. */
    void set(int x, int y, int color, float alpha) {
        if (x < 0 || y < 0 || x >= width || y >= height || alpha <= 0.02f) return;
        int i = y * width + x;
        if (inside[i] < 0.3f) return;
        alpha = Math.min(alpha, 1);
        float below = alphas[i] * (1 - alpha), sum = alpha + below;
        colors[i] = below <= 0 ? color & 0xFFFFFF : Painter.mix(colors[i], color, alpha / sum);
        alphas[i] = sum;
    }

    void clear() {
        Arrays.fill(alphas, 0);
    }

    /** Hands the picture over as rows of equal pixels. */
    void draw(Mesh mesh, float left, float top) {
        for (int y = 0; y < height; y++) {
            int start = 0, last = 0;
            for (int x = 0; x <= width; x++) {
                int color = x == width ? 0 : at(y * width + x);
                if (color == last) continue;
                if (last != 0) mesh.rect(left + start, top + y, left + x, top + y + 1, last);
                start = x;
                last = color;
            }
        }
    }

    private int at(int i) {
        int alpha = Math.round(Math.round(alphas[i] * STEPS) / STEPS * 255);
        if (alpha == 0) return 0;
        int color = colors[i];
        return alpha << 24 | step(color >> 16) << 16 | step(color >> 8) << 8 | step(color);
    }

    private static int step(int channel) {
        return Math.min(255, ((channel & 255) + 4) / 10 * 10);
    }
}
