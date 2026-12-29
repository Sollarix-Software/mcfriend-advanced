package net.donila.friend.entity;

import net.donila.friend.mind.Settings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.donila.friend.platform.SavedRecord;

public abstract class AiStorage extends SavedRecord {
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

    // Loading level.dat is distinct from creating a world, even at game time zero.
    // The other save convention uses the first-arrival record and elapsed time.
    static boolean inheritConfig(boolean useCreationMarker, CompanionMode.Choice choice, long gameTime,
                                 java.util.function.BooleanSupplier alreadyDecided) {
        if (useCreationMarker) return choice == CompanionMode.Choice.EXISTING;
        return gameTime > 0 || alreadyDecided.getAsBoolean();
    }

    private static CompanionAi create(ServerLevel level) {
        CompanionAi data = new CompanionAi();
        if (inheritConfig(ArrivalHooks.POLICY.useCreationMarker, CompanionWorld.choice(level.getServer()),
                level.getGameTime(), () -> Appearance.legacySave(level.getServer()))) {
            data.enabled = Settings.get().enabled;
        }
        data.changed();
        return data;
    }

    static CompanionAi open(ServerLevel level) {
        return fetch(level, NAME, () -> create(level), AiStorage::load, false);
    }
}
