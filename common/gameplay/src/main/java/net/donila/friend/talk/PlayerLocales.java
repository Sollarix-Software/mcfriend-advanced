package net.donila.friend.talk;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;

/** Session-scoped locale per connected player. Invalid packets leave the previous choice intact. */
final class PlayerLocales {
    static final int MAX = 32;
    static final String DEFAULT = "ru_ru";
    private static final Map<UUID, String> languages = new ConcurrentHashMap<>();

    private PlayerLocales() {}

    static void remember(UUID player, String name, String language) {
        if (player == null || !Language.validLocale(language)) return;
        String locale = language.trim().toLowerCase(Locale.ROOT);
        if (!locale.equals(languages.put(player, locale))) {
            McFriend.LOGGER.info("Боря: язык игрока {} — {}", name, locale);
        }
    }

    static void forget(UUID player) {
        languages.remove(player);
    }

    static String code(UUID player) {
        return player == null ? DEFAULT : languages.getOrDefault(player, DEFAULT);
    }
}
