package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.world.entity.LivingEntity;

@ClientOnly
final class PortraitRenderer {
    private PortraitRenderer() {}

    static void draw(GuiGraphicsExtractor g, LivingEntity entity, PortraitFrame frame, int scale, int mouseX, int mouseY) {
        EntityPortraitWidget.extractEntityInInventoryFollowsMouse(g, frame.left(), frame.top(), frame.right(), frame.bottom(),
            scale, 0.0625F, entity);
    }
}
