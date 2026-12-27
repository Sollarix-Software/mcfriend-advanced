package net.donila.friend.platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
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

    /** Read only the old level's unnamespaced save. Never move or overwrite its file. */
    public static CompoundTag readLegacy(Path directory, String key) {
        if (!key.matches("mcfriend_[a-z0-9_-]+|mcfriend_места")) return null;
        Path file = directory.resolve(key + ".dat");
        if (Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) return null;
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Expected a regular McFriend save " + file);
        }
        try {
            CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.create(64L << 20));
            return root.getCompound("data").orElseThrow(() ->
                    new IllegalStateException("Missing data in McFriend save " + file));
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot read McFriend save " + file, failure);
        }
    }

    public record Storage(ServerLevel level) {
        public <T extends FabricPortSavedData> T computeIfAbsent(Factory<T> factory, String key) {
            T existing = get(factory, key);
            return existing != null ? existing
                    : level.getDataStorage().computeIfAbsent(factory.type(key, level.registryAccess()));
        }

        public <T extends FabricPortSavedData> T get(Factory<T> factory, String key) {
            var type = factory.type(key, level.registryAccess());
            T current = level.getDataStorage().get(type);
            if (current != null) return current;

            Path root = level.getServer().getWorldPath(LevelResource.ROOT);
            Path folder = DimensionType.getStorageFolder(level.dimension(), root);
            Path target = type.id().withSuffix(".dat").resolveAgainst(folder.resolve("data"));
            if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException("Cannot load existing McFriend data " + target);
            }
            Path legacy = level.dimension() == Level.OVERWORLD ? root
                    : level.dimension() == Level.NETHER ? root.resolve("DIM-1")
                    : level.dimension() == Level.END ? root.resolve("DIM1") : folder;
            CompoundTag old = readLegacy(legacy.resolve("data"), key);
            if (old == null) return null;
            T imported = factory.read().apply(old, level.registryAccess());
            level.getDataStorage().set(type, imported);
            return imported;
        }

        public <T extends FabricPortSavedData> void set(Factory<T> factory, String key, T value) {
            level.getDataStorage().set(factory.type(key, level.registryAccess()), value);
        }
    }
}
