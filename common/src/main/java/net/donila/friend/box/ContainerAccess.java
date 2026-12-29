package net.donila.friend.box;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

public final class ContainerAccess {
    private ContainerAccess() {}

    static int stackLimit(Container box, ItemStack stack) {
        return box.getMaxStackSize(stack);
    }

    public static CompoundTag snapshot(BlockEntity entity, ServerLevel level) {
        return entity.saveWithoutMetadata(level.registryAccess());
    }
}
