package dev.astra.tooltips;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.astra.tooltips.mixin.gui.GuiGraphicsExtractorAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;

public final class TimeStopShader {

    public static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("astra_tooltips", "pipeline/timestop"))
            .withVertexShader("core/position_tex_color")
            .withFragmentShader(Identifier.fromNamespaceAndPath("astra_tooltips", "core/timestop"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build();

    private static GpuTexture copy;
    private static GpuTextureView view;

    private TimeStopShader() {}

    static void draw(GuiGraphicsExtractor graphics, float x, float y, float radius, float gray) {
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(new Bubble(x, y, radius, gray, graphics.guiWidth(),
                graphics.guiHeight(), target()));
    }

    private static TextureSetup target() {
        var main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (copy == null || copy.getWidth(0) != main.width || copy.getHeight(0) != main.height) {
            if (copy != null) {
                view.close();
                copy.close();
            }
            var device = RenderSystem.getDevice();
            copy = device.createTexture("astra_tooltips timestop", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                    GpuFormat.RGBA8_UNORM, main.width, main.height, 1, 1);
            view = device.createTextureView(copy);
        }
        return TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    }

    public static void grab() {
        var main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(main.getColorTexture(), copy, 0, 0, 0, 0, 0, main.width,
                main.height);
    }

    private record Bubble(float x, float y, float radius, float gray, int width, int height,
            TextureSetup textureSetup) implements GuiElementRenderState {

        @Override
        public void buildVertices(VertexConsumer consumer) {
            corner(consumer, 0, 0);
            corner(consumer, 0, height);
            corner(consumer, width, height);
            corner(consumer, width, 0);
        }

        private void corner(VertexConsumer consumer, int px, int py) {
            consumer.addVertex(px, py, 0).setUv((px - x) / radius, (py - y) / radius).setColor(0xFF000000 | Math.round(gray * 255) << 16);
        }

        @Override
        public RenderPipeline pipeline() {
            return PIPELINE;
        }

        @Override
        public ScreenRectangle scissorArea() {
            return null;
        }

        @Override
        public ScreenRectangle bounds() {
            return new ScreenRectangle(0, 0, width, height);
        }
    }
}
