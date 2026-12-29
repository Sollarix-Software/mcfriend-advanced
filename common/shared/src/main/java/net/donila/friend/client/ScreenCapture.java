package net.donila.friend.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** A sharp copy for one screen. Parent and nested screens can fade independently. */
@ClientOnly
public final class ScreenCapture implements AutoCloseable {
    private TextureTarget sharp;

    public void capture(Minecraft client, double fade) {
        if (fade >= 1.0) {
            close();
            return;
        }
        RenderTarget source = client.getMainRenderTarget();
        if (sharp == null || sharp.width != source.width || sharp.height != source.height) {
            close();
            sharp = new TextureTarget(source.width, source.height, false, Minecraft.ON_OSX);
        }
        try {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, sharp.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, source.width, source.height, 0, 0, sharp.width, sharp.height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
            sharp.bindWrite(false);
            RenderSystem.colorMask(false, false, false, true);
            RenderSystem.clearColor(0, 0, 0, 1);
            RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX);
        } finally {
            RenderSystem.colorMask(true, true, true, true);
            source.bindWrite(false);
        }
    }

    public void blend(GuiGraphics graphics, int width, int height, double fade) {
        if (sharp == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, sharp.getColorTextureId());
        GuiQuads.colored(graphics.pose().last().pose(), 0, 0, width, height, 1, 1, 1, (float)(1 - fade), true);
    }

    @Override public void close() {
        if (sharp != null) sharp.destroyBuffers();
        sharp = null;
    }
}
