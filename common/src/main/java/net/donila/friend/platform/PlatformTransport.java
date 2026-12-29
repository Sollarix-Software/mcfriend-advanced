package net.donila.friend.platform;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Native payload types and loader services that vary with the game API. */
public interface PlatformTransport {
    default String initialLanguage(ServerPlayer player) {
        return player.clientInformation().language();
    }

    /** Send a payload to one player, if that player's client can receive it. */
    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    /** True when the given player's client has this payload type registered. */
    boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type);

    /** Client side: send a payload to the server. */
    void sendToServer(CustomPacketPayload payload);

    /** Client side: true when the server accepts this payload type. */
    boolean canSendToServer(CustomPacketPayload.Type<?> type);
}
