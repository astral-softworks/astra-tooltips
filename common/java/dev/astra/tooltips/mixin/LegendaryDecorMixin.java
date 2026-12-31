package dev.astra.tooltips.mixin;

import dev.astra.tooltips.Config;
import dev.astra.tooltips.Tooltips;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Legendary Tooltips draws its own frame, shadow and line over a card. Our themes have theirs. */
@Pseudo
@Mixin(targets = "com.anthonyhilyard.legendarytooltips.tooltip.TooltipDecor", remap = false)
public abstract class LegendaryDecorMixin {

    @Inject(method = {"drawShadow", "drawSeparator", "drawBorder"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void astra$leave(CallbackInfo info) {
        if (Config.get().enabled && !Tooltips.plain()) info.cancel();
    }
}
