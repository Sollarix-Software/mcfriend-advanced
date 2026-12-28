package net.donila.friend.client.wheel;

import net.donila.friend.client.Sprites;
import net.donila.friend.platform.ClientOnly;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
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
        // 1.20.1 ставит фигуру ступнями на точку, а не в прямоугольник, как 1.21 (см. BoryaWindowScreen):
        // ступни опускаются на полроста от центра, углы взгляда считаются от центра.
        int centerX = Math.round(cx);
        int centerY = Math.round(cy);
        int feetPos = centerY + Math.round(borya.getBbHeight() * scale / 2.0F);
        InventoryScreen.renderEntityInInventoryFollowsMouse(
            g, centerX, feetPos, scale, (float)(centerX - mouseX), (float)(centerY - mouseY), borya
        );
    }

    static void vertex(VertexConsumer brush, Matrix4f matrix, float x, float y, int color) {
        brush.vertex(matrix, x, y, 0.0F).color(color).endVertex();
    }
}
