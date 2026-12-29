package net.donila.friend.okno;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;

public record BoryaWindowOpen() implements WirePacket {
    public static final PacketKind<BoryaWindowOpen> KIND = new PacketKind<>(
        BoryaWindowOpen.class, McFriend.id("borya_window_open"), (buf, packet) -> {}, buf -> new BoryaWindowOpen());

    public PacketKind<?> kind() {
        return KIND;
    }
}
