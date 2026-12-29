package net.donila.friend.client.skills;

import net.donila.friend.client.Blur;
import net.donila.friend.client.ScreenCapture;
import net.donila.friend.client.Sprites;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.ClientOnly;
import static net.donila.friend.client.skills.LockFragment.*;
import static net.donila.friend.client.skills.SkillPanel.BAR_WIDTH;
import static net.donila.friend.client.skills.SkillPanel.BAR_HEIGHT;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;

/** Native model, sprite and vertex operations used by all four skill screens. */
@ClientOnly
final class SkillGraphics extends SkillBackdrop {
    static void preview(GuiGraphics g, int x, int foot, double size, BoryaEntity borya) {
        InventoryScreen.renderEntityInInventory(g, x, foot, (int)Math.round(size),
                new Quaternionf().rotateZ((float)Math.PI), new Quaternionf(), borya);
    }

    static void blit(GuiGraphics g, ResourceLocation id, int x, int y, int width, int height) {
        Sprites.blitImage(g, id, x, y, width, height);
    }

    static void progress(GuiGraphics g, ResourceLocation id, int x, int y, int pixels) {
        Sprites.blitImage(g, id, BAR_WIDTH, BAR_HEIGHT, x, y, 0, 0, pixels, BAR_HEIGHT);
    }

    static void shard(GuiGraphics g, ResourceLocation id, LockFragment part, int color) {
        Sprites.blitImage(g, id, WIDTH, HEIGHT, X, Y, part.u(), part.v(), SIZE, SIZE);
    }

    static void prepareBranch(Minecraft client, float partialTick) {
        if (client.level != null) {
            Blur.applied(partialTick);
            client.getMainRenderTarget().bindWrite(false);
        }
    }

    static void blur(Minecraft client, float partialTick) {
        Blur.applied(partialTick);
    }

    static void sprite(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h) {
        FightScreen.mix();
        Sprites.blitImage(g, s, x, y, w, h);
    }

    static void spriteFromTheLeft(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h, int parts2) {
        FightScreen.mix();
        double du = 0.5 / w;
        double dv = 0.5 / h;
        FightScreen.piece3(g, Sprites.texture2(s), x, y, x + parts2, y + h, du, dv, (double)parts2 / w - du, 1.0 - dv, 1, 1);
    }

    private final ScreenCapture capture = new ScreenCapture();

    @Override
    void transition(GuiGraphics context, Minecraft client, int width, int height, double opacity) {
        context.flush();
        capture.capture(client, opacity);
        Blur.applied(client.getFrameTime());
        client.getMainRenderTarget().bindWrite(false);
        capture.blend(context, width, height, opacity);
    }

    void close() { capture.close(); }
}
