package net.donila.friend.box;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

abstract class StorageData extends SavedData {
    private static final Factory<HomeStorage> FACTORY = new Factory<>(HomeStorage::new, StorageData::read, null);
    static HomeStorage of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "mcfriend_storage");
    }

    private static HomeStorage read(CompoundTag tag, net.minecraft.core.HolderLookup.Provider lookups) {
        return HomeStorage.loadRules(tag);
    }

    @Override public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider lookups) {
        return saveRules(tag);
    }

    abstract CompoundTag saveRules(CompoundTag tag);

    public static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }
}
