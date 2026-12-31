package net.donila.friend.client;

import net.donila.friend.entity.CompanionStyle;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.donila.friend.settings.SettingsFile;

@ClientOnly
public final class CompanionProfile extends ProfilePlatform {
    private static CompanionStyle.State current;

    private CompanionProfile() {}

    static SettingsFlow draft() {
        return new SettingsFlow(account(), key -> SettingsFile.client().get(key, null), localSkin());
    }

    public static void register() {
        listen(state -> {
            current = state;
            if (!state.editable() || !canUpdate()) return;
            SettingsFlow profile = draft();
            if (profile.saved()) {
                Platform.get().sendToServer(new CompanionStyle.Update(profile.name, profile.skin, profile.scarf, profile.ears));
            }
        });
        Platform.get().client().playDisconnect((player, client) -> current = null);
    }

    public static boolean available() { return current != null; }
    public static String name() { return current == null ? "" : current.name(); }

    public static int skin() {
        return current == null || current.skin() < 0 ? localSkin() : current.skin();
    }

    public static void applyPreview(net.donila.friend.entity.BoryaEntity doll) {
        if (current == null || doll == null) return;
        doll.previewStyle(current.coat(), current.skin(), current.scarf());
        doll.previewEars(current.ears(), net.donila.friend.entity.EarStyle.IDLE);
    }
}
