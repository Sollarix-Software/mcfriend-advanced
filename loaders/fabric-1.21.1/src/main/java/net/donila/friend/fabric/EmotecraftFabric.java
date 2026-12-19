package net.donila.friend.fabric;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.module.FriendModules;
import net.donila.friend.module.emotecraft.EmotecraftModule;
import net.donila.friend.platform.Platform;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

final class EmotecraftFabric {
    private static final String EVENTS = "io.github.kosmx.emotes.api.events.server.ServerEmoteEvents";

    private final EmotecraftModule module = new EmotecraftModule();
    private volatile MinecraftServer server;

    static void register() {
        if (!Platform.get().isModLoaded(EmotecraftModule.ID)) return;
        EmotecraftModule.registerOptions();
        if (!FriendModules.option(EmotecraftModule.ID, true)) return;

        EmotecraftFabric integration = new EmotecraftFabric();
        try {
            integration.subscribe();
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            McFriend.LOGGER.warn("Could not register the Emotecraft server integration", error);
            return;
        }
        Platform.get().events().serverStarted(server -> integration.server = server);
        Platform.get().events().serverStopping(server -> integration.server = null);
        FriendModules.register(EmotecraftModule.ID, EmotecraftModule.ID, () -> integration.module);
    }

    private void subscribe() throws ReflectiveOperationException {
        // The published 1.21.1 JAR uses PlayerAnimator and a two-argument event.
        Class<?> listenerType = Class.forName(EVENTS + "$EmotePlayEvent");
        Class<?> animationType = Class.forName("dev.kosmx.playerAnim.core.data.KeyframeAnimation");
        Method callback = listenerType.getMethod("onEmotePlay", animationType, UUID.class);
        Method emoteId = animationType.getMethod("getUuid");
        var field = Class.forName(EVENTS).getField("EMOTE_PLAY");
        Object event = field.get(null);
        Object listener = Proxy.newProxyInstance(listenerType.getClassLoader(), new Class<?>[]{listenerType},
            (proxy, method, args) -> {
                if (method.equals(callback)) {
                    if (args[0] != null && args[1] instanceof UUID player
                            && emoteId.invoke(args[0]) instanceof UUID emote) {
                        this.onEmote(player, emote);
                    }
                    return null;
                }
                return switch (method.getName()) {
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "McFriend Emotecraft listener";
                    default -> throw new UnsupportedOperationException(method.getName());
                };
            });
        field.getType().getMethod("register", Object.class).invoke(event, listener);
    }

    private void onEmote(UUID playerId, UUID emote) {
        MinecraftServer current = this.server;
        if (current == null) return;
        current.execute(() -> {
            if (current != this.server) return;
            ServerPlayer player = current.getPlayerList().getPlayer(playerId);
            if (player != null) this.module.playerEmoted(player, emote);
        });
    }
}
