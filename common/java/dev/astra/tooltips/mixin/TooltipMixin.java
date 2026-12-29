package dev.astra.tooltips.mixin;

import dev.astra.tooltips.Tooltips;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public abstract class TooltipMixin {

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
    private void astra$queue(Font font, ItemStack stack, int x, int y, CallbackInfo info) {
        Tooltips.queue(stack);
    }

    @Inject(method = "tooltip*", at = @At("HEAD"))
    private void astra$begin(CallbackInfo info) {
        Tooltips.begin();
    }

    @Inject(method = "tooltip*", at = @At("RETURN"))
    private void astra$end(CallbackInfo info) {
        Tooltips.end((GuiGraphicsExtractor) (Object) this);
    }
}
