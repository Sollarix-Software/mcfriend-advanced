package net.donila.friend.client;

import net.donila.friend.entity.CompanionStyle;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;

@ClientOnly
public final class CompanionProfile extends ProfilePlatform {
    private static CompanionStyle.State current;

    private CompanionProfile() {}

    public static void register() {
        listen(state -> {
            current = state;
            ModSettingsScreen.companionAvailable(!state.named());
        });
        Platform.get().client().playDisconnect((player, client) -> {
            current = null;
            ModSettingsScreen.companionDisconnected();
        });
    }

    public static boolean available() {
        return current != null;
    }

    public static String name() {
        return current == null ? "" : current.name();
    }

    public static int skin() {
        return current == null || current.skin() < 0 ? localSkin() : current.skin();
    }

    public static void applyPreview(net.donila.friend.entity.BoryaEntity doll) {
        if (current != null && doll != null) doll.previewCoat(current.coat(), current.skin());
    }

    public static void update(String name, int skin) {
        if (available() && canUpdate()) {
            Platform.get().sendToServer(new CompanionStyle.Update(name, skin));
        }
    }
}
