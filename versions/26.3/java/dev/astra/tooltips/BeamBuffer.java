package dev.astra.tooltips;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

final class BeamBuffer {

    private record Layer(PreparedRenderType type, StagedVertexBuffer.Draw draw) {}

    private static final StagedVertexBuffer BUFFER = new StagedVertexBuffer(() -> "astra_tooltips beams", RenderType.TRANSIENT_BUFFER_SIZE);

    private BeamBuffer() {}

    static void draw(List<Map<RenderType, List<LootBeam.QueuedShape>>> layers) {
        var draws = new ArrayList<Layer>();
        for (var layer : layers) {
            layer.forEach((type, shapes) -> {
                var draw = BUFFER.appendDraw(type.format(), type.primitiveTopology(), RenderSystem.getProjectionType().vertexSorting());
                var buffer = BUFFER.getVertexBuilder(draw);
                for (var later : shapes) later.shape().render(later.pose(), buffer);
                draws.add(new Layer(type.prepare(), draw));
            });
        }
        BUFFER.upload();
        for (var layer : draws) BUFFER.requestIndexCount(layer.draw());
        RenderSystem.resizeAllAutoStorageIndexBuffers();

        var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "astra_tooltips beams",
                target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
            for (var layer : draws) {
                var info = BUFFER.getExecuteInfo(layer.draw());
                if (info != null) layer.type().drawFromBuffer(info, pass);
            }
        }
        BUFFER.endFrame();
    }
}
