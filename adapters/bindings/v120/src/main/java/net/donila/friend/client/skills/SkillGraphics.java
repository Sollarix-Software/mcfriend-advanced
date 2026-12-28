package net.donila.friend.client.skills;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.donila.friend.client.Blur;
import net.donila.friend.client.Sprites;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Native model, sprite and vertex operations used by all four skill screens. */
@ClientOnly
final class SkillGraphics {
    static void preview(GuiGraphics g, int x, int foot, double size, BoryaEntity borya) {
        InventoryScreen.renderEntityInInventory(g, x, foot, (int)Math.round(size),
                new Quaternionf().rotateZ((float)Math.PI), new Quaternionf(), borya);
    }

    static void blit(GuiGraphics g, ResourceLocation id, int x, int y, int width, int height) {
        Sprites.blitImage(g, id, x, y, width, height);
    }

    static void progress(GuiGraphics g, ResourceLocation id, int x, int y, int pixels) {
        Sprites.blitImage(g, id, 182, 5, x, y, 0, 0, pixels, 5);
    }

    static void shard(GuiGraphics g, ResourceLocation id, int u, int v, int color) {
        g.blit(Sprites.texture2(id), u, v, 2, 2, 0.0F, 0.0F, 2, 2, 10, 14);
    }

    static void shadow(GuiGraphics g, ResourceLocation id, int x, int y) {
        RenderSystem.setShaderColor(0, 0, 0, 0.7F);
        blit(g, id, x, y, 10, 14);
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    static void branchBackdrop(GuiGraphics g, Minecraft client, int width, int height, float partialTick) {
        if (client.level != null) {
            Blur.applied(partialTick);
            client.getMainRenderTarget().bindWrite(false);
        }
        SkillPanel.backdrop(g, width, height);
    }

    static void blur(Minecraft client, float partialTick) {
        Blur.applied(partialTick);
    }

    static void texture(Matrix4f m, float x0, float y0, float x1, float y1, float a0, float b0, float a1, float b1) {
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        bb.vertex(m, x0, y0, 0.0F).uv(a0, b0).endVertex();
        bb.vertex(m, x0, y1, 0.0F).uv(a0, b1).endVertex();
        bb.vertex(m, x1, y1, 0.0F).uv(a1, b1).endVertex();
        bb.vertex(m, x1, y0, 0.0F).uv(a1, b0).endVertex();
        BufferUploader.drawWithShader(bb.end());
    }

    static void colored(Matrix4f m, float x0, float y0, float x1, float y1, float r, float g, float b, float a, boolean flip) {
        float top = flip ? 1 : 0;
        float bottom = flip ? 0 : 1;
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        bb.vertex(m, x0, y0, 0.0F).uv(0.0F, top).color(r, g, b, a).endVertex();
        bb.vertex(m, x0, y1, 0.0F).uv(0.0F, bottom).color(r, g, b, a).endVertex();
        bb.vertex(m, x1, y1, 0.0F).uv(1.0F, bottom).color(r, g, b, a).endVertex();
        bb.vertex(m, x1, y0, 0.0F).uv(1.0F, top).color(r, g, b, a).endVertex();
        BufferUploader.drawWithShader(bb.end());
    }

    static void sprite(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) {
            return;
        }
        FightScreen.mix();
        Sprites.blitImage(g, s, x, y, w, h);
    }

    static void spriteFromTheLeft(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h, int parts2) {
        int sh = Math.min(parts2, w);
        if (sh <= 0 || h <= 0) {
            return;
        }
        FightScreen.mix();
        double du = 0.5 / w;
        double dv = 0.5 / h;
        FightScreen.piece3(g, Sprites.texture2(s), x, y, x + sh, y + h, du, dv, (double)sh / w - du, 1.0 - dv, 1, 1);
    }

    private TextureTarget sharp;

    void backdrop(GuiGraphics context, Minecraft client, int width, int height, double opacity) {
        if (!(opacity >= 1.0) && client.level != null) {
            RenderTarget world3 = client.getMainRenderTarget();
            if (this.sharp == null || this.sharp.width != world3.width || this.sharp.height != world3.height) {
                if (this.sharp != null) {
                    this.sharp.destroyBuffers();
                }

                this.sharp = new TextureTarget(world3.width, world3.height, false, Minecraft.ON_OSX);
            }

            context.flush();
            GlStateManager._glBindFramebuffer(36008, world3.frameBufferId);
            GlStateManager._glBindFramebuffer(36009, this.sharp.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, world3.width, world3.height, 0, 0, world3.width, world3.height, 16384, 9728);
            this.sharp.bindWrite(false);
            RenderSystem.colorMask(false, false, false, true);
            RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
            RenderSystem.clear(16384, Minecraft.ON_OSX);
            RenderSystem.colorMask(true, true, true, true);
            Blur.applied(client.getFrameTime());
            world3.bindWrite(false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, this.sharp.getColorTextureId());
            Matrix4f m = context.pose().last().pose();
            float a = (float)(1.0 - opacity);
            colored(m, 0, 0, width, height, 1, 1, 1, a, true);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float)opacity);
            SkillPanel.backdrop(context, width, height);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            close();
            SkillPanel.backdrop(context, width, height);
        }
    }

    void close() {
        if (sharp != null) sharp.destroyBuffers();
        sharp = null;
    }
}
