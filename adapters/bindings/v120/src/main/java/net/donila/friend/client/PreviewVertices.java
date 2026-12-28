package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.vertex.VertexConsumer;
@ClientOnly
record PreviewVertices(VertexConsumer brush, boolean may) implements VertexConsumer {
    private int color2(int a, int r, int g, int b) {
        return PlacementPreview.tint(this.may, a, r, g, b);
    }

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        this.brush.vertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer color(int red, int green, int blue, int alpha) {
        int ts = this.color2(alpha, red, green, blue);
        this.brush.color(ts >> 16 & 0xFF, ts >> 8 & 0xFF, ts & 0xFF, ts >>> 24);
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        this.brush.uv(u, v);
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        // В 1.21 обёртка проксировала setUv1 — это и есть оверлей. Без проксирования вершина
        // остаётся незаполненной, и формат с оверлеем падает на endVertex.
        this.brush.overlayCoords(u, v);
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        this.brush.uv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        this.brush.normal(x, y, z);
        return this;
    }

    @Override
    public void endVertex() {
        this.brush.endVertex();
    }

    @Override
    public void defaultColor(int red, int green, int blue, int alpha) {
        this.brush.defaultColor(red, green, blue, alpha);
    }

    @Override
    public void unsetDefaultColor() {
        this.brush.unsetDefaultColor();
    }

    @Override
    public void vertex(
        float x,
        float y,
        float z,
        float red,
        float green,
        float blue,
        float alpha,
        float u,
        float v,
        int overlay,
        int light,
        float normalX,
        float normalY,
        float normalZ
    ) {
        // Та же семантика, что у прежнего addVertex в 1.21: цвет приходит упакованными каналами,
        // прогоняется через цвет() и уходит в кисть по одному каналу за вызов.
        int ts = this.color2((int)(alpha * 255.0F), (int)(red * 255.0F), (int)(green * 255.0F), (int)(blue * 255.0F));
        this.vertex(x, y, z);
        this.color(ts >> 16 & 0xFF, ts >> 8 & 0xFF, ts & 0xFF, ts >>> 24);
        this.uv(u, v);
        this.overlayCoords(overlay & 0xFFFF, overlay >>> 16 & 0xFFFF);
        this.uv2(light & 0xFFFF, light >>> 16 & 0xFFFF);
        this.normal(normalX, normalY, normalZ);
        this.endVertex();
    }
}
