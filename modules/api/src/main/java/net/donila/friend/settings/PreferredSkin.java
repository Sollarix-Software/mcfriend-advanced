package net.donila.friend.settings;

import net.donila.friend.McFriend;

/**
 * Preferred coat, ids 0..5.
 * Stored as {@code borya.skin=<key>} in mcfriend-client.properties.
 * When {@code BoryaSkins} from #154 is on main, the menu should call {@code set} then {@code save} there
 * and this class can go away.
 */
public final class PreferredSkin {
    public static final String KEY = "borya.skin";
    private static final String[] COATS = {"black", "ginger", "silver", "calico", "siamese", "tuxedo"};
    private static int selected = -1;

    private PreferredSkin() {
    }

    public static int get() {
        if (selected < 0) selected = stored();
        return selected;
    }

    public static String key() {
        return COATS[get()];
    }

    /** Changes the choice in memory. Call {@link #save()} to write the file. */
    public static void set(int id) {
        selected = Math.floorMod(id, COATS.length);
    }

    /** Writes {@code borya.skin=<key>} to the client config. */
    public static void save() {
        SettingsFile.client().set(KEY, COATS[get()]);
    }

    private static int stored() {
        String raw = SettingsFile.client().get(KEY, COATS[0]);
        for (int i = 0; i < COATS.length; i++) {
            if (COATS[i].equals(raw)) return i;
        }
        McFriend.LOGGER.warn("Unknown Borya skin '{}', using black", raw);
        return 0;
    }
}
