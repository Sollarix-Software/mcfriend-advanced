package net.donila.friend.entity;

import net.donila.friend.McFriend;
import net.donila.friend.okno.BoryaWindowServer;
import net.donila.friend.platform.Platform;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class CompanionStyle {
    public static final int MAX_NAME = CompanionLooks.MAX_NAME;
    public static final int SKINS = CompanionLooks.SKINS;

    private CompanionStyle() {}

    public static void register() {
        var platform = Platform.get();
        platform.network().c2s(Update.TYPE, Update.CODEC);
        platform.network().s2c(State.TYPE, State.CODEC);
        platform.network().onServer(Update.TYPE, (update, context) -> context.execute(() ->
            update(context.player(), update.name(), update.skin())));
        StyleSync.register();
    }

    static boolean update(ServerPlayer player, String name, int skin) {
        if (!StyleSync.editable(Companions.connected(player), player.isAlive(), player.isSpectator())) return false;
        if (!StyleSync.update(player.serverLevel().getServer(), player.getUUID(), BoryaWindowServer.whose(player), name, skin)) return false;
        send(player);
        return true;
    }

    public static void send(ServerPlayer player) {
        Platform platform = Platform.get();
        StyleSync.send(player.serverLevel().getServer(), player.getUUID(),
            () -> platform.canSend(player, State.TYPE),
            () -> BoryaWindowServer.whose(player), state -> platform.sendToPlayer(player, state));
    }

    public record Update(String name, int skin) implements CustomPacketPayload {
        public static final Type<Update> TYPE = new Type<>(McFriend.id("companion_style_update"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Update> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeUtf(value.name, MAX_NAME * 2);
                buf.writeByte(value.skin);
            },
            buf -> new Update(buf.readUtf(MAX_NAME * 2), buf.readUnsignedByte()));
        @Override public Type<Update> type() { return TYPE; }
    }

    public record State(String name, boolean named, int coat, int skin) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(McFriend.id("companion_style"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeUtf(value.name);
                buf.writeBoolean(value.named);
                buf.writeByte(value.coat);
                buf.writeByte(value.skin);
            },
            buf -> new State(buf.readUtf(), buf.readBoolean(), buf.readByte(), buf.readByte()));
        @Override public Type<State> type() { return TYPE; }
    }
}
