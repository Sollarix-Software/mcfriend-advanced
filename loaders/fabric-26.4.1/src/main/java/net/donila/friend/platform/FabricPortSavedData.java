package net.donila.friend.platform;

import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Bridge the shared NBT readers and writers to the level-specific 26.4 codec. */
public abstract class FabricPortSavedData extends SavedData {
    public abstract CompoundTag save(CompoundTag tag, HolderLookup.Provider registries);

    public record Factory<T extends FabricPortSavedData>(
            Supplier<T> create, BiFunction<CompoundTag, HolderLookup.Provider, T> read,
            DataFixTypes fixer) {
        public SavedDataType<T> type(String key, HolderLookup.Provider registries) {
            String path = key.equals("mcfriend_места") ? "places" : key;
            // Command storage is an opaque NBT payload. A null fixer fails on the first read.
            return new SavedDataType<>(Identifier.fromNamespaceAndPath("mcfriend", path), create,
                    CompoundTag.CODEC.xmap(tag -> read.apply(tag, registries),
                            value -> value.save(new CompoundTag(), registries)),
                    fixer == null ? DataFixTypes.SAVED_DATA_COMMAND_STORAGE : fixer);
        }
    }

    public record Storage(ServerLevel level) {
        public <T extends FabricPortSavedData> T computeIfAbsent(Factory<T> factory, String key) {
            return level.getDataStorage().computeIfAbsent(factory.type(key, level.registryAccess()));
        }

        public <T extends FabricPortSavedData> T get(Factory<T> factory, String key) {
            return level.getDataStorage().get(factory.type(key, level.registryAccess()));
        }

        public <T extends FabricPortSavedData> void set(Factory<T> factory, String key, T value) {
            level.getDataStorage().set(factory.type(key, level.registryAccess()), value);
        }
    }
}
