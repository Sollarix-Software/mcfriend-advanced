package net.donila.friend.client.skills;

import com.mojang.blaze3d.systems.RenderSystem;
import net.donila.friend.client.ScreenCapture;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

@ClientOnly
final class SkillBackdrop {
    private SkillBackdrop() {}

    static void draw(GuiGraphics g, Minecraft client, ScreenCapture capture, SkillsScreen parent,
                     ResourceLocation dimming, int width, int height, float partialTick, double fade) {
        parent.render(g, -10000, -10000, partialTick);
        g.flush();
        if (!SkillPlatform.CLEAR_AFTER_BLUR) clearDepth();
        capture.capture(client, fade);
        SkillGraphics.blur(client, partialTick);
        client.getMainRenderTarget().bindWrite(false);
        FightScreen.picture2(g, dimming, 0, 0, width, height, 0, 0, 512, 288, 512, 288);
        capture.blend(g, width, height, fade);
        if (SkillPlatform.CLEAR_AFTER_BLUR) {
            g.flush();
            clearDepth();
        }
    }

    private static void clearDepth() {
        RenderSystem.depthMask(true);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }
}
