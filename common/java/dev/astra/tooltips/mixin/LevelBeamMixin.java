package dev.astra.tooltips.mixin;

import dev.astra.tooltips.LootBeam;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the loot beams after everything in the world, while the camera is still set up for it. */
@Mixin(LevelRenderer.class)
public abstract class LevelBeamMixin {

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4fStack;popMatrix()Lorg/joml/Matrix4fStack;"))
    private void astra$beams(CallbackInfo info) {
        LootBeam.flush();
    }
}
