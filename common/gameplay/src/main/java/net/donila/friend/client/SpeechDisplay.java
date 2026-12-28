package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.SettingsFile;

/** The chat packet and the entity's caption can arrive in either order. */
@ClientOnly
public abstract class SpeechDisplay {
    public enum Where { ABOVE_HEAD, ABOVE_INVENTORY, AND_THERE_AND_THERE, CHAT }
    static Where where = Where.ABOVE_INVENTORY;

    public static void loadSettings() {
        try {
            where = Where.valueOf(SettingsFile.client().get("speech.position", Where.ABOVE_INVENTORY.name()));
        } catch (IllegalArgumentException ignored) {
            where = Where.ABOVE_INVENTORY;
        }
    }

    public static Where where() { return where; }

    public static void where(Where choice) {
        where = choice;
        SettingsFile.client().set("speech.position", choice.name());
    }

    static boolean chat() { return where == Where.CHAT || where == Where.AND_THERE_AND_THERE; }
    static boolean head() { return where == Where.ABOVE_HEAD || where == Where.AND_THERE_AND_THERE; }
    static boolean caption(boolean reply) { return where != Where.CHAT || !reply; }
}
