package net.donila.friend.entity;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;

public record WorldLoaded() implements WirePacket {
    public static final PacketKind<WorldLoaded> KIND = new PacketKind<>(
        WorldLoaded.class, McFriend.id("world_loaded"), (buf, packet) -> packet.write(buf), WorldLoaded::read);

    @Override public PacketKind<?> kind() { return KIND; }

    static void register() {
        KIND.c2s();
        KIND.onServer((sign, context) -> context.server().execute(() -> Appearance.loaded2(context.player())));
    }

    public void write(FriendlyByteBuf buf) {
    }

    public static WorldLoaded read(FriendlyByteBuf buf) {
        return new WorldLoaded();
    }
}
