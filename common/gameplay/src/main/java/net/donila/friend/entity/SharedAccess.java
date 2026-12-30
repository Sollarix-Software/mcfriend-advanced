package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.platform.CompanionTag;
import net.minecraft.server.MinecraftServer;

/** All decisions are checked against the live world record on the server thread. */
public final class SharedAccess {
    private SharedAccess() {}

    static void read(SharedHousehold access, CompanionTag tag) {
        if (!tag.contains("SharedHousehold")) return;
        CompanionTag saved = tag.child("SharedHousehold");
        access.initialize(saved.uuid("Manager"));
        for (CompanionTag member : saved.children("Trusted")) {
            access.trust(access.manager(), member.uuid("Player"), member.getString("Name"));
        }
    }

    static void write(SharedHousehold access, CompanionTag tag) {
        if (!access.initialized()) return;
        CompanionTag saved = new CompanionTag();
        if (access.manager() != null) saved.putUuid("Manager", access.manager());
        List<CompanionTag> members = new ArrayList<>();
        access.trusted().forEach((id, name) -> {
            CompanionTag member = new CompanionTag();
            member.putUuid("Player", id);
            member.putString("Name", name);
            members.add(member);
        });
        saved.putChildren("Trusted", members);
        tag.put("SharedHousehold", saved);
    }

    static void loaded(Companions data, BoryaEntity who) {
        HomeMemory.Home home = who.home().primaryHome();
        if (data.household.initialize(home == null ? null : home.whose())) data.changed();
        who.home().bindManager(data.household.manager());
    }

    private static Companions shared(BoryaEntity who) {
        if (who == null || who.ownerId().isPresent() || !who.serverSide()) return null;
        Companions data = Companions.of(CompanionWorld.server(who));
        return data.registry.personal() ? null : data;
    }

    public static UUID owner(BoryaEntity who) {
        Companions data = shared(who);
        return data != null ? data.household.manager() : who == null ? null : who.ownerId().orElse(null);
    }

    public static boolean manager(BoryaEntity who, UUID actor) {
        return actor != null && actor.equals(owner(who));
    }

    public static boolean orders(BoryaEntity who, UUID actor) {
        if (actor == null || who == null) return false;
        if (who.ownerId().isPresent()) return who.ownedById(actor);
        Companions data = shared(who);
        return data != null && data.household.orders(actor);
    }

    public static boolean skills(MinecraftServer server, UUID actor) {
        Companions data = Companions.of(server);
        return data.registry.personal() || data.household.manager(actor);
    }

    public static boolean unclaimed(BoryaEntity who) {
        Companions data = shared(who);
        return data != null && data.household.manager() == null;
    }

    public static boolean claim(BoryaEntity who, UUID actor) {
        if (manager(who, actor)) return true;
        Companions data = shared(who);
        if (data == null || !data.household.claim(actor)) return false;
        data.changed();
        return true;
    }

    public static Map<UUID, String> trusted(BoryaEntity who) {
        Companions data = shared(who);
        return data == null ? java.util.Collections.emptyMap() : data.household.trusted();
    }

    public static boolean pending(BoryaEntity who, UUID actor) {
        Companions data = shared(who);
        return data != null && data.household.pending(actor, who.behaviorTime());
    }

    public static boolean update(BoryaEntity who, UUID actor, String action, UUID target, String name) {
        Companions data = shared(who);
        if (data == null) return false;
        SharedHousehold access = data.household;
        boolean changed;
        switch (action) {
            case "invite": return access.offer(actor, target, who.behaviorTime());
            case "accept":
            case "decline":
                changed = access.answer(actor, who.behaviorTime(), "accept".equals(action));
                break;
            case "trust": changed = access.trust(actor, target, name); break;
            case "revoke": changed = access.revoke(actor, target); break;
            default: return false;
        }
        if (changed) {
            who.home().bindManager(access.manager());
            data.changed();
        }
        return changed;
    }

    public static boolean setManager(MinecraftServer server, UUID owner) {
        Companions data = Companions.of(server);
        if (data.registry.personal() || !data.household.replace(owner)) return false;
        data.changed();
        CompanionWorld.visitShared(server, who -> who.home().bindManager(owner));
        return true;
    }
}
