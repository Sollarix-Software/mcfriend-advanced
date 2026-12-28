package net.donila.friend.talk;

import net.donila.friend.McFriend;
import net.donila.friend.platform.Network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record ChatReply(String speaker, String text) implements Network.Payload {
    public static final ResourceLocation ID = McFriend.id("chat_reply");
    public ResourceLocation id() { return ID; }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(speaker, 256);
        buf.writeUtf(text, 1024);
    }

    public static ChatReply read(FriendlyByteBuf buf) {
        return new ChatReply(buf.readUtf(256), buf.readUtf(1024));
    }
}
