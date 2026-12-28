package net.donila.friend.talk;


import net.donila.friend.platform.Network;
import net.donila.friend.McFriend;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
public record PrivateSpeech(int entityId, CompoundTag speech) implements Network.Payload {
    public static final ResourceLocation ID = McFriend.id("private_speech");
    public ResourceLocation id() {
        return ID;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeNbt(speech);
    }

    public static PrivateSpeech read(FriendlyByteBuf buf) {
        return new PrivateSpeech(buf.readVarInt(), java.util.Objects.requireNonNull(buf.readNbt()));
    }

    static boolean supported(net.minecraft.server.level.ServerPlayer player) {
        return net.donila.friend.platform.Platform.get().canSend(player, ID);
    }
}
