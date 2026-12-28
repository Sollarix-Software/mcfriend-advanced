package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import net.minecraft.client.MinecraftClient;

@ClientOnly
public final class WalkerWatch {
    private WalkerWatch() {}

    public static void tick(MinecraftClient client) {
        WalkerCadence.update(client.world == null ? null : client.world.getEntities());
    }
}
