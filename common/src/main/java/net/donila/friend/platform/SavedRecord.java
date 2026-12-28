package net.donila.friend.platform;

import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

/** Bridges the two vanilla storage signatures without changing the saved file name or tag. */
public abstract class SavedRecord extends SavedData {
    public abstract CompoundTag save(CompoundTag tag);

    public static <T extends SavedRecord> T fetch(ServerLevel level, String key, Supplier<T> create,
            Function<CompoundTag, T> read, boolean mapFixer) {
        Factory<T> factory = new Factory<>(create, (tag, lookup) -> read.apply(tag),
            mapFixer ? DataFixTypes.SAVED_DATA_MAP_DATA : null);
        return level.getDataStorage().computeIfAbsent(factory, key);
    }

    @Override public final CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        return save(tag);
    }
}
