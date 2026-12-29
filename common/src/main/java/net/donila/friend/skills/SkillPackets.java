package net.donila.friend.skills;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;

public abstract class SkillPackets {
    static CompoundTag readPresentation(java.nio.file.Path path) throws java.io.IOException {
        return net.minecraft.nbt.NbtIo.read(path);
    }

    static void writePresentation(CompoundTag tag, java.nio.file.Path path) throws java.io.IOException {
        net.minecraft.nbt.NbtIo.write(tag, path);
    }

    static SkillSnapshot readSnapshot(FriendlyByteBuf buf) {
        return new SkillSnapshot(0, ByteBufCodecs.COMPOUND_TAG.decode(buf));
    }

    static void writeSnapshot(FriendlyByteBuf buf, SkillSnapshot snapshot) {
        ByteBufCodecs.COMPOUND_TAG.encode(buf, snapshot.data());
    }
}
