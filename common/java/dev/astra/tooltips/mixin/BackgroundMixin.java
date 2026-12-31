package dev.astra.tooltips.mixin;

import dev.astra.tooltips.Config;
import dev.astra.tooltips.Tooltips;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ahead of mods that paint the background themselves, which would leave the card without ours.
@Mixin(value = TooltipRenderUtil.class, priority = 500)
public abstract class BackgroundMixin {

    @Inject(method = "extractTooltipBackground", at = @At("HEAD"), cancellable = true)
    private static void astra$background(GuiGraphicsExtractor graphics, int x, int y, int width, int height, Identifier style, CallbackInfo info) {
        if (style != null || !Config.get().enabled || Tooltips.plain()) return;
        Tooltips.draw(graphics, x, y, width, height);
        info.cancel();
    }
}
