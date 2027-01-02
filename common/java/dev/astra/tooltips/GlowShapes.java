package dev.astra.tooltips;

import net.minecraft.util.Mth;

final class GlowShapes {
    private GlowShapes() {
    }

    static void drawOrb(GuiMesh mesh, float x, float y, float radius, int color, int alpha) {
        if (alpha <= 3 || radius <= 0.1f) return;
        int heart = TooltipRenderer.argb(color, alpha), body = TooltipRenderer.argb(color, alpha * 2 / 3),
                edge = TooltipRenderer.argb(color, 0);
        float inner = radius * 0.55f;
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12, c = (i + 1) * Mth.TWO_PI / 12;
            float ax = Mth.cos(a), ay = Mth.sin(a), cx = Mth.cos(c), cy = Mth.sin(c);
            mesh.addTriangle(x, y, heart, x + ax * inner, y + ay * inner, body, x + cx * inner, y + cy * inner, body);
            mesh.addQuad(x + ax * inner, y + ay * inner, body, x + ax * radius, y + ay * radius, edge,
                    x + cx * radius, y + cy * radius, edge, x + cx * inner, y + cy * inner, body);
        }
    }

    static void drawStar(GuiMesh mesh, float x, float y, float radius, int color, int alpha) {
        if (alpha <= 3 || radius <= 0.3f) return;
        drawOrb(mesh, x, y, radius * 0.75f, color, alpha / 2);
        int white = TooltipRenderer.argb(TooltipRenderer.mix(color, 0xFFFFFF, 0.6f), alpha), tip = TooltipRenderer.argb(color, 0);
        float wide = Math.max(0.35f, radius * 0.17f);
        mesh.addTriangle(x, y - radius, tip, x - wide, y, white, x + wide, y, white);
        mesh.addTriangle(x, y + radius, tip, x + wide, y, white, x - wide, y, white);
        mesh.addTriangle(x - radius, y, tip, x, y + wide, white, x, y - wide, white);
        mesh.addTriangle(x + radius, y, tip, x, y - wide, white, x, y + wide, white);
    }
}
