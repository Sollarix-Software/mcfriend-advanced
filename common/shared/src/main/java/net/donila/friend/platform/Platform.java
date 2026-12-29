package net.donila.friend.platform;

import java.nio.file.Path;

/**
 * Everything the shared code needs from the mod loader.
 *
 * <p>The shared sources ({@code common/}) never import a loader API. Each loader project
 * installs its own implementation once, at the very start of its entrypoint, and the rest
 * of the mod talks to {@link #get()}. That is what lets the same code be compiled by both
 * the Fabric and the Forge build.
 */
public interface Platform extends PlatformTransport {

    /** Directory the game was started from; the mod keeps its own files below it. */
    Path gameDir();

    /** True in a dev environment (runClient / IDE), false in a shipped instance. */
    boolean isDevelopment();

    /** True when another mod with this id is present. */
    boolean isModLoaded(String modId);

    /** Directory the loader keeps config files in. */
    Path configDir();

    /** Human-readable version of this mod, or {@code "?"} when the loader cannot tell. */
    String modVersion();

    /** Packet registration and delivery. */
    Network network();

    /** Server game events. */
    Events events();

    /** Loader-side registrations. */
    Registry registry();

    /** Client-side services; only reachable from {@link ClientOnly} code. */
    Client client();

    /** Return false when a loader declined the packet before handing it to the network. */
    default boolean submitRequest(WirePacket packet) {
        sendToServer(packet);
        return true;
    }

    static Platform get() {
        Platform platform = Holder.INSTANCE;
        if (platform == null) {
            throw new IllegalStateException("no Platform installed - the loader entrypoint must call Platform.install() first");
        }
        return platform;
    }

    static void install(Platform platform) {
        Holder.INSTANCE = platform;
    }

    /** Holder keeps the mutable static out of the interface itself. */
    final class Holder {
        private static Platform INSTANCE;

        private Holder() {
        }
    }
}
