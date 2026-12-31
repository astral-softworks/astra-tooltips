package dev.astra.tooltips;

import net.minecraft.util.Mth;

/** Smooth shapes of light, for Astra's sparkles. */
final class Glow {
    private Glow() {
    }

    /** A round of light, brightest in the middle. */
    static void orb(Mesh mesh, float x, float y, float radius, int color, int alpha) {
        if (alpha <= 3 || radius <= 0.1f) return;
        int heart = Painter.argb(color, alpha), body = Painter.argb(color, alpha * 2 / 3), edge = Painter.argb(color, 0);
        float inner = radius * 0.55f;
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12, c = (i + 1) * Mth.TWO_PI / 12;
            float ax = Mth.cos(a), ay = Mth.sin(a), cx = Mth.cos(c), cy = Mth.sin(c);
            mesh.triangle(x, y, heart, x + ax * inner, y + ay * inner, body, x + cx * inner, y + cy * inner, body);
            mesh.quad(x + ax * inner, y + ay * inner, body, x + ax * radius, y + ay * radius, edge,
                    x + cx * radius, y + cy * radius, edge, x + cx * inner, y + cy * inner, body);
        }
    }

    /** A four pointed glint with thin tapering arms over a little glow. */
    static void star(Mesh mesh, float x, float y, float radius, int color, int alpha) {
        if (alpha <= 3 || radius <= 0.3f) return;
        orb(mesh, x, y, radius * 0.75f, color, alpha / 2);
        int white = Painter.argb(Painter.mix(color, 0xFFFFFF, 0.6f), alpha), tip = Painter.argb(color, 0);
        float wide = Math.max(0.35f, radius * 0.17f);
        mesh.triangle(x, y - radius, tip, x - wide, y, white, x + wide, y, white);
        mesh.triangle(x, y + radius, tip, x + wide, y, white, x - wide, y, white);
        mesh.triangle(x - radius, y, tip, x, y + wide, white, x, y - wide, white);
        mesh.triangle(x + radius, y, tip, x, y - wide, white, x, y + wide, white);
    }
}
