package dev.astra.tooltips;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix4f;

import java.util.Arrays;

public final class GuiMesh {

    private final Matrix4f pose;
    private final float alpha;
    private int[] data = new int[4096];
    private int size;

    public GuiMesh(GuiPose pose, ScreenRectangle area, float alpha) {
        this.pose = new Matrix4f(pose.matrix());
        this.alpha = alpha;
    }

    static void pushClip(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        graphics.enableScissor(x0, y0, x1, y1);
    }

    static void popClip(GuiGraphicsExtractor graphics) {
        graphics.disableScissor();
    }

    void anchor(float x, float y) {
        TimeStopEffect.place(pose.m00() * x + pose.m30(), pose.m11() * y + pose.m31(), pose.m11());
    }

    public void fillRect(float x0, float y0, float x1, float y1, int color) {
        fillRect(x0, y0, x1, y1, color, color, color, color);
    }

    public void fillVerticalGradient(float x0, float y0, float x1, float y1, int top, int bottom) {
        fillRect(x0, y0, x1, y1, top, bottom, bottom, top);
    }

    public void fillHorizontalGradient(float x0, float y0, float x1, float y1, int left, int right) {
        fillRect(x0, y0, x1, y1, left, left, right, right);
    }

    public void fillRect(float x0, float y0, float x1, float y1, int c0, int c1, int c2, int c3) {
        if (x1 <= x0 || y1 <= y0) return;
        addQuad(x0, y0, c0, x0, y1, c1, x1, y1, c2, x1, y0, c3);
    }

    public void addTriangle(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2) {
        addQuad(x0, y0, c0, x1, y1, c1, x2, y2, c2, x2, y2, c2);
    }

    public void addQuad(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
        if ((c0 | c1 | c2 | c3) >>> 24 == 0) return;
        if (size + 12 > data.length) data = Arrays.copyOf(data, data.length * 2);
        float turn = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0) + (x2 - x0) * (y3 - y0) - (y2 - y0) * (x3 - x0);
        addVertex(x0, y0, c0);
        if (turn <= 0) {
            addVertex(x1, y1, c1);
            addVertex(x2, y2, c2);
            addVertex(x3, y3, c3);
        } else {
            addVertex(x3, y3, c3);
            addVertex(x2, y2, c2);
            addVertex(x1, y1, c1);
        }
    }

    private void addVertex(float x, float y, int color) {
        data[size++] = Float.floatToRawIntBits(x);
        data[size++] = Float.floatToRawIntBits(y);
        data[size++] = (int) ((color >>> 24) * alpha) << 24 | color & 0xFFFFFF;
    }

    void buildVertices(VertexConsumer consumer, float z, int minAlpha) {
        for (int i = 0; i < size; i += 12) {
            if (data[i + 2] >>> 24 < minAlpha) continue;
            for (int j = i; j < i + 12; j += 3) {
                float x = Float.intBitsToFloat(data[j]), y = Float.intBitsToFloat(data[j + 1]);
                consumer.addVertex(pose.m00() * x + pose.m10() * y + pose.m30(), pose.m01() * x + pose.m11() * y + pose.m31(), z)
                        .setColor(data[j + 2]);
            }
        }
    }
}
