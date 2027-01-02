package dev.astra.tooltips.mixin.compat;

import dev.astra.tooltips.Config;
import dev.astra.tooltips.TooltipManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.anthonyhilyard.legendarytooltips.tooltip.TooltipDecor", remap = false)
public abstract class LegendaryTooltipDecorMixin {

    @Inject(method = {"drawShadow", "drawSeparator", "drawBorder"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void astra$skipDecor(CallbackInfo info) {
        if (Config.get().enabled && !TooltipManager.isSettingsScreen()) info.cancel();
    }
}
