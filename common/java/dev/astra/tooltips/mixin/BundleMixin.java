package dev.astra.tooltips.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.astra.tooltips.Config;
import dev.astra.tooltips.Cozy;
import dev.astra.tooltips.Painter;
import dev.astra.tooltips.Theme;
import dev.astra.tooltips.Tooltips;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientBundleTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.apache.commons.lang3.math.Fraction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Themes the bar and slots of a bundle on our cards. Vanilla still lays them out. */
@Mixin(ClientBundleTooltip.class)
public abstract class BundleMixin {

    @Shadow
    @Final
    private static Identifier SLOT_BACKGROUND_SPRITE;
    @Shadow
    @Final
    private static Identifier SLOT_HIGHLIGHT_BACK_SPRITE;

    @Shadow
    private static Component getProgressBarFillText(Fraction weight) {
        throw new AssertionError();
    }

    @Inject(method = "extractProgressbar", at = @At("HEAD"), cancellable = true)
    private static void astra$bar(int x, int y, Font font, GuiGraphicsExtractor graphics, Fraction weight, CallbackInfo info) {
        if (!Tooltips.themed()) return;
        Painter.bundleBar(graphics, x, y, weight.floatValue());
        var text = getProgressBarFillText(weight);
        var config = Config.get();
        int ink = config.theme == Theme.COZY ? config.color(Cozy.Part.TITLE) : 0xFFFFFF;
        if (text != null) graphics.centeredText(font, text, x + 48, y + 3, 0xFF000000 | ink);
        info.cancel();
    }

    @Redirect(method = "extractSlot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void astra$slot(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
        if (!Tooltips.themed()) graphics.blitSprite(pipeline, sprite, x, y, width, height);
        else if (sprite.equals(SLOT_BACKGROUND_SPRITE)) Painter.bundleSlot(graphics, x, y, false);
        else if (sprite.equals(SLOT_HIGHLIGHT_BACK_SPRITE)) Painter.bundleSlot(graphics, x, y, true);
        else Painter.bundleSelection(graphics, x, y);
    }

    /** Jade's header is too low to hide behind the selected item's name, so the name sits on the card's top edge instead. */
    @ModifyConstant(method = "extractSelectedItemTooltip", constant = @Constant(intValue = 15))
    private int astra$name(int above) {
        return Tooltips.themed() && Config.get().theme == Theme.JADE ? above + 13 : above;
    }
}
