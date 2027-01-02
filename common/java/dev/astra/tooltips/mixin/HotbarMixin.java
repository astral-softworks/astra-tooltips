package dev.astra.tooltips.mixin;

import dev.astra.tooltips.HotbarTooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class HotbarMixin {

    @Shadow
    private ItemStack lastToolHighlight;

    @Inject(method = "extractSelectedItemName(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("RETURN"), require = 0)
    private void astra$leave(GuiGraphicsExtractor graphics, CallbackInfo info) {
        HotbarTooltip.endFrame(graphics);
    }

    @Inject(method = "extractSelectedItemName(Lnet/minecraft/client/gui/GuiGraphicsExtractor;I)V", at = @At("RETURN"), require = 0)
    private void astra$leaveShifted(GuiGraphicsExtractor graphics, int shift, CallbackInfo info) {
        HotbarTooltip.endFrame(graphics);
    }

    @Redirect(method = "extractSelectedItemName*",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"))
    private void astra$name(GuiGraphicsExtractor graphics, Font font, Component name, int x, int y, int width, int color) {
        HotbarTooltip.draw(graphics, font, lastToolHighlight, name, x, y, width, color);
    }
}
