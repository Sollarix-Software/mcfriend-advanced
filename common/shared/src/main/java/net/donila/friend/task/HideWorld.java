package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.Weather2Module;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

abstract class HideWorld implements Task {
    static boolean storm(BoryaEntity who) { return Weather2Module.sheltering(who); }
    static boolean rain(BoryaEntity who, Player you, int dx, int dz) {
        return ErrandWorld.level(who).isRainingAt(ErrandWorld.block(you).offset(dx, 1, dz));
    }

    static boolean steppedTo2(BoryaEntity who, BlockPos where) {
        return who.blockPosition().equals(where);
    }

    static boolean dry(BoryaEntity who) {
        return who.level() instanceof ServerLevel world3 && Shelter.dry(world3, who.blockPosition());
    }
}
