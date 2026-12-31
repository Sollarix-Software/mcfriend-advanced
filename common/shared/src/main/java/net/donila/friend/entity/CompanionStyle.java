package net.donila.friend.entity;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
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
            context.execute(() -> update(context.player(), update)));

        Platform.get().events().useEntity((player, level, hand, target, hit) ->
            target instanceof BoryaEntity && player.getItemInHand(hand).is(net.minecraft.world.item.Items.NAME_TAG)
                ? net.minecraft.world.InteractionResult.FAIL : net.minecraft.world.InteractionResult.PASS);
        StyleSync.register();
    }

    private static boolean editable(ServerPlayer player) {
        return Companions.connected(player) && player.isAlive() && !player.isSpectator();
    }

    static boolean update(ServerPlayer player, Update update) {
        if (!editable(player)) return false;
        var server = player.serverLevel().getServer();
        var companion = Companions.personal(server) ? Companions.ownedBy(player) : StyleSync.shared(server);
        if (!StyleSync.update(server, CompanionWorld.id(player), CompanionWorld.host(server, player), companion, update)) return false;
        send(player, companion);
        return true;
    }

    static void send(ServerPlayer player, BoryaEntity companion) {
        Platform platform = Platform.get();
        if (!State.KIND.canSend(player)) return;
        var server = player.serverLevel().getServer();
        State state = StyleSync.changes(server, CompanionWorld.id(player), companion,
            editable(player), CompanionWorld.host(server, player));
        if (state != null) platform.sendToPlayer(player, state);
    }

    public record Update(String name, int skin, int scarf, int ears) implements WirePacket {
        public Update(String name, int skin, int scarf) { this(name, skin, scarf, -1); }

        private static final int WIRE_LIMIT = CompanionLooks.MAX_NAME * 2;
        public static final PacketKind<Update> KIND = new PacketKind<>(
            Update.class, McFriend.id("companion_style_update_v2"), (buf, packet) -> packet.write(buf), Update::read);

        @Override public PacketKind<?> kind() { return KIND; }

        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(name, WIRE_LIMIT);
            buf.writeByte(skin);
            buf.writeByte(scarf);
            if (ears != -1) buf.writeByte(ears);
        }
        static Update read(FriendlyByteBuf buf) {
            return new Update(buf.readUtf(WIRE_LIMIT), buf.readUnsignedByte(), buf.readByte(), buf.isReadable() ? buf.readUnsignedByte() : -1);
        }
    }

    public record State(String name, boolean named, int coat, int skin, int scarf, boolean editable, int ears) implements WirePacket {
        public State(String name, boolean named, int coat, int skin, int scarf, boolean editable) { this(name, named, coat, skin, scarf, editable, -1); }

        public static final PacketKind<State> KIND = new PacketKind<>(
            State.class, McFriend.id("companion_style_v2"), (buf, packet) -> packet.write(buf), State::read);

        @Override public PacketKind<?> kind() { return KIND; }

        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(name);
            buf.writeBoolean(named);
            buf.writeByte(coat);
            buf.writeByte(skin);
            buf.writeByte(scarf);
            buf.writeBoolean(editable);
            if (ears != -1) buf.writeByte(ears);
        }
        static State read(FriendlyByteBuf buf) {
            return new State(buf.readUtf(32767), buf.readBoolean(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readBoolean(), buf.isReadable() ? buf.readUnsignedByte() : -1);
        }
    }
}
