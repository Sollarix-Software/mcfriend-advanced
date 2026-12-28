package net.donila.friend.home;
import net.minecraft.util.math.BlockPos;

final class PackedPosition {
    private PackedPosition() {}
    static long asLong(int x, int y, int z) { return BlockPos.asLong(x, y, z); }
    static int getX(long pos) { return BlockPos.unpackLongX(pos); }
    static int getY(long pos) { return BlockPos.unpackLongY(pos); }
    static int getZ(long pos) { return BlockPos.unpackLongZ(pos); }
    static long chunk(int x, int z) { return net.minecraft.util.math.ChunkPos.toLong(x, z); }
}
