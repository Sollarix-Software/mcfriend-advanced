package net.donila.friend.move;

import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.material.FluidState;

public final class Surface extends SurfaceSearch<ServerLevel> {
    private static final Surface SEARCH = new Surface();
    private Surface() {
    }

    public static Surface.Exit find(ServerLevel level, BlockPos from) {
        Surface.Exit near = near(level, from);
        return near != null ? near : fromMap(level, from);
    }

    public static Surface.Exit near(ServerLevel level, BlockPos from) {
        return SEARCH.nearby(level, from.getX(), from.getY(), from.getZ());
    }

    boolean loaded(ServerLevel level, int x, int z) { return level.getChunkSource().hasChunk(x >> 4, z >> 4); }
    boolean dry(ServerLevel level, int x, int y, int z) { return level.getFluidState(new BlockPos(x, y, z)).isEmpty(); }
    boolean standingOutside(ServerLevel level, int x, int y, int z) {
        BlockPos feet = new BlockPos(x, y, z);
        return outside(level, feet) && Terrain.standable(level, feet, 1.9);
    }

    Exit exit(int x, int y, int z, String how) { return new Exit(new BlockPos(x, y, z), how); }
    int height(ServerLevel level, int x, int z) { return level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z); }

    boolean besideSource(ServerLevel level, int x, int y, int z) {
        BlockPos cell = new BlockPos(x, y, z);
        for (Direction side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            FluidState fluid = level.getFluidState(cell.relative(side));
            if (!fluid.isEmpty() && fluid.isSource()) return true;
        }
        return false;
    }

    public static CompletableFuture<Surface.Exit> farLater(ServerLevel level, BlockPos from) {
        BlockPos at = from.immutable();
        return CompletableFuture.supplyAsync(() -> fromMap(level, at), Util.backgroundExecutor());
    }

    public static boolean outside(ServerLevel level, BlockPos feet) {
        return level.getFluidState(feet).isEmpty() && feet.getY() >= level.getSeaLevel() - 1
            ? feet.getY() >= level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ())
            : false;
    }

    private static Surface.Exit fromMap(ServerLevel level, BlockPos from) {
        ServerChunkCache source = level.getChunkSource();
        ChunkGenerator generator = source.getGenerator();
        RandomState random = source.randomState();
        return SEARCH.estimate(from.getX(), from.getZ(), level.getSeaLevel(),
            (x, z) -> generator.getBaseHeight(x, z, Types.OCEAN_FLOOR_WG, level, random));
    }

    public record Exit(BlockPos feet, String how) {
    }
}
