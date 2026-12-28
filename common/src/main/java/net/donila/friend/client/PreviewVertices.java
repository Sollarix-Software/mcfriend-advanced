package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.vertex.VertexConsumer;
@ClientOnly
record PreviewVertices(VertexConsumer brush, boolean may) implements VertexConsumer {
    private int color2(int a, int r, int g, int b) {
        return PlacementPreview.tint(this.may, a, r, g, b);
    }

    public VertexConsumer addVertex(float x, float y, float z) {
        this.brush.addVertex(x, y, z);
        return this;
    }

    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        int ts = this.color2(alpha, red, green, blue);
        this.brush.setColor(ts >> 16 & 0xFF, ts >> 8 & 0xFF, ts & 0xFF, ts >>> 24);
        return this;
    }

    public VertexConsumer setUv(float u, float v) {
        this.brush.setUv(u, v);
        return this;
    }

    public VertexConsumer setUv1(int u, int v) {
        this.brush.setUv1(u, v);
        return this;
    }

    public VertexConsumer setUv2(int u, int v) {
        this.brush.setUv2(u, v);
        return this;
    }

    public VertexConsumer setNormal(float x, float y, float z) {
        this.brush.setNormal(x, y, z);
        return this;
    }

    public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
        this.brush
            .addVertex(x, y, z, this.color2(color >>> 24, color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF), u, v, overlay, light, normalX, normalY, normalZ);
    }
}
