package net.donila.friend.platform;

import net.minecraft.resources.Identifier;

public final class ResourceIds {
    private ResourceIds() {}

    public static Identifier vanilla(String path) {
        return Identifier.withDefaultNamespace(path);
    }

    public static Identifier of(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }

    public static Identifier parse(String id) {
        return Identifier.parse(id);
    }
}
