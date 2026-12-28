package net.donila.friend.task;

import net.donila.friend.diary.Where;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class HostileMove extends ThreatReach<ServerLevel, BlockPos> {
    private final MutableBlockPos cursor = new MutableBlockPos();

    private HostileMove() {}
    long pack(int x, int y, int z) { return BlockPos.asLong(x, y, z); }
    int unpackX(long key) { return BlockPos.getX(key); }
    int unpackY(long key) { return BlockPos.getY(key); }
    int unpackZ(long key) { return BlockPos.getZ(key); }
    BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
    boolean open(ServerLevel world, int x, int y, int z, boolean requireRoof) {
        cursor.set(x, y, z);
        return opens(world, cursor) && (!requireRoof || underRoof(world, cursor));
    }

    public static HostileMove offFrom(ServerLevel world, BlockPos from, BlockPos borya) {
        HostileMove search = new HostileMove();
        search.explore(world, from.getX(), from.getY(), from.getZ(), borya.asLong(), borya.above().asLong());
        return search;
    }

    public boolean exists(BlockPos pos) { return contains(pos.asLong()); }
    public int step2(BlockPos pos) { return steps(pos.asLong()); }

    static boolean opens(ServerLevel world3, BlockPos toward) {
        return world3.isLoaded(toward) && world3.getBlockState(toward).getCollisionShape(world3, toward).isEmpty();
    }

    private static boolean underRoof(ServerLevel world3, BlockPos toward) {
        return toward.getY() < world3.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, toward.getX(), toward.getZ())
            || toward.getY() < Where.terrain(world3, toward.getX(), toward.getZ(), Types.OCEAN_FLOOR_WG);
    }
}
