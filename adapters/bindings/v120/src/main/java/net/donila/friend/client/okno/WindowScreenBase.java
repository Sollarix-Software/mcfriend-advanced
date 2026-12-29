package net.donila.friend.client.okno;

import java.util.function.BooleanSupplier;

import net.donila.friend.client.ClientBindings;
import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

@ClientOnly
abstract class WindowScreenBase extends Screen {
    WindowScreenBase(Component title) {
        super(title);
    }

    protected abstract boolean scrollHistory(double amount, BooleanSupplier fallback);

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return scrollHistory(amount, () -> super.mouseScrolled(mouseX, mouseY, amount));
    }

    protected float frameTime() {
        return ClientBindings.frameTime(this.minecraft);
    }

    protected void restoreLight() {
        this.minecraft.gameRenderer.lightTexture().turnOnLightLayer();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
