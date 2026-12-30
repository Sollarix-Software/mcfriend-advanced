package net.donila.friend.fabric;

import net.donila.friend.McFriend;
import net.donila.friend.platform.Platform;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.S2CPlayChannelEvents;
import net.minecraft.text.TranslatableText;

/** Fabric entrypoint: install the platform, then run the shared mod init. */
public final class McFriendFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        Platform.install(new FabricPlatform());
        // Клиент 1.0.9 тратит очки локально до ответа сервера. Ключ ванильный, чтобы его знал и старый клиент.
        S2CPlayChannelEvents.REGISTER.register((handler, sender, server, channels) -> {
            if (channels.contains(McFriend.id("home_skill_state"))) {
                server.execute(() -> handler.disconnect(
                    new TranslatableText("multiplayer.disconnect.incompatible", "McFriend " + Platform.get().modVersion())));
            }
        });
        new McFriend().onInitialize();
    }
}