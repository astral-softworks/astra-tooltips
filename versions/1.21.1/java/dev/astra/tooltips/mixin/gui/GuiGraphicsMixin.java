package dev.astra.tooltips.mixin.gui;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.astra.tooltips.Config;
import dev.astra.tooltips.GearComparison;
import dev.astra.tooltips.GuiGraphicsExtractor;
import dev.astra.tooltips.TooltipCard;
import dev.astra.tooltips.TooltipManager;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {

    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
    private void astra$setPendingStack(Font font, ItemStack stack, int x, int y, CallbackInfo info) {
        TooltipManager.setPending(stack);
    }

    @ModifyVariable(method = "renderTooltipInternal", at = @At("HEAD"), argsOnly = true)
    private List<ClientTooltipComponent> astra$buildCard(List<ClientTooltipComponent> lines, Font font,
            List<ClientTooltipComponent> original, int x, int y, ClientTooltipPositioner positioner) {
        if (lines.isEmpty() || !Config.get().enabled || TooltipManager.isSettingsScreen() || TooltipManager.isClosing()) return lines;
        var stack = TooltipManager.getStack();
        var card = TooltipCard.wrap(stack, GearComparison.addComparison(stack, lines), font);
        TooltipManager.setPending(new TooltipManager.TooltipContent(font, card, x, y, positioner));
        return card;
    }

    @Inject(method = "renderTooltipInternal", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V"))
    private void astra$beginTooltip(CallbackInfo info) {
        TooltipManager.beginTooltip();
    }

    @WrapOperation(method = "renderTooltipInternal",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawManaged(Ljava/lang/Runnable;)V"))
    private void astra$drawThemedBackground(GuiGraphics graphics, Runnable background, Operation<Void> original, Font font,
            List<ClientTooltipComponent> lines, @Local Vector2ic position) {
        if (!Config.get().enabled || TooltipManager.isSettingsScreen()) {
            original.call(graphics, background);
            return;
        }
        int width = 0, height = lines.size() == 1 ? -2 : 0;
        for (var line : lines) {
            width = Math.max(width, line.getWidth(font));
            height += line.getHeight();
        }
        graphics.pose().translate(0, 0, 400);
        TooltipManager.draw(new GuiGraphicsExtractor(graphics), position.x(), position.y(), width, height);
    }

    @Inject(method = "renderTooltipInternal", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void astra$endTooltip(CallbackInfo info) {
        TooltipManager.endTooltip(new GuiGraphicsExtractor((GuiGraphics) (Object) this));
    }
}
