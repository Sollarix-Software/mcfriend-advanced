package net.donila.friend.talk;

import net.donila.friend.platform.WirePacket;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;

public record ChatReply(String speaker, String text) implements WirePacket {
    public static final PacketKind<ChatReply> KIND = new PacketKind<>(
        ChatReply.class, McFriend.id("chat_reply"), (buf, packet) -> packet.write(buf), ChatReply::read);

    @Override
    public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(speaker, 256);
        buf.writeUtf(text, 1024);
    }

    public static ChatReply read(FriendlyByteBuf buf) {
        return new ChatReply(buf.readUtf(256), buf.readUtf(1024));
    }
}
