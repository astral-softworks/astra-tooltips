package dev.astra.tooltips.mixin;

import dev.astra.tooltips.LootCard;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The card over a dropped item goes down first, under the hotbar, the chat and everything else on the screen. */
@Mixin(Gui.class)
public abstract class LootCardMixin {

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void astra$card(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo info) {
        LootCard.draw(graphics, delta);
    }
}
