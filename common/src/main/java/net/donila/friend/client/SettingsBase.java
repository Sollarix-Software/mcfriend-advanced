package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Compatibility with Screen.renderBackground before the mouse and frame arguments. */
@ClientOnly
public abstract class SettingsBase extends Screen {
    protected SettingsBase(Component title) { super(title); }

    protected final void prepareBackground(net.minecraft.client.gui.GuiGraphics graphics) {
        // Screen.render draws the background on this version.
    }
}
