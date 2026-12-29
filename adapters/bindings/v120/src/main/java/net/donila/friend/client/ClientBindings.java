package net.donila.friend.client;

import net.minecraft.client.gui.GuiGraphics;
import java.util.function.BiConsumer;
import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Platform;
import net.donila.friend.entity.BoryaBag;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;

@ClientOnly
final class ClientBindings {
    private ClientBindings() {}

    static void bag() {
        MenuScreens.register(BoryaBag.TYPE, BoryaBagScreen::new);
    }

    static void hud(BiConsumer<GuiGraphics, Float> draw) {
        Platform.get().client().hud(canvas -> draw.accept(canvas, Minecraft.getInstance().getFrameTime()));
    }
}
