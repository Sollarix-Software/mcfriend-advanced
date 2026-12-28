package net.donila.friend.client.okno;

import net.donila.friend.platform.ClientOnly;

import net.donila.friend.okno.BoryaWindow;

import net.minecraft.client.gui.screens.MenuScreens;

@ClientOnly
final class WindowMenu {
    private WindowMenu() {}

    static void register() {
        MenuScreens.register(BoryaWindow.TYPE, BoryaWindowScreen::new);
    }
}
