package net.donila.friend.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import java.util.function.BiConsumer;
import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Platform;

import net.minecraft.client.Minecraft;

@ClientOnly
public final class ClientBindings {
    private ClientBindings() {}

    public static SoundEvent opening() { return SoundEvents.IRON_TRAPDOOR_CLOSE; }
    public static SoundEvent closing() { return SoundEvents.IRON_TRAPDOOR_CLOSE; }

    public static float frameTime(Minecraft client) { return client.getFrameTime(); }

    static void hud(BiConsumer<GuiGraphics, Float> draw) {
        Platform.get().client().hud(canvas -> draw.accept(canvas, frameTime(Minecraft.getInstance())));
    }
}
