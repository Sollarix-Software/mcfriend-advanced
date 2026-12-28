package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class GivesWay extends MakeRoom {
    static final class Site {
        Vec3d point;
        BlockPos newName, cell, end;
        java.util.List<BlockPos> blocks;
        PlayerEntity you;
    }

    static ServerWorld world(BoryaEntity who) { return (ServerWorld) ErrandWorld.level(who); }
    static PlayerEntity nearby(BoryaEntity who) { return world(who).getClosestPlayer(who, 8.0); }

    static boolean onPrepHisHeight(BoryaEntity who, BlockPos block) {
        int higher = block.getY() - ErrandWorld.block(who).getY();
        return higher >= -DOWN && higher <= UP;
    }
}
