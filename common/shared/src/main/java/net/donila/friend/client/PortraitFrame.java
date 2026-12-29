package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;

/** The action wheel and the window fallback use the same bounds in GUI pixels. */
@ClientOnly
public record PortraitFrame(int left, int top, int right, int bottom) {
    int centerX() { return (left + right) / 2; }
    int centerY() { return (top + bottom) / 2; }

    public void draw(GuiGraphics graphics, LivingEntity entity, int scale, int mouseX, int mouseY) {
        if (right <= left || bottom <= top || scale <= 0) return;
        PortraitRenderer.draw(graphics, entity, this, scale, mouseX, mouseY);
    }
}
