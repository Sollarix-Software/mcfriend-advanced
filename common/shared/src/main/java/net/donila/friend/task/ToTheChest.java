package net.donila.friend.task;

import java.util.function.Consumer;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;

final class ToTheChest extends ChestTransfer {
    void began2(BoryaEntity who, BlockPos chest) {
        select(who, chest);
        begin(who);
    }

    Result tick(ServerLevel world, BoryaEntity who, Consumer<Container> task) {
        return transfer(new HouseholdAccess.Area(world), who, contents -> task.accept(contents.box));
    }

    void closes2(ServerLevel world) { close(new HouseholdAccess.Area(world)); }
}
