package net.donila.friend.client.okno;

import java.util.ArrayList;
import java.util.List;

public final class CameraPoolProbe {
    private CameraPoolProbe() {}

    public static void verify() {
        List<String> events = new ArrayList<>();
        var failure = new IllegalStateException("allocation");
        var cleanup = new IllegalStateException("cleanup");
        var pool = new CameraPool<String, String>(layer -> {
            events.add("new " + layer);
            if ("broken".equals(layer)) throw failure;
            return layer;
        }, (layer, buffer) -> {
            events.add("clear " + buffer);
            return buffer;
        }, buffer -> {
            events.add("release " + buffer);
            if ("first".equals(buffer)) throw cleanup;
        });
        try {
            pool.allocate(List.of("first", "broken"));
            throw new AssertionError("partial allocation accepted");
        } catch (IllegalStateException expected) {
            if (expected != failure || expected.getSuppressed().length != 1 || expected.getSuppressed()[0] != cleanup) {
                throw new AssertionError("allocation error lost", expected);
            }
        } finally {
            pool.clear();
        }
        pool.allocate(List.of("opaque", "glass"));
        pool.allocate(List.of("opaque", "glass"));
        pool.clear();
        pool.close();
        pool.close();
        if (!events.equals(List.of("new first", "new broken", "release first",
                "new opaque", "new glass", "clear opaque", "clear glass", "release opaque", "release glass"))) {
            throw new AssertionError("camera lifecycle: " + events);
        }
        var retained = new CameraPool<Integer, Integer>(i -> i, (layer, buffer) -> buffer + 1, null);
        retained.allocate(List.of(10));
        retained.clear();
        retained.close();
        retained.allocate(List.of(10));
        if (retained.get(0) != 11) throw new AssertionError("lost replacement builder on reopening");
    }
}
