package net.donila.friend.client.okno;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.client.LevelSubmits;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** Capture vanilla's 1.21 tessellation, including modded tint, AO, light and normals. */
final class CameraMesh implements VertexConsumer {
    private static final class Vertex {
        float x, y, z, u, v, nx, ny, nz, width = Float.NaN;
        int color = -1, light, overlay;

        void draw(PoseStack.Pose pose, VertexConsumer target) {
            target.addVertex(pose, x, y, z).setColor(color).setUv(u, v)
                .setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
            if (!Float.isNaN(width)) LevelSubmits.width(target, width);
        }
    }

    private final List<Vertex> vertices = new ArrayList<>();
    private Vertex current;
    private final int dx, dy, dz;

    private CameraMesh(int dx, int dy, int dz) {
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
    }

    static CameraMesh liquid(BlockRenderDispatcher models, WorldCopy world, BlockPos pos, BlockState state) {
        // Vanilla emits liquids in section coordinates. All meshes here are block-local.
        var mesh = new CameraMesh(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
        models.renderLiquid(pos, world, mesh, state, state.getFluidState());
        return mesh;
    }

    static CameraMesh block(BlockRenderDispatcher models, WorldCopy world, BlockPos pos, BlockState state) {
        var mesh = new CameraMesh(0, 0, 0);
        var parts = models.getBlockModel(state).collectParts(RandomSource.create(state.getSeed(pos)));
        models.renderBatched(state, pos, world, new PoseStack(), mesh, true, parts);
        return mesh;
    }

    static boolean translucent(BlockState state, boolean liquid) {
        return (liquid ? ItemBlockRenderTypes.getRenderLayer(state.getFluidState())
                       : ItemBlockRenderTypes.getChunkRenderType(state)) == ChunkSectionLayer.TRANSLUCENT;
    }

    void draw(PoseStack.Pose pose, VertexConsumer target) {
        for (Vertex vertex : vertices) vertex.draw(pose, target);
    }

    public VertexConsumer addVertex(float x, float y, float z) {
        vertices.add(current = new Vertex());
        current.x = x - dx;
        current.y = y - dy;
        current.z = z - dz;
        return this;
    }

    public VertexConsumer setColor(int color) { current.color = color; return this; }
    public VertexConsumer setColor(int r, int g, int b, int a) {
        current.color = a << 24 | r << 16 | g << 8 | b;
        return this;
    }

    public VertexConsumer setUv(float u, float v) { current.u = u; current.v = v; return this; }
    public VertexConsumer setUv1(int u, int v) { current.overlay = u | v << 16; return this; }
    public VertexConsumer setUv2(int u, int v) { current.light = u | v << 16; return this; }
    public VertexConsumer setNormal(float x, float y, float z) {
        current.nx = x;
        current.ny = y;
        current.nz = z;
        return this;
    }

    // Added to VertexConsumer in 1.21.11. Only replay this attribute if the model supplied it.
    public VertexConsumer setLineWidth(float width) { current.width = width; return this; }
}
