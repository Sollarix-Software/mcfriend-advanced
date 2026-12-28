package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Platform;
import net.donila.friend.entity.WorldLoaded;
import net.minecraft.client.MinecraftClient;

@ClientOnly
public final class ClientWorldLoaded {
    private ClientWorldLoaded() {}

    static boolean supported() {
        return Platform.get().canSendToServer(WorldLoaded.TYPE);
    }

    public static void tick(MinecraftClient game) {
        ClientPresence.ready(game.player == null ? null : game.world, game.currentScreen == null);
    }
}
