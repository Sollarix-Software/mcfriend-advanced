package net.donila.friend.client.skills;

import com.mojang.blaze3d.systems.RenderSystem;
import net.donila.friend.client.Blur;
import net.donila.friend.client.ScreenCapture;
import net.donila.friend.client.Sprites;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.ClientOnly;
import static net.donila.friend.client.skills.LockFragment.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceLocation;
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

    static void shard(GuiGraphics g, ResourceLocation id, LockFragment part, int color) {
        Sprites.blitImage(g, id, WIDTH, HEIGHT, X, Y, part.u(), part.v(), SIZE, SIZE);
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

    private final ScreenCapture capture = new ScreenCapture();

    void backdrop(GuiGraphics context, Minecraft client, int width, int height, double opacity) {
        if (opacity < 1.0 && client.level != null) {
            context.flush();
            capture.capture(client, opacity);
            Blur.applied(client.getFrameTime());
            client.getMainRenderTarget().bindWrite(false);
            capture.blend(context, width, height, opacity);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float)opacity);
            SkillPanel.backdrop(context, width, height);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            close();
            SkillPanel.backdrop(context, width, height);
        }
    }

    void close() { capture.close(); }
}
