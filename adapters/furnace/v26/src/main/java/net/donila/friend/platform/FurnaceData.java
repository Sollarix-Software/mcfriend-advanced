package net.donila.friend.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

public final class FurnaceData {
    private FurnaceData() {}

    public static int burnTime(ServerLevel world, AbstractFurnaceBlockEntity furnace) {
        return burnTime(furnace.saveWithoutMetadata(world.registryAccess()));
    }

    static int burnTime(CompoundTag data) {
        return data.getIntOr("lit_time_remaining", 0);
    }
}
