package dev.astra.tooltips.mixin;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.astra.tooltips.TimeStop;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Supplier;

/** The time-stop bubble reads the screen it covers, so the drawing is split where it comes up to copy it. */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {

    @Shadow
    @Final
    private List<Object> draws;

    @Shadow
    private void executeDrawRange(Supplier<String> name, RenderTarget target, GpuBufferSlice fog, GpuBufferSlice transforms, GpuBuffer indices, VertexFormat.IndexType type, int start, int end) {
        throw new AssertionError();
    }

    @Inject(method = "executeDrawRange", at = @At("HEAD"), cancellable = true)
    private void astra$copy(Supplier<String> name, RenderTarget target, GpuBufferSlice fog, GpuBufferSlice transforms, GpuBuffer indices, VertexFormat.IndexType type, int start, int end, CallbackInfo info) {
        for (int i = start + 1; i < end; i++) {
            if (!astra$stop(i)) continue;
            executeDrawRange(name, target, fog, transforms, indices, type, start, i);
            executeDrawRange(name, target, fog, transforms, indices, type, i, end);
            info.cancel();
            return;
        }
        if (start < end && astra$stop(start)) TimeStop.grab();
    }

    private boolean astra$stop(int index) {
        return ((GuiDrawAccessor) draws.get(index)).astra$pipeline() == TimeStop.PIPELINE;
    }
}
