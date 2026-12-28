/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.Platform;

import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.BoryaBeds;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class BoryaBedSync {
    private BoryaBedSync() {}

    public static void tick(MinecraftServer server) {
        BedSchedule.sync(server.getTicks(), server.getWorlds(), ServerWorld::getPlayers,
            BoryaBedSync::bed, ServerPlayerEntity::getUuid, (player, bed) -> {
                if (!Platform.get().canSend(player, BoryaBeds.TYPE)) return false;
                Platform.get().sendToPlayer(player, new BoryaBeds(bed));
                return true;
            });
    }

    public static void forgets(ServerPlayerEntity player) {
        BedSchedule.forget(player.getUuid());
    }

    public static long[] bed(ServerWorld world3) {
        return world3.getEntitiesByType(ModEntities.BORYA, net.minecraft.entity.Entity::isAlive).stream().map(borya -> ((BoryaEntity)borya).bed().where()).filter(where -> where != null && world3.canSetBlock(where) && BoryaBed.headboard(world3, where)).mapToLong(BlockPos::asLong).sorted().distinct().toArray();
    }
}
