package net.donila.friend.wheel;

import net.donila.friend.platform.WirePacket;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
public record WheelPick(String choice, long bed) implements WirePacket {
    public static final PacketKind<WheelPick> KIND = new PacketKind<>(
        WheelPick.class, McFriend.id("wheel_pick"), (buf, packet) -> packet.write(buf), WheelPick::read);

    @Override
    public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.choice);
        buf.writeLong(this.bed);
    }

    public static WheelPick read(FriendlyByteBuf buf) {
        return new WheelPick(buf.readUtf(), buf.readLong());
    }
}
