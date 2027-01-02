package dev.astra.tooltips.mixin.compat;

import dev.astra.tooltips.JadeIntegration;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "snownee.jade.overlay.OverlayRenderer", remap = false)
public abstract class JadeOverlayRendererMixin {

    @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void astra$captureBox(@Coerce Object box, GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                   float partial, CallbackInfo info) {
        if (JadeIntegration.isHidden()) {
            info.cancel();
            return;
        }
        JadeIntegration.box = box;
    }

    @Inject(method = "renderOverlay", at = @At("RETURN"), require = 0)
    private static void astra$releaseBox(@Coerce Object box, GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                    float partial, CallbackInfo info) {
        JadeIntegration.box = null;
    }
}
