package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.client.MinecraftClient;

/** Язык клиента: ставит его для интерфейса и сообщает серверу при входе в мир и при смене. */
@ClientOnly
public final class ClientLanguage {
    private ClientLanguage() {}

    static boolean supported() {
        return Platform.get().canSendToServer(PlayerLanguage.TYPE);
    }

    public static void tick(MinecraftClient game) {
        if (game.options != null) ClientPresence.language(game.player == null ? null : game.world, game.options.language);
    }
}
