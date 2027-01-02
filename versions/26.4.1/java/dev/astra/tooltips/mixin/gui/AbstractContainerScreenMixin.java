package dev.astra.tooltips.mixin.gui;

import dev.astra.tooltips.Config;
import dev.astra.tooltips.SettingsScreen;
import dev.astra.tooltips.TooltipManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen {

    private AbstractContainerScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void astra$openSettings(KeyEvent event, CallbackInfoReturnable<Boolean> info) {
        if (event.key() != Config.get().settingsKey) return;
        Minecraft.getInstance().setScreen(new SettingsScreen(this));
        info.setReturnValue(true);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return TooltipManager.onScroll(scrollY) || super.mouseScrolled(x, y, scrollX, scrollY);
    }
}
