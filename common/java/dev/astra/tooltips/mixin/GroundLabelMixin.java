package dev.astra.tooltips.mixin;

import dev.astra.tooltips.GroundLabels;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ground labels go down first, under the hotbar, the chat and everything else on the screen. */
@Mixin(Gui.class)
public abstract class GroundLabelMixin {

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void astra$labels(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo info) {
        GroundLabels.draw(graphics, delta);
    }
}
