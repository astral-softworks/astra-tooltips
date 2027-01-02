package dev.astra.tooltips.mixin.gui;

import dev.astra.tooltips.Config;
import dev.astra.tooltips.SettingsScreen;
import dev.astra.tooltips.TooltipManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void astra$openSettings(KeyEvent event, CallbackInfoReturnable<Boolean> info) {
        if (event.key() != Config.get().settingsKey) return;
        Minecraft.getInstance().setScreen(new SettingsScreen((Screen) (Object) this));
        info.setReturnValue(true);
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void astra$scrollTooltip(double x, double y, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> info) {
        if (TooltipManager.onScroll(scrollY)) info.setReturnValue(true);
    }
}
