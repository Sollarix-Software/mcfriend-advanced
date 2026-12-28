package net.donila.friend.entity;

import net.donila.friend.McFriend;
import net.donila.friend.platform.Platform;
import net.minecraft.server.level.ServerPlayer;
import net.donila.friend.platform.Network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class CompanionStyle {
    private CompanionStyle() {}

    public static void register() {
        Platform platform = Platform.get();
        platform.network().c2s(new Network.Type<>(Update.class, Update.ID, Update::read));
        platform.network().s2c(new Network.Type<>(State.class, State.ID, State::read));
        platform.network().onServer(Update.class, (update, context) ->
            context.execute(() -> update(context.player(), update.name(), update.skin())));
        StyleSync.register();
    }

    static boolean update(ServerPlayer player, String name, int skin) {
        if (!StyleSync.editable(Companions.connected(player), player.isAlive(), player.isSpectator())) return false;
        if (!StyleSync.update(player.serverLevel().getServer(), player.getUUID(), Companions.ownedBy(player), name, skin)) return false;
        send(player);
        return true;
    }

    public static void send(ServerPlayer player) {
        Platform platform = Platform.get();
        StyleSync.send(player.serverLevel().getServer(), player.getUUID(),
            () -> platform.canSend(player, State.ID),
            () -> Companions.ownedBy(player), state -> platform.sendToPlayer(player, state));
    }

    public record Update(String name, int skin) implements Network.Payload {
        public static final ResourceLocation ID = McFriend.id("companion_style_update");
        @Override public ResourceLocation id() { return ID; }
        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(name);
            buf.writeByte(skin);
        }
        static Update read(FriendlyByteBuf buf) {
            return new Update(buf.readUtf(CompanionLooks.MAX_NAME * 2), buf.readUnsignedByte());
        }
    }

    public record State(String name, boolean named, int coat, int skin) implements Network.Payload {
        public static final ResourceLocation ID = McFriend.id("companion_style");
        @Override public ResourceLocation id() { return ID; }
        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(name);
            buf.writeBoolean(named);
            buf.writeByte(coat);
            buf.writeByte(skin);
        }
        static State read(FriendlyByteBuf buf) {
            return new State(buf.readUtf(32767), buf.readBoolean(), buf.readByte(), buf.readByte());
        }
    }
}
