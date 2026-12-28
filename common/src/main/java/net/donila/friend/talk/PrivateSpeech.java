package net.donila.friend.talk;

import net.donila.friend.McFriend;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record PrivateSpeech(int entityId, CompoundTag speech) implements CustomPacketPayload {
    public static final Type<PrivateSpeech> TYPE = new Type<>(McFriend.id("private_speech"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PrivateSpeech> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, PrivateSpeech::entityId, ByteBufCodecs.COMPOUND_TAG, PrivateSpeech::speech, PrivateSpeech::new);

    @Override public Type<PrivateSpeech> type() { return TYPE; }

    static boolean supported(net.minecraft.server.level.ServerPlayer player) {
        return net.donila.friend.platform.Platform.get().canSend(player, TYPE);
    }
}
