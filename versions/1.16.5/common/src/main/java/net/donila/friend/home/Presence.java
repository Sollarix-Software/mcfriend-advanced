/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;
import net.donila.friend.platform.CompanionTag;

import java.util.UUID;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Zones;
import net.minecraft.nbt.NbtCompound;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

public final class Presence
extends PersistentState {
    public Presence() { super(NAME); }
    private static final String NAME = "mcfriend_presence";
    public static final long SEMI = PresenceMeter.SEMI;
    final PresenceMeter meter = new PresenceMeter(this::markDirty);

    public static Presence of(ServerWorld level) {
        return (Presence)level.getPersistentStateManager().getOrCreate(Presence::new, NAME);
    }

    public static void tick(MinecraftServer server) {
        PresenceMeter.tick(server.getTicks(), server.getPlayerManager().getPlayerList(), server.getWorlds(),
            player -> !player.isSpectator(), player -> {
                ServerWorld level = player.getServerWorld();
                BlockPos where = player.getBlockPos();
                if (Placed.of(level).existsNearby(where, 6)) {
                    PresenceMeter.visit(of(level), player.getUuid(), where.asLong(), level.getTime(), level.isNight());
                }
            }, level -> of(level).underPlace(level.getTime()));
    }

    public void stayABit(UUID id, BlockPos where, double seconds, long now) { meter.stayABit(id, where.asLong(), seconds, now); }
    public double howMany(UUID id, Zones.Zone zone, int stock, long now) { return meter.howMany(id, zone, stock, now); }
    public long last(UUID id, double x, double z, int lower, int top, double radius) {
        return meter.last(id, x, z, lower, top, radius);
    }
    public void underPlace(long now) { meter.underPlace(now); }

    public NbtCompound writeNbt(NbtCompound nbt) {
        meter.write(new CompanionTag(nbt));
        return nbt;
    }

    public void fromTag(NbtCompound tag) {
        meter.read(new CompanionTag(tag));
    }
}
