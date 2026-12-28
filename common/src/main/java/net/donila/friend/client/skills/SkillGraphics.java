package net.donila.friend.client.skills;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiSpriteManager;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling.Stretch;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Native model, sprite and vertex operations used by all four skill screens. */
@ClientOnly
final class SkillGraphics {
    static void preview(GuiGraphics g, int x, int foot, double size, BoryaEntity borya) {
        InventoryScreen.renderEntityInInventory(g, x, foot, (float)size, new Vector3f(),
                new Quaternionf().rotateZ((float)Math.PI), new Quaternionf(), borya);
    }

    static void blit(GuiGraphics g, ResourceLocation id, int x, int y, int width, int height) {
        g.blitSprite(id, x, y, width, height);
    }

    static void progress(GuiGraphics g, ResourceLocation id, int x, int y, int pixels) {
        g.blitSprite(id, 182, 5, 0, 0, x, y, pixels, 5);
    }

    static void shard(GuiGraphics g, ResourceLocation id, int u, int v, int color) {
        g.blitSprite(id, 10, 14, u, v, 0, 0, 2, 2);
    }

    static void shadow(GuiGraphics g, ResourceLocation id, int x, int y) {
        RenderSystem.setShaderColor(0, 0, 0, 0.7F);
        blit(g, id, x, y, 10, 14);
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    static void branchBackdrop(GuiGraphics g, Minecraft client, int width, int height, float partialTick) {
        RenderSystem.depthMask(true);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        SkillPanel.backdrop(g, width, height);
    }

    static void blur(Minecraft client, float partialTick) {
        client.gameRenderer.processBlurEffect(partialTick);
    }

    static void texture(Matrix4f m, float x0, float y0, float x1, float y1, float a0, float b0, float a1, float b1) {
        BufferBuilder bb = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        bb.addVertex(m, x0, y0, 0.0F).setUv(a0, b0);
        bb.addVertex(m, x0, y1, 0.0F).setUv(a0, b1);
        bb.addVertex(m, x1, y1, 0.0F).setUv(a1, b1);
        bb.addVertex(m, x1, y0, 0.0F).setUv(a1, b0);
        BufferUploader.drawWithShader(bb.buildOrThrow());
    }

    static void colored(Matrix4f m, float x0, float y0, float x1, float y1, float r, float g, float b, float a, boolean flip) {
        float top = flip ? 1 : 0;
        float bottom = flip ? 0 : 1;
        BufferBuilder bb = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        bb.addVertex(m, x0, y0, 0.0F).setUv(0.0F, top).setColor(r, g, b, a);
        bb.addVertex(m, x0, y1, 0.0F).setUv(0.0F, bottom).setColor(r, g, b, a);
        bb.addVertex(m, x1, y1, 0.0F).setUv(1.0F, bottom).setColor(r, g, b, a);
        bb.addVertex(m, x1, y0, 0.0F).setUv(1.0F, top).setColor(r, g, b, a);
        BufferUploader.drawWithShader(bb.buildOrThrow());
    }

    static void sprite(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h) {
        GuiSpriteManager atlas = Minecraft.getInstance().getGuiSprites();
        TextureAtlasSprite sp = atlas.getSprite(s);
        if (!(atlas.getSpriteScaling(sp) instanceof Stretch)) {
            FightScreen.mix();
            g.blitSprite(s, x, y, w, h);
        } else {
            double du = (sp.getU1() - sp.getU0()) / sp.contents().width() * 0.015625;
            double dv = (sp.getV1() - sp.getV0()) / sp.contents().height() * 0.015625;
            FightScreen.piece3(g, sp.atlasLocation(), x, y, x + w, y + h, sp.getU0() + du, sp.getV0() + dv, sp.getU1() - du, sp.getV1() - dv, 1, 1);
        }
    }

    static void spriteFromTheLeft(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h, int parts2) {
        TextureAtlasSprite sp = Minecraft.getInstance().getGuiSprites().getSprite(s);
        double du = (sp.getU1() - sp.getU0()) / sp.contents().width() * 0.015625;
        double dv = (sp.getV1() - sp.getV0()) / sp.contents().height() * 0.015625;
        double u1 = parts2 >= w ? sp.getU1() - du : sp.getU0() + (sp.getU1() - sp.getU0()) * parts2 / w;
        FightScreen.piece3(g, sp.atlasLocation(), x, y, x + Math.min(parts2, w), y + h, sp.getU0() + du, sp.getV0() + dv, u1, sp.getV1() - dv, 1, 1);
    }

    void backdrop(GuiGraphics context, Minecraft client, int width, int height, double opacity) {
        context.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float)opacity);
        SkillPanel.backdrop(context, width, height);
        context.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    void close() {}
}
