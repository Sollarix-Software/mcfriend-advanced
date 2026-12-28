package net.donila.friend.task;

import net.donila.friend.diary.Where;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class Cramped {
    private Cramped() {}

    public static boolean narrow(Level level, BlockPos feet) {
        return CaveRoom.narrow((dx, dy, dz) -> Terrain.passable(level, feet.offset(dx, dy, dz)));
    }

    public static boolean underStalactite(Level level, BlockPos feet) {
        return CaveRoom.underPoint(height -> {
            BlockState block = level.getBlockState(feet.above(height));
            if (block.isAir()) return null;
            return block.is(Blocks.POINTED_DRIPSTONE) && block.getValue(PointedDripstoneBlock.TIP_DIRECTION) == Direction.DOWN;
        });
    }

    public static boolean underGround(Level level, BlockPos feet) {
        return CaveRoom.underground(() -> level instanceof ServerLevel && Where.underGround((ServerLevel)level, feet));
    }
}
