package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.world.ServerWorld;

final class TowardTheChest extends ChestRoute {
    TowardTheChest(double far) { super(far); }

    void began2(BoryaEntity who, BlockPos chest, long now) {
        select(who, chest);
        begin(who, now);
    }

    Result tick(BoryaEntity who, ServerWorld world, long now) {
        return unload(who, new HouseholdAccess.Area(world), now);
    }

    boolean alongWillReach(BoryaEntity who, BlockPos pos, double nearest) {
        whereTo = pos;
        return approach(who, nearest);
    }

    void closes2(ServerWorld world) { close(new HouseholdAccess.Area(world)); }
}
