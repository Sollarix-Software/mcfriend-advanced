package net.donila.friend.platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

public final class FurnaceData {
    private FurnaceData() {}

    public static int burnTime(ServerLevel world, AbstractFurnaceBlockEntity furnace) {
        return furnace.saveWithoutMetadata(world.registryAccess()).getIntOr("lit_time_remaining", 0);
    }
}
