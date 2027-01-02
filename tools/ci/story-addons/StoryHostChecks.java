package net.donila.friend.story;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.donila.friend.story.StoryHost.*;

public final class StoryHostChecks {
    private static Descriptor kit(Kind kind, int major, int minor, String capability) {
        return new Descriptor(kind, "0.1.0", "0.1.0", major, minor, Set.of(capability));
    }

    private static void require(boolean valid) {
        if (!valid) throw new AssertionError();
    }

    private static void rejects(Registry registry, String message) {
        try {
            registry.finish();
            throw new AssertionError("Expected " + message);
        } catch (IllegalStateException failure) {
            require(failure.getMessage().contains(message));
            require(registry.active().isEmpty());
        }
    }

    public static void main(String[] args) throws Exception {
        Registry empty = new Registry();
        empty.finish();
        require(empty.active().isEmpty());
        var calls = new AtomicInteger();
        var user = kit(Kind.USERKIT, 1, 0, "stories.menu");
        var dev = kit(Kind.DEVKIT, 1, 0, "stories.menu");
        var copy = new HashSet<>(Set.of("stories.menu"));
        var immutable = new Descriptor(Kind.USERKIT, "0.1.0", "0.1.0", 1, 0, copy);
        copy.clear();
        require(user.equals(immutable));
        require(new HostInfo(1, 1, Set.of("stories.menu")).supports(user));
        require(StoryHost.describe().capabilities().equals(Set.of("stories.menu")));
        for (Descriptor descriptor : new Descriptor[] {user, dev}) {
            Registry ok = new Registry();
            ok.offer(descriptor, () -> {
                require(ok.active().isEmpty());
                calls.incrementAndGet();
                return new Menu("entry");
            });
            require(ok.active().isEmpty());
            ok.finish();
            require(ok.active().orElseThrow().equals(new Registration(descriptor, new Menu("entry"))));
            try {
                ok.offer(user, () -> new Menu("late"));
                throw new AssertionError("Accepted late registration");
            } catch (IllegalStateException expected) {
                require(ok.active().orElseThrow().descriptor().equals(descriptor));
            }
        }
        for (var unsupported : new Descriptor[]{kit(Kind.USERKIT, 2, 0, "stories.menu"),
                kit(Kind.USERKIT, 1, 1, "stories.menu"), kit(Kind.DEVKIT, 1, 0, "stories.world")}) {
            Registry bad = new Registry();
            bad.offer(unsupported, () -> { throw new AssertionError("Started an unsupported kit"); });
            rejects(bad, "host_incompatible");
        }
        Registry conflict = new Registry();
        var first = new Thread(() -> conflict.offer(dev, () -> { throw new AssertionError("DevKit started"); }));
        first.start();
        conflict.offer(user, () -> { throw new AssertionError("UserKit started"); });
        first.join();
        rejects(conflict, "addon_conflict");
        Registry broken = new Registry();
        broken.offer(user, () -> { throw new IllegalStateException("broken factory"); });
        rejects(broken, "broken factory");
        require(calls.get() == 2);
        System.out.println("CI_STORY_REGISTRY_OK");
    }

    private StoryHostChecks() {}
}
