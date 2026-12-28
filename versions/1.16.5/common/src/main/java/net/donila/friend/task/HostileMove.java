/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.diary.Where;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;

public final class HostileMove extends ThreatReach<ServerWorld, BlockPos> {
    private final BlockPos.Mutable cursor = new BlockPos.Mutable();

    private HostileMove() {}
    long pack(int x, int y, int z) { return BlockPos.asLong(x, y, z); }
    int unpackX(long key) { return BlockPos.unpackLongX(key); }
    int unpackY(long key) { return BlockPos.unpackLongY(key); }
    int unpackZ(long key) { return BlockPos.unpackLongZ(key); }
    BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
    boolean open(ServerWorld world, int x, int y, int z, boolean requireRoof) {
        cursor.set(x, y, z);
        return opens(world, cursor) && (!requireRoof || underRoof(world, cursor));
    }

    public static HostileMove offFrom(ServerWorld world, BlockPos from, BlockPos borya) {
        HostileMove search = new HostileMove();
        search.explore(world, from.getX(), from.getY(), from.getZ(), borya.asLong(), borya.up().asLong());
        return search;
    }

    public boolean exists(BlockPos pos) { return contains(pos.asLong()); }
    public int step2(BlockPos pos) { return steps(pos.asLong()); }

    static boolean opens(ServerWorld world3, BlockPos toward) {
        return world3.canSetBlock(toward) && world3.getBlockState(toward).getCollisionShape((BlockView)world3, toward).isEmpty();
    }

    private static boolean underRoof(ServerWorld world3, BlockPos toward) {
        return toward.getY() < world3.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, toward.getX(), toward.getZ()) || toward.getY() < Where.terrain(world3, toward.getX(), toward.getZ(), Heightmap.Type.OCEAN_FLOOR_WG);
    }
}
