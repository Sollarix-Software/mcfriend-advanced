package net.donila.friend.module.emotecraft;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class EmotecraftBridge {
    private EmotecraftBridge() {}

    public static void register() { EmoteListener.register(); }

    static void play(EmotecraftModule module, MinecraftServer current, UUID playerId, UUID emote) {
        ServerPlayer player = current.getPlayerList().getPlayer(playerId);
        if (player != null) module.playerEmoted(player, emote);
    }
}
