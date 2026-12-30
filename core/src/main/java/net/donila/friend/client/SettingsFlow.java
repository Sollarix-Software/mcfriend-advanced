package net.donila.friend.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.entity.EarStyle;

/** The title screen has no world. Never seed the account profile from the last server visited. */
final class SettingsFlow {
    enum View { APPEARANCE, SPEECH, GLOW, BEHAVIOR, AI, INTEGRATIONS, GUIDE }

    View view = View.APPEARANCE;
    private View lastSettings = View.SPEECH;
    private final String prefix;
    private final boolean saved;
    private boolean edited;
    String name = "";
    int skin;
    int scarf = -1;
    int ears = EarStyle.AUTO;

    SettingsFlow(UUID account, Function<String, String> read, int fallbackSkin) {
        prefix = "profile." + account + ".";
        skin = fallbackSkin;
        saved = load(read);
    }

    private boolean load(Function<String, String> read) {
        String storedName = read.apply(prefix + "name");
        if (storedName == null) return false;
        try {
            int storedSkin = Integer.parseInt(read.apply(prefix + "skin"));
            int storedScarf = Integer.parseInt(read.apply(prefix + "scarf"));
            if (!CompanionLooks.valid(storedName, storedSkin, storedScarf)) return false;
            // Older profiles never selected a pair and must keep the original silhouette.
            String earKey = read.apply(prefix + "ears");
            if (earKey == null) ears = EarStyle.NONE;
            else {
                try {
                    int storedEars = Integer.parseInt(earKey);
                    ears = EarStyle.valid(storedEars) ? storedEars : EarStyle.NONE;
                } catch (NumberFormatException invalid) {
                    ears = EarStyle.NONE;
                }
            }
            name = storedName;
            skin = storedSkin;
            scarf = storedScarf;
            return true;
        } catch (NumberFormatException invalid) {
            return false;
        }
    }

    void open(View page) {
        view = page;
        if (page != View.APPEARANCE) lastSettings = page;
    }

    View settings() { return lastSettings; }
    boolean saved() { return saved; }
    boolean saveProfile() { return edited; }
    void rename(String value) { name = value; edited = true; }
    void skin(int value) { skin = value; edited = true; }
    void scarf(int value) { scarf = value; edited = true; }

    void ears(int value) { ears = value; edited = true; }

    void reset() {
        rename("");
        skin = 0;
        scarf = -1;
        ears = EarStyle.AUTO;
    }

    Map<String, String> values() {
        Map<String, String> values = new HashMap<>();
        values.put(prefix + "name", CompanionLooks.strip(name));
        values.put(prefix + "skin", Integer.toString(skin));
        values.put(prefix + "scarf", Integer.toString(scarf));
        values.put(prefix + "ears", Integer.toString(ears));
        return values;
    }
}
