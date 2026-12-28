package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import net.minecraft.client.Minecraft;

@ClientOnly
public final class WalkerWatch {
    private WalkerWatch() {}

    public static void tick(Minecraft client) {
        WalkerCadence.update(client.level == null ? null : client.level.entitiesForRendering());
    }
}
