package net.donila.friend.client.wheel;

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
        g.blitSprite(WheelButtons.sprite(may, aimed), -w / 2, -h / 2, w, h);
    }

    static void portrait(GuiGraphics g, BoryaEntity borya, int scale, int mouseX, int mouseY,
                         float cx, float cy, float share2, Font font, Component title) {
        int halfWidth = Math.round(44.0F * share2);
        int halfHeight = Math.round(48.0F * share2);
        int x1 = Math.round(cx) - halfWidth;
        int y1 = Math.round(cy) - halfHeight;
        int x2 = Math.round(cx) + halfWidth;
        int y2 = Math.round(cy) + halfHeight;
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, scale, 0.0625F, mouseX, mouseY, borya);
        g.drawCenteredString(font, title, Math.round(cx), Math.round(cy + 28 * share2), -1);
    }

    static void vertex(VertexConsumer brush, Matrix4f matrix, float x, float y, int color) {
        brush.addVertex(matrix, x, y, 0.0F).setColor(color);
    }
}
