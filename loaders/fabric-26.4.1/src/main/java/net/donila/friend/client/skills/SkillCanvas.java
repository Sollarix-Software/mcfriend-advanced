package net.donila.friend.client.skills;

import java.util.WeakHashMap;
import net.donila.friend.client.mixin.GuiStateAccess;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/** Tint is scoped to the current GUI extraction, never the global RenderSystem. */
final class SkillCanvas {
    private static final WeakHashMap<GuiGraphicsExtractor, Integer> colors = new WeakHashMap<>();

    private SkillCanvas() {}

    static void color(GuiGraphicsExtractor gui, double r, double g, double b, double a) {
        colors.put(gui, ARGB.colorFromFloat((float)a, (float)r, (float)g, (float)b));
    }

    static void reset(GuiGraphicsExtractor gui) {
        colors.remove(gui);
    }

    static int tint(GuiGraphicsExtractor gui) {
        return colors.getOrDefault(gui, -1);
    }

    static void region(GuiGraphicsExtractor gui, Identifier image, double left, double top, double right,
                       double bottom, double u0, double v0, double u1, double v1, int width, int height) {
        if (right <= left || bottom <= top) return;
        var pose = gui.pose();
        pose.pushMatrix();
        pose.translate((float)left, (float)top);
        pose.scale((float)(right - left), (float)(bottom - top));
        ((GuiStateAccess) (Object) gui).mcfriend$blit(GuiPipeline.TEXTURED, image, 0, 1, 0, 1,
            (float)(u0 / width), (float)(u1 / width), (float)(v0 / height), (float)(v1 / height), tint(gui));
        pose.popMatrix();
    }
}
