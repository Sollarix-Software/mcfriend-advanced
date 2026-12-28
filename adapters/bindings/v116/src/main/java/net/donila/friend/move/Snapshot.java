package net.donila.friend.move;

import net.donila.friend.shim.SectionCopy;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public final class Snapshot extends RouteSnapshot<World, ChunkSection, BlockState> implements BlockView {
    private static final BlockState AIR = Blocks.AIR.getDefaultState();
    private static final BlockState UNKNOWN = Blocks.BARRIER.getDefaultState();
    private static final Cache<World, ChunkSection> CACHES = new Cache<>();

    public static void clearCopies() { CACHES.clear(); }

    private Snapshot(RouteColumns<World, Column<ChunkSection>> chunks, int minY, int height, boolean ultraWarm) {
        super(chunks, minY, height, ultraWarm, AIR, UNKNOWN);
    }

    public static Snapshot around(World level, BlockPos centre, int radius) {
        return new Snapshot(CACHES.around(level, level.getServer(), centre.getX(), centre.getZ(), radius, Snapshot::capture),
                0, level.getHeight(), level.getDimension().isUltrawarm());
    }

    private static Column<ChunkSection> capture(World level, int x, int z) {
        WorldChunk chunk = level.getChunkManager().getWorldChunk(x, z);
        if (chunk == null) return null;
        ChunkSection[] source = chunk.getSectionArray();
        ChunkSection[] sections = new ChunkSection[source.length];
        for (int i = 0; i < source.length; i++) {
            ChunkSection section = source[i];
            if (section != null && !section.isEmpty()) sections[i] = SectionCopy.copy(section);
        }
        return new Column<>(sections, (dx, dz) -> chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, dx, dz));
    }

    @Override BlockState read(ChunkSection section, int x, int y, int z) {
        return section.getBlockState(x, y, z);
    }

    public BlockState getBlockState(BlockPos pos) {
        return block(pos.getX(), pos.getY(), pos.getZ());
    }

    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    public BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    public int getBottomY() {
        return this.minY;
    }

    public int getHeight() {
        return this.height;
    }
}
