package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Platform;
import net.donila.friend.entity.WorldLoaded;
import net.minecraft.client.Minecraft;

@ClientOnly
public final class ClientWorldLoaded {
    private ClientWorldLoaded() {}

    static boolean supported() {
        return Platform.get().canSendToServer(WorldLoaded.channel());
    }

    public static void tick(Minecraft game) {
        ClientPresence.ready(game.player == null ? null : game.level, game.screen == null);
    }
}
