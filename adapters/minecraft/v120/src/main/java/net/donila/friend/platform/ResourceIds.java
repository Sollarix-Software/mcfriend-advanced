package net.donila.friend.platform;

import net.minecraft.resources.ResourceLocation;

public final class ResourceIds {
    private ResourceIds() {}

    public static ResourceLocation vanilla(String path) {
        return new ResourceLocation("minecraft", path);
    }

    public static ResourceLocation of(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }

    public static ResourceLocation parse(String id) {
        return new ResourceLocation(id);
    }
}
