package net.donila.friend.entity;

import net.donila.friend.McFriend;
import net.donila.friend.platform.Platform;
import net.minecraft.server.network.ServerPlayerEntity;
import net.donila.friend.net.CustomPayload;
import net.donila.friend.net.PacketCodec;
import net.minecraft.network.PacketByteBuf;

public final class CompanionStyle {
    private CompanionStyle() {}

    public static void register() {
        Platform platform = Platform.get();
        platform.network().c2s(Update.TYPE, Update.CODEC);
        platform.network().s2c(State.TYPE, State.CODEC);
        platform.network().onServer(Update.TYPE, (update, context) ->
            context.execute(() -> update(context.player(), update.name(), update.skin(), update.options())));
        StyleSync.register();
    }

    static boolean update(ServerPlayerEntity player, String name, int skin) {
        return update(player, name, skin, -1);
    }

    private static boolean update(ServerPlayerEntity player, String name, int skin, int options) {
        if (!StyleSync.editable(Companions.connected(player), player.isAlive(), player.isSpectator())) return false;
        if (!StyleSync.update(player.getUuid(), companion(player), name, skin, options)) return false;
        send(player);
        return true;
    }

    private static BoryaEntity companion(ServerPlayerEntity player) {
        return Companions.personal(player.getServerWorld().getServer()) ? Companions.ownedBy(player)
            : net.donila.friend.okno.BoryaWindowServer.whose(player);
    }

    public static void send(ServerPlayerEntity player) {
        send(player, companion(player));
    }

    static void send(ServerPlayerEntity player, BoryaEntity who) {
        Platform platform = Platform.get();
        StyleSync.send(player.getUuid(), platform.canSend(player, State.TYPE), who,
            state -> platform.sendToPlayer(player, state));
    }

    public record Update(String name, int skin, int options) implements CustomPayload {
        public Update(String name, int skin) { this(name, skin, -1); }

        public static final CustomPayload.Id<Update> TYPE = new CustomPayload.Id<>(McFriend.id("companion_style_update"));
        public static final PacketCodec<PacketByteBuf, Update> CODEC = CustomPayload.codecOf(Update::write, Update::read);
        @Override public CustomPayload.Id<? extends CustomPayload> getId() { return TYPE; }
        public void write(PacketByteBuf buf) {
            buf.writeString(name);
            buf.writeByte(skin);
            if (options != -1) buf.writeShort(options);
        }
        static Update read(PacketByteBuf buf) {
            return new Update(buf.readString(CompanionLooks.MAX_NAME * 2), buf.readUnsignedByte(), buf.isReadable() ? buf.readUnsignedShort() : -1);
        }
    }

    public record State(String name, boolean named, int coat, int skin, int options) implements CustomPayload {
        public State(String name, boolean named, int coat, int skin) { this(name, named, coat, skin, -1); }

        public static final CustomPayload.Id<State> TYPE = new CustomPayload.Id<>(McFriend.id("companion_style"));
        public static final PacketCodec<PacketByteBuf, State> CODEC = CustomPayload.codecOf(State::write, State::read);
        @Override public CustomPayload.Id<? extends CustomPayload> getId() { return TYPE; }
        public void write(PacketByteBuf buf) {
            buf.writeString(name);
            buf.writeBoolean(named);
            buf.writeByte(coat);
            buf.writeByte(skin);
            if (options != -1) buf.writeShort(options);
        }
        static State read(PacketByteBuf buf) {
            return new State(buf.readString(32767), buf.readBoolean(), buf.readByte(), buf.readByte(), buf.isReadable() ? buf.readUnsignedShort() : -1);
        }
    }
}
