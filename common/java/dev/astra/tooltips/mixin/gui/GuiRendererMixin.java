package dev.astra.tooltips.mixin.gui;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.astra.tooltips.TimeStopEffect;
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
    private void executeDrawRange(Supplier<String> name, RenderTarget target, GpuBufferSlice fog, GpuBufferSlice transforms,
            GpuBuffer indices, VertexFormat.IndexType type, int start, int end) {
        throw new AssertionError();
    }

    @Inject(method = "executeDrawRange", at = @At("HEAD"), cancellable = true)
    private void astra$splitDrawAtTimeStop(Supplier<String> name, RenderTarget target, GpuBufferSlice fog, GpuBufferSlice transforms,
            GpuBuffer indices,
            VertexFormat.IndexType type, int start, int end, CallbackInfo info) {
        for (int i = start + 1; i < end; i++) {
            if (!astra$isTimeStop(i)) continue;
            executeDrawRange(name, target, fog, transforms, indices, type, start, i);
            executeDrawRange(name, target, fog, transforms, indices, type, i, end);
            info.cancel();
            return;
        }
        if (start < end && astra$isTimeStop(start)) TimeStopEffect.grab();
    }

    @Unique
    private boolean astra$isTimeStop(int index) {
        return ((GuiRendererDrawAccessor) draws.get(index)).astra$pipeline() == TimeStopEffect.PIPELINE;
    }
}
