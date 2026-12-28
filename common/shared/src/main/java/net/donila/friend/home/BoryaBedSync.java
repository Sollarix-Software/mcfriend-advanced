package net.donila.friend.home;

import net.donila.friend.platform.Platform;
import net.donila.friend.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public final class BoryaBedSync {
    private BoryaBedSync() {}

    public static void tick(MinecraftServer server) {
        BedSchedule.sync(server.getTickCount(), server.getAllLevels(), ServerLevel::players,
            BoryaBedSync::bed, ServerPlayer::getUUID, (player, bed) -> {
                if (!Platform.get().canSend(player, BoryaBeds.channel())) return false;
                Platform.get().sendToPlayer(player, new BoryaBeds(bed));
                return true;
            });
    }

    public static void forgets(ServerPlayer player) {
        BedSchedule.forget(player.getUUID());
    }

    public static long[] bed(ServerLevel world3) {
        return world3.getEntities(ModEntities.BORYA, LivingEntity::isAlive)
            .stream()
            .map(borya -> borya.bed().where())
            .filter(where -> where != null && world3.isLoaded(where) && BoryaBed.headboard(world3, where))
            .mapToLong(BlockPos::asLong)
            .sorted()
            .distinct()
            .toArray();
    }
}
