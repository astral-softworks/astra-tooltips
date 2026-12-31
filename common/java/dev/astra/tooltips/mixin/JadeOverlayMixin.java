package dev.astra.tooltips.mixin;

import dev.astra.tooltips.JadePanel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Notes which box is the one around the whole of Jade's overlay. */
@Pseudo
@Mixin(targets = "snownee.jade.overlay.OverlayRenderer", remap = false)
public abstract class JadeOverlayMixin {

    @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void astra$open(@Coerce Object box, net.minecraft.client.gui.GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                   float partial, CallbackInfo info) {
        if (JadePanel.hidden()) {
            info.cancel();
            return;
        }
        JadePanel.box = box;
    }

    @Inject(method = "renderOverlay", at = @At("RETURN"), require = 0)
    private static void astra$close(@Coerce Object box, net.minecraft.client.gui.GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                    float partial, CallbackInfo info) {
        JadePanel.box = null;
    }
}
