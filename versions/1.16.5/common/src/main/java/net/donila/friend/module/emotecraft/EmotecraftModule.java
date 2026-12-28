package net.donila.friend.module.emotecraft;

import java.util.UUID;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;

public final class EmotecraftModule extends EmoteReactions<ServerPlayerEntity> {
    public void playerEmoted(ServerPlayerEntity player, UUID emote) { respond(player, emote); }

    @Override boolean active(ServerPlayerEntity player) { return player.isAlive() && !player.isSpectator(); }
    @Override String name(ServerPlayerEntity player) { return player.getGameProfile().getName(); }

    @Override Iterable<BoryaEntity> nearby(ServerPlayerEntity player) {
        return player.getServerWorld().getEntitiesByClass(BoryaEntity.class,
                player.getBoundingBox().expand(REACTION_RANGE),
                candidate -> candidate.squaredDistanceTo(player) <= REACTION_RANGE * REACTION_RANGE && canReact(candidate));
    }

    @Override ServerPlayerEntity resident(BoryaEntity borya, UUID owner) {
        ServerWorld level = (ServerWorld) borya.getEntityWorld();
        ServerPlayerEntity player = level.getServer().getPlayerManager().getPlayer(owner);
        return player != null && player.getEntityWorld() == level ? player : null;
    }

    @Override boolean atHome(ServerPlayerEntity player, HomeMemory.Home home) {
        return nearHome(player.getX(), player.getY(), player.getZ(), home);
    }

    @Override double distanceSquared(ServerPlayerEntity player, BoryaEntity borya) {
        return player.squaredDistanceTo(borya);
    }

    @Override boolean serverTick(BoryaEntity borya) {
        return borya.getEntityWorld() instanceof ServerWorld && borya.age % 10 == 0;
    }

    static boolean client(BoryaEntity borya) { return borya.getEntityWorld().isClient; }
    static boolean busy(BoryaEntity borya) { return borya.isTouchingWater() || borya.hasVehicle(); }
    static long time(BoryaEntity borya) { return borya.getEntityWorld().getTime(); }
}
