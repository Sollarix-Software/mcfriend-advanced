package net.donila.friend.fabric;

import net.donila.friend.McFriend;
import net.donila.friend.client.McFriendClient;
import net.donila.friend.client.BoryaModel;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.donila.friend.fabric.client.ReplayCamera;
import net.donila.friend.platform.Client;
import net.donila.friend.platform.Platform;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.C2SPlayChannelEvents;
import net.minecraft.network.chat.Component;

/**
 * Fabric client entrypoint.
 *
 * <p>Runs the shared client initialisation and then the pieces that exist only on Fabric —
 * the client-side command lives here because no other loader has a client command API.
 */
public final class McFriendClientFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(BoryaModel.LAYER, BoryaModel::createBodyLayer);
        Client client = Platform.get().client();
        C2SPlayChannelEvents.REGISTER.register((handler, sender, game, channels) -> {
            if (channels.contains(McFriend.id("home_skill_buy"))) {
                game.execute(() -> handler.getConnection().disconnect(
                    Component.translatable("mcfriend.skill.incompatible")));
            }
        });
        McFriendClient.init();
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) ->
            net.donila.friend.module.exposure.ExposureModule.tooltip(stack, lines));
        ReplayCamera.init(client);
    }
}
