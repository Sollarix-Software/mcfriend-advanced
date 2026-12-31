package net.donila.friend.client.skills;

import com.mojang.blaze3d.systems.RenderSystem;
import net.donila.friend.client.ScreenCapture;
import net.donila.friend.client.Sprites;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

@ClientOnly
abstract class SkillBackdrop {
    static void blit(GuiGraphics g, ResourceLocation id, int x, int y, int width, int height) {
        Sprites.blitImage(g, id, x, y, width, height);
    }

    static void sprite(GuiGraphics g, ResourceLocation id, int x, int y, int width, int height) {
        FightScreen.mix();
        blit(g, id, x, y, width, height);
    }

    static void slice(GuiGraphics g, ResourceLocation texture, int x, int y, int pixels, int height, SkillSlice uv) {
        FightScreen.piece3(g, texture, x, y, x + pixels, y + height, uv.u0(), uv.v0(), uv.u1(), uv.v1(), 1, 1);
    }

    static void shadow(GuiGraphics g, ResourceLocation id, int x, int y) {
        RenderSystem.setShaderColor(0, 0, 0, SkillPanel.LOCK_SHADOW_ALPHA);
        try {
            SkillGraphics.blit(g, id, x, y, LockFragment.WIDTH, LockFragment.HEIGHT);
        } finally {
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    void transition(GuiGraphics g, Minecraft client, int width, int height, double opacity) {}
    void close() {}

    static void prepareBranch(Minecraft client, float partialTick) {
        if (!SkillPlatform.CLEAR_AFTER_BLUR) clearDepth();
        else if (client.level != null) blurAndRestore(client, partialTick);
    }

    static void finishBranch(GuiGraphics graphics) {
        if (SkillPlatform.CLEAR_AFTER_BLUR) {
            graphics.flush();
            clearDepth();
        }
    }

    static void captureAndBlur(GuiGraphics g, Minecraft client, ScreenCapture capture, float partialTick,
                               double fade) {
        g.flush();
        capture.capture(client, fade);
        blurAndRestore(client, partialTick);
    }

    private static void blurAndRestore(Minecraft client, float partialTick) {
        try {
            SkillGraphics.blur(client, partialTick);
        } finally {
            client.getMainRenderTarget().bindWrite(false);
        }
    }

    void backdrop(GuiGraphics g, int width, int height, double opacity) {
        g.flush();
        RenderSystem.setShaderColor(1, 1, 1, (float)opacity);
        try {
            SkillPanel.backdrop(g, width, height);
            g.flush();
        } finally {
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    static void draw(GuiGraphics g, Minecraft client, ScreenCapture capture, SkillsScreen parent,
                     ResourceLocation dimming, int width, int height, float partialTick, double fade) {
        parent.render(g, -10000, -10000, partialTick);
        // The 1.21.1 post-process can leave the foreground behind the blurred depth buffer.
        // Match BranchScreen on that renderer and keep the older transition on 1.20.1.
        if (SkillPlatform.CLEAR_AFTER_BLUR) {
            captureAndBlur(g, client, capture, partialTick, fade);
        } else {
            g.flush();
            prepareBranch(client, partialTick);
        }
        FightScreen.picture2(g, dimming, 0, 0, width, height, 0, 0, 512, 288, 512, 288);
        if (SkillPlatform.CLEAR_AFTER_BLUR) capture.blend(g, width, height, fade);
        finishBranch(g);
    }

    private static void clearDepth() {
        RenderSystem.depthMask(true);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }
}
