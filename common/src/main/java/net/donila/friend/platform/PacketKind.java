package net.donila.friend.platform;

import net.minecraft.server.level.ServerPlayer;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class PacketKind<T extends WirePacket> {
    final CustomPacketPayload.Type<T> type;
    private final StreamCodec<RegistryFriendlyByteBuf, T> codec;

    public PacketKind(Class<T> payload, ResourceLocation id, BiConsumer<FriendlyByteBuf, T> writer, Function<FriendlyByteBuf, T> reader) {
        type = new CustomPacketPayload.Type<>(id);
        codec = StreamCodec.of(writer::accept, reader::apply);
    }

    public void s2c() { Platform.get().network().s2c(type, codec); }
    public void c2s() { Platform.get().network().c2s(type, codec); }
    public void onClient(Network.Handler<T> handler) { Platform.get().network().onClient(type, handler); }
    public void onServer(Network.Handler<T> handler) { Platform.get().network().onServer(type, handler); }

    public boolean canSend(ServerPlayer player) { return Platform.get().canSend(player, type); }
    public boolean canSendToServer() { return Platform.get().canSendToServer(type); }
}
