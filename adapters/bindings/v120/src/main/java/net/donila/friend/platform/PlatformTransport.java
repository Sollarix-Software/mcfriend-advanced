package net.donila.friend.platform;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;

/** Native payload types and loader services that vary with the game API. */
public interface PlatformTransport {
    default String initialLanguage(ServerPlayer player) {
        return null;
    }

    /** Send a message to one player, if that player's client can receive it. */
    void sendToPlayer(ServerPlayer player, Network.Payload payload);

    /** True when the given player's client has this message id registered. */
    boolean canSend(ServerPlayer player, ResourceLocation id);

    /** Client side: send a message to the server. */
    void sendToServer(Network.Payload payload);

    /**
     * Move an entity into another dimension and put it down exactly at {@code where}.
     *
     * <p>1.21 hands the whole landing spot to {@code Entity.changeDimension}; in 1.20.1 the spot
     * is chosen by the loader, so the loaders do the placement themselves.
     */
    Entity moveToDimension(Entity who, ServerLevel level, Vec3 where, float yaw, float pitch);

    /** Client side: true when the server accepts this message id. */
    boolean canSendToServer(ResourceLocation id);
}
