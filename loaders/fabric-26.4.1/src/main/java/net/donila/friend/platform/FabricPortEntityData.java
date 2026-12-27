package net.donila.friend.platform;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.resources.Identifier;

public final class FabricPortEntityData {
    public static final EntityDataSerializer<CompoundTag> COMPOUND = new EntityDataSerializer<>() {
        @Override public StreamCodec<ByteBuf, CompoundTag> codec() {
            return ByteBufCodecs.COMPOUND_TAG;
        }
        @Override public CompoundTag copy(CompoundTag value) {
            return value.copy();
        }
    };

    /** Register on both logical sides before a face or speech entity can be spawned. */
    public static void initialize() {
        FabricEntityDataRegistry.register(Identifier.fromNamespaceAndPath("mcfriend", "compound"), COMPOUND);
    }

    private FabricPortEntityData() {}
}
