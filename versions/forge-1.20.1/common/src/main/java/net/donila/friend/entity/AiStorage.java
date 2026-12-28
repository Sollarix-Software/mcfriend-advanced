package net.donila.friend.entity;

import net.donila.friend.mind.Settings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public abstract class AiStorage extends SavedData {
    private static final String NAME = "mcfriend_companion_ai";
    volatile boolean enabled;

    final void changed() { setDirty(); }

    private static CompanionAi load(CompoundTag tag) {
        CompanionAi data = new CompanionAi();
        data.enabled = tag.getBoolean("Enabled");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Enabled", enabled);
        return tag;
    }

    private static CompanionAi create(MinecraftServer server) {
        CompanionAi data = new CompanionAi();
        if (CompanionWorld.choice(server) == CompanionMode.Choice.EXISTING) {
            data.enabled = Settings.get().enabled;
        }
        data.setDirty();
        return data;
    }

    static CompanionAi open(ServerLevel level) {
        MinecraftServer server = level.getServer();
        return level.getDataStorage().computeIfAbsent(AiStorage::load, () -> create(server), NAME);
    }
}
