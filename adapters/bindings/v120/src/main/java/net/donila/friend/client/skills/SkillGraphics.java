package net.donila.friend.client.skills;

import net.donila.friend.client.Blur;
import net.donila.friend.client.ClientBindings;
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

    static void progress(GuiGraphics g, ResourceLocation id, int x, int y, int pixels) {
        Sprites.blitImage(g, id, BAR_WIDTH, BAR_HEIGHT, x, y, 0, 0, pixels, BAR_HEIGHT);
    }

    static void shard(GuiGraphics g, ResourceLocation id, LockFragment part, int color) {
        Sprites.blitImage(g, id, WIDTH, HEIGHT, X, Y, part.u(), part.v(), SIZE, SIZE);
    }

    static void blur(Minecraft client, float partialTick) {
        Blur.applied(partialTick);
    }

    static void spriteFromTheLeft(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h, int pixels) {
        slice(g, Sprites.texture2(s), x, y, pixels, h, SkillSlice.standalone(w, h, pixels));
    }

    private final ScreenCapture capture = new ScreenCapture();

    @Override
    void transition(GuiGraphics context, Minecraft client, int width, int height, double opacity) {
        captureAndBlur(context, client, capture, ClientBindings.frameTime(client), opacity, false);
        capture.blend(context, width, height, opacity);
    }

    @Override void close() { capture.close(); }
}
