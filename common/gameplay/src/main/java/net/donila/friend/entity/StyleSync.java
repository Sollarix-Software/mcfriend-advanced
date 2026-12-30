package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.platform.Platform;

/** Authoritative edits and per-connection deltas. Only the packet codecs differ by loader API. */
final class StyleSync {
    private static final Map<UUID, CompanionStyle.State> SENT = new HashMap<>();

    private StyleSync() {}

    static void register() {
        Platform.get().events().serverTickEnd(server -> {
            if (!CompanionWorld.oncePerSecond(server)) return;
            if (Companions.personal(server)) {
                CompanionWorld.players(server).forEach(CompanionStyle::send);
            } else if (!CompanionWorld.players(server).isEmpty()) {
                // One visit per world. Guests need the public model for the wheel, never edit rights.
                CompanionWorld.visitShared(server, who -> CompanionWorld.players(server)
                    .forEach(player -> CompanionStyle.send(player, who)));
            }
        });
        Platform.get().events().playerDisconnect((player, server) -> SENT.remove(CompanionWorld.id(player)));
        Platform.get().events().serverStopped(server -> SENT.clear());
    }

    static boolean update(UUID owner, BoryaEntity borya, String name, int skin, int options) {
        if (borya == null || !SharedAccess.manager(borya, owner)) return false;
        if (options != -1 && !EarStyle.validOptions(options, BoryaEntity.SCARVES.length)) return false;
        String cleaned = CompanionLooks.strip(name);
        if (!CompanionLooks.valid(cleaned, skin)) return false;
        borya.setPersonalStyle(cleaned, skin);
        if (options != -1) {
            borya.earStyle(EarStyle.ears(options));
            borya.scarfIndex(EarStyle.scarf(options));
        }
        return true;
    }

    static CompanionStyle.State changes(UUID owner, BoryaEntity borya) {
        if (borya == null || (!borya.sharedCompanion() && !borya.ownedById(owner))) return null;
        int options = EarStyle.options(borya.earStyle(), borya.scarfIndex());
        if (!SharedAccess.manager(borya, owner)) options |= EarStyle.READ_ONLY;
        CompanionStyle.State state = new CompanionStyle.State(
            borya.hasCustomName() ? borya.getCustomName().getString() : "",
            borya.named() || borya.sharedCompanion(), borya.coat(), borya.baseSkin(), options);
        return state.equals(SENT.put(owner, state)) ? null : state;
    }

    static boolean editable(boolean connected, boolean alive, boolean spectator) {
        return connected && alive && !spectator;
    }

    static void send(UUID owner, boolean supported, BoryaEntity companion,
                     java.util.function.Consumer<CompanionStyle.State> transmit) {
        if (!supported) return;
        CompanionStyle.State change = changes(owner, companion);
        if (change != null) transmit.accept(change);
    }
}
