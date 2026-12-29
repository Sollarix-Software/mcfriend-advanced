package net.donila.friend.task;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;

public record CraftingTableShow(boolean on, boolean furnace) implements WirePacket {
    public static boolean supported(net.minecraft.server.level.ServerPlayer player) {
        return KIND.canSend(player);
    }

    public static final PacketKind<CraftingTableShow> KIND = new PacketKind<>(
        CraftingTableShow.class, McFriend.id("table_show"), (buf, packet) -> packet.write(buf), CraftingTableShow::read);

    @Override public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(this.on);
        buf.writeBoolean(this.furnace);
    }

    public static CraftingTableShow read(FriendlyByteBuf buf) {
        return new CraftingTableShow(buf.readBoolean(), buf.readBoolean());
    }
}
