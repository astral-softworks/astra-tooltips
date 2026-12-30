package dev.astra.tooltips.mixin;

import dev.astra.tooltips.Tooltips;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {

    // The wheel scrolls a long item tooltip while one is hovered, and the chat otherwise.
    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void astra$scroll(double x, double y, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> info) {
        if (Tooltips.scroll(scrollY)) info.setReturnValue(true);
    }
}
