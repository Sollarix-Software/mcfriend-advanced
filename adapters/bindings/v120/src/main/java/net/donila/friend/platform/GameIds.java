package net.donila.friend.platform;

import net.minecraft.resources.ResourceLocation;

public final class GameIds {
    private GameIds() {}

    public static ResourceLocation vanilla(String path) {
        return new ResourceLocation("minecraft", path);
    }

    public static ResourceLocation named(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }
}
