package net.donila.friend.debug;

import net.donila.friend.platform.WirePacket;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
public record HoldKeys(boolean forward, boolean sprint, boolean jump) implements WirePacket {
    public static final PacketKind<HoldKeys> KIND = new PacketKind<>(
        HoldKeys.class, McFriend.id("hold_keys"), (buf, packet) -> packet.write(buf), HoldKeys::read);

    @Override
    public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(this.forward);
        buf.writeBoolean(this.sprint);
        buf.writeBoolean(this.jump);
    }

    public static HoldKeys read(FriendlyByteBuf buf) {
        return new HoldKeys(buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
    }
}
