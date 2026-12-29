package net.donila.friend.debug;

import net.donila.friend.platform.WirePacket;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.McFriend;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
public record BoxReport(boolean hasA, BlockPos a, boolean hasB, BlockPos b) implements WirePacket {
    public static final PacketKind<BoxReport> KIND = new PacketKind<>(
        BoxReport.class, McFriend.id("box"), (buf, packet) -> packet.write(buf), BoxReport::read);

    public static BoxReport none() {
        return new BoxReport(false, BlockPos.ZERO, false, BlockPos.ZERO);
    }

    @Override
    public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasA);
        buf.writeBlockPos(this.a);
        buf.writeBoolean(this.hasB);
        buf.writeBlockPos(this.b);
    }

    public static BoxReport read(FriendlyByteBuf buf) {
        return new BoxReport(buf.readBoolean(), buf.readBlockPos(), buf.readBoolean(), buf.readBlockPos());
    }
}
