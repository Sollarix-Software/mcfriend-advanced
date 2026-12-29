package net.donila.friend.debug;

import net.donila.friend.platform.WirePacket;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
public record ChiselMode(boolean on) implements WirePacket {
    public static final PacketKind<ChiselMode> KIND = new PacketKind<>(
        ChiselMode.class, McFriend.id("chisel_mode"), (buf, packet) -> packet.write(buf), ChiselMode::read);

    @Override
    public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(this.on);
    }

    public static ChiselMode read(FriendlyByteBuf buf) {
        return new ChiselMode(buf.readBoolean());
    }
}
