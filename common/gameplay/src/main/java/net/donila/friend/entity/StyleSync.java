package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.platform.Platform;
import net.minecraft.server.MinecraftServer;

/** The server offers one profile import per player and companion, once the entity is loaded. */
final class StyleSync {
    private static final Map<UUID, CompanionStyle.State> SENT = new HashMap<>();
    private static final Map<UUID, UUID> APPLIED = new HashMap<>();
    private static UUID sharedId;

    private StyleSync() {}

    static void register() {
        Platform.get().events().serverTickEnd(server -> {
            if (!CompanionWorld.oncePerSecond(server) || CompanionWorld.players(server).isEmpty()) return;
            boolean personal = Companions.personal(server);
            BoryaEntity shared = personal ? null : shared(server);
            CompanionWorld.players(server).forEach(player ->
                CompanionStyle.send(player, personal ? Companions.ownedBy(player) : shared));
        });
        Platform.get().events().playerDisconnect((player, server) -> {
            SENT.remove(CompanionWorld.id(player));
            APPLIED.remove(CompanionWorld.id(player));
        });
        Platform.get().events().serverStopped(server -> {
            sharedId = null;
            SENT.clear();
            APPLIED.clear();
        });
    }

    static BoryaEntity shared(MinecraftServer server) {
        BoryaEntity borya = CompanionWorld.loaded(server, sharedId);
        if (borya == null) {
            borya = CompanionWorld.shared(server);
            sharedId = borya == null ? null : CompanionWorld.id(borya);
        }
        return borya;
    }

    static boolean update(MinecraftServer server, UUID player, boolean host, BoryaEntity borya, CompanionStyle.Update update) {
        if (borya == null || !canImport(server, player, host, borya)) return false;
        String cleaned = CompanionLooks.strip(update.name());
        if (!CompanionLooks.valid(cleaned, update.skin(), update.scarf())
                || update.ears() != -1 && !EarStyle.valid(update.ears())) return false;
        borya.setPersonalStyle(cleaned, update.skin(), update.scarf());
        if (update.ears() != -1) borya.earStyle(update.ears());
        APPLIED.put(player, CompanionWorld.id(borya));
        return true;
    }

    private static boolean canImport(MinecraftServer server, UUID player, boolean host, BoryaEntity borya) {
        if (CompanionWorld.id(borya).equals(APPLIED.get(player))) return false;
        // An automatic base or a LAN host does not confer ownership of a shared companion.
        return SharedAccess.manager(borya, player);
    }

    static CompanionStyle.State changes(MinecraftServer server, UUID player, BoryaEntity borya, boolean editable, boolean host) {
        if (borya == null) {
            SENT.remove(player);
            return null;
        }
        CompanionStyle.State state = new CompanionStyle.State(
            borya.hasCustomName() ? borya.getCustomName().getString() : "",
            borya.named(), borya.coat(), borya.baseSkin(), CompanionLooks.scarfIndex(borya.scarf()),
            editable && canImport(server, player, host, borya), borya.earStyle());
        return state.equals(SENT.put(player, state)) ? null : state;
    }
}
