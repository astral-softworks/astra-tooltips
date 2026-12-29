package dev.astra.tooltips.mixin;

import dev.astra.tooltips.Hotbar;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Gui.class)
public abstract class HotbarMixin {

    @Shadow
    private ItemStack lastToolHighlight;

    @Redirect(method = "extractSelectedItemName*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"))
    private void astra$name(GuiGraphicsExtractor graphics, Font font, Component name, int x, int y, int width, int color) {
        Hotbar.draw(graphics, font, lastToolHighlight, name, x, y, width, color);
    }
}
