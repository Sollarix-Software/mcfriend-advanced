package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ПравкаНавыков(CompoundTag данные) implements CustomPacketPayload {
    public static final Type<ПравкаНавыков> TYPE = new Type<>(McFriend.id("skills_edit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ПравкаНавыков> CODEC =
            StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, ПравкаНавыков::данные, ПравкаНавыков::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
