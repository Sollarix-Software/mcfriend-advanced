package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.platform.Platform;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/** Identifies companions even when their entities are unloaded or being carried. */
public final class Companions extends SavedData {
    private static final Factory<Companions> FACTORY = new Factory<>(Companions::new, Companions::load, null);
    private final Map<UUID, UUID> entities = new HashMap<>();
    private UUID legacyEntity;
    private UUID legacyOwner;

    private static Companions of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "mcfriend_companions");
    }

    private static Companions load(CompoundTag tag, HolderLookup.Provider registries) {
        Companions data = new Companions();
        CompoundTag owners = tag.getCompound("Owners");
        for (String key : owners.getAllKeys()) {
            if (owners.hasUUID(key)) data.entities.put(UUID.fromString(key), owners.getUUID(key));
        }
        if (tag.hasUUID("LegacyEntity")) data.legacyEntity = tag.getUUID("LegacyEntity");
        if (tag.hasUUID("LegacyOwner")) data.legacyOwner = tag.getUUID("LegacyOwner");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag owners = new CompoundTag();
        entities.forEach((owner, entity) -> owners.putUUID(owner.toString(), entity));
        tag.put("Owners", owners);
        if (legacyEntity != null) tag.putUUID("LegacyEntity", legacyEntity);
        if (legacyOwner != null) tag.putUUID("LegacyOwner", legacyOwner);
        return tag;
    }

    public static void register() {
        Platform.get().events().entityLoad((entity, level) -> {
            if (!(entity instanceof BoryaEntity borya)) return;
            Companions data = of(level.getServer());
            if (borya.ownerId().isPresent()) {
                UUID owner = borya.ownerId().orElseThrow();
                UUID registered = data.entities.putIfAbsent(owner, borya.getUUID());
                if (registered == null) data.setDirty();
                else if (!registered.equals(borya.getUUID())) {
                    borya.discard();
                    return;
                }
            } else {
                data.identifyLegacy(borya, level.getServer());
            }
        });
    }

    private void identifyLegacy(BoryaEntity borya, MinecraftServer server) {
        UUID id = borya.getUUID();
        if (entities.containsValue(id)) {
            entities.forEach((owner, entity) -> {
                if (entity.equals(id)) borya.setOwnerId(owner);
            });
            return;
        }
        if (legacyOwner != null || legacyEntity != null && !legacyEntity.equals(id)
                || legacyEntity == null && !entities.isEmpty()) return;
        legacyEntity = id;
        setDirty();
        UUID confirmed = borya.home().home() == null ? null : borya.home().home().whose();
        if (confirmed == null && server.getSingleplayerProfile() != null) {
            confirmed = server.getSingleplayerProfile().getId();
        }
        if (confirmed != null && assignLegacy(server, confirmed)) borya.setOwnerId(confirmed);
    }

    public static boolean assignLegacy(MinecraftServer server, UUID owner) {
        Companions data = of(server);
        if (data.legacyOwner != null) return false;
        UUID entityId = data.legacyEntity;
        if (entityId != null && data.entities.containsKey(owner)) return false;
        if (entityId == null && data.hasUnidentifiedEntity(server)) return false;
        if (entityId != null) {
            data.entities.put(owner, entityId);
            BoryaEntity borya = loaded(server, entityId);
            if (borya != null) borya.setOwnerId(owner);
        }
        data.legacyOwner = owner;
        data.setDirty();
        return true;
    }

    public static boolean connected(ServerPlayer player) {
        return player != null && player.serverLevel().getServer().getPlayerList().getPlayer(player.getUUID()) == player;
    }

    public static UUID legacyOwner(MinecraftServer server) {
        return of(server).legacyOwner;
    }

    static boolean shouldSpawn(ServerPlayer player, MinecraftServer server) {
        Companions data = of(server);
        if (data.entities.containsKey(player.getUUID())) return false;
        if (data.legacyOwner == null) {
            // The old save contains no owner for an unloaded entity. Wait for OwnLoading to load it.
            if (data.legacyEntity != null || data.hasUnidentifiedEntity(server)) return false;
        }
        return true;
    }

    private boolean hasUnidentifiedEntity(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            if (OwnLoading.of(level).hasUnregisteredCompanion(entities.values())) return true;
        }
        return false;
    }

    public static BoryaEntity ownedBy(ServerPlayer player) {
        return loaded(player.serverLevel().getServer(), of(player.serverLevel().getServer()).entities.get(player.getUUID()));
    }

    private static BoryaEntity loaded(MinecraftServer server, UUID id) {
        if (id == null) return null;
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof BoryaEntity borya && !borya.isRemoved()) return borya;
        }
        return null;
    }
}
