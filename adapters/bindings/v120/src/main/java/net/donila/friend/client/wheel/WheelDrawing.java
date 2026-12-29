package net.donila.friend.client.wheel;

import net.donila.friend.client.Sprites;
import net.donila.friend.platform.ClientOnly;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

@ClientOnly
final class WheelDrawing {
    private WheelDrawing() {}

    static void button(GuiGraphics g, ResourceLocation sprite, int x, int y, int w, int h, float o) {
        Sprites.blitImage(g, sprite, x, y, w, h);
    }

    static void vertex(VertexConsumer brush, Matrix4f matrix, float x, float y, int color) {
        brush.vertex(matrix, x, y, 0.0F).color(color).endVertex();
    }
}
