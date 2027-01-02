package dev.astra.tooltips.mixin.gui;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.astra.tooltips.GuiGraphicsExtractor;
import dev.astra.tooltips.HotbarTooltip;
import dev.astra.tooltips.LootTooltip;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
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

    @Inject(method = "renderSelectedItemName(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("RETURN"), require = 0)
    private void astra$finishHotbarTooltip(GuiGraphics graphics, CallbackInfo info) {
        HotbarTooltip.endFrame(new GuiGraphicsExtractor(graphics));
    }

    @Inject(method = "renderSelectedItemName(Lnet/minecraft/client/gui/GuiGraphics;I)V", at = @At("RETURN"), require = 0)
    private void astra$finishShiftedHotbarTooltip(GuiGraphics graphics, int shift, CallbackInfo info) {
        HotbarTooltip.endFrame(new GuiGraphicsExtractor(graphics));
    }

    @WrapOperation(method = "renderSelectedItemName*",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawStringWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)I"))
    private int astra$drawHotbarTooltip(GuiGraphics graphics, Font font, Component name, int x, int y, int width, int color,
            Operation<Integer> original) {
        HotbarTooltip.draw(new GuiGraphicsExtractor(graphics), font, lastToolHighlight, name, x, y, width, color);
        return x;
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void astra$drawLootTooltip(GuiGraphics graphics, DeltaTracker delta, CallbackInfo info) {
        LootTooltip.draw(new GuiGraphicsExtractor(graphics), delta);
    }
}
