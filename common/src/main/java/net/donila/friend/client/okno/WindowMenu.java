package net.donila.friend.client.okno;

import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Platform;
import net.donila.friend.okno.BoryaWindow;

@ClientOnly
final class WindowMenu {
    private WindowMenu() {}

    static void register() {
        Platform.get().client().registerMenuScreen(BoryaWindow.TYPE, BoryaWindowScreen::new);
    }
}
