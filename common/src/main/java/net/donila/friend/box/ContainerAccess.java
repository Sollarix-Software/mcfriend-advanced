package net.donila.friend.box;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class ContainerAccess {
    private ContainerAccess() {}

    public static CompoundTag snapshot(BlockEntity entity, ServerLevel level) {
        return entity.saveWithoutMetadata(level.registryAccess());
    }

    static boolean ownedLoot(Block block) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("lootr");
    }
}
