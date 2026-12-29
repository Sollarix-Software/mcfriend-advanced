package net.donila.friend.client.okno;

import java.util.function.BooleanSupplier;

import net.donila.friend.platform.ClientOnly;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

@ClientOnly
abstract class WindowScreenBase extends Screen {
    WindowScreenBase(Component title) {
        super(title);
    }

    protected abstract boolean scrollHistory(double amount, BooleanSupplier fallback);

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double amount) {
        return scrollHistory(amount, () -> super.mouseScrolled(mouseX, mouseY, horizontal, amount));
    }

    protected float frameTime() {
        return this.minecraft.getTimer().getGameTimeDeltaPartialTick(false);
    }

    protected void restoreLight() {
    }
}
