package dev.astra.tooltips.mixin.gui;

import dev.astra.tooltips.GuiGraphicsExtractor;
import dev.astra.tooltips.TooltipManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {

    @Inject(method = "renderWithTooltip", at = @At("RETURN"))
    private void astra$finishTooltips(GuiGraphics graphics, int mouseX, int mouseY, float partial, CallbackInfo info) {
        TooltipManager.endFrame(new GuiGraphicsExtractor(graphics));
    }
}
