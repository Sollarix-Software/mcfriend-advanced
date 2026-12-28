package net.donila.friend.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

public abstract class CompanionStorage extends SavedData {
    private static final String NAME = "mcfriend_companions";
    final CompanionRegistry registry = new CompanionRegistry();

    static Companions of(MinecraftServer server) {
        return of(server.overworld());
    }

    static Companions of(ServerLevel level) {
        MinecraftServer server = level.getServer();
        return level.getDataStorage().computeIfAbsent(new Factory<>(() -> Companions.create(server), CompanionStorage::load, null), NAME);
    }

    void changed() { setDirty(); }

    public static boolean personal(ServerLevel level) {
        return of(level).registry.personal();
    }

    private static Companions load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        Companions data = new Companions();
        data.read(tag);
        return data;
    }

    final void read(CompoundTag tag) {
        CompanionTags.read(registry, tag);
    }

    @Override
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        return CompanionTags.save(registry, tag);
    }

    public static boolean connected(ServerPlayer player) { return CompanionWorld.connected(player); }

    public static BoryaEntity ownedBy(ServerPlayer player) {
        MinecraftServer server = player.serverLevel().getServer();
        return CompanionWorld.loaded(server, of(server).registry.entity(player.getUUID()));
    }
}
