package dev.astra.tooltips.mixin.render;

import dev.astra.tooltips.LootBeam;
import dev.astra.tooltips.WorldProjection;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void astra$rememberProjection(DeltaTracker delta, boolean outline, Camera camera, GameRenderer renderer, LightTexture light,
            Matrix4f view, Matrix4f projection, CallbackInfo info) {
        WorldProjection.set(view, projection);
    }

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4fStack;popMatrix()Lorg/joml/Matrix4fStack;"))
    private void astra$renderBeams(CallbackInfo info) {
        LootBeam.renderQueued();
    }
}
