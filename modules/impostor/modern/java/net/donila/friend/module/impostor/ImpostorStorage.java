package net.donila.friend.module.impostor;

import net.donila.friend.platform.CompanionTag;
import net.donila.friend.platform.SavedRecord;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;

final class ImpostorStorage extends SavedRecord {
    ImpostorStory story;

    static ImpostorStorage open(MinecraftServer server) {
        return fetch(server.overworld(), "mcfriend_impostor", ImpostorStorage::new, ImpostorStorage::read, false);
    }

    private static ImpostorStorage read(CompoundTag tag) {
        ImpostorStorage data = new ImpostorStorage();
        data.story = StoryCodec.read(new CompanionTag(tag));
        return data;
    }

    void changed() { setDirty(); }

    @Override public CompoundTag save(CompoundTag tag) {
        StoryCodec.write(story, new CompanionTag(tag));
        return tag;
    }
}
