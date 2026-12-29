package net.donila.friend.client.okno;

import static net.donila.friend.client.okno.WindowSession.*;

import net.donila.friend.platform.ClientOnly;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

@ClientOnly
final class WindowBackdrop {
    private WindowBackdrop() {}

    static void render(Screen screen, GuiGraphics g, int mouseX, int mouseY, float share2) {
        screen.renderBackground(g, mouseX, mouseY, share2);
    }
}
