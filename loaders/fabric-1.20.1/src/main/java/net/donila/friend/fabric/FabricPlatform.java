package net.donila.friend.fabric;

import java.nio.file.Path;
import net.donila.friend.platform.Client;
import net.donila.friend.platform.Events;
import net.donila.friend.platform.Network;
import net.donila.friend.platform.Platform;
import net.donila.friend.platform.Registry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.dimension.v1.FabricDimensions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

/** Fabric implementation of the loader services used by the shared code. */
public final class FabricPlatform implements Platform {

    private final Network network = new FabricNetwork();
    private final Events events = new FabricEvents();
    private final Registry registry = new FabricRegistry();
    private final Client client = new FabricClient();

    @Override
    public Client client() {
        return client;
    }

    @Override
    public Registry registry() {
        return registry;
    }

    @Override
    public Network network() {
        return network;
    }

    @Override
    public Events events() {
        return events;
    }

    @Override
    public Path gameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    @Override
    public boolean isDevelopment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public String modVersion() {
        return FabricLoader.getInstance()
                .getModContainer("mcfriend")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("?");
    }

    @Override
    public void sendToPlayer(ServerPlayer player, Network.Payload payload) {
        var buffer = PacketByteBufs.create();
        payload.write(buffer);
        ServerPlayNetworking.send(player, payload.id(), buffer);
    }

    @Override
    public boolean canSend(ServerPlayer player, ResourceLocation type) {
        return ServerPlayNetworking.canSend(player, type);
    }

    @Override
    public void sendToServer(Network.Payload payload) {
        var buffer = PacketByteBufs.create();
        payload.write(buffer);
        ClientPlayNetworking.send(payload.id(), buffer);
    }

    @Override
    public boolean canSendToServer(ResourceLocation type) {
        return ClientPlayNetworking.canSend(type);
    }

    @Override
    public Entity moveToDimension(Entity who, ServerLevel level, Vec3 where, float yaw, float pitch) {
        if (who instanceof ServerPlayer player) {
            player.teleportTo(level, where.x, where.y, where.z, yaw, pitch);
            return player;
        }
        if (who.level() == level) {
            who.moveTo(where.x, where.y, where.z, yaw, pitch);
            return who;
        }
        return FabricDimensions.teleport(who, level, new PortalInfo(where, Vec3.ZERO, yaw, pitch));
    }
}
