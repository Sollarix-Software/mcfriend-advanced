package net.donila.friend.perception;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;

/** One bounded history per companion. Matching events are consumed in arrival order. */
public class SoundMemory<S> {
    private static final int CAPACITY = 32;
    private static final int LIFETIME = 100;
    private final ArrayDeque<S> sounds = new ArrayDeque<>();
    private final ToLongFunction<S> tick;

    protected SoundMemory(ToLongFunction<S> tick) {
        this.tick = tick;
    }

    protected final void remember(S sound) {
        expire(tick.applyAsLong(sound));
        if (sounds.size() >= CAPACITY) sounds.removeFirst();
        sounds.addLast(sound);
    }

    public final boolean exists(long now, Predicate<S> match) {
        return found(now, match) != null;
    }

    public final S found(long now, Predicate<S> match) {
        return select(now, match, false);
    }

    public final S take2(long now, Predicate<S> match) {
        return select(now, match, true);
    }

    private S select(long now, Predicate<S> match, boolean take) {
        expire(now);
        Iterator<S> it = sounds.iterator();
        while (it.hasNext()) {
            S sound = it.next();
            if (match.test(sound)) {
                if (take) it.remove();
                return sound;
            }
        }
        return null;
    }

    private void expire(long now) {
        while (!sounds.isEmpty() && now - tick.applyAsLong(sounds.peekFirst()) > LIFETIME) {
            sounds.removeFirst();
        }
    }
}
