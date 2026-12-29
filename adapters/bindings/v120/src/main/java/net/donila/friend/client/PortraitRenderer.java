package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;

/** The inventory renderer anchors at the feet, while the gaze tracks the portrait center. */
@ClientOnly
public final class PortraitRenderer {
    private PortraitRenderer() {}

    static int feetY(int cy, float height, int scale) {
        return cy + Math.round(height * scale / 2.0F);
    }

    public static void draw(GuiGraphics g, LivingEntity entity, int cx, int cy, int scale, int mouseX, int mouseY) {
        int feet = feetY(cy, entity.getBbHeight(), scale);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, feet, scale, cx - mouseX, cy - mouseY, entity);
    }
}
