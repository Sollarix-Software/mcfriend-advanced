package net.donila.friend.box;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.donila.friend.platform.SavedRecord;

abstract class StorageData extends SavedRecord {
    static HomeStorage of(ServerLevel level) {
        return fetch(level, "mcfriend_storage", HomeStorage::new, HomeStorage::loadRules, false);
    }

    @Override public CompoundTag save(CompoundTag tag) {
        return saveRules(tag);
    }

    abstract CompoundTag saveRules(CompoundTag tag);

    public static boolean same(ItemStack a, ItemStack b) {
        return net.donila.friend.platform.GameCompat.same(a, b);
    }
}
