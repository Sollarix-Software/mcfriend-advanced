package net.donila.friend.entity;

import net.donila.friend.mind.Settings;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

public abstract class AiStorage extends PersistentState {
    private static final String NAME = "mcfriend_companion_ai";
    volatile boolean enabled;

    final void changed() { markDirty(); }

    protected AiStorage() { super(NAME); }

    @Override
    public void fromTag(NbtCompound tag) {
        enabled = tag.getBoolean("Enabled");
    }

    @Override
    public NbtCompound writeNbt(NbtCompound tag) {
        tag.putBoolean("Enabled", enabled);
        return tag;
    }

    private static CompanionAi create(MinecraftServer server) {
        CompanionAi data = new CompanionAi();
        if (CompanionWorld.choice(server) == CompanionMode.Choice.EXISTING) {
            data.enabled = Settings.get().enabled;
        }
        data.markDirty();
        return data;
    }

    static CompanionAi open(ServerWorld level) {
        MinecraftServer server = level.getServer();
        return level.getPersistentStateManager().getOrCreate(() -> create(server), NAME);
    }
}
