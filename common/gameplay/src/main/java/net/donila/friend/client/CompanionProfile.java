package net.donila.friend.client;

import net.donila.friend.entity.CompanionStyle;
import net.donila.friend.entity.EarStyle;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;

@ClientOnly
public final class CompanionProfile extends ProfilePlatform {
    private static CompanionStyle.State current;

    private CompanionProfile() {}

    public static void register() {
        listen(state -> {
            current = state;
            ModSettingsScreen.companionAvailable(available() && !state.named());
        });
        Platform.get().client().playDisconnect((player, client) -> {
            current = null;
            ModSettingsScreen.companionDisconnected();
        });
    }

    public static boolean available() {
        return current != null && (current.options() == -1 || (current.options() & EarStyle.READ_ONLY) == 0);
    }

    static boolean locallySelectable() { return current == null || current.skin() < 0; }

    static int coat() { return current == null ? -1 : current.coat(); }

    static int ears() {
        return current == null || current.options() == -1 ? EarStyle.NONE : EarStyle.ears(current.options());
    }

    static int scarf() {
        return current == null || current.options() == -1 ? -1 : EarStyle.scarf(current.options() & ~EarStyle.READ_ONLY);
    }

    public static String name() {
        return current == null ? "" : current.name();
    }

    public static int skin() {
        return current == null || current.skin() < 0 ? localSkin() : current.skin();
    }

    public static void applyPreview(net.donila.friend.entity.BoryaEntity doll) {
        if (current == null || doll == null) return;
        doll.previewCoat(current.coat(), current.skin());
        doll.previewStyle(ears(), scarf(), EarStyle.IDLE);
    }

    public static void update(String name, int skin) {
        update(name, skin, -1);
    }

    static void update(String name, int skin, int options) {
        if (available() && canUpdate()) {
            Platform.get().sendToServer(new CompanionStyle.Update(name, skin, options));
        }
    }
}
