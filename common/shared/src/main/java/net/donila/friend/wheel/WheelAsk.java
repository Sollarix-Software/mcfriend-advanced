package net.donila.friend.wheel;

import net.donila.friend.platform.WirePacket;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
public record WheelAsk(long look) implements WirePacket {
    public static final long NOWHERE = Long.MIN_VALUE;
    public static final PacketKind<WheelAsk> KIND = new PacketKind<>(
        WheelAsk.class, McFriend.id("wheel_ask"), (buf, packet) -> packet.write(buf), WheelAsk::read);

    @Override
    public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeLong(this.look);
    }

    public static WheelAsk read(FriendlyByteBuf buf) {
        return new WheelAsk(buf.readLong());
    }
}
