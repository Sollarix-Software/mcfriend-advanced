package net.donila.friend.settings;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.module.FriendModules;
import net.donila.friend.platform.Platform;

/** Enable flags of modules that can run in this game: missing mods are omitted. Boats stay on and are not listed. */
public final class IntegrationOptions {
    private static final String EMOTECRAFT = "emotecraft";
    private static final String[] IDS = {
        "carryon",
        "farmersdelight",
        "dynamictrees",
        "thebrokenscript",
        EMOTECRAFT,
        "exposure",
        "handlight",
        "patpat",
        "pingwheel",
        "playerrevive",
        "gravestone",
        "corpse",
        "toughasnails",
        "jade",
        "wthit"
    };

    private IntegrationOptions() {
    }

    public static List<String> available() {
        List<String> ids = new ArrayList<String>();
        for (String id : IDS) {
            if (supported(id)) ids.add(id);
        }
        return ids;
    }

    private static boolean supported(String id) {
        // EmotecraftBridge skips FriendModules.register while the toggle is off, so its requirement is checked here.
        if (EMOTECRAFT.equals(id)) return FriendModules.defined(id) && Platform.get().isModLoaded(id);
        if ("jade".equals(id) || "wthit".equals(id)) {
            return FriendModules.defined(id) && Platform.get().isModLoaded(id) && pluginPresent(id);
        }
        return FriendModules.supported(id);
    }

    private static boolean pluginPresent(String id) {
        String resource = "jade".equals(id)
            ? "net/donila/friend/module/jade/JadePlugin.class"
            : "net/donila/friend/module/wthit/WthitCommon.class";
        return IntegrationOptions.class.getClassLoader().getResource(resource) != null;
    }

    public static boolean enabled(String id) {
        return FriendModules.option(id, true);
    }

    public static void toggle(String id) {
        FriendModules.setOption(id, !enabled(id));
    }
}
