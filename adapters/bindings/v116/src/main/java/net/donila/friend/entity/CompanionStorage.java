package net.donila.friend.entity;

import java.util.UUID;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;

public abstract class CompanionStorage extends PersistentState {
    private static final String NAME = "mcfriend_companions";
    final RoomClaims rooms = new RoomClaims();
    final SharedHousehold household = new SharedHousehold();
    final CompanionRegistry registry = new CompanionRegistry();

    static Companions of(MinecraftServer server) {
        return of(server.getOverworld());
    }

    static Companions of(ServerWorld level) {
        MinecraftServer server = level.getServer();
        return level.getPersistentStateManager().getOrCreate(() -> Companions.create(server), NAME);
    }

    void changed() { markDirty(); }

    public static boolean personal(ServerWorld level) {
        return of(level).registry.personal();
    }

    protected CompanionStorage() { super(NAME); }

    @Override
    public void fromTag(NbtCompound tag) {
        rooms.read(new net.donila.friend.platform.CompanionTag(tag));
        SharedAccess.read(household, new net.donila.friend.platform.CompanionTag(tag));
        NbtCompound owners = tag.getCompound("Owners");
        Map<UUID, UUID> entries = new HashMap<>();
        for (String key : owners.getKeys()) {
            if (owners.containsUuid(key)) entries.put(UUID.fromString(key), owners.getUuid(key));
        }
        UUID legacy = tag.containsUuid("LegacyEntity") ? tag.getUuid("LegacyEntity") : null;
        UUID owner = tag.containsUuid("LegacyOwner") ? tag.getUuid("LegacyOwner") : null;
        registry.restore(tag.contains("Personal") ? tag.getBoolean("Personal") : null, entries, legacy, owner);
    }

    @Override
    public NbtCompound writeNbt(NbtCompound tag) {
        rooms.write(new net.donila.friend.platform.CompanionTag(tag));
        SharedAccess.write(household, new net.donila.friend.platform.CompanionTag(tag));
        NbtCompound owners = new NbtCompound();
        registry.save((owner, entity) -> owners.putUuid(owner.toString(), entity));
        tag.put("Owners", owners);
        if (registry.legacyEntity() != null) tag.putUuid("LegacyEntity", registry.legacyEntity());
        if (registry.legacyOwner() != null) tag.putUuid("LegacyOwner", registry.legacyOwner());
        tag.putBoolean("Personal", registry.personal());
        return tag;
    }

    public static boolean connected(ServerPlayerEntity player) { return CompanionWorld.connected(player); }

    public static BoryaEntity ownedBy(ServerPlayerEntity player) {
        MinecraftServer server = player.getServerWorld().getServer();
        return CompanionWorld.loaded(server, of(server).registry.entity(player.getUuid()));
    }
}
