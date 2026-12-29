package net.donila.friend.client;

import net.minecraft.client.gui.GuiGraphics;
import java.util.function.BiConsumer;
import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Platform;
import net.donila.friend.entity.BoryaBag;

@ClientOnly
final class ClientBindings {
    private ClientBindings() {}

    static void bag() {
        Platform.get().client().registerMenuScreen(BoryaBag.TYPE, BoryaBagScreen::new);
    }

    static void hud(BiConsumer<GuiGraphics, Float> draw) {
        Platform.get().client().hud((canvas, delta) -> draw.accept(canvas, delta.getGameTimeDeltaPartialTick(false)));
    }
}
