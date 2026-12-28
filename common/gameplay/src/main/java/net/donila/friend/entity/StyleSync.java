package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.platform.Platform;
import net.minecraft.server.MinecraftServer;

/** Authoritative edits and per-connection deltas. Only the packet codecs differ by loader API. */
final class StyleSync {
    private static final Map<UUID, CompanionStyle.State> SENT = new HashMap<>();

    private StyleSync() {}

    static void register() {
        Platform.get().events().serverTickEnd(server -> {
            if (CompanionWorld.oncePerSecond(server) && Companions.personal(server)) {
                CompanionWorld.players(server).forEach(CompanionStyle::send);
            }
        });
        Platform.get().events().playerDisconnect((player, server) -> SENT.remove(CompanionWorld.id(player)));
        Platform.get().events().serverStopped(server -> SENT.clear());
    }

    static boolean update(MinecraftServer server, UUID owner, BoryaEntity borya, String name, int skin) {
        if (!Companions.personal(server) || borya == null || !borya.ownedById(owner)) return false;
        String cleaned = CompanionLooks.strip(name);
        if (!CompanionLooks.valid(cleaned, skin)) return false;
        borya.setPersonalStyle(cleaned, skin);
        return true;
    }

    static CompanionStyle.State changes(UUID owner, BoryaEntity borya) {
        if (borya == null || !borya.ownedById(owner)) return null;
        CompanionStyle.State state = new CompanionStyle.State(
            borya.hasCustomName() ? borya.getCustomName().getString() : "",
            borya.named(), borya.coat(), borya.baseSkin());
        return state.equals(SENT.put(owner, state)) ? null : state;
    }

    static boolean editable(boolean connected, boolean alive, boolean spectator) {
        return connected && alive && !spectator;
    }

    static void send(MinecraftServer server, UUID owner, java.util.function.BooleanSupplier supported,
                     java.util.function.Supplier<BoryaEntity> companion,
                     java.util.function.Consumer<CompanionStyle.State> transmit) {
        if (!Companions.personal(server) || !supported.getAsBoolean()) return;
        CompanionStyle.State change = changes(owner, companion.get());
        if (change != null) transmit.accept(change);
    }
}
