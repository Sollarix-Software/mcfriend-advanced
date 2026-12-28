package net.donila.friend.task;

import java.util.function.Consumer;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.inventory.Inventory;

final class ToTheChest extends ChestTransfer {
    void began2(BoryaEntity who, BlockPos chest) {
        select(who, chest);
        begin(who);
    }

    Result tick(ServerWorld world, BoryaEntity who, Consumer<Inventory> task) {
        return transfer(new HouseholdAccess.Area(world), who, contents -> task.accept(contents.box));
    }

    void closes2(ServerWorld world) { close(new HouseholdAccess.Area(world)); }
}
