package net.donila.friend.platform;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

/** Minecraft 26 removed the owner key. Track live owners per world, separate from saved wake positions. */
public final class FabricPortTickets {
    private static final int FLAGS = TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION
        | TicketType.FLAG_KEEP_DIMENSION_ACTIVE;
    public static final TicketType HELD = new TicketType(0, FLAGS);
    public static final TicketType WAKE = new TicketType(1200, FLAGS);
    private record Region(ChunkPos chunk, int radius) {}
    private final Map<Region, Set<UUID>> owners = new HashMap<>();

    public static void initialize() {
        Registry.register(BuiltInRegistries.TICKET_TYPE, Identifier.fromNamespaceAndPath("mcfriend", "borya"), HELD);
        Registry.register(BuiltInRegistries.TICKET_TYPE, Identifier.fromNamespaceAndPath("mcfriend", "borya_wake"), WAKE);
    }

    /** Only the first owner needs an engine ticket. */
    public boolean acquire(ChunkPos chunk, int radius, UUID owner) {
        var set = owners.computeIfAbsent(new Region(chunk, radius), key -> new HashSet<>());
        return set.add(owner) && set.size() == 1;
    }

    /** Only the last owner may remove an engine ticket. */
    public boolean release(ChunkPos chunk, int radius, UUID owner) {
        var key = new Region(chunk, radius);
        var set = owners.get(key);
        if (set == null || !set.remove(owner) || !set.isEmpty()) return false;
        owners.remove(key);
        return true;
    }
}
