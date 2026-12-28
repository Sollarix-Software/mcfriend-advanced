package net.donila.friend.entity;

import net.donila.friend.mind.Settings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public abstract class AiStorage extends SavedData {
    private static final Factory<CompanionAi> FACTORY = new Factory<>(CompanionAi::new, AiStorage::load, null);
    private static final String NAME = "mcfriend_companion_ai";
    volatile boolean enabled;

    final void changed() { setDirty(); }

    private static CompanionAi load(CompoundTag tag, HolderLookup.Provider registries) {
        CompanionAi data = new CompanionAi();
        data.enabled = tag.getBoolean("Enabled");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("Enabled", enabled);
        return tag;
    }

    static CompanionAi open(ServerLevel level) {
        MinecraftServer server = level.getServer();
        var storage = level.getDataStorage();
        CompanionAi data = storage.get(FACTORY, NAME);
        if (data == null) {
            data = new CompanionAi();
            data.enabled = (Appearance.legacySave(server) || level.getGameTime() > 0) && Settings.get().enabled;
            data.changed();
            storage.set(NAME, data);
        }
        return data;
    }
}
