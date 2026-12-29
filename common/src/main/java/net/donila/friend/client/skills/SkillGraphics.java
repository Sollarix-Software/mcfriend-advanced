package net.donila.friend.client.skills;

import com.mojang.blaze3d.systems.RenderSystem;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.ClientOnly;
import static net.donila.friend.client.skills.LockFragment.*;
import static net.donila.friend.client.skills.SkillPanel.BAR_WIDTH;
import static net.donila.friend.client.skills.SkillPanel.BAR_HEIGHT;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiSpriteManager;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling.Stretch;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Native model, sprite and vertex operations used by all four skill screens. */
@ClientOnly
final class SkillGraphics extends SkillBackdrop {
    static void preview(GuiGraphics g, int x, int foot, double size, BoryaEntity borya) {
        InventoryScreen.renderEntityInInventory(g, x, foot, (float)size, new Vector3f(),
                new Quaternionf().rotateZ((float)Math.PI), new Quaternionf(), borya);
    }

    static void blit(GuiGraphics g, ResourceLocation id, int x, int y, int width, int height) {
        g.blitSprite(id, x, y, width, height);
    }

    static void progress(GuiGraphics g, ResourceLocation id, int x, int y, int pixels) {
        g.blitSprite(id, BAR_WIDTH, BAR_HEIGHT, 0, 0, x, y, pixels, BAR_HEIGHT);
    }

    static void shard(GuiGraphics g, ResourceLocation id, LockFragment part, int color) {
        g.blitSprite(id, WIDTH, HEIGHT, part.u(), part.v(), X, Y, SIZE, SIZE);
    }

    static void prepareBranch(Minecraft client, float partialTick) {
        RenderSystem.depthMask(true);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    static void blur(Minecraft client, float partialTick) {
        client.gameRenderer.processBlurEffect(partialTick);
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
        FightScreen.piece3(g, sp.atlasLocation(), x, y, x + parts2, y + h, sp.getU0() + du, sp.getV0() + dv, u1, sp.getV1() - dv, 1, 1);
    }

    void close() {}
}
