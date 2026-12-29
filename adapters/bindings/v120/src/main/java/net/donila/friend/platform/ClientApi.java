package net.donila.friend.platform;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/** Native screen registration and render callbacks. */
public interface ClientApi {
    /** Draw on top of the HUD. */
    void hud(Consumer<GuiGraphics> callback);

    default <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerMenuScreen(MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> screen) {
        MenuScreens.register(type, screen);
    }
}
