package dev.astra.tooltips.mixin.gui;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.astra.tooltips.TimeStopShader;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Supplier;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {

    @Shadow
    @Final
    private List<Object> draws;

    @Shadow
    private void executeDrawRange(Supplier<String> name, RenderTarget target, GpuBufferSlice transforms, int start, int end) {
        throw new AssertionError();
    }

    @Inject(method = "executeDrawRange", at = @At("HEAD"), cancellable = true)
    private void astra$splitDrawAtTimeStop(Supplier<String> name, RenderTarget target, GpuBufferSlice transforms,
            int start, int end, CallbackInfo info) {
        for (int i = start + 1; i < end; i++) {
            if (!astra$isTimeStop(i)) continue;
            executeDrawRange(name, target, transforms, start, i);
            executeDrawRange(name, target, transforms, i, end);
            info.cancel();
            return;
        }
        if (start < end && astra$isTimeStop(start)) TimeStopShader.grab();
    }

    @Unique
    private boolean astra$isTimeStop(int index) {
        return ((GuiRendererDrawAccessor) draws.get(index)).astra$pipeline() == TimeStopShader.PIPELINE;
    }
}
