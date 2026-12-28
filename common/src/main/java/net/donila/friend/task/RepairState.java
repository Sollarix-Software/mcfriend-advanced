package net.donila.friend.task;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

final class RepairState {
    private RepairState() {}

    static BlockState read(ServerLevel world, CompoundTag state) {
        return NbtUtils.readBlockState(world.registryAccess().lookupOrThrow(Registries.BLOCK), state);
    }
}
