package net.donila.friend.entity;

import net.donila.friend.mind.Settings;
import net.donila.friend.platform.Platform;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public final class CompanionAi extends SavedData {
    private static final Factory<CompanionAi> FACTORY = new Factory<>(CompanionAi::new, CompanionAi::load, null);
    private static final String NAME = "mcfriend_companion_ai";
    private static volatile MinecraftServer running;
    private static volatile CompanionAi current;
    private volatile boolean enabled;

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

    public static void register() {
        Platform.get().events().worldLoad((server, level) -> {
            if (level.dimension() != Level.OVERWORLD) return;
            var storage = level.getDataStorage();
            CompanionAi data = storage.get(FACTORY, NAME);
            if (data == null) {
                data = new CompanionAi();
                data.enabled = (Appearance.legacySave(server) || level.getGameTime() > 0) && Settings.get().enabled;
                data.setDirty();
                storage.set(NAME, data);
            }
            running = server;
            current = data;
        });
        Platform.get().events().serverStopped(server -> {
            running = null;
            current = null;
        });
    }

    public static boolean enabled(MinecraftServer server) {
        CompanionAi data = current;
        return running == server && data != null && data.enabled;
    }

    public static void setEnabled(MinecraftServer server, boolean enabled) {
        CompanionAi data = current;
        if (running == server && data != null) {
            data.enabled = enabled;
            data.setDirty();
        }
    }
}
