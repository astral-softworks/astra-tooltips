package dev.astra.tooltips.mixin.gui;

import dev.astra.tooltips.TooltipManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("RETURN"))
    private void astra$finishTooltips(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo info) {
        TooltipManager.endFrame(graphics);
    }
}
