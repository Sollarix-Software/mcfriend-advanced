package net.donila.friend.home;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;

public record PlacedMarks(long[] cells) implements WirePacket {
    public static final PacketKind<PlacedMarks> KIND = new PacketKind<>(
        PlacedMarks.class, McFriend.id("placed_marks"), (buf, packet) -> packet.write(buf), PlacedMarks::read);

    @Override public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeLongArray(this.cells);
    }

    public static PlacedMarks read(FriendlyByteBuf buf) {
        return new PlacedMarks(buf.readLongArray());
    }
}
