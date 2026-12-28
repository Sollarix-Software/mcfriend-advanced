package net.donila.friend.client.okno;

import static net.donila.friend.client.okno.WindowSession.*;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix4f;

@ClientOnly
final class WindowBackdrop {
    private WindowBackdrop() {}

    static void render(Screen screen, GuiGraphics g, int mouseX, int mouseY, float share2) {
        screen.renderBackground(g);
    }

    static void blend(Matrix4f m, int width, int height, float a) {
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        bb.vertex(m, 0.0F, 0.0F, 0.0F).uv(0.0F, 1.0F).color(1.0F, 1.0F, 1.0F, a).endVertex();
        bb.vertex(m, 0.0F, height, 0.0F).uv(0.0F, 0.0F).color(1.0F, 1.0F, 1.0F, a).endVertex();
        bb.vertex(m, width, height, 0.0F).uv(1.0F, 0.0F).color(1.0F, 1.0F, 1.0F, a).endVertex();
        bb.vertex(m, width, 0.0F, 0.0F).uv(1.0F, 1.0F).color(1.0F, 1.0F, 1.0F, a).endVertex();
        BufferUploader.drawWithShader(bb.end());
    }
}
