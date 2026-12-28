package net.donila.friend.client.okno;

import static net.donila.friend.client.okno.WindowSession.*;

import net.donila.friend.client.Sprites;
import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.systems.RenderSystem;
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
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return scrollHistory(amount) || super.mouseScrolled(mouseX, mouseY, amount);
    }

    static void iconSprite(GuiGraphics g, ResourceLocation id, int x, int y, int width, int height) {
        Sprites.blitImage(g, id, x, y, width, height);
    }

    static SoundEvent opening() { return SoundEvents.IRON_TRAPDOOR_CLOSE; }
    static SoundEvent closing() { return SoundEvents.IRON_TRAPDOOR_CLOSE; }

    protected float frameTime() {
        return this.minecraft.getFrameTime();
    }

    protected void restoreLight() {
        this.minecraft.gameRenderer.lightTexture().turnOnLightLayer();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    protected void fallbackPortrait(GuiGraphics g, int x1, int y1, int x2, int y2, int scale, int mouseX, int mouseY, LivingEntity whomGen) {
        int cx = (x1 + x2) / 2;
        int cy = (y1 + y2) / 2;
        // 1.21 центрировал фигуру в прямоугольнике, 1.20.1 ставит её ступнями на y: чтобы фигура
        // стояла там же, ступни опускаются на половину роста в пикселях.
        int feetPos = cy + Math.round(whomGen.getBbHeight() * scale / 2.0F);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, feetPos, scale, (float)(cx - mouseX), (float)(cy - mouseY), whomGen);
    }
}
