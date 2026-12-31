package net.donila.friend.client.glow;

import net.donila.friend.glow.TrackPayload;

public final class TrackingProbe {
    public static void verify() {
        Object world = new Object();
        Tracking.reset();
        Tracking.accept(new TrackPayload(TrackPayload.SEARCH_ON), world);
        Tracking.accept(new TrackPayload(TrackPayload.POS, 20, -40, 100, true), world);
        if (!Tracking.searching() || !Tracking.remote(world) || Tracking.remote(new Object())
                || Tracking.remoteY != -40) throw new AssertionError("tracking world");
        Tracking.accept(new TrackPayload(TrackPayload.HIDE), world);
        Tracking.accept(new TrackPayload(TrackPayload.POS, 30, -40, 100, true), world);
        if (Tracking.searching() || Tracking.remote(world)) throw new AssertionError("hide and seek");
        Tracking.accept(new TrackPayload(TrackPayload.SHOW), world);
        if (!Tracking.searching() || Tracking.remote(world)) throw new AssertionError("restore without stale target");
        Tracking.accept(new TrackPayload(TrackPayload.POS), world);
        if (Tracking.remote(world)) throw new AssertionError("missing target");
        Tracking.accept(new TrackPayload(TrackPayload.SEARCH_FOUND), world);
        if (Tracking.searching()) throw new AssertionError("found");
        Tracking.accept(new TrackPayload(TrackPayload.SEARCH_ON), world);
        Tracking.accept(new TrackPayload(TrackPayload.POS, 10, 5, 0, true), world);
        Tracking.reset();
        if (Tracking.remote(world) || Tracking.searching() || Tracking.passiveOn())
            throw new AssertionError("disconnect");
        System.out.println("CI_TRACK_WORLD_OK");
    }
}
