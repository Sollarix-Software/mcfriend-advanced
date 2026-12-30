package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/** Persistent identity is independent of chunk loading, online players and dimension changes. */
public final class CompanionRegistry {
    private final Map<UUID, UUID> byOwner = new HashMap<>();
    private boolean personal;
    int story;
    private UUID legacyEntity;
    private UUID legacyOwner;

    public UUID legacyEntity() { return legacyEntity; }
    public UUID legacyOwner() { return legacyOwner; }

    public boolean observeLegacy(UUID id) {
        if (!personal || legacyEntity != null || !byOwner.isEmpty() || id == null) return false;
        legacyEntity = id;
        return true;
    }

    public boolean assignLegacy(UUID owner) {
        if (legacyOwner != null || !register(owner, legacyEntity)) return false;
        legacyOwner = owner;
        return true;
    }

    public UUID ownerOf(UUID id) {
        for (Map.Entry<UUID, UUID> entry : byOwner.entrySet()) {
            if (entry.getValue().equals(id)) return entry.getKey();
        }
        return null;
    }

    public boolean pendingLegacy() { return legacyEntity != null && legacyOwner == null; }
    public boolean registered(UUID id) { return byOwner.containsValue(id); }

    public void create(CompanionMode.Choice choice, boolean dedicated, boolean configured) {
        personal = (choice == CompanionMode.Choice.SHARED || choice == CompanionMode.Choice.PERSONAL)
                && (dedicated ? configured : choice == CompanionMode.Choice.PERSONAL);
    }

    public void restore(boolean personal) {
        byOwner.clear();
        legacyEntity = legacyOwner = null;
        this.personal = personal;
    }

    /** Early personal saves may have UUIDs but no explicit mode. */
    public void restore(Boolean mode, Map<UUID, UUID> owners, UUID candidate, UUID assigned) {
        restore(mode != null ? mode : !owners.isEmpty() || assigned != null);
        if (!personal) return;
        legacyEntity = candidate;
        legacyOwner = assigned;
        if (candidate != null && assigned != null) register(assigned, candidate);
        owners.forEach(this::register);
    }

    public boolean maySpawn(UUID owner, java.util.function.BooleanSupplier unidentified) {
        return personal && owner != null && !byOwner.containsKey(owner)
            && (legacyOwner != null || (!pendingLegacy() && !unidentified.getAsBoolean()));
    }

    public boolean personal() { return personal; }
    public UUID entity(UUID owner) { return byOwner.get(owner); }

    public boolean register(UUID owner, UUID entity) {
        if (!personal || owner == null || entity == null) return false;
        UUID known = byOwner.get(owner);
        if (known != null) return known.equals(entity);
        if (byOwner.containsValue(entity)) return false;
        byOwner.put(owner, entity);
        return true;
    }

    public void save(BiConsumer<UUID, UUID> writer) { byOwner.forEach(writer); }
}
