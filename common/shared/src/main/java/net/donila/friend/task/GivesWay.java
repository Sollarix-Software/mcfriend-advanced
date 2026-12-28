package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class GivesWay extends MakeRoom {
    static final class Site {
        Vec3 point;
        BlockPos newName, cell, end;
        java.util.List<BlockPos> blocks;
        Player you;
    }

    static ServerLevel world(BoryaEntity who) { return (ServerLevel) ErrandWorld.level(who); }
    static Player nearby(BoryaEntity who) { return world(who).getNearestPlayer(who, 8.0); }

    static boolean onPrepHisHeight(BoryaEntity who, BlockPos block) {
        int higher = block.getY() - ErrandWorld.block(who).getY();
        return higher >= -DOWN && higher <= UP;
    }
}
