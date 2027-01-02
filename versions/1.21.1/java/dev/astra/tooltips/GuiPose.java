package dev.astra.tooltips;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

public record GuiPose(PoseStack stack) {

    public void pushMatrix() {
        stack.pushPose();
    }

    public void popMatrix() {
        stack.popPose();
    }

    public void translate(float x, float y) {
        stack.translate(x, y, 0);
    }

    public void scale(float x, float y) {
        stack.scale(x, y, 1);
    }

    public Vector2f transformPosition(float x, float y, Vector2f into) {
        var point = matrix().transformPosition(x, y, 0, new Vector3f());
        return into.set(point.x, point.y);
    }

    public float m00() {
        return matrix().m00();
    }

    public float m11() {
        return matrix().m11();
    }

    Matrix4f matrix() {
        return stack.last().pose();
    }
}
