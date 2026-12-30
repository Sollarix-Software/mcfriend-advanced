package net.donila.friend.fabric;

import net.donila.friend.McFriend;
import net.donila.friend.module.emotecraft.EmotecraftBridge;
import net.donila.friend.platform.Platform;
import net.donila.friend.talk.BoryaChat;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.S2CPlayChannelEvents;
import net.minecraft.network.chat.Component;

/**
 * Fabric entrypoint. Installs the loader services and then runs the shared initialisation,
 * so nothing under {@code common/} has to know which loader it is running on.
 */
public final class McFriendFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        Platform.install(new FabricPlatform());
        // Клиент 1.0.9 тратит очки локально до ответа сервера. Ключ ванильный, чтобы его знал и старый клиент.
        S2CPlayChannelEvents.REGISTER.register((handler, sender, server, channels) -> {
            if (channels.contains(McFriend.id("home_skill_state"))) {
                server.execute(() -> handler.disconnect(
                    Component.translatable("multiplayer.disconnect.incompatible", "McFriend " + Platform.get().modVersion())));
            }
        });
        McFriend.init(() -> {
            EmotecraftBridge.register();
            net.donila.friend.module.voice.BoryaVoice.register();
        });
        if (Platform.get().isModLoaded("sophisticatedcore")) SophisticatedPort.install();
        ServerMessageEvents.CHAT_MESSAGE.register((message, player, parameters) ->
            BoryaChat.onMessage(player, message.signedContent()));
        if (Platform.get().isModLoaded("lootr")) {
            try {
                LootrPort.install();
            } catch (LinkageError | RuntimeException incompatible) {
                McFriend.LOGGER.warn("Cannot load optional Lootr API", incompatible);
            }
        }
        if (Platform.get().isModLoaded("plasmovoice")) {
            net.donila.friend.module.voice.McFriendPlasmoVoice.load();
        }
        net.donila.friend.module.exposure.ExposureModule.register(null, "fabric");
    }
}
