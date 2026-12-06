package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.donila.friend.talk.Язык;
import net.donila.friend.talk.ЯзыкИгрока;
import net.minecraft.client.Minecraft;

/** Язык клиента: ставит его для интерфейса и сообщает серверу при входе в мир и при смене. */
@ClientOnly
public final class ЯзыкКлиент {
    private static String отправлен;
    private static Object мир;

    private ЯзыкКлиент() {
    }

    public static void тик(Minecraft игра) {
        // При инициализации клиента options ещё null, поэтому язык читаем на тике.
        if (игра.options == null) {
            return;
        }

        String код = игра.options.languageCode;
        Язык.установить(код);
        if (игра.player == null || игра.level == null) {
            мир = null;
            отправлен = null;
        } else if ((мир != игра.level || !код.equals(отправлен)) && Platform.get().canSendToServer(ЯзыкИгрока.TYPE)) {
            мир = игра.level;
            отправлен = код;
            Platform.get().sendToServer(new ЯзыкИгрока(код));
        }
    }
}
