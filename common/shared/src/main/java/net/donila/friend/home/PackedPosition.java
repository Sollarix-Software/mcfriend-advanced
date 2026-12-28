package net.donila.friend.home;
import net.minecraft.core.BlockPos;

final class PackedPosition {
    private PackedPosition() {}
    static long asLong(int x, int y, int z) { return BlockPos.asLong(x, y, z); }
    static int getX(long pos) { return BlockPos.getX(pos); }
    static int getY(long pos) { return BlockPos.getY(pos); }
    static int getZ(long pos) { return BlockPos.getZ(pos); }
    static long chunk(int x, int z) { return net.minecraft.world.level.ChunkPos.asLong(x, z); }
}
