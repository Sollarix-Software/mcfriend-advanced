package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

abstract class HideWorld implements Task {
    static boolean storm(BoryaEntity who) { return false; }
    static boolean rain(BoryaEntity who, PlayerEntity you, int dx, int dz) {
        return ErrandWorld.level(who).hasRain(ErrandWorld.block(you).add(dx, 1, dz));
    }

    static boolean steppedTo2(BoryaEntity who, BlockPos where) {
        return who.getBlockPos().equals(where);
    }

    static boolean dry(BoryaEntity who) {
        ServerWorld world3;
        World world = who.getEntityWorld();
        return world instanceof ServerWorld && Shelter.dry(world3 = (ServerWorld)world, who.getBlockPos());
    }
}
