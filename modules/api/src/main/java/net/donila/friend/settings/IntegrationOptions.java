package net.donila.friend.settings;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.module.FriendModules;

/** Enable flags already defined by modules. Missing modules are omitted. Boats stay on and are not listed. */
public final class IntegrationOptions {
    private static final String[] IDS = {
        "carryon",
        "farmersdelight",
        "dynamictrees",
        "emotecraft",
        "exposure",
        "handlight",
        "patpat",
        "pingwheel",
        "playerrevive",
        "gravestone",
        "corpse",
        "toughasnails"
    };

    private IntegrationOptions() {
    }

    public static List<String> available() {
        List<String> ids = new ArrayList<String>();
        for (String id : IDS) {
            if (FriendModules.defined(id) && (!"toughasnails".equals(id)
                    || net.donila.friend.platform.Platform.get().isModLoaded(id))) ids.add(id);
        }
        return ids;
    }

    public static boolean enabled(String id) {
        return FriendModules.option(id, true);
    }

    public static void toggle(String id) {
        FriendModules.setOption(id, !enabled(id));
    }
}
