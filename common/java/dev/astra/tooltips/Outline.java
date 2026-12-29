package dev.astra.tooltips;

import net.minecraft.util.Mth;

public final class Outline {

    private static final int CORNER = 5;
    private static final int EDGE = 10;
    public static final int COUNT = 4 * (CORNER + EDGE);

    public final float[] x = new float[COUNT + 1];
    public final float[] y = new float[COUNT + 1];
    private final float[] nx = new float[COUNT + 1];
    private final float[] ny = new float[COUNT + 1];
    public final float[] along = new float[COUNT + 1];

    public void set(float left, float top, float right, float bottom, float radius) {
        int n = 0;
        for (int side = 0; side < 4; side++) {
            float cx = side == 0 || side == 3 ? left + radius : right - radius;
            float cy = side < 2 ? top + radius : bottom - radius;
            for (int i = 0; i <= CORNER; i++) {
                float angle = Mth.PI + side * Mth.HALF_PI + Mth.HALF_PI * i / CORNER;
                point(n++, cx, cy, Mth.cos(angle), Mth.sin(angle), radius);
            }
            float ex = side == 0 ? right - radius : side == 1 ? right : side == 2 ? left + radius : left;
            float ey = side == 0 ? top : side == 1 ? bottom - radius : side == 2 ? bottom : top + radius;
            for (int i = 1; i < EDGE; i++) {
                float delta = i / (float) EDGE;
                nx[n] = nx[n - i];
                ny[n] = ny[n - i];
                x[n] = Mth.lerp(delta, x[n - i], ex);
                y[n] = Mth.lerp(delta, y[n - i], ey);
                n++;
            }
        }
        x[n] = x[0];
        y[n] = y[0];
        nx[n] = nx[0];
        ny[n] = ny[0];

        for (int i = 1; i <= COUNT; i++) {
            along[i] = along[i - 1] + Mth.sqrt(Mth.square(x[i] - x[i - 1]) + Mth.square(y[i] - y[i - 1]));
        }
        float length = along[COUNT];
        for (int i = 1; i <= COUNT; i++) along[i] /= length;
    }

    public float x(int i, float offset) {
        return x[i] + nx[i] * offset;
    }

    public float y(int i, float offset) {
        return y[i] + ny[i] * offset;
    }

    private void point(int i, float cx, float cy, float nx, float ny, float radius) {
        this.nx[i] = nx;
        this.ny[i] = ny;
        x[i] = cx + nx * radius;
        y[i] = cy + ny * radius;
    }
}
