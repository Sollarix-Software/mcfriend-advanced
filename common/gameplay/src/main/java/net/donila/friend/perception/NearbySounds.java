package net.donila.friend.perception;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Predicate;

/** Fall back to the last known fuse position only when no explosion event arrived. */
public abstract class NearbySounds<E> extends SoundMemory<Ears.Sound> {
    public static final int LISTEN2 = 16;
    public static final int LIGHTNING_LISTEN = 48;
    public static final int BLAST_LISTEN = 25;
    private static final int IMMINENT_TICKS = 2;
    private final List<E> explosive = new ArrayList<>();
    private final LinkedHashSet<Integer> lightning = new LinkedHashSet<>();

    protected NearbySounds() { super(Ears.Sound::whenName); }

    abstract boolean server(E listener);
    abstract long time(E listener);
    abstract boolean discarded(E source);
    abstract Ears.Sound explosion(E source, long now);
    abstract boolean isExplosion(Ears.Sound sound);
    abstract int fuse(E source);
    abstract float swelling(E source);
    abstract List<? extends E> nearby(E listener, int radius, Predicate<E> filter);
    abstract List<? extends E> bolts(E listener, int radius);
    abstract int id(E source);
    abstract Ears.Sound strike(E source, long now);

    public final void blast(E listener) {
        if (!server(listener)) return;
        long now = time(listener);
        for (E source : explosive) {
            if (!discarded(source)) continue;
            Ears.Sound fallback = explosion(source, now);
            if (!exists(now, sound -> isExplosion(sound) && now - sound.whenName() <= IMMINENT_TICKS
                    && sound.where().distanceTo(fallback.where()) < 4.0)) {
                remember(fallback);
            }
        }
        explosive.clear();
        explosive.addAll(nearby(listener, BLAST_LISTEN,
                entity -> fuse(entity) <= IMMINENT_TICKS || swelling(entity) >= 1.0F));
    }

    public final void sky(E listener) {
        if (!server(listener)) return;
        for (E bolt : bolts(listener, LIGHTNING_LISTEN)) {
            if (!lightning.add(id(bolt))) continue;
            if (lightning.size() > LISTEN2) lightning.remove(lightning.iterator().next());
            remember(strike(bolt, time(listener)));
        }
    }
}
