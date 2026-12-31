package net.donila.friend.client.glow;

import net.donila.friend.glow.TrackPayload;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.Language;

@ClientOnly
public abstract class Tracking {
    static boolean enabled, searching, hidden;
    private static Object remoteWorld;
    static double remoteX, remoteY, remoteZ;
    private static long remoteAt;

    public static boolean hidden() { return hidden; }
    public static boolean passiveOn() { return enabled && !hidden; }
    public static boolean searching() { return searching && !hidden; }

    public static void accept(TrackPayload packet, Object world) {
        switch (packet.action()) {
            case TrackPayload.HIDE:
                hidden = true;
                remoteWorld = null;
                return;
            case TrackPayload.SHOW:
                hidden = false;
                return;
            case TrackPayload.PASSIVE:
                enabled = !enabled;
                PointerHud.tell(Language.tr(enabled ? "Пассивное отслеживание включено" : "Пассивное отслеживание выключено"));
                break;
            case TrackPayload.SEARCH_ON:
                searching = true;
                break;
            case TrackPayload.SEARCH_OFF:
            case TrackPayload.SEARCH_FOUND:
                searching = false;
                break;
            case TrackPayload.POS:
                if (hidden) return;
                remoteWorld = packet.valid() ? world : null;
                remoteX = packet.x();
                remoteY = packet.y();
                remoteZ = packet.z();
                remoteAt = System.nanoTime();
                break;
            default: return;
        }
        if (!enabled && !searching) remoteWorld = null;
    }

    static boolean remote(Object world) {
        return !hidden && world != null && world == remoteWorld && System.nanoTime() - remoteAt <= 5_000_000_000L;
    }

    public static void reset() {
        enabled = searching = hidden = false;
        remoteWorld = null;
    }
}
