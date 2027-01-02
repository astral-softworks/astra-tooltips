package dev.astra.tooltips.mixin.gui;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.astra.tooltips.TooltipManager;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @WrapOperation(method = "onScroll", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDDD)Z"))
    private boolean astra$scrollTooltip(Screen screen, double x, double y, double scrollX, double scrollY, Operation<Boolean> original) {
        return TooltipManager.onScroll(scrollY) || original.call(screen, x, y, scrollX, scrollY);
    }
}
