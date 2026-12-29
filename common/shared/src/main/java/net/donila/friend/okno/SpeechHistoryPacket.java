package net.donila.friend.okno;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.nbt.CompoundTag;

public record SpeechHistoryPacket(CompoundTag data) implements WirePacket {
    public static final PacketKind<SpeechHistoryPacket> KIND = new PacketKind<>(
        SpeechHistoryPacket.class, McFriend.id("speech_history"), SpeechHistoryPacket::writePacket, SpeechHistoryPacket::readPacket);

    public static void writePacket(FriendlyByteBuf buf, SpeechHistoryPacket packet) {
        buf.writeNbt(packet.data);
    }

    public static SpeechHistoryPacket readPacket(FriendlyByteBuf buf) {
        return new SpeechHistoryPacket(buf.readNbt());
    }

    public PacketKind<?> kind() {
        return KIND;
    }
}
