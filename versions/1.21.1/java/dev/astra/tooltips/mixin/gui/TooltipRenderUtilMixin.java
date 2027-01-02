package dev.astra.tooltips.mixin.gui;

import dev.astra.tooltips.Config;
import dev.astra.tooltips.GuiGraphicsExtractor;
import dev.astra.tooltips.TooltipManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TooltipRenderUtil.class, priority = 500)
public abstract class TooltipRenderUtilMixin {

    @Inject(method = "renderTooltipBackground(Lnet/minecraft/client/gui/GuiGraphics;IIIII)V", at = @At("HEAD"), cancellable = true)
    private static void astra$drawThemedBackground(GuiGraphics graphics, int x, int y, int width, int height, int z, CallbackInfo info) {
        if (!Config.get().enabled || TooltipManager.isSettingsScreen()) return;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, z);
        TooltipManager.draw(new GuiGraphicsExtractor(graphics), x, y, width, height);
        graphics.pose().popPose();
        info.cancel();
    }
}
