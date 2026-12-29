package net.donila.friend.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.donila.friend.platform.ClientOnly;
import org.joml.Matrix4f;

/** All immediate-mode screens submit the same winding and UV orientation. */
@ClientOnly
public final class GuiQuads {
    private GuiQuads() {}

    public static void texture(Matrix4f m, float x0, float y0, float x1, float y1,
                               float u0, float v0, float u1, float v1) {
        draw(m, x0, y0, x1, y1, u0, v0, u1, v1, false, 1, 1, 1, 1);
    }

    public static void colored(Matrix4f m, float x0, float y0, float x1, float y1,
                               float r, float g, float b, float a, boolean flip) {
        draw(m, x0, y0, x1, y1, 0, flip ? 1 : 0, 1, flip ? 0 : 1, true, r, g, b, a);
    }

    private static void draw(Matrix4f m, float x0, float y0, float x1, float y1,
                             float u0, float v0, float u1, float v1, boolean tint,
                             float r, float g, float b, float a) {
        BufferBuilder out = QuadVertices.begin(tint ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_TEX);
        QuadVertices.point(out, m, x0, y0, u0, v0, tint, r, g, b, a);
        QuadVertices.point(out, m, x0, y1, u0, v1, tint, r, g, b, a);
        QuadVertices.point(out, m, x1, y1, u1, v1, tint, r, g, b, a);
        QuadVertices.point(out, m, x1, y0, u1, v0, tint, r, g, b, a);
        QuadVertices.finish(out);
    }
}
