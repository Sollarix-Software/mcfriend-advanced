package net.donila.friend.shim;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.world.chunk.ChunkSection;

/** ChunkSection.fromPacket is absent on a dedicated 1.16.5 server. */
public final class SectionCopy {
    private SectionCopy() {}

    public static ChunkSection copy(ChunkSection source) {
        ChunkSection result = new ChunkSection(source.getYOffset());
        BlockState air = Blocks.AIR.getDefaultState();
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    BlockState state = source.getBlockState(x, y, z);
                    if (state != air) result.setBlockState(x, y, z, state, false);
                }
            }
        }
        return result;
    }
}
