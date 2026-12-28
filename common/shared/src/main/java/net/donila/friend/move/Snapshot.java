package net.donila.friend.move;

import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;

public final class Snapshot extends RouteSnapshot<Level, PalettedContainer<BlockState>, BlockState> implements BlockGetter {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState UNKNOWN = Blocks.BARRIER.defaultBlockState();
    private static final Cache<Level, PalettedContainer<BlockState>> CACHES = new Cache<>();

    public static void clearCopies() { CACHES.clear(); }

    private Snapshot(RouteColumns<Level, Column<PalettedContainer<BlockState>>> chunks, int minY, int height, boolean ultraWarm) {
        super(chunks, minY, height, ultraWarm, AIR, UNKNOWN);
    }

    public static Snapshot around(Level level, BlockPos centre, int radius) {
        return new Snapshot(CACHES.around(level, level.getServer(), centre.getX(), centre.getZ(), radius, Snapshot::capture),
                level.getMinBuildHeight(), level.getHeight(), level.dimensionType().ultraWarm());
    }

    private static Column<PalettedContainer<BlockState>> capture(Level level, int x, int z) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
        if (chunk == null) return null;
        LevelChunkSection[] source = chunk.getSections();
        @SuppressWarnings("unchecked")
        PalettedContainer<BlockState>[] sections = (PalettedContainer<BlockState>[]) new PalettedContainer<?>[source.length];
        for (int i = 0; i < source.length; i++) {
            LevelChunkSection section = source[i];
            if (section != null && !section.hasOnlyAir()) sections[i] = section.getStates().copy();
        }
        return new Column<>(sections, (dx, dz) -> chunk.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, dx, dz));
    }

    @Override BlockState read(PalettedContainer<BlockState> section, int x, int y, int z) {
        return section.get(x, y, z);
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

    public int getMinBuildHeight() {
        return this.minY;
    }

    public int getHeight() {
        return this.height;
    }
}
