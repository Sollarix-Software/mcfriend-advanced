package net.donila.friend.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import java.util.function.BiConsumer;
import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Platform;

@ClientOnly
public final class ClientBindings {
    private ClientBindings() {}

    public static SoundEvent opening() { return SoundEvents.VAULT_OPEN_SHUTTER; }
    public static SoundEvent closing() { return SoundEvents.VAULT_CLOSE_SHUTTER; }

    static void hud(BiConsumer<GuiGraphics, Float> draw) {
        Platform.get().client().hud((canvas, delta) -> draw.accept(canvas, delta.getGameTimeDeltaPartialTick(false)));
    }
}
