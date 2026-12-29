package net.donila.friend.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.donila.friend.platform.ClientOnly;
import org.joml.Matrix4f;

@ClientOnly
public final class QuadVertices {
    private QuadVertices() {}

    static BufferBuilder begin(boolean tint) {
        var format = tint ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_TEX;
        BufferBuilder out = Tesselator.getInstance().getBuilder();
        out.begin(Mode.QUADS, format);
        return out;
    }

    static void point(BufferBuilder out, Matrix4f m, float x, float y, float u, float v,
                      boolean tint, float r, float g, float b, float a) {
        out.vertex(m, x, y, 0).uv(u, v);
        if (tint) out.color(r, g, b, a);
        out.endVertex();
    }

    public static void finish(BufferBuilder out) {
        BufferUploader.drawWithShader(out.end());
    }
}
