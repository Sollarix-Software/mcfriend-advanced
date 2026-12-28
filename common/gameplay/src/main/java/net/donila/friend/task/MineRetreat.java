package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** Per-companion fallback and path selection under fire in a private mine. */
final class MineRetreat<P> {
    private static final class Attempt<P> {
        P origin;
        int misses;
        int until;
    }

    private final Map<UUID, Attempt<P>> latest = new HashMap<>();

    boolean paused(UUID id, int age) {
        Attempt<P> a = latest.get(id);
        return a != null && a.until > age && (long)a.until - age <= 200;
    }

    void started(UUID id, P origin) {
        Attempt<P> a = latest.computeIfAbsent(id, key -> new Attempt<>());
        a.origin = origin;
        a.until = 0;
    }

    P origin(UUID id) {
        Attempt<P> a = latest.get(id);
        return a == null ? null : a.origin;
    }

    boolean failed(UUID id, int age, boolean stationary, boolean arrived) {
        Attempt<P> a = latest.get(id);
        if (a == null) return false;
        if (!stationary && arrived) {
            a.misses = 0;
            return false;
        }
        if (!stationary && ++a.misses < 3) return false;
        a.misses = 0;
        a.until = age + 200;
        return true;
    }

    static <P> List<P> candidates(List<P> steps, boolean outside, P window, P platform,
                                   int current, int nearest, boolean arrows) {
        List<P> result = new ArrayList<>();
        if (steps.isEmpty()) return result;
        int last = steps.size() - 1;
        if (outside && platform != null) result.add(platform);
        int index = outside ? (window == null ? -1 : steps.indexOf(window)) : current >= 0 ? current
            : platform != null ? steps.indexOf(platform) : nearest;
        if (index >= 0) {
            if (arrows) {
                result.add(steps.get(Math.max(0, index - 3)));
                if (outside) result.add(steps.get(Math.min(last, index + 3)));
            }
            result.add(steps.get(Math.max(0, index - 8)));
            result.add(steps.get(Math.min(last, index + 8)));
        }
        if (outside) {
            if (window != null) result.add(window);
            if (nearest >= 0) result.add(steps.get(nearest));
        } else if (index >= 0 && platform != null) {
            result.add(platform);
        }
        return result;
    }

    static <P> P safest(List<P> candidates, boolean arrows, Function<P,List<P>> route, ToIntFunction<P> hostile) {
        P goal = null;
        int best = -1;
        next:
        for (P candidate : candidates) {
            List<P> path = route.apply(candidate);
            if (path == null || arrows && path.size() > 8) continue;
            for (int i = 0; i < path.size(); ++i) {
                int arrival = hostile.applyAsInt(path.get(i));
                if (arrival >= 0 && arrival < i + 3) continue next;
            }
            int arrival = hostile.applyAsInt(candidate);
            int score = arrival < 0 ? Integer.MAX_VALUE : arrival;
            if (score > best) {
                goal = candidate;
                best = score;
            }
        }
        return goal;
    }
}
