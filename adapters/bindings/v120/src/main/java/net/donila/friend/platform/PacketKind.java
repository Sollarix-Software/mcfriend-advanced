package net.donila.friend.platform;

import net.minecraft.server.level.ServerPlayer;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class PacketKind<T extends WirePacket> {
    final Network.Type<T> type;
    private final BiConsumer<FriendlyByteBuf, T> writer;

    public PacketKind(Class<T> payload, ResourceLocation id, BiConsumer<FriendlyByteBuf, T> writer, Function<FriendlyByteBuf, T> reader) {
        type = new Network.Type<>(payload, id, reader::apply);
        this.writer = writer;
    }

    void encode(FriendlyByteBuf buf, WirePacket packet) {
        writer.accept(buf, type.message().cast(packet));
    }

    public void s2c() { Platform.get().network().s2c(type); }
    public void c2s() { Platform.get().network().c2s(type); }
    public void onClient(Network.Handler<T> handler) { Platform.get().network().onClient(type.message(), handler); }
    public void onServer(Network.Handler<T> handler) { Platform.get().network().onServer(type.message(), handler); }

    public boolean canSend(ServerPlayer player) { return Platform.get().canSend(player, type.id()); }
    public boolean canSendToServer() { return Platform.get().canSendToServer(type.id()); }
}
