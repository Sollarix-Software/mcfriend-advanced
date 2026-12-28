package net.donila.friend.task;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

final class EncounterProgress {
    private EncounterProgress() {}

    static boolean done(ServerLevel level, ServerPlayer player, String encounter) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("watching", "main/" + encounter);
        var advancement = level.getServer().getAdvancements().get(id);
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }
}
