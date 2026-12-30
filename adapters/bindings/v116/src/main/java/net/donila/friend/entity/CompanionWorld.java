package net.donila.friend.entity;

import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.Entity;

/** Minecraft access for the shared companion lifecycle. */
final class CompanionWorld {
    private CompanionWorld() {}

    static MinecraftServer server(BoryaEntity who) { return ((ServerWorld)who.getEntityWorld()).getServer(); }
    static void visitShared(MinecraftServer server, java.util.function.Consumer<BoryaEntity> visitor) {
        visit(server, who -> { if (who.sharedCompanion()) visitor.accept(who); });
    }

    static UUID id(Entity entity) { return entity.getUuid(); }
    static void discard(BoryaEntity entity) { entity.remove(); }
    static boolean dedicated(MinecraftServer server) { return server.isDedicated(); }
    static boolean oncePerSecond(MinecraftServer server) { return server.getTicks() % 20 == 0; }
    static boolean overworld(ServerWorld level) { return level.getRegistryKey() == net.minecraft.world.World.OVERWORLD; }
    static List<ServerPlayerEntity> players(MinecraftServer server) { return server.getPlayerManager().getPlayerList(); }

    static CompanionMode.Choice choice(MinecraftServer server) {
        Object world = server.getSaveProperties();
        return world instanceof CompanionMode ? ((CompanionMode)world).mcfriend$choice() : null;
    }

    static boolean host(MinecraftServer server, ServerPlayerEntity player) {
        return !dedicated(server) && server.isHost(player.getGameProfile());
    }

    static BoryaEntity shared(MinecraftServer server) {
        for (ServerWorld level : server.getWorlds()) {
            for (Entity entity : level.getEntitiesByType(ModEntities.BORYA, Entity::isAlive)) {
                BoryaEntity borya = (BoryaEntity)entity;
                if (!borya.ownerId().isPresent()) return borya;
            }
        }
        return null;
    }

    static boolean connected(ServerPlayerEntity player) {
        return player != null && player.getServerWorld().getServer().getPlayerManager().getPlayer(player.getUuid()) == player;
    }

    static boolean shouldSpawn(ServerPlayerEntity player) {
        MinecraftServer server = player.getServerWorld().getServer();
        CompanionRegistry registry = Companions.of(server).registry;
        return registry.maySpawn(player.getUuid(), () -> {
            for (ServerWorld level : server.getWorlds()) {
                if (OwnLoading.of(level).hasUnregisteredCompanion(registry)) return true;
            }
            return false;
        });
    }

    static BoryaEntity loaded(MinecraftServer server, UUID id) {
        if (id == null) return null;
        for (ServerWorld level : server.getWorlds()) {
            Entity entity = level.getEntity(id);
            if (entity instanceof BoryaEntity && !entity.removed) return (BoryaEntity)entity;
        }
        return null;
    }

    static void visit(MinecraftServer server, java.util.function.Consumer<BoryaEntity> visitor) {
        for (ServerWorld level : server.getWorlds()) {
            for (Entity entity : level.getEntitiesByType(ModEntities.BORYA, e -> e.isAlive())) {
                visitor.accept((BoryaEntity)entity);
            }
        }
    }
}
