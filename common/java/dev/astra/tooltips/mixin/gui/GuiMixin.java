package dev.astra.tooltips.mixin.gui;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.astra.tooltips.HotbarTooltip;
import dev.astra.tooltips.LootTooltip;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {

    @Shadow
    private ItemStack lastToolHighlight;

    @Inject(method = "extractSelectedItemName(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("RETURN"), require = 0)
    private void astra$finishHotbarTooltip(GuiGraphicsExtractor graphics, CallbackInfo info) {
        HotbarTooltip.endFrame(graphics);
    }

    @Inject(method = "extractSelectedItemName(Lnet/minecraft/client/gui/GuiGraphicsExtractor;I)V", at = @At("RETURN"), require = 0)
    private void astra$finishShiftedHotbarTooltip(GuiGraphicsExtractor graphics, int shift, CallbackInfo info) {
        HotbarTooltip.endFrame(graphics);
    }

    @WrapOperation(method = "extractSelectedItemName*",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"))
    private void astra$drawHotbarTooltip(GuiGraphicsExtractor graphics, Font font, Component name, int x, int y, int width, int color,
            Operation<Void> original) {
        HotbarTooltip.draw(graphics, font, lastToolHighlight, name, x, y, width, color);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void astra$drawLootTooltip(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo info) {
        LootTooltip.draw(graphics, delta);
    }
}
