package net.donila.friend.talk;

import net.donila.friend.platform.WirePacket;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
public record CarrySpeech(String text, String mood) implements WirePacket {
    public static final PacketKind<CarrySpeech> KIND = new PacketKind<>(
        CarrySpeech.class, McFriend.id("carry_speech"), (buf, packet) -> packet.write(buf), CarrySpeech::read);

    @Override
    public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(text);
        buf.writeUtf(mood);
    }

    public static CarrySpeech read(FriendlyByteBuf buf) {
        return new CarrySpeech(buf.readUtf(32767), buf.readUtf(32767));
    }
}
