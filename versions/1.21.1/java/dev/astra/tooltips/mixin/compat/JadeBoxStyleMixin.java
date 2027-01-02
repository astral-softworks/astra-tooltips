package dev.astra.tooltips.mixin.compat;

import dev.astra.tooltips.GuiGraphicsExtractor;
import dev.astra.tooltips.JadeIntegration;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {"snownee.jade.api.ui.BoxStyle$GradientBorder", "snownee.jade.api.ui.BoxStyle$SpriteBase"}, remap = false)
public abstract class JadeBoxStyleMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void astra$drawThemedPanel(GuiGraphics graphics, @Coerce Object element, float x, float y, float width, float height,
            float alpha, CallbackInfo info) {
        if (JadeIntegration.draw(new GuiGraphicsExtractor(graphics), element, x, y, width, height, alpha)) info.cancel();
    }
}
