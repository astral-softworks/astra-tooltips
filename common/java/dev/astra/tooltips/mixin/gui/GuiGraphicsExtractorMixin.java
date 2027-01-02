package dev.astra.tooltips.mixin.gui;

import dev.astra.tooltips.Config;
import dev.astra.tooltips.GearComparison;
import dev.astra.tooltips.TooltipCard;
import dev.astra.tooltips.TooltipManager;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {

    @Shadow
    private Runnable deferredTooltip;

    @Unique
    private List<ClientTooltipComponent> astra$lines;

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
    private void astra$setPendingStack(Font font, ItemStack stack, int x, int y, CallbackInfo info) {
        if (deferredTooltip == null) TooltipManager.setPending(stack);
    }

    @Inject(method = "setTooltipForNextFrameInternal", at = @At("HEAD"))
    private void astra$buildCard(Font font, List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner positioner,
            Identifier style, boolean replace, CallbackInfo info) {
        astra$lines = null;
        if (lines.isEmpty() || deferredTooltip != null && !replace) return;
        if (!Config.get().enabled || TooltipManager.isSettingsScreen()) {
            TooltipManager.setPending((TooltipManager.TooltipContent) null);
            return;
        }
        if (style == null) astra$lines = TooltipCard.wrap(TooltipManager.getStack(),
                GearComparison.addComparison(TooltipManager.getStack(), lines), font);
        var content = style == null ? new TooltipManager.TooltipContent(font, astra$lines, x, y, positioner) : null;
        TooltipManager.setPending(content);
    }

    @ModifyVariable(method = "setTooltipForNextFrameInternal", at = @At(value = "INVOKE", target = "Ljava/util/List;isEmpty()Z"),
            argsOnly = true)
    private List<ClientTooltipComponent> astra$useCardLines(List<ClientTooltipComponent> lines) {
        return astra$lines == null ? lines : astra$lines;
    }

    @ModifyVariable(method = {
            "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;)V",
            "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;Lnet/minecraft/world/item/ItemStack;)V"},
            at = @At(value = "INVOKE", target = "Ljava/util/List;size()I", ordinal = 0), argsOnly = true)
    private List<ClientTooltipComponent> astra$keepCachedLines(List<ClientTooltipComponent> lines, Font font,
            List<ClientTooltipComponent> original,
            int x, int y, ClientTooltipPositioner positioner, Identifier style) {
        return style == null ? TooltipManager.getCachedLines(lines, x, y, positioner) : lines;
    }

    @Inject(method = "tooltip*", at = @At("HEAD"))
    private void astra$beginTooltip(CallbackInfo info) {
        TooltipManager.beginTooltip();
    }

    @Inject(method = "tooltip*", at = @At("RETURN"))
    private void astra$endTooltip(CallbackInfo info) {
        TooltipManager.endTooltip((GuiGraphicsExtractor) (Object) this);
    }

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"),
            argsOnly = true, ordinal = 2)
    private int astra$fadeText(int color) {
        return TooltipManager.applyAlpha(color);
    }
}
