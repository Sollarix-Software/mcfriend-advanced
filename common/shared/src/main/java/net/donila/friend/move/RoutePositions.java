package net.donila.friend.move;

import net.minecraft.core.BlockPos;

public interface RoutePositions extends Waypoints<BlockPos> {
    @Override default BlockPos origin(Move move) { return move.from(); }
    @Override default BlockPos destination(Move move) { return move.to(); }
}
