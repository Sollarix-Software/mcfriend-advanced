package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.platform.CompanionTag;
import net.minecraft.server.MinecraftServer;

/** Index the assigned bed and both boxes even when the companion's chunk is unloaded. */
public final class RoomClaims {
    private final Map<UUID, Entry> assignments = new HashMap<>();
    private final Map<String, Map<Long, UUID>> byPosition = new HashMap<>();

    private void index() {
        byPosition.clear();
        assignments.forEach((id, room) -> {
            Map<Long, UUID> claims = byPosition.computeIfAbsent(room.world, key -> new HashMap<>());
            claims.put(room.bed, id);
            if (room.personal != PersonalRoom.NONE) claims.put(room.personal, id);
            if (room.supplies != PersonalRoom.NONE) claims.put(room.supplies, id);
        });
    }

    private static final class Entry {
        final String world;
        final long bed, personal, supplies;

        Entry(String world, long bed, long personal, long supplies) {
            this.world = world;
            this.bed = bed;
            this.personal = personal;
            this.supplies = supplies;
        }
    }

    boolean occupied(UUID self, String world, Set<Long> cells) {
        Map<Long, UUID> claims = byPosition.get(world);
        if (claims == null) return false;
        for (long cell : cells) {
            UUID id = claims.get(cell);
            if (id != null && !id.equals(self)) return true;
        }
        return false;
    }

    static boolean taken(BoryaEntity who, Set<Long> floor) {
        return Companions.of(CompanionWorld.server(who)).rooms.occupied(CompanionWorld.id(who), SocialWorld.dimension(who), floor);
    }

    public static boolean reservedBed(BoryaEntity who, long head) {
        return who.serverSide() && taken(who, java.util.Collections.singleton(head));
    }

    public static boolean dedicated(MinecraftServer server, String dimension, long first, long second) {
        Map<Long, UUID> claims = Companions.of(server).rooms.byPosition.get(dimension);
        return claims != null && (claims.containsKey(first) || claims.containsKey(second));
    }

    public static void takenFromBox(MinecraftServer server, String dimension, long pos, int slot, UUID actor) {
        RoomClaims rooms = Companions.of(server).rooms;
        Map<Long, UUID> claims = rooms.byPosition.get(dimension);
        if (claims == null) return;
        UUID id = claims.get(pos);
        if (id == null || rooms.assignments.get(id).personal != pos) return;
        BoryaEntity who = CompanionWorld.loaded(server, id);
        if (who != null && who.life.room.take(pos, slot) && !SharedAccess.manager(who, actor)) {
            LivingSocial.record(who, actor, "loss", "");
            who.earReaction(EarStyle.SAD, 60);
        }
    }

    static void update(BoryaEntity who, String dimension, long bed, long personal, long supplies) {
        Companions data = Companions.of(CompanionWorld.server(who));
        UUID id = CompanionWorld.id(who);
        if (bed == PersonalRoom.NONE) data.rooms.assignments.remove(id);
        else data.rooms.assignments.put(id, new Entry(dimension, bed, personal, supplies));
        data.rooms.index();
        data.changed();
    }

    void read(CompanionTag tag) {
        assignments.clear();
        for (CompanionTag row : tag.children("Rooms")) {
            UUID id = row.uuid("Companion");
            if (id != null && row.contains("Bed")) assignments.put(id, new Entry(row.getString("Dimension"),
                row.getLong("Bed"), row.getLong("Personal"), row.getLong("Supplies")));
        }
        index();
    }

    void write(CompanionTag tag) {
        if (assignments.isEmpty()) return;
        List<CompanionTag> rows = new ArrayList<>();
        assignments.forEach((id, r) -> {
            CompanionTag row = new CompanionTag();
            row.putUuid("Companion", id);
            row.putString("Dimension", r.world);
            row.putLong("Bed", r.bed);
            row.putLong("Personal", r.personal);
            row.putLong("Supplies", r.supplies);
            rows.add(row);
        });
        tag.putChildren("Rooms", rows);
    }
}
