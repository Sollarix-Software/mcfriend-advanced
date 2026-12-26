package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.okno.BoryaWindowServer;
import net.donila.friend.platform.Platform;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class CompanionStyle {
    public static final int MAX_NAME = 24;
    public static final int SKINS = 6;
    private static final Map<UUID, State> SENT = new HashMap<>();

    private CompanionStyle() {}

    public static void register() {
        var platform = Platform.get();
        platform.network().c2s(Update.TYPE, Update.CODEC);
        platform.network().s2c(State.TYPE, State.CODEC);
        platform.network().onServer(Update.TYPE, (update, context) -> context.execute(() ->
            update(context.player(), update.name(), update.skin())));
        platform.events().serverTickEnd(server -> {
            if (server.getTickCount() % 20 == 0) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) send(player);
            }
        });
        platform.events().playerDisconnect((player, server) -> SENT.remove(player.getUUID()));
        platform.events().serverStopped(server -> SENT.clear());
    }

    static boolean update(ServerPlayer player, String name, int skin) {
        if (!Companions.connected(player) || !Companions.personal(player.serverLevel().getServer()) || !player.isAlive() || player.isSpectator()) return false;
        BoryaEntity borya = BoryaWindowServer.whose(player);
        if (borya == null || !borya.allowsControl(player) || skin < 0 || skin >= SKINS) return false;
        String cleaned = name.strip();
        if (cleaned.codePointCount(0, cleaned.length()) > MAX_NAME
                || cleaned.codePoints().anyMatch(code -> Character.isISOControl(code)
                    || Character.getType(code) == Character.FORMAT || code == 0xa7)) return false;
        borya.setPersonalStyle(cleaned, skin);
        send(player);
        return true;
    }

    public static void send(ServerPlayer player) {
        var platform = Platform.get();
        if (!Companions.personal(player.serverLevel().getServer()) || !platform.canSend(player, State.TYPE)) return;
        BoryaEntity borya = BoryaWindowServer.whose(player);
        if (borya == null) return;
        State state = new State(
            borya.hasCustomName() ? borya.getCustomName().getString() : "",
            borya.named(), borya.coat(), borya.baseSkin());
        if (!state.equals(SENT.put(player.getUUID(), state))) platform.sendToPlayer(player, state);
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
