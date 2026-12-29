package net.donila.friend.platform;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public interface WirePacket extends CustomPacketPayload {
    PacketKind<?> kind();

    @Override
    default Type<? extends CustomPacketPayload> type() {
        return kind().type;
    }
}
