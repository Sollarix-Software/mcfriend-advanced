package net.donila.friend.skills;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public abstract class SkillPackets {
    static CompoundTag readPresentation(java.nio.file.Path path) throws java.io.IOException {
        return net.minecraft.nbt.NbtIo.read(path.toFile());
    }

    static void writePresentation(CompoundTag tag, java.nio.file.Path path) throws java.io.IOException {
        net.minecraft.nbt.NbtIo.write(tag, path.toFile());
    }

    static SkillSnapshot readSnapshot(FriendlyByteBuf buf) {
        return new SkillSnapshot(buf.readVarInt(), buf.readNbt());
    }

    static void writeSnapshot(FriendlyByteBuf buf, SkillSnapshot snapshot) {
        buf.writeVarInt(snapshot.answered());
        buf.writeNbt(snapshot.data());
    }
}
