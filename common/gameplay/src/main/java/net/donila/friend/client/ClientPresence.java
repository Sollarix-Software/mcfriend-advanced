package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.donila.friend.entity.WorldLoaded;
import net.donila.friend.talk.Language;
import net.donila.friend.talk.PlayerLanguage;

@ClientOnly
final class ClientPresence {
    private static String sent;
    private static Object languageWorld, readyWorld;
    private ClientPresence() {}

    static void language(Object world, String code) {
        Language.install(code);
        if (world == null) {
            languageWorld = null;
            sent = null;
        } else if ((languageWorld != world || !code.equals(sent)) && ClientLanguage.supported()) {
            languageWorld = world;
            sent = code;
            Platform.get().sendToServer(new PlayerLanguage(code));
        }
    }

    static void ready(Object world, boolean clear) {
        if (world == null) {
            readyWorld = null;
        } else if (readyWorld != world && clear && ClientWorldLoaded.supported()) {
            readyWorld = world;
            Platform.get().sendToServer(new WorldLoaded());
        }
    }
}
