package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import static net.donila.friend.client.skills.LockFragment.*;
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
        g.blitSprite(GuiPipeline.TEXTURED, id, 182, 5, 0, 0, x, y, pixels, 5);
    }

    static void shard(GuiGraphicsExtractor g, Identifier id, LockFragment part, int color) {
        g.blitSprite(GuiPipeline.TEXTURED, id, WIDTH, HEIGHT, part.u(), part.v(), X, Y, SIZE, SIZE,
                color == -1 ? SkillCanvas.tint(g) : color);
    }

    static void shadow(GuiGraphicsExtractor g, Identifier id, int x, int y) {
        g.blitSprite(GuiPipeline.TEXTURED, id, x, y, 10, 14, 0xB3000000);
    }

    static void sprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int width, int height) {
        g.blitSprite(GuiPipeline.TEXTURED, id, x, y, width, height, SkillCanvas.tint(g));
    }

    static void spriteFromTheLeft(GuiGraphicsExtractor g, Identifier id, int x, int y, int width, int height, int part) {
        if (part <= 0) return;
        g.enableScissor(x, y, x + Math.min(part, width), y + height);
        sprite(g, id, x, y, width, height);
        g.disableScissor();
    }

    static void branchBackdrop(GuiGraphicsExtractor g, Minecraft client, int width, int height, float partialTick) {
        SkillPanel.backdrop(g, width, height);
    }

    void backdrop(GuiGraphicsExtractor context, Minecraft client, int width, int height, double opacity) {
        context.nextStratum();
        SkillCanvas.color(context, 1, 1, 1, opacity);
        SkillPanel.backdrop(context, width, height);
        SkillCanvas.reset(context);
        context.nextStratum();
    }

    void close() {}
}
