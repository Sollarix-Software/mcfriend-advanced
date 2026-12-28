package net.donila.friend.module.emotecraft;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public final class EmotecraftBridge {
    private EmotecraftBridge() {}

    public static void register() { EmoteListener.register(); }

    static void play(EmotecraftModule module, MinecraftServer current, UUID playerId, UUID emote) {
        ServerPlayerEntity player = current.getPlayerManager().getPlayer(playerId);
        if (player != null) module.playerEmoted(player, emote);
    }
}
