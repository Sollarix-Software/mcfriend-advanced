package net.donila.friend.entity;

import java.util.List;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.donila.friend.task.OtherWorld;

/** Minecraft access for the shared companion lifecycle. */
final class CompanionWorld {
    private CompanionWorld() {}

    static Boat boat(Entity vehicle) { return vehicle instanceof Boat boat ? boat : null; }

    static boolean permits(ServerLevel destination) {
        return CompanionTransfer.permitted(OtherWorld.top(destination), () -> destination.dimension().location().getPath());
    }

    static MinecraftServer server(BoryaEntity who) { return ((ServerLevel)who.level()).getServer(); }
    static void visitShared(MinecraftServer server, java.util.function.Consumer<BoryaEntity> visitor) {
        for (ServerLevel level : server.getAllLevels()) {
            for (BoryaEntity who : level.getEntities(ModEntities.BORYA, entity -> entity.sharedCompanion())) visitor.accept(who);
        }
    }

    static UUID id(Entity entity) { return entity.getUUID(); }
    static void discard(BoryaEntity entity) { entity.discard(); }
    static boolean dedicated(MinecraftServer server) { return server.isDedicatedServer(); }
    static boolean oncePerSecond(MinecraftServer server) { return server.getTickCount() % 20 == 0; }
    static boolean overworld(ServerLevel level) { return level.dimension() == net.minecraft.world.level.Level.OVERWORLD; }
    static List<ServerPlayer> players(MinecraftServer server) { return server.getPlayerList().getPlayers(); }

    static CompanionMode.Choice choice(MinecraftServer server) {
        Object world = server.getWorldData();
        return world instanceof CompanionMode ? ((CompanionMode)world).mcfriend$choice() : null;
    }

    static boolean host(MinecraftServer server, ServerPlayer player) {
        return !dedicated(server) && server.isSingleplayerOwner(player.getGameProfile());
    }

    static BoryaEntity shared(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (BoryaEntity borya : level.getEntities(ModEntities.BORYA, b -> b.isAlive() && !b.ownerId().isPresent())) {
                return borya;
            }
        }
        return null;
    }

    static boolean connected(ServerPlayer player) {
        return player != null && player.serverLevel().getServer().getPlayerList().getPlayer(player.getUUID()) == player;
    }

    static boolean shouldSpawn(ServerPlayer player) {
        MinecraftServer server = player.serverLevel().getServer();
        CompanionRegistry registry = Companions.of(server).registry;
        return registry.maySpawn(player.getUUID(), () -> {
            for (ServerLevel level : server.getAllLevels()) {
                if (OwnLoading.of(level).hasUnregisteredCompanion(registry)) return true;
            }
            return false;
        });
    }

    static BoryaEntity loaded(MinecraftServer server, UUID id) {
        if (id == null) return null;
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity instanceof BoryaEntity && !entity.isRemoved()) return (BoryaEntity)entity;
        }
        return null;
    }

    static void visit(MinecraftServer server, java.util.function.Consumer<BoryaEntity> visitor) {
        for (ServerLevel level : server.getAllLevels()) {
            for (BoryaEntity who : level.getEntities(ModEntities.BORYA, entity -> entity.ownerId().isPresent())) {
                visitor.accept(who);
            }
        }
    }
}
