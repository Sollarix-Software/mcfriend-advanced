package net.donila.friend.client.wheel;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.donila.friend.client.mixin.GuiStateAccess;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix4fc;

/** The wheel owns the whole screen. Capture its quads before the UI draw pass. */
final class WheelGeometry {
    private int size;
    private float[] xy = new float[1024];
    private int[] colors = new int[512];

    WheelGeometry addVertex(Matrix4fc pose, float x, float y, float z) {
        if (size == colors.length) {
            xy = Arrays.copyOf(xy, xy.length * 2);
            colors = Arrays.copyOf(colors, colors.length * 2);
        }
        xy[2 * size] = pose.m00() * x + pose.m10() * y + pose.m30();
        xy[2 * size + 1] = pose.m01() * x + pose.m11() * y + pose.m31();
        return this;
    }

    void setColor(int color) {
        colors[size++] = color;
    }

    void submit(GuiGraphicsExtractor gui) {
        if (size == 0) return;
        if (size % 4 != 0) throw new IllegalStateException("Incomplete wheel quad");
        ScreenRectangle screen = new ScreenRectangle(0, 0, gui.guiWidth(), gui.guiHeight());
        ((GuiStateAccess) (Object) gui).mcfriend$guiState().addGuiElement(new Quads(screen, xy, colors, size));
        xy = null;
        colors = null;
    }

    private record Quads(ScreenRectangle bounds, float[] xy, int[] colors, int size) implements GuiElementRenderState {
        public GuiPipeline pipeline() { return GuiPipeline.DEFAULT; }
        public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
        public ScreenRectangle scissorArea() { return bounds; }

        public void buildVertices(VertexConsumer output) {
            for (int i = 0; i < size; i++) {
                output.addVertex(xy[2 * i], xy[2 * i + 1], 0).setColor(colors[i]);
            }
        }
    }
}
