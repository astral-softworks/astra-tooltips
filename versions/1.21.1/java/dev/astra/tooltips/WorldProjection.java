package dev.astra.tooltips;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class WorldProjection {

    private static final Matrix4f MATRIX = new Matrix4f();

    private WorldProjection() {}

    public static void set(Matrix4f view, Matrix4f projection) {
        projection.mul(view, MATRIX);
    }

    static Vec3 toScreen(Vec3 at) {
        var away = at.subtract(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()).toVector3f();
        return new Vec3(MATRIX.transformProject(away, new Vector3f()));
    }
}
