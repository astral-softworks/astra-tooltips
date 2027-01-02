package dev.astra.tooltips;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.astra.tooltips.mixin.gui.GuiGraphicsAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector2f;

import java.util.List;

public final class GuiGraphicsExtractor {

    private static final float TOOLTIP_DEPTH = 400;

    final GuiGraphics base;
    private final GuiPose pose;

    public GuiGraphicsExtractor(GuiGraphics base) {
        this.base = base;
        this.pose = new GuiPose(base.pose());
    }

    public GuiPose pose() {
        return pose;
    }

    public int guiWidth() {
        return base.guiWidth();
    }

    public int guiHeight() {
        return base.guiHeight();
    }

    void nextStratum() {
        base.flush();
    }

    void draw(GuiMesh mesh) {
        mesh.buildVertices(base.bufferSource().getBuffer(RenderType.guiOverlay()), pose.matrix().m32(), 0);
        base.flush();
        if (pose.matrix().m32() < TOOLTIP_DEPTH) return;
        RenderSystem.colorMask(false, false, false, false);
        mesh.buildVertices(base.bufferSource().getBuffer(RenderType.gui()), pose.matrix().m32(), 128);
        base.flush();
        RenderSystem.colorMask(true, true, true, true);
    }

    void enableScissor(int x0, int y0, int x1, int y1) {
        base.flush();
        var from = pose.transformPosition(x0, y0, new Vector2f());
        var to = pose.transformPosition(x1, y1, new Vector2f());
        base.enableScissor((int) Math.floor(from.x), (int) Math.floor(from.y), (int) Math.ceil(to.x), (int) Math.ceil(to.y));
    }

    void disableScissor() {
        base.flush();
        base.disableScissor();
    }

    void fill(int x0, int y0, int x1, int y1, int color) {
        base.fill(RenderType.guiOverlay(), x0, y0, x1, y1, color);
    }

    void fillGradient(int x0, int y0, int x1, int y1, int top, int bottom) {
        base.fillGradient(RenderType.guiOverlay(), x0, y0, x1, y1, top, bottom, 0);
    }

    void text(Font font, String text, int x, int y, int color) {
        text(font, Component.literal(text), x, y, color);
    }

    void text(Font font, Component text, int x, int y, int color) {
        text(font, text.getVisualOrderText(), x, y, color);
    }

    void text(Font font, FormattedCharSequence text, int x, int y, int color) {
        text(font, text, x, y, color, true);
    }

    void text(Font font, Component text, int x, int y, int color, boolean shadow) {
        text(font, text.getVisualOrderText(), x, y, color, shadow);
    }

    void text(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        color = TooltipManager.applyAlpha(color);
        if (FastColor.ARGB32.alpha(color) < 4) return;
        font.drawInBatch(text, x, y, color, shadow, pose.matrix(), base.bufferSource(), Font.DisplayMode.SEE_THROUGH, 0,
                LightTexture.FULL_BRIGHT);
        base.flush();
    }

    void centeredText(Font font, String text, int x, int y, int color) {
        centeredText(font, Component.literal(text), x, y, color);
    }

    void centeredText(Font font, Component text, int x, int y, int color) {
        text(font, text, x - font.width(text) / 2, y, color);
    }

    void textWithBackdrop(Font font, Component text, int x, int y, int width, int color) {
        base.drawStringWithBackdrop(font, text, x, y, width, color);
    }

    void blit(ResourceLocation texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        blit(texture, x, y, u, v, width, height, textureWidth, textureHeight, -1);
    }

    void blit(ResourceLocation texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight,
            int color) {
        drawTinted(color, () -> base.blit(texture, x, y, u, v, width, height, textureWidth, textureHeight));
    }

    void blitSprite(ResourceLocation sprite, int x, int y, int width, int height, int color) {
        drawTinted(color, () -> base.blitSprite(sprite, x, y, width, height));
    }

    private void drawTinted(int color, Runnable drawing) {
        base.flush();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        base.setColor(FastColor.ARGB32.red(color) / 255f, FastColor.ARGB32.green(color) / 255f, FastColor.ARGB32.blue(color) / 255f,
                FastColor.ARGB32.alpha(color) / 255f);
        drawing.run();
        base.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }

    void fakeItem(ItemStack stack, int x, int y) {
        base.renderFakeItem(stack, x, y);
    }

    void itemDecorations(Font font, ItemStack stack, int x, int y) {
        base.renderItemDecorations(font, stack, x, y);
    }

    void drawText(ClientTooltipComponent line, Font font, int x, int y) {
        if (line instanceof TooltipPart part) part.extractText(this, font, x, y);
        else drawFaded(() -> line.renderText(font, x, y, pose.matrix(), base.bufferSource()));
    }

    void drawImage(ClientTooltipComponent line, Font font, int x, int y, int width, int height) {
        if (line instanceof TooltipPart part) part.extractImage(font, x, y, width, height, this);
        else drawFaded(() -> line.renderImage(font, x, y, base));
    }

    private void drawFaded(Runnable drawing) {
        base.flush();
        base.setColor(1, 1, 1, FastColor.ARGB32.alpha(TooltipManager.applyAlpha(-1)) / 255f);
        drawing.run();
        base.flush();
        base.setColor(1, 1, 1, 1);
    }

    void tooltip(Font font, List<ClientTooltipComponent> lines, int x, int y, ClientTooltipPositioner positioner, ResourceLocation style) {
        ((GuiGraphicsAccessor) base).astra$renderTooltip(font, lines, x, y, positioner);
    }
}
