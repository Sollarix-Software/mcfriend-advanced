package net.donila.friend.debug;

import net.donila.friend.platform.WirePacket;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
public record TraceMode(boolean on) implements WirePacket {
    public static final PacketKind<TraceMode> KIND = new PacketKind<>(
        TraceMode.class, McFriend.id("trace_mode"), (buf, packet) -> packet.write(buf), TraceMode::read);

    @Override
    public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(this.on);
    }

    public static TraceMode read(FriendlyByteBuf buf) {
        return new TraceMode(buf.readBoolean());
    }
}
