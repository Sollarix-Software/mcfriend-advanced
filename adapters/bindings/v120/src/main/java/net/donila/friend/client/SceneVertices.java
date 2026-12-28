package net.donila.friend.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.renderer.texture.OverlayTexture;

@ClientOnly
final class SceneVertices {
    private SceneVertices() {}

    static float height() { return ModEntities.WALKER.getDimensions().height; }
    static float width() { return ModEntities.WALKER.getDimensions().width; }

    static BufferBuilder lines() {
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        return buffer;
    }

    static void draw(BufferBuilder buffer) {
        BufferUploader.drawWithShader(buffer.end());
    }

    static void line(VertexConsumer out, Pose pose, float x, float y, float z, float r, float g, float b, float a, float nx, float ny, float nz) {
        out.vertex(pose.pose(), x, y, z).color(r, g, b, a).normal(nx, ny, nz).endVertex();
    }

    static void line(VertexConsumer out, Pose pose, float x, float y, float z, int r, int g, int b, int a, float nx, float ny, float nz) {
        out.vertex(pose.pose(), x, y, z).color(r, g, b, a).normal(nx, ny, nz).endVertex();
    }

    static void texture(VertexConsumer out, Pose pose, float x, float y, float z, float u, float v, int light, float nx, float ny, float nz) {
        out.vertex(pose.pose(), x, y, z).color(-1).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nx, ny, nz).endVertex();
    }
}
