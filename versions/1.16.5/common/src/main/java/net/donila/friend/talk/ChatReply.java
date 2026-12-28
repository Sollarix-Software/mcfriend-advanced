package net.donila.friend.talk;

import net.donila.friend.McFriend;
import net.donila.friend.net.CustomPayload;
import net.donila.friend.net.PacketCodec;
import net.minecraft.network.PacketByteBuf;

public record ChatReply(String speaker, String text) implements CustomPayload {
    public static final CustomPayload.Id<ChatReply> TYPE = new CustomPayload.Id<>(McFriend.id("chat_reply"));
    public static final PacketCodec<PacketByteBuf, ChatReply> CODEC = CustomPayload.codecOf(ChatReply::write, ChatReply::read);

    public CustomPayload.Id<? extends CustomPayload> getId() { return TYPE; }

    public void write(PacketByteBuf buf) {
        // 1.16.5 limits encoded bytes on write and UTF-16 units on read.
        buf.writeString(speaker, 256 * 3);
        buf.writeString(text, 1024 * 3);
    }

    private static ChatReply read(PacketByteBuf buf) {
        return new ChatReply(buf.readString(256), buf.readString(1024));
    }
}
