package net.donila.friend.userkit;

import java.net.URI;
import net.donila.friend.forge.hub.HubAccount;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import static net.donila.friend.userkit.WorldPicker.text;

/** Only a user action can open the web catalogue. No installation or JAR transfer in the game. */
final class Creation {
    static void open(Screen parent, HubAccount unused) {
        Minecraft.getInstance().setScreen(new KitInfo(parent, text("need_devkit"), text("replace_kit"),
                text("get_devkit"), () -> Util.getPlatform().openUri(URI.create("http://127.0.0.1:4173/addons"))));
    }

    private Creation() {}
}
