package net.donila.friend.module.emotecraft;

import java.util.UUID;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class EmotecraftModule extends EmoteReactions<ServerPlayer> {
    public void playerEmoted(ServerPlayer player, UUID emote) { respond(player, emote); }

    @Override boolean active(ServerPlayer player) { return player.isAlive() && !player.isSpectator(); }
    @Override String name(ServerPlayer player) { return player.getGameProfile().getName(); }

    @Override Iterable<BoryaEntity> nearby(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(BoryaEntity.class,
                player.getBoundingBox().inflate(REACTION_RANGE),
                candidate -> candidate.distanceToSqr(player) <= REACTION_RANGE * REACTION_RANGE && canReact(candidate));
    }

    @Override ServerPlayer resident(BoryaEntity borya, UUID owner) {
        ServerLevel level = (ServerLevel) borya.level();
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        return player != null && player.level() == level ? player : null;
    }

    @Override boolean atHome(ServerPlayer player, HomeMemory.Home home) {
        return nearHome(player.getX(), player.getY(), player.getZ(), home);
    }

    @Override double distanceSquared(ServerPlayer player, BoryaEntity borya) {
        return player.distanceToSqr(borya);
    }

    @Override boolean serverTick(BoryaEntity borya) {
        return borya.level() instanceof ServerLevel && borya.tickCount % 10 == 0;
    }

    static boolean client(BoryaEntity borya) { return borya.level().isClientSide; }
    static boolean busy(BoryaEntity borya) { return borya.isInWater() || borya.isPassenger(); }
    static long time(BoryaEntity borya) { return borya.level().getGameTime(); }
}
