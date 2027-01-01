package dev.astra.tooltips;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.astra.tooltips.mixin.GraphicsAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/** A nod to JoJo: hovering a clock, Cozy's buddy stops time in a little bubble that drains the color. */
public final class TimeStop {

    public static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("astra_tooltips", "pipeline/timestop"))
            .withVertexShader("core/position_tex_color")
            .withFragmentShader(Identifier.fromNamespaceAndPath("astra_tooltips", "core/timestop"))
            .withSampler("Sampler0")
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            .build();

    /** How far the bubble reaches from the middle of the buddy. */
    private static final float REACH = 15;

    private static GpuTexture copy;
    private static GpuTextureView view;
    private static long last;
    private static float held, outer, inner, x, y, reach;
    private static boolean placed, drawn;

    private TimeStop() {}

    /** Where the buddy is on the screen this frame. */
    static void place(float centerX, float centerY, float scale) {
        x = centerX;
        y = centerY;
        reach = REACH * scale;
        placed = true;
    }

    /** Once the card is drawn, over it. */
    static void draw(GuiGraphicsExtractor graphics, boolean clock) {
        if (!placed || drawn || Minecraft.getInstance().screen == null) return;
        drawn = true;
        long now = Util.getMillis();
        float delta = Math.min(now - last, 50);
        last = now;
        if (clock && Config.get().jojo) {
            held += Config.get().animation ? delta : 2000;
            outer = Math.max(outer, ease(held / 350));
            inner = Math.max(inner, ease((held - 150) / 400));
        } else {
            // Time starts again: the bubble draws back into the buddy.
            inner = Config.get().animation ? Math.max(0, inner - delta / 300) : 0;
            outer = inner;
            held = 0;
        }
        if (outer <= 0) return;
        graphics.nextStratum();
        ((GraphicsAccessor) graphics).astra$state().addGuiElement(new Bubble(x, y, outer * reach, Mth.clamp(inner / outer, 0, 1), graphics.guiWidth(), graphics.guiHeight(), target()));
        graphics.nextStratum();
    }

    /** Ends the frame. A frame without a buddy takes the bubble with it. */
    static void finish() {
        if (!drawn) held = outer = inner = 0;
        placed = drawn = false;
    }

    private static float ease(float t) {
        t = 1 - Mth.clamp(t, 0, 1);
        return 1 - t * t * t;
    }

    /** Where the screen is copied to, made to fit the window. */
    private static TextureSetup target() {
        var main = Minecraft.getInstance().getMainRenderTarget();
        if (copy == null || copy.getWidth(0) != main.width || copy.getHeight(0) != main.height) {
            if (copy != null) {
                view.close();
                copy.close();
            }
            var device = RenderSystem.getDevice();
            copy = device.createTexture("astra_tooltips timestop", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, main.width, main.height, 1, 1);
            view = device.createTextureView(copy);
        }
        return TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    }

    /** Takes the screen as drawn so far. Called between render passes, right before the bubble's. */
    public static void grab() {
        var main = Minecraft.getInstance().getMainRenderTarget();
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(main.getColorTexture(), copy, 0, 0, 0, 0, 0, main.width, main.height);
    }

    private record Bubble(float x, float y, float radius, float gray, int width, int height, TextureSetup textureSetup) implements GuiElementRenderState {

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
