package net.donila.friend.home;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;

public record BoryaBeds(long[] heads) implements WirePacket {
    public static final PacketKind<BoryaBeds> KIND = new PacketKind<>(
        BoryaBeds.class, McFriend.id("borya_beds"), (buf, packet) -> packet.write(buf), BoryaBeds::read);

    @Override public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeLongArray(this.heads);
    }

    public static BoryaBeds read(FriendlyByteBuf buf) {
        return new BoryaBeds(buf.readLongArray());
    }
}
