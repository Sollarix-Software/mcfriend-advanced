package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

final class TowardTheChest extends ChestRoute {
    TowardTheChest(double far) { super(far); }

    void began2(BoryaEntity who, BlockPos chest, long now) {
        select(who, chest);
        begin(who, now);
    }

    Result tick(BoryaEntity who, ServerLevel world, long now) {
        return unload(who, new HouseholdAccess.Area(world), now);
    }

    boolean alongWillReach(BoryaEntity who, BlockPos pos, double nearest) {
        whereTo = pos;
        return approach(who, nearest);
    }

    void closes2(ServerLevel world) { close(new HouseholdAccess.Area(world)); }
}
