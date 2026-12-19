package net.donila.friend.module.emotecraft;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.donila.friend.McFriend;

final class EmotecraftEvents {
    private static final String EVENTS = "io.github.kosmx.emotes.api.events.server.ServerEmoteEvents";

    private EmotecraftEvents() {}

    static boolean subscribe(BiConsumer<UUID, UUID> onEmote) {
        try {
            register(onEmote);
            McFriend.LOGGER.info("Emotecraft server integration ready");
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            McFriend.LOGGER.warn("Could not register the Emotecraft server integration", error);
            return false;
        }
    }

    private static void register(BiConsumer<UUID, UUID> onEmote) throws ReflectiveOperationException {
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
                        onEmote.accept(player, emote);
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
}
