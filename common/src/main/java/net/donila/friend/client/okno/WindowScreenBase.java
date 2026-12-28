package net.donila.friend.client.okno;

import static net.donila.friend.client.okno.WindowSession.*;

import net.donila.friend.platform.ClientOnly;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

@ClientOnly
abstract class WindowScreenBase extends Screen {
    WindowScreenBase(Component title) {
        super(title);
    }

    protected abstract boolean scrollHistory(double amount);

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double amount) {
        return scrollHistory(amount) || super.mouseScrolled(mouseX, mouseY, horizontal, amount);
    }

    static void iconSprite(GuiGraphics g, ResourceLocation id, int x, int y, int width, int height) {
        g.blitSprite(id, x, y, width, height);
    }

    static SoundEvent opening() { return SoundEvents.VAULT_OPEN_SHUTTER; }
    static SoundEvent closing() { return SoundEvents.VAULT_CLOSE_SHUTTER; }

    protected float frameTime() {
        return this.minecraft.getTimer().getGameTimeDeltaPartialTick(false);
    }

    protected void restoreLight() {
    }

    protected void fallbackPortrait(GuiGraphics g, int x1, int y1, int x2, int y2, int scale, int mouseX, int mouseY, LivingEntity whomGen) {
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, scale, 0.0625F, mouseX, mouseY, whomGen);
    }
}
