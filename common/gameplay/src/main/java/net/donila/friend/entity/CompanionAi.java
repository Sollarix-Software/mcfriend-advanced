package net.donila.friend.entity;

import net.donila.friend.platform.Platform;
import net.minecraft.server.MinecraftServer;

/** One active overworld per server. Publish the server and its data together to the client thread. */
public final class CompanionAi extends AiStorage {
    private static volatile CompanionAi current;
    private MinecraftServer server;
    private volatile Object session = new Object();

    /** Identity changes even when AI is switched off and back on during one request. */
    public static Object session(MinecraftServer server) {
        CompanionAi data = current;
        return data != null && data.server == server && data.enabled ? data.session : null;
    }

    public static void register() {
        Platform.get().events().worldLoad((server, level) -> {
            if (!CompanionWorld.overworld(level)) return;
            CompanionAi data = open(level);
            data.server = server;
            current = data;
        });
        Platform.get().events().serverStopped(server -> {
            CompanionAi data = current;
            if (data != null && data.server == server) current = null;
        });
    }

    public static boolean enabled(MinecraftServer server) {
        CompanionAi data = current;
        return data != null && data.server == server && data.enabled;
    }

    public static void setEnabled(MinecraftServer server, boolean enabled) {
        CompanionAi data = current;
        if (data != null && data.server == server && data.enabled != enabled) {
            data.session = new Object();
            data.enabled = enabled;
            data.changed();
        }
    }
}
