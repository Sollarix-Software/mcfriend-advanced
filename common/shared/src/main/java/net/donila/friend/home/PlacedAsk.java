package net.donila.friend.home;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;

public record PlacedAsk(int radius) implements WirePacket {
    public static final PacketKind<PlacedAsk> KIND = new PacketKind<>(
        PlacedAsk.class, McFriend.id("placed_ask"), (buf, packet) -> packet.write(buf), PlacedAsk::read);

    @Override public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.radius);
    }

    public static PlacedAsk read(FriendlyByteBuf buf) {
        return new PlacedAsk(buf.readVarInt());
    }
}
