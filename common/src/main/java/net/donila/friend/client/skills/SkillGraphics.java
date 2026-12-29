package net.donila.friend.client.skills;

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
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Native model, sprite and vertex operations used by all four skill screens. */
@ClientOnly
final class SkillGraphics extends SkillBackdrop {
    static void preview(GuiGraphics g, int x, int foot, double size, BoryaEntity borya) {
        InventoryScreen.renderEntityInInventory(g, x, foot, (float)size, new Vector3f(),
                new Quaternionf().rotateZ((float)Math.PI), new Quaternionf(), borya);
    }

    static void progress(GuiGraphics g, ResourceLocation id, int x, int y, int pixels) {
        g.blitSprite(id, BAR_WIDTH, BAR_HEIGHT, 0, 0, x, y, pixels, BAR_HEIGHT);
    }

    static void shard(GuiGraphics g, ResourceLocation id, LockFragment part, int color) {
        g.blitSprite(id, WIDTH, HEIGHT, part.u(), part.v(), X, Y, SIZE, SIZE);
    }

    static void blur(Minecraft client, float partialTick) {
        client.gameRenderer.processBlurEffect(partialTick);
    }

    static void sprite(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h) {
        GuiSpriteManager atlas = Minecraft.getInstance().getGuiSprites();
        TextureAtlasSprite sp = atlas.getSprite(s);
        if (!(atlas.getSpriteScaling(sp) instanceof Stretch)) {
            SkillBackdrop.sprite(g, s, x, y, w, h);
        } else {
            atlasSlice(g, sp, x, y, w, h, w);
        }
    }

    static void spriteFromTheLeft(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h, int pixels) {
        atlasSlice(g, Minecraft.getInstance().getGuiSprites().getSprite(s), x, y, w, h, pixels);
    }

    private static void atlasSlice(GuiGraphics g, TextureAtlasSprite sprite, int x, int y, int w, int h, int pixels) {
        slice(g, sprite.atlasLocation(), x, y, pixels, h, SkillSlice.atlas(
            sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1(),
            sprite.contents().width(), sprite.contents().height(), w, pixels));
    }
}
