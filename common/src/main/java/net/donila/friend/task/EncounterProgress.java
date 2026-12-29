package net.donila.friend.task;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

final class EncounterProgress {
    private EncounterProgress() {}

    static AdvancementHolder find(ServerLevel level, ResourceLocation id) {
        return level.getServer().getAdvancements().get(id);
    }
}
