package dev.astra.tooltips;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.List;
import java.util.Map;

final class BeamBuffer {

    private BeamBuffer() {}

    static void draw(List<Map<RenderType, List<LootBeam.QueuedShape>>> layers) {
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (var layer : layers) {
            layer.forEach((type, shapes) -> {
                var buffer = buffers.getBuffer(type);
                for (var later : shapes) later.shape().render(later.pose(), buffer);
            });
        }
        buffers.endBatch();
    }
}
