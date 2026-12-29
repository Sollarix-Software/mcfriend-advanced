package net.donila.friend.platform;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Networking services the shared code needs from the loader.
 *
 * <p>The payload records themselves stay in {@code common} — they are plain vanilla
 * {@link CustomPacketPayload} types. Only the registration calls differ between loaders,
 * so those go through this interface and each loader supplies its own channel machinery.
 */
public interface PacketTransport {

    /** Declare a payload the server may send to a client. */
    <T extends CustomPacketPayload> void s2c(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec);

    /** Declare a payload the client may send to the server. */
    <T extends CustomPacketPayload> void c2s(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec);

    /** Handle a payload that arrived on the server. */
    <T extends CustomPacketPayload> void onServer(CustomPacketPayload.Type<T> type, Network.Handler<T> handler);

    /** Handle a payload that arrived on the client. */
    <T extends CustomPacketPayload> void onClient(CustomPacketPayload.Type<T> type, Network.Handler<T> handler);
}
