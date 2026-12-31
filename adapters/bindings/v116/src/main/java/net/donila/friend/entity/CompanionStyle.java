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
            context.execute(() -> update(context.player(), update)));

        Platform.get().events().useEntity((player, level, hand, target, hit) ->
            target instanceof BoryaEntity && player.getStackInHand(hand).getItem() == net.minecraft.item.Items.NAME_TAG
                ? net.minecraft.util.ActionResult.FAIL : net.minecraft.util.ActionResult.PASS);
        StyleSync.register();
    }

    private static boolean editable(ServerPlayerEntity player) {
        return Companions.connected(player) && player.isAlive() && !player.isSpectator();
    }

    static boolean update(ServerPlayerEntity player, Update update) {
        if (!editable(player)) return false;
        net.minecraft.server.MinecraftServer server = player.getServerWorld().getServer();
        BoryaEntity companion = Companions.personal(server) ? Companions.ownedBy(player) : StyleSync.shared(server);
        if (!StyleSync.update(server, CompanionWorld.id(player), CompanionWorld.host(server, player), companion, update)) return false;
        send(player, companion);
        return true;
    }

    static void send(ServerPlayerEntity player, BoryaEntity companion) {
        Platform platform = Platform.get();
        if (!platform.canSend(player, State.TYPE)) return;
        net.minecraft.server.MinecraftServer server = player.getServerWorld().getServer();
        State state = StyleSync.changes(server, CompanionWorld.id(player), companion,
            editable(player), CompanionWorld.host(server, player));
        if (state != null) platform.sendToPlayer(player, state);
    }

    public record Update(String name, int skin, int scarf, int ears) implements CustomPayload {
        public Update(String name, int skin, int scarf) { this(name, skin, scarf, -1); }

        public static final CustomPayload.Id<Update> TYPE = new CustomPayload.Id<>(McFriend.id("companion_style_update_v2"));
        public static final PacketCodec<PacketByteBuf, Update> CODEC = CustomPayload.codecOf(Update::write, Update::read);
        @Override public CustomPayload.Id<? extends CustomPayload> getId() { return TYPE; }
        public void write(PacketByteBuf buf) {
            buf.writeString(name);
            buf.writeByte(skin);
            buf.writeByte(scarf);
            if (ears != -1) buf.writeByte(ears);
        }
        static Update read(PacketByteBuf buf) {
            return new Update(buf.readString(CompanionLooks.MAX_NAME * 2), buf.readUnsignedByte(), buf.readByte(), buf.isReadable() ? buf.readUnsignedByte() : -1);
        }
    }

    public record State(String name, boolean named, int coat, int skin, int scarf, boolean editable, int ears) implements CustomPayload {
        public State(String name, boolean named, int coat, int skin, int scarf, boolean editable) { this(name, named, coat, skin, scarf, editable, -1); }

        public static final CustomPayload.Id<State> TYPE = new CustomPayload.Id<>(McFriend.id("companion_style_v2"));
        public static final PacketCodec<PacketByteBuf, State> CODEC = CustomPayload.codecOf(State::write, State::read);
        @Override public CustomPayload.Id<? extends CustomPayload> getId() { return TYPE; }
        public void write(PacketByteBuf buf) {
            buf.writeString(name);
            buf.writeBoolean(named);
            buf.writeByte(coat);
            buf.writeByte(skin);
            buf.writeByte(scarf);
            buf.writeBoolean(editable);
            if (ears != -1) buf.writeByte(ears);
        }
        static State read(PacketByteBuf buf) {
            return new State(buf.readString(32767), buf.readBoolean(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readBoolean(), buf.isReadable() ? buf.readUnsignedByte() : -1);
        }
    }
}
