package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;

@ClientOnly
final class PortraitRenderer {
    private PortraitRenderer() {}

    static void draw(GuiGraphics g, LivingEntity entity, PortraitFrame frame, int scale, int mouseX, int mouseY) {
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, frame.left(), frame.top(), frame.right(), frame.bottom(),
            scale, 0.0625F, mouseX, mouseY, entity);
    }
}
