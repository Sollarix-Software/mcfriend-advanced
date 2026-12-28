package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.mind.Settings;
import net.donila.friend.platform.CompanionTag;

/** The live ticket is short lived. Its wake-up position survives chunk unloads. */
final class ChunkRetention {
    private final Map<UUID, Long> where = new HashMap<>();

    boolean hasSavedCompanion() { return !where.isEmpty(); }

    boolean unregistered(CompanionRegistry registry) {
        for (UUID id : where.keySet()) if (!registry.registered(id)) return true;
        return false;
    }

    interface Wake {
        void at(UUID id, long packed, int radius);
    }

    void wake(Wake wake) {
        int radius = Settings.get().ownLoading();
        where.forEach((id, packed) -> wake.at(id, packed, radius));
    }

    static boolean unchanged(Object here, int radius, Object previous, int oldRadius) {
        return here.equals(previous) && radius == oldRadius;
    }

    static void hold(BoryaEntity who, OwnLoading.Claim claim) {
        int radius = Settings.get().ownLoading();
        if (unchanged(claim.here, radius, who.ticketWhere, who.ticketRadius)) return;
        // Acquire first so that crossing a boundary never drops the last ticket.
        claim.acquire(who, radius);
        if (who.ticketWhere != null) OwnLoading.drop(who);
        who.ticketWhere = claim.here;
        who.ticketRadius = radius;
        OwnLoading data = OwnLoading.current(who);
        data.positions.where.put(CompanionWorld.id(who), claim.packed());
        data.changed();
    }

    static void release(BoryaEntity who, boolean temporary) {
        if (who.ticketWhere != null) {
            OwnLoading.drop(who);
            who.ticketWhere = null;
        }
        if (temporary) return;
        OwnLoading data = OwnLoading.current(who);
        if (data.positions.where.remove(CompanionWorld.id(who)) != null) data.changed();
    }

    void write(CompanionTag tag) {
        CompanionTag all = new CompanionTag();
        where.forEach((id, position) -> all.putLong(id.toString(), position));
        tag.put("borya", all);
    }

    void read(CompanionTag tag) {
        CompanionTag all = tag.child("borya");
        where.clear();
        for (String key : all.keys()) {
            try {
                where.put(UUID.fromString(key), all.getLong(key));
            } catch (IllegalArgumentException ignored) {
                // A malformed entry must not prevent other companions waking up.
            }
        }
    }
}
