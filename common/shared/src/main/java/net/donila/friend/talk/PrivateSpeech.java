package net.donila.friend.talk;

import net.donila.friend.platform.WirePacket;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.McFriend;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
public record PrivateSpeech(int entityId, CompoundTag speech) implements WirePacket {
    public static final PacketKind<PrivateSpeech> KIND = new PacketKind<>(
        PrivateSpeech.class, McFriend.id("private_speech"), (buf, packet) -> packet.write(buf), PrivateSpeech::read);

    @Override
    public PacketKind<?> kind() { return KIND; }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeNbt(speech);
    }

    public static PrivateSpeech read(FriendlyByteBuf buf) {
        return new PrivateSpeech(buf.readVarInt(), java.util.Objects.requireNonNull(buf.readNbt()));
    }

    static boolean supported(net.minecraft.server.level.ServerPlayer player) {
        return KIND.canSend(player);
    }
}
