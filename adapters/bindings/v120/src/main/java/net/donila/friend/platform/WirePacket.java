package net.donila.friend.platform;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public interface WirePacket extends Network.Payload {
    PacketKind<?> kind();

    @Override
    default ResourceLocation id() {
        return kind().type.id();
    }

    @Override
    default void write(FriendlyByteBuf buf) {
        kind().encode(buf, this);
    }
}
