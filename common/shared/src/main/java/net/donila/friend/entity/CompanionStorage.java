package net.donila.friend.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.donila.friend.platform.SavedRecord;

public abstract class CompanionStorage extends SavedRecord {
    private static final String NAME = "mcfriend_companions";
    final RoomClaims rooms = new RoomClaims();
    final SharedHousehold household = new SharedHousehold();
    final CompanionRegistry registry = new CompanionRegistry();

    static Companions of(MinecraftServer server) {
        return of(server.overworld());
    }

    static Companions of(ServerLevel level) {
        MinecraftServer server = level.getServer();
        return fetch(level, NAME, () -> Companions.create(server), CompanionStorage::load, false);
    }

    void changed() { setDirty(); }

    public static boolean personal(ServerLevel level) {
        return of(level).registry.personal();
    }

    private static Companions load(CompoundTag tag) {
        Companions data = new Companions();
        data.read(tag);
        return data;
    }

    final void read(CompoundTag tag) {
        rooms.read(new net.donila.friend.platform.CompanionTag(tag));
        SharedAccess.read(household, new net.donila.friend.platform.CompanionTag(tag));
        CompanionTags.read(registry, tag);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        rooms.write(new net.donila.friend.platform.CompanionTag(tag));
        SharedAccess.write(household, new net.donila.friend.platform.CompanionTag(tag));
        return CompanionTags.save(registry, tag);
    }

    public static boolean connected(ServerPlayer player) { return CompanionWorld.connected(player); }

    public static BoryaEntity ownedBy(ServerPlayer player) {
        MinecraftServer server = player.serverLevel().getServer();
        return CompanionWorld.loaded(server, of(server).registry.entity(player.getUUID()));
    }
}
