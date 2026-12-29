package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Compatibility with Screen.renderBackground before the mouse and frame arguments. */
@ClientOnly
public abstract class SettingsBase extends Screen {
    protected SettingsBase(Component title) { super(title); }

    public void renderBackground(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderBackground(graphics);
    }

    protected final void prepareBackground(net.minecraft.client.gui.GuiGraphics graphics) {
        renderBackground(graphics, 0, 0, 0);
    }
}
