package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.client.Minecraft;

/** Язык клиента: ставит его для интерфейса и сообщает серверу при входе в мир и при смене. */
@ClientOnly
public final class ClientLanguage {
    private ClientLanguage() {}

    static boolean supported() {
        return PlayerLanguage.KIND.canSendToServer();
    }

    public static void tick(Minecraft game) {
        if (game.options != null) ClientPresence.language(game.player == null ? null : game.level, game.options.languageCode);
    }
}
