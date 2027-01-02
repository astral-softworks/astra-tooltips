package dev.astra.tooltips;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import org.lwjgl.opengl.GL30;

import java.io.IOException;
import java.io.UncheckedIOException;

final class TimeStopShader {

    private static ShaderInstance shader;
    private static TextureTarget copy;

    private TimeStopShader() {}

    static void draw(GuiGraphicsExtractor graphics, float x, float y, float radius, float gray) {
        if (shader == null) shader = load();
        grab();
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, copy.getColorTextureId());
        RenderSystem.disableDepthTest();
        int[][] corners = {{0, 0}, {0, graphics.guiHeight()}, {graphics.guiWidth(), graphics.guiHeight()}, {graphics.guiWidth(), 0}};
        var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (var at : corners) {
            buffer.addVertex(at[0], at[1], 0).setUv((at[0] - x) / radius, (at[1] - y) / radius)
                    .setColor(0xFF000000 | Math.round(gray * 255) << 16);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableDepthTest();
    }

    private static ShaderInstance load() {
        try {
            return new ShaderInstance(Minecraft.getInstance().getResourceManager(), "astra_timestop", DefaultVertexFormat.POSITION_TEX_COLOR);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void grab() {
        var main = Minecraft.getInstance().getMainRenderTarget();
        if (copy == null) copy = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
        else if (copy.width != main.width || copy.height != main.height) copy.resize(main.width, main.height, Minecraft.ON_OSX);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GL30.GL_COLOR_BUFFER_BIT,
                GL30.GL_NEAREST);
        main.bindWrite(false);
    }
}
