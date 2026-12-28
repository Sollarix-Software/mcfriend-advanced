package net.donila.friend.entity;
import net.donila.friend.shim.RemovalReason;
import net.donila.friend.platform.Platform;

import java.util.Comparator;
import net.donila.friend.platform.CompanionTag;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.PersistentState;

public final class OwnLoading
extends PersistentState {
    public OwnLoading() { super(NAME); }
    private static final String NAME = "mcfriend_own_loading";
    public static final ChunkTicketType<UUID> TICKET = ChunkTicketType.create((String)"mcfriend_borya", UUID::compareTo);
    private static final int WAKE = 1200;
    public static final ChunkTicketType<ChunkPos> ALARM = ChunkTicketType.create((String)"mcfriend_borya_wake", Comparator.comparingLong(ChunkPos::toLong), (int)1200);
    final ChunkRetention positions = new ChunkRetention();

    public static OwnLoading of(ServerWorld level) {
        return (OwnLoading)level.getPersistentStateManager().getOrCreate(OwnLoading::new, NAME);
    }

    boolean hasSavedCompanion() { return positions.hasSavedCompanion(); }
    boolean hasUnregisteredCompanion(CompanionRegistry registry) { return positions.unregistered(registry); }

    public static void register() {
        Platform.get().events().serverStarted(OwnLoading::wokeHim);
    }

    private static void wokeHim(MinecraftServer server) {
        for (ServerWorld level : server.getWorlds()) {
            of(level).positions.wake((id, packed, radius) -> {
                ChunkPos piece3 = new ChunkPos(packed);
                level.getChunkManager().addTicket(ALARM, piece3, radius, piece3);
                McFriend.LOGGER.info("Своя прогрузка: бужу место Бори {} в {}, кусок {}", id, level.getRegistryKey().getValue(), piece3);
            });
        }
    }

    void changed() { markDirty(); }

    static OwnLoading current(BoryaEntity borya) {
        return of((ServerWorld)borya.getEntityWorld());
    }

    static final class Claim {
        final ChunkPos here;
        Claim(BoryaEntity borya) { here = new ChunkPos(borya.getBlockPos()); }

        long packed() { return here.toLong(); }

        void acquire(BoryaEntity borya, int radius) {
            ServerWorld level = (ServerWorld)borya.getEntityWorld();
            ServerChunkManager piece2 = level.getChunkManager();
            piece2.addTicket(TICKET, here, radius, borya.getUuid());
        }
    }

    static void drop(BoryaEntity borya) {
        ServerWorld level = (ServerWorld)borya.getEntityWorld();
        level.getChunkManager().removeTicket(TICKET, borya.ticketWhere, borya.ticketRadius, borya.getUuid());
    }

    static void hold(BoryaEntity borya) {
        ChunkRetention.hold(borya, new Claim(borya));
    }

    static void release2(BoryaEntity borya, RemovalReason whySo) {
        ChunkRetention.release(borya, whySo == RemovalReason.UNLOADED_TO_CHUNK || whySo == RemovalReason.UNLOADED_WITH_PLAYER);
    }

    public NbtCompound writeNbt(NbtCompound nbt) {
        positions.write(new CompanionTag(nbt));
        return nbt;
    }

    public void fromTag(NbtCompound tag) {
        positions.read(new CompanionTag(tag));
    }
}
