package net.donila.friend.entity;

import java.util.Comparator;
import net.donila.friend.platform.CompanionTag;
import java.util.UUID;
import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

public final class OwnLoading extends SavedData {
    private static final String NAME = "mcfriend_own_loading";
    public static final Factory<OwnLoading> FACTORY = new Factory<>(OwnLoading::new, OwnLoading::load, null);
    public static final TicketType<UUID> TICKET = TicketType.create("mcfriend_borya", UUID::compareTo);
    private static final int WAKE = 1200;
    public static final TicketType<ChunkPos> ALARM = TicketType.create("mcfriend_borya_wake", Comparator.comparingLong(ChunkPos::toLong), 1200);
    final ChunkRetention positions = new ChunkRetention();

    public static OwnLoading of(ServerLevel level) {
        return (OwnLoading)level.getDataStorage().computeIfAbsent(FACTORY, "mcfriend_own_loading");
    }

    boolean hasSavedCompanion() { return positions.hasSavedCompanion(); }
    boolean hasUnregisteredCompanion(CompanionRegistry registry) { return positions.unregistered(registry); }

    public static void register() {
        Platform.get().events().serverStarted(OwnLoading::wokeHim);
    }

    private static void wokeHim(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            of(level).positions.wake((id, packed, radius) -> {
                ChunkPos piece3 = new ChunkPos(packed);
                level.getChunkSource().addRegionTicket(ALARM, piece3, radius, piece3);
                McFriend.LOGGER.info("Своя прогрузка: бужу место Бори {} в {}, кусок {}", id, level.dimension().location(), piece3);
            });
        }
    }

    void changed() { setDirty(); }

    static OwnLoading current(BoryaEntity borya) {
        return of((ServerLevel)borya.level());
    }

    static final class Claim {
        final ChunkPos here;
        Claim(BoryaEntity borya) { here = borya.chunkPosition(); }

        long packed() { return here.toLong(); }

        void acquire(BoryaEntity borya, int radius) {
            ServerLevel level = (ServerLevel)borya.level();
            ServerChunkCache piece2 = level.getChunkSource();
            piece2.addRegionTicket(TICKET, here, radius, borya.getUUID());
        }
    }

    static void drop(BoryaEntity borya) {
        ServerLevel level = (ServerLevel)borya.level();
        level.getChunkSource().removeRegionTicket(TICKET, borya.ticketWhere, borya.ticketRadius, borya.getUUID());
    }

    static void hold(BoryaEntity borya) {
        ChunkRetention.hold(borya, new Claim(borya));
    }

    static void release2(BoryaEntity borya, RemovalReason whySo) {
        ChunkRetention.release(borya, whySo == RemovalReason.UNLOADED_TO_CHUNK || whySo == RemovalReason.UNLOADED_WITH_PLAYER);
    }

    public CompoundTag save(CompoundTag nbt, Provider registryLookup) {
        positions.write(new CompanionTag(nbt));
        return nbt;
    }

    public static OwnLoading load(CompoundTag tag, Provider registries) {
        OwnLoading data = new OwnLoading();
        data.positions.read(new CompanionTag(tag));
        return data;
    }
}
