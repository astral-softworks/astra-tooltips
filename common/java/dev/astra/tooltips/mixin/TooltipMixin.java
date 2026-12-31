package dev.astra.tooltips.mixin;

import dev.astra.tooltips.Card;
import dev.astra.tooltips.Compare;
import dev.astra.tooltips.Config;
import dev.astra.tooltips.Tooltips;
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
public abstract class TooltipMixin {

    @Shadow
    private Runnable deferredTooltip;

    @Unique
    private List<ClientTooltipComponent> astra$lines;

    @Inject(method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
    private void astra$queue(Font font, ItemStack stack, int x, int y, CallbackInfo info) {
        if (deferredTooltip == null) Tooltips.queue(stack);
    }

    @Inject(method = "setTooltipForNextFrameInternal", at = @At("HEAD"))
    private void astra$content(Font font, List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner positioner, Identifier style, boolean replace, CallbackInfo info) {
        astra$lines = null;
        if (lines.isEmpty() || deferredTooltip != null && !replace) return;
        if (!Config.get().enabled || Tooltips.plain()) {
            Tooltips.queue((Tooltips.Content) null);
            return;
        }
        if (style == null) astra$lines = Card.wrap(Tooltips.stack(), Compare.add(Tooltips.stack(), lines), font);
        var content = style == null ? new Tooltips.Content(font, astra$lines, x, y, positioner) : null;
        Tooltips.queue(content);
    }

    @ModifyVariable(method = "setTooltipForNextFrameInternal", at = @At(value = "INVOKE", target = "Ljava/util/List;isEmpty()Z"), argsOnly = true)
    private List<ClientTooltipComponent> astra$card(List<ClientTooltipComponent> lines) {
        return astra$lines == null ? lines : astra$lines;
    }

    // Some mods swap the lines of an item's tooltip as it is drawn, which would throw the card away.
    // This runs after them, at the first thing the game does with the lines.
    // The second is where NeoForge draws.
    @ModifyVariable(method = {
            "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;)V",
            "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;Lnet/minecraft/world/item/ItemStack;)V"},
            at = @At(value = "INVOKE", target = "Ljava/util/List;size()I", ordinal = 0), argsOnly = true)
    private List<ClientTooltipComponent> astra$keep(List<ClientTooltipComponent> lines, Font font, List<ClientTooltipComponent> original, int x, int y, ClientTooltipPositioner positioner, Identifier style) {
        return style == null ? Tooltips.keep(lines, x, y, positioner) : lines;
    }

    @Inject(method = "tooltip*", at = @At("HEAD"))
    private void astra$begin(CallbackInfo info) {
        Tooltips.begin();
    }

    @Inject(method = "tooltip*", at = @At("RETURN"))
    private void astra$end(CallbackInfo info) {
        Tooltips.end((GuiGraphicsExtractor) (Object) this);
    }

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int astra$fade(int color) {
        return Tooltips.fade(color);
    }
}
