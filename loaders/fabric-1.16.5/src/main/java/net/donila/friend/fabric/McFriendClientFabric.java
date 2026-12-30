package net.donila.friend.fabric;

import net.donila.friend.McFriend;
import net.donila.friend.client.BubbleHud;
import net.donila.friend.client.McFriendClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.C2SPlayChannelEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.text.TranslatableText;

/**
 * Fabric client entrypoint (1.16.5). Runs the shared, loader-neutral client initialisation
 * (renderers, screens, keybindings, HUD, debug overlays, network receivers) through the SPI.
 */
@Environment(EnvType.CLIENT)
public final class McFriendClientFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        C2SPlayChannelEvents.REGISTER.register((handler, sender, game, channels) -> {
            if (channels.contains(McFriend.id("home_skill_buy"))) {
                game.execute(() -> handler.getConnection().disconnect(
                    new TranslatableText("mcfriend.skill.incompatible")));
            }
        });
        McFriendClient.init();
        FabricReplayCamera.init();
        // Реплика Бори поверх любого экрана (инвентарь и т.д.): HUD-колбэк рисуется ДО экрана
        // и прячется за его фоном, поэтому дублируем отрисовку ПОСЛЕ экрана.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) ->
                ScreenEvents.afterRender(screen).register((s, matrices, mouseX, mouseY, delta) -> BubbleHud.draw(matrices)));
    }
}