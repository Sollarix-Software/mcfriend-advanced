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
        return Tesselator.getInstance().begin(Mode.QUADS, format);
    }

    static void point(BufferBuilder out, Matrix4f m, float x, float y, float u, float v,
                      boolean tint, float r, float g, float b, float a) {
        out.addVertex(m, x, y, 0).setUv(u, v);
        if (tint) out.setColor(r, g, b, a);
    }

    public static void finish(BufferBuilder out) {
        BufferUploader.drawWithShader(out.buildOrThrow());
    }
}
