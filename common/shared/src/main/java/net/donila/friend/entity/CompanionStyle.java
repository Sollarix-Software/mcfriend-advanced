package net.donila.friend.entity;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
import net.donila.friend.okno.BoryaWindowServer;
import net.donila.friend.platform.Platform;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.FriendlyByteBuf;

public final class CompanionStyle {
    public static final int MAX_NAME = CompanionLooks.MAX_NAME;
    public static final int SKINS = CompanionLooks.SKINS;

    private CompanionStyle() {}

    public static void register() {
        Update.KIND.c2s();
        State.KIND.s2c();
        Update.KIND.onServer((update, context) ->
            context.execute(() -> update(context.player(), update.name(), update.skin(), update.options())));
        StyleSync.register();
    }

    static boolean update(ServerPlayer player, String name, int skin) {
        return update(player, name, skin, -1);
    }

    private static boolean update(ServerPlayer player, String name, int skin, int options) {
        return StyleUpdates.apply(player, name, skin, options);
    }

    static BoryaEntity companion(ServerPlayer player) { return BoryaWindowServer.whose(player); }

    public static void send(ServerPlayer player) {
        send(player, companion(player));
    }

    static void send(ServerPlayer player, BoryaEntity who) {
        Platform platform = Platform.get();
        StyleSync.send(player.getUUID(), State.KIND.canSend(player), who,
            state -> platform.sendToPlayer(player, state));
    }

    public record Update(String name, int skin, int options) implements WirePacket {
        public Update(String name, int skin) { this(name, skin, -1); }

        private static final int WIRE_LIMIT = CompanionLooks.MAX_NAME * 2;
        public static final PacketKind<Update> KIND = new PacketKind<>(
            Update.class, McFriend.id("companion_style_update"), (buf, packet) -> packet.write(buf), Update::read);

        @Override public PacketKind<?> kind() { return KIND; }

        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(name, WIRE_LIMIT);
            buf.writeByte(skin);
            if (options != -1) buf.writeShort(options);
        }
        static Update read(FriendlyByteBuf buf) {
            return new Update(buf.readUtf(WIRE_LIMIT), buf.readUnsignedByte(), buf.isReadable() ? buf.readUnsignedShort() : -1);
        }
    }

    public record State(String name, boolean named, int coat, int skin, int options) implements WirePacket {
        public State(String name, boolean named, int coat, int skin) { this(name, named, coat, skin, -1); }

        public static final PacketKind<State> KIND = new PacketKind<>(
            State.class, McFriend.id("companion_style"), (buf, packet) -> packet.write(buf), State::read);

        @Override public PacketKind<?> kind() { return KIND; }

        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(name);
            buf.writeBoolean(named);
            buf.writeByte(coat);
            buf.writeByte(skin);
            if (options != -1) buf.writeShort(options);
        }
        static State read(FriendlyByteBuf buf) {
            return new State(buf.readUtf(32767), buf.readBoolean(), buf.readByte(), buf.readByte(), buf.isReadable() ? buf.readUnsignedShort() : -1);
        }
    }
}
