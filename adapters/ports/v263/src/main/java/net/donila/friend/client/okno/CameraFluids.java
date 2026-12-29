package net.donila.friend.client.okno;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.client.okno.BoryaCamera.Face;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Older tessellators emit section-local vertices, not baked quads. Snapshot them during extraction. */
final class CameraFluids implements VertexConsumer {
    private final int x, y, z;
    private final List<Vertex> vertices = new ArrayList<>();
    private Vertex last;

    private CameraFluids(BlockPos pos) {
        x = pos.getX() & 15;
        y = pos.getY() & 15;
        z = pos.getZ() & 15;
    }

    static void collect(FluidRenderer renderer, WorldCopy world, BlockPos pos, BlockState state,
                        List<Face> opaque, List<Face> translucent) {
        renderer.tesselate(world, pos, layer -> {
            CameraFluids fluid = new CameraFluids(pos);
            var target = layer == ChunkSectionLayer.TRANSLUCENT ? translucent : opaque;
            target.add(new Face(fluid.x, fluid.y, fluid.z, fluid::draw));
            return fluid;
        }, state, state.getFluidState());
    }

    private static final class Vertex {
        float x, y, z, nx, ny, nz, u, v;
        int color = -1, light, overlay = OverlayTexture.NO_OVERLAY;
    }

    private void draw(PoseStack.Pose pose, VertexConsumer brush) {
        for (Vertex v : vertices) {
            brush.addVertex(pose, v.x, v.y, v.z).setColor(v.color).setUv(v.u, v.v)
                .setOverlay(v.overlay).setLight(v.light).setNormal(pose, v.nx, v.ny, v.nz);
        }
    }

    @Override public VertexConsumer addVertex(float px, float py, float pz) {
        last = new Vertex();
        last.x = px - x;
        last.y = py - y;
        last.z = pz - z;
        vertices.add(last);
        return this;
    }

    @Override public VertexConsumer setColor(int argb) { last.color = argb; return this; }

    @Override public VertexConsumer setColor(int r, int g, int b, int a) {
        last.color = a << 24 | r << 16 | g << 8 | b;
        return this;
    }

    @Override public VertexConsumer setUv(float u, float v) { last.u = u; last.v = v; return this; }
    @Override public VertexConsumer setUv1(int u, int v) { last.overlay = u | v << 16; return this; }
    @Override public VertexConsumer setUv2(int u, int v) { last.light = u | v << 16; return this; }
    @Override public VertexConsumer setNormal(float nx, float ny, float nz) {
        last.nx = nx;
        last.ny = ny;
        last.nz = nz;
        return this;
    }
    // Line width and secondary texture coordinates are absent from the block vertex format.
    @Override public VertexConsumer setLineWidth(float width) { return this; }
    public VertexConsumer setUv3(float u, float v) { return this; }
}
