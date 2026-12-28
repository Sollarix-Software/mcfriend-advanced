package net.donila.friend.task;

import net.donila.friend.diary.Where;
import net.donila.friend.move.Terrain;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Cramped {
    private Cramped() {}

    public static boolean narrow(World level, BlockPos feet) {
        return CaveRoom.narrow((dx, dy, dz) -> Terrain.passable(level, feet.add(dx, dy, dz)));
    }

    public static boolean underStalactite(World level, BlockPos feet) {
        // This release has no pointed dripstone.
        return false;
    }

    public static boolean underGround(World level, BlockPos feet) {
        return CaveRoom.underground(() -> level instanceof ServerWorld && Where.underGround((ServerWorld)level, feet));
    }
}
