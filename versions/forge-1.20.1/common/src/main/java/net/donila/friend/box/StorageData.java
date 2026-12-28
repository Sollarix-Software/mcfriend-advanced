package net.donila.friend.box;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

abstract class StorageData extends SavedData {
    static HomeStorage of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(HomeStorage::loadRules, HomeStorage::new, "mcfriend_storage");
    }

    @Override public CompoundTag save(CompoundTag tag) {
        return saveRules(tag);
    }

    abstract CompoundTag saveRules(CompoundTag tag);

    public static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameTags(a, b);
    }
}
