package net.donila.friend.move;

import java.util.List;
import net.donila.friend.move.Hazard;
import net.minecraft.util.math.BlockPos;

public final class Construction extends BlockClearance<BlockPos> implements Hazard {
    public Construction(List<BlockPos> blocks) {
        super(blocks);
    }

    @Override int x(BlockPos block) { return block.getX(); }
    @Override int y(BlockPos block) { return block.getY(); }
    @Override int z(BlockPos block) { return block.getZ(); }
}
