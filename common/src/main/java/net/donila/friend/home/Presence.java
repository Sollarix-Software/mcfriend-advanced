package net.donila.friend.home;
import net.donila.friend.platform.CompanionTag;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class Presence extends SavedData {
    private static final String NAME = "mcfriend_presence";
    public static final Factory<Presence> FACTORY = new Factory<>(Presence::new, Presence::load, null);
    public static final long SEMI = PresenceMeter.SEMI;
    final PresenceMeter meter = new PresenceMeter(this::setDirty);

    public static Presence of(ServerLevel level) {
        return (Presence)level.getDataStorage().computeIfAbsent(FACTORY, "mcfriend_presence");
    }

    public static void tick(MinecraftServer server) {
        PresenceMeter.tick(server.getTickCount(), server.getPlayerList().getPlayers(), server.getAllLevels(),
            player -> !player.isSpectator(), player -> {
                ServerLevel level = player.serverLevel();
                BlockPos where = player.blockPosition();
                if (Placed.of(level).existsNearby(where, 6)) {
                    PresenceMeter.visit(of(level), player.getUUID(), where.asLong(), level.getGameTime(), level.isNight());
                }
            }, level -> of(level).underPlace(level.getGameTime()));
    }

    public void stayABit(UUID id, BlockPos where, double seconds, long now) { meter.stayABit(id, where.asLong(), seconds, now); }
    public double howMany(UUID id, Zones.Zone zone, int stock, long now) { return meter.howMany(id, zone, stock, now); }
    public long last(UUID id, double x, double z, int lower, int top, double radius) {
        return meter.last(id, x, z, lower, top, radius);
    }
    public void underPlace(long now) { meter.underPlace(now); }

    public CompoundTag save(CompoundTag nbt, Provider registryLookup) {
        meter.write(new CompanionTag(nbt));
        return nbt;
    }

    public static Presence load(CompoundTag tag, Provider registries) {
        Presence data = new Presence();
        data.meter.read(new CompanionTag(tag));
        return data;
    }
}
