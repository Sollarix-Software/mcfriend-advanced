package net.donila.friend.platform;

import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Bridges the two vanilla storage signatures without changing the saved file name or tag. */
public abstract class SavedRecord extends SavedData {
    public abstract CompoundTag save(CompoundTag tag);

    public static <T extends SavedRecord> T fetch(ServerLevel level, String key, Supplier<T> create,
            Function<CompoundTag, T> read, boolean mapFixer) {
        return level.getDataStorage().computeIfAbsent(read, create, key);
    }
}
