package net.donila.friend.box;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class ContainerAccess {
    private ContainerAccess() {}

    public static CompoundTag snapshot(BlockEntity entity, ServerLevel level) {
        return entity.saveWithoutMetadata(level.registryAccess());
    }
}
