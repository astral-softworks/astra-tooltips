package dev.astra.tooltips.mixin.gui;

import dev.astra.tooltips.TooltipManager;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void astra$scrollTooltip(double x, double y, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> info) {
        if (TooltipManager.onScroll(scrollY)) info.setReturnValue(true);
    }
}
