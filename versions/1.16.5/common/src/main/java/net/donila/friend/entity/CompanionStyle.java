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
            context.execute(() -> update(context.player(), update.name(), update.skin())));
        StyleSync.register();
    }

    static boolean update(ServerPlayerEntity player, String name, int skin) {
        if (!StyleSync.editable(Companions.connected(player), player.isAlive(), player.isSpectator())) return false;
        if (!StyleSync.update(player.getServerWorld().getServer(), player.getUuid(), Companions.ownedBy(player), name, skin)) return false;
        send(player);
        return true;
    }

    public static void send(ServerPlayerEntity player) {
        Platform platform = Platform.get();
        StyleSync.send(player.getServerWorld().getServer(), player.getUuid(),
            () -> platform.canSend(player, State.TYPE),
            () -> Companions.ownedBy(player), state -> platform.sendToPlayer(player, state));
    }

    public record Update(String name, int skin) implements CustomPayload {
        public static final CustomPayload.Id<Update> TYPE = new CustomPayload.Id<>(McFriend.id("companion_style_update"));
        public static final PacketCodec<PacketByteBuf, Update> CODEC = CustomPayload.codecOf(Update::write, Update::read);
        @Override public CustomPayload.Id<? extends CustomPayload> getId() { return TYPE; }
        public void write(PacketByteBuf buf) {
            buf.writeString(name);
            buf.writeByte(skin);
        }
        static Update read(PacketByteBuf buf) {
            return new Update(buf.readString(CompanionLooks.MAX_NAME * 2), buf.readUnsignedByte());
        }
    }

    public record State(String name, boolean named, int coat, int skin) implements CustomPayload {
        public static final CustomPayload.Id<State> TYPE = new CustomPayload.Id<>(McFriend.id("companion_style"));
        public static final PacketCodec<PacketByteBuf, State> CODEC = CustomPayload.codecOf(State::write, State::read);
        @Override public CustomPayload.Id<? extends CustomPayload> getId() { return TYPE; }
        public void write(PacketByteBuf buf) {
            buf.writeString(name);
            buf.writeBoolean(named);
            buf.writeByte(coat);
            buf.writeByte(skin);
        }
        static State read(PacketByteBuf buf) {
            return new State(buf.readString(32767), buf.readBoolean(), buf.readByte(), buf.readByte());
        }
    }
}
