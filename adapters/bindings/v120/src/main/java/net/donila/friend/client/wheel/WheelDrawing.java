package net.donila.friend.client.wheel;

import net.donila.friend.client.PortraitRenderer;
import net.donila.friend.client.Sprites;
import net.donila.friend.platform.ClientOnly;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import net.minecraft.client.gui.Font;

@ClientOnly
final class WheelDrawing {
    private WheelDrawing() {}

    static void button(GuiGraphics g, boolean may, boolean aimed, int w, int h, float o) {
        Sprites.blitImage(g, WheelButtons.sprite(may, aimed), -w / 2, -h / 2, w, h);
    }

    static void portrait(GuiGraphics g, BoryaEntity borya, int scale, int mouseX, int mouseY,
                         float cx, float cy, float share2, Font font, Component title) {
        PortraitRenderer.draw(g, borya, Math.round(cx), Math.round(cy), scale, mouseX, mouseY);
    }

    static void vertex(VertexConsumer brush, Matrix4f matrix, float x, float y, int color) {
        brush.vertex(matrix, x, y, 0.0F).color(color).endVertex();
    }
}
