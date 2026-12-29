package net.donila.friend.client.wheel;

import net.donila.friend.client.PortraitRenderer;
import net.donila.friend.client.Sprites;
import net.donila.friend.platform.ClientOnly;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

@ClientOnly
final class WheelDrawing {
    private WheelDrawing() {}

    static void button(GuiGraphics g, ResourceLocation sprite, int x, int y, int w, int h, float o) {
        Sprites.blitImage(g, sprite, x, y, w, h);
    }

    static void portrait(GuiGraphics g, BoryaEntity borya, int scale, int mouseX, int mouseY,
                         int x1, int y1, int x2, int y2) {
        g.enableScissor(x1, y1, x2, y2);
        try {
            PortraitRenderer.draw(g, borya, (x1 + x2) / 2, (y1 + y2) / 2, scale, mouseX, mouseY);
        } finally {
            g.disableScissor();
        }
    }

    static void vertex(VertexConsumer brush, Matrix4f matrix, float x, float y, int color) {
        brush.vertex(matrix, x, y, 0.0F).color(color).endVertex();
    }
}
