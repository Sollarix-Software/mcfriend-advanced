package net.donila.friend.platform;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;

public final class FabricPortEntityData {
    public static final EntityDataSerializer<CompoundTag> COMPOUND = new EntityDataSerializer<>() {
        @Override public StreamCodec<ByteBuf, CompoundTag> codec() {
            return ByteBufCodecs.COMPOUND_TAG;
        }
        @Override public CompoundTag copy(CompoundTag value) {
            return value.copy();
        }
    };

    static {
        EntityDataSerializers.registerSerializer(COMPOUND);
    }

    /** Register on both logical sides before a face or speech entity can be spawned. */
    public static void initialize() {}

    private FabricPortEntityData() {}
}
