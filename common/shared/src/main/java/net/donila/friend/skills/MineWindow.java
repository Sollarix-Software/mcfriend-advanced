package net.donila.friend.skills;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;

public record MineWindow() implements WirePacket {
    public static boolean supported(net.minecraft.server.level.ServerPlayer player) {
        return KIND.canSend(player);
    }

    public static void open(net.minecraft.server.level.ServerPlayer player) {
        SkillSync.openMineWindow(player);
    }

    public static final PacketKind<MineWindow> KIND = new PacketKind<>(
        MineWindow.class, McFriend.id("mine_window_open"), (buf, packet) -> packet.write(buf), MineWindow::read);

    @Override public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
    }

    public static MineWindow read(FriendlyByteBuf buf) {
        return new MineWindow();
    }
}
