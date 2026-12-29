package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import static net.donila.friend.client.skills.LockFragment.*;
import static net.donila.friend.client.skills.SkillPanel.BAR_WIDTH;
import static net.donila.friend.client.skills.SkillPanel.BAR_HEIGHT;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** Submit GUI operations to the active extraction pass. No persistent render target. */
@ClientOnly
final class SkillGraphics {
    static void blit(GuiGraphicsExtractor g, Identifier id, int x, int y, int width, int height) {
        g.blitSprite(GuiPipeline.TEXTURED, id, x, y, width, height);
    }

    static void progress(GuiGraphicsExtractor g, Identifier id, int x, int y, int pixels) {
        g.blitSprite(GuiPipeline.TEXTURED, id, BAR_WIDTH, BAR_HEIGHT, 0, 0, x, y, pixels, BAR_HEIGHT);
    }

    static void shard(GuiGraphicsExtractor g, Identifier id, LockFragment part, int color) {
        g.blitSprite(GuiPipeline.TEXTURED, id, WIDTH, HEIGHT, part.u(), part.v(), X, Y, SIZE, SIZE,
                color == -1 ? SkillCanvas.tint(g) : color);
    }

    static void shadow(GuiGraphicsExtractor g, Identifier id, int x, int y) {
        g.blitSprite(GuiPipeline.TEXTURED, id, x, y, WIDTH, HEIGHT, Math.round(255 * SkillPanel.LOCK_SHADOW_ALPHA) << 24);
    }

    static void sprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int width, int height) {
        g.blitSprite(GuiPipeline.TEXTURED, id, x, y, width, height, SkillCanvas.tint(g));
    }

    static void spriteFromTheLeft(GuiGraphicsExtractor g, Identifier id, int x, int y, int width, int height, int part) {
        g.enableScissor(x, y, x + part, y + height);
        try {
            sprite(g, id, x, y, width, height);
        } finally {
            g.disableScissor();
        }
    }

    static void prepareBranch(Minecraft client, float partialTick) {}
    static void finishBranch(GuiGraphicsExtractor graphics) {}

    void transition(GuiGraphicsExtractor context, Minecraft client, int width, int height, double opacity) {}

    void backdrop(GuiGraphicsExtractor context, int width, int height, double opacity) {
        context.nextStratum();
        SkillCanvas.color(context, 1, 1, 1, opacity);
        try {
            SkillPanel.backdrop(context, width, height);
        } finally {
            SkillCanvas.reset(context);
            context.nextStratum();
        }
    }

    void close() {}
}
