package net.donila.friend.module.impostor;

import net.donila.friend.platform.CompanionTag;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

final class ImpostorStorage extends PersistentState {
    private static final String KEY = "mcfriend_impostor";
    ImpostorStory story;

    ImpostorStorage() { super(KEY); }

    static ImpostorStorage open(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(ImpostorStorage::new, KEY);
    }

    void changed() { markDirty(); }

    @Override public void fromTag(NbtCompound tag) {
        story = StoryCodec.read(new CompanionTag(tag));
    }

    @Override public NbtCompound writeNbt(NbtCompound tag) {
        StoryCodec.write(story, new CompanionTag(tag));
        return tag;
    }
}
