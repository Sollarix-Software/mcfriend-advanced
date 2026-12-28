package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.SettingsFile;

/** Stable network order and the local fallback used when no coat was stored on a companion. */
@ClientOnly
final class LocalCoats {
    static final String CONFIG_KEY = "borya.skin";
    private static final String[] KEYS = {"black", "ginger", "silver", "calico", "siamese", "tuxedo"};
    private static int selected = -1;

    private LocalCoats() {}

    static int count() { return KEYS.length; }
    static int index(int value) { return value >= 0 && value < count() ? value : 0; }
    static String key(int index) { return KEYS[index(index)]; }
    static String label(int index) { return "mcfriend.skin." + key(index); }

    static int byKey(String raw) {
        for (int i = 0; i < count(); i++) if (KEYS[i].equals(raw)) return i;
        return 0;
    }

    static void load() {
        String value = SettingsFile.client().get(CONFIG_KEY, key(0));
        selected = byKey(value);
        if (!key(selected).equals(value)) McFriend.LOGGER.warn("Unknown Borya skin '{}', using black", value);
    }

    static int selected() {
        if (selected < 0) load();
        return selected;
    }

    static void set(int id) { selected = index(id); }
    static void save() { SettingsFile.client().set(CONFIG_KEY, key(selected())); }

    static int cycle() {
        set(selected() + 1);
        save();
        return selected;
    }
}
