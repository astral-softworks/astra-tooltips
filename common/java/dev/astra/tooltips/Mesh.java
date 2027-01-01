package dev.astra.tooltips;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Mesh implements GuiElementRenderState {

    private static final List<ScreenRectangle> WINDOWS = new ArrayList<>();

    private final Matrix3x2f pose;
    private final ScreenRectangle clip = window();
    private final ScreenRectangle bounds;
    private final float alpha;
    private int[] data = new int[4096];
    private int size;

    public Mesh(Matrix3x2fc pose, ScreenRectangle area, float alpha) {
        this.pose = new Matrix3x2f(pose);
        var full = area.transformMaxBounds(this.pose);
        this.bounds = clip == null ? full : clip.intersection(full);
        this.alpha = alpha;
    }

    /** Clips everything drawn until {@link #unclip}, meshes included. */
    static void clip(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        graphics.enableScissor(x0, y0, x1, y1);
        var area = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0).transformAxisAligned(graphics.pose());
        var inside = window() == null ? area : area.intersection(window());
        WINDOWS.add(inside == null ? ScreenRectangle.empty() : inside);
    }

    static void unclip(GuiGraphicsExtractor graphics) {
        graphics.disableScissor();
        WINDOWS.removeLast();
    }

    static ScreenRectangle window() {
        return WINDOWS.isEmpty() ? null : WINDOWS.getLast();
    }

    /** Tells the time-stop bubble where a point of this mesh lands on the screen. */
    void anchor(float x, float y) {
        TimeStop.place(pose.m00 * x + pose.m10 * y + pose.m20, pose.m01 * x + pose.m11 * y + pose.m21, (float) Math.hypot(pose.m00, pose.m01));
    }

    public void rect(float x0, float y0, float x1, float y1, int color) {
        rect(x0, y0, x1, y1, color, color, color, color);
    }

    public void vertical(float x0, float y0, float x1, float y1, int top, int bottom) {
        rect(x0, y0, x1, y1, top, bottom, bottom, top);
    }

    public void horizontal(float x0, float y0, float x1, float y1, int left, int right) {
        rect(x0, y0, x1, y1, left, left, right, right);
    }

    public void rect(float x0, float y0, float x1, float y1, int c0, int c1, int c2, int c3) {
        if (x1 <= x0 || y1 <= y0) return;
        quad(x0, y0, c0, x0, y1, c1, x1, y1, c2, x1, y0, c3);
    }

    public void triangle(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2) {
        quad(x0, y0, c0, x1, y1, c1, x2, y2, c2, x2, y2, c2);
    }

    public void quad(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
        if ((c0 | c1 | c2 | c3) >>> 24 == 0) return;
        if (size + 12 > data.length) data = Arrays.copyOf(data, data.length * 2);
        float turn = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0) + (x2 - x0) * (y3 - y0) - (y2 - y0) * (x3 - x0);
        vertex(x0, y0, c0);
        if (turn <= 0) {
            vertex(x1, y1, c1);
            vertex(x2, y2, c2);
            vertex(x3, y3, c3);
        } else {
            vertex(x3, y3, c3);
            vertex(x2, y2, c2);
            vertex(x1, y1, c1);
        }
    }

    private void vertex(float x, float y, int color) {
        data[size++] = Float.floatToRawIntBits(x);
        data[size++] = Float.floatToRawIntBits(y);
        data[size++] = (int) ((color >>> 24) * alpha) << 24 | color & 0xFFFFFF;
    }

    @Override
    public void buildVertices(VertexConsumer consumer) {
        for (int i = 0; i < size; i += 3) {
            float x = Float.intBitsToFloat(data[i]);
            float y = Float.intBitsToFloat(data[i + 1]);
            consumer.addVertex(pose.m00 * x + pose.m10 * y + pose.m20, pose.m01 * x + pose.m11 * y + pose.m21, 0).setColor(data[i + 2]);
        }
    }

    @Override
    public RenderPipeline pipeline() {
        return RenderPipelines.GUI;
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    @Override
    public ScreenRectangle scissorArea() {
        return clip;
    }

    @Override
    public ScreenRectangle bounds() {
        return bounds;
    }
}
