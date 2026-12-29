package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

@ClientOnly
public final class Sprites {
    private Sprites() {}

    public static void blitImage(GuiGraphics g, ResourceLocation id, int x, int y, int width, int height) {
        g.blitSprite(id, x, y, width, height);
    }
}
