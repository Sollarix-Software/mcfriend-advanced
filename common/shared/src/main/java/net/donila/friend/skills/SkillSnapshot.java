package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/** Only the request-counter protocol prefixes the skill data with an acknowledgement. */
public record SkillSnapshot(int answered, CompoundTag data) implements WirePacket {
    public static final PacketKind<SkillSnapshot> KIND = new PacketKind<>(
        SkillSnapshot.class, McFriend.id("skills_snapshot"), SkillPackets::writeSnapshot, SkillPackets::readSnapshot);

    public SkillSnapshot {
        if (answered < 0 || data == null) throw new io.netty.handler.codec.DecoderException("Invalid skill snapshot");
    }

    @Override public PacketKind<?> kind() { return KIND; }
    public void write(FriendlyByteBuf buf) { SkillPackets.writeSnapshot(buf, this); }
}
