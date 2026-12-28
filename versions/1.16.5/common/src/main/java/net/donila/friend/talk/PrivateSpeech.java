/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.talk;

import net.donila.friend.McFriend;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.donila.friend.net.PacketCodec;
import net.donila.friend.net.CustomPayload;

public record PrivateSpeech(int entityId, NbtCompound speech) implements CustomPayload
{
    public static final CustomPayload.Id<PrivateSpeech> TYPE = new CustomPayload.Id(McFriend.id("private_speech"));
    public static final PacketCodec<PacketByteBuf, PrivateSpeech> CODEC = CustomPayload.codecOf(PrivateSpeech::write, PrivateSpeech::read);

    public CustomPayload.Id<? extends CustomPayload> getId() {
        return TYPE;
    }

    private void write(PacketByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeNbt(speech);
    }

    private static PrivateSpeech read(PacketByteBuf buf) {
        return new PrivateSpeech(buf.readVarInt(), java.util.Objects.requireNonNull(buf.readNbt()));
    }
}
