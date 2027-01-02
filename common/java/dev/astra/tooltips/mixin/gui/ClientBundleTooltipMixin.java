package dev.astra.tooltips.mixin.gui;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.astra.tooltips.Config;
import dev.astra.tooltips.Cozy;
import dev.astra.tooltips.TooltipManager;
import dev.astra.tooltips.TooltipRenderer;
import dev.astra.tooltips.TooltipTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientBundleTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import org.apache.commons.lang3.math.Fraction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ClientBundleTooltip.class)
public abstract class ClientBundleTooltipMixin {

    @Shadow
    @Final
    private static Identifier SLOT_BACKGROUND_SPRITE;
    @Shadow
    @Final
    private static Identifier SLOT_HIGHLIGHT_BACK_SPRITE;

    @Shadow
    @Final
    private BundleContents contents;

    @Shadow
    private static Component getProgressBarFillText(Fraction weight) {
        throw new AssertionError();
    }

    @Inject(method = "extractProgressbar", at = @At("HEAD"), cancellable = true)
    private static void astra$drawThemedBar(int x, int y, Font font, GuiGraphicsExtractor graphics, Fraction weight, CallbackInfo info) {
        if (!TooltipManager.isThemed()) return;
        TooltipRenderer.drawBundleBar(graphics, x, y, weight.floatValue());
        var text = getProgressBarFillText(weight);
        var config = Config.get();
        int ink = config.theme == TooltipTheme.COZY ? config.color(Cozy.Part.TITLE) : 0xFFFFFF;
        if (text != null) graphics.centeredText(font, text, x + 48, y + 3, 0xFF000000 | ink);
        info.cancel();
    }

    @WrapOperation(method = "extractBundleWithItemsTooltip", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientBundleTooltip;extractSlot(IIILjava/util/List;ILnet/minecraft/client/gui/Font;Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void astra$centerLastRow(ClientBundleTooltip self, int index, int x, int y, List<ItemStackTemplate> shown, int seed, Font font,
            GuiGraphicsExtractor graphics, Operation<Void> original) {
        if (TooltipManager.isThemed()) x -= TooltipRenderer.getBundleRowOffset(index, shown.size(), contents.size());
        original.call(self, index, x, y, shown, seed, font, graphics);
    }

    @WrapOperation(method = "extractSlot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void astra$drawThemedSlot(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width,
            int height, Operation<Void> original) {
        if (!TooltipManager.isThemed()) original.call(graphics, pipeline, sprite, x, y, width, height);
        else if (sprite.equals(SLOT_BACKGROUND_SPRITE)) TooltipRenderer.drawBundleSlot(graphics, x, y, false);
        else if (sprite.equals(SLOT_HIGHLIGHT_BACK_SPRITE)) TooltipRenderer.drawBundleSlot(graphics, x, y, true);
        else TooltipRenderer.drawBundleSelection(graphics, x, y);
    }

    @ModifyConstant(method = "extractSelectedItemTooltip", constant = @Constant(intValue = 15))
    private int astra$raiseNameOnJade(int above) {
        return TooltipManager.isThemed() && Config.get().theme == TooltipTheme.JADE ? above + 13 : above;
    }
}
