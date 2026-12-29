package net.donila.friend.task;

import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

final class EncounterProgress {
    private EncounterProgress() {}

    static Advancement find(ServerLevel level, ResourceLocation id) {
        return level.getServer().getAdvancements().getAdvancement(id);
    }
}
