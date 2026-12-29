package net.donila.friend.platform;

import java.util.function.BiConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/** Native screen registration and render callbacks. */
public interface ClientApi {
    default void renderParticles(Minecraft game, Camera camera, float partialTick) {
        game.particleEngine.render(game.gameRenderer.lightTexture(), camera, partialTick);
    }

    /** Draw on top of the HUD. */
    void hud(BiConsumer<GuiGraphics, DeltaTracker> callback);

    <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerMenuScreen(MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> screen);
}
