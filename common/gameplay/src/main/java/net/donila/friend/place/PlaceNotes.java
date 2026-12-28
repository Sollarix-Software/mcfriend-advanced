package net.donila.friend.place;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Predicate;

/** Persistent ownership and bounded, transient inspection notes. */
final class PlaceNotes<P> {
    private final java.util.function.ToDoubleBiFunction<P, P> distance;
    private final java.util.function.UnaryOperator<P> freeze;
    private final Runnable dirty;

    PlaceNotes(java.util.function.ToDoubleBiFunction<P, P> distance, java.util.function.UnaryOperator<P> freeze, Runnable dirty) {
        this.distance = distance;
        this.freeze = freeze;
        this.dirty = dirty;
    }

    public static final long FRESH = 6000L;
    public static final int LIMIT = 2000;
    private final Map<P, Note> notes = new HashMap<>();
    private long tidied = Long.MIN_VALUE;
    private static final long TIDY_EVERY = 20L;

    public void own(P where, Book.Whose whose) {
        if (whose == Book.Whose.UNKNOWN) {
            Note note = this.notes.get(where);
            if (note != null) {
                note.whose = Book.Whose.UNKNOWN;
                if (note.empty()) {
                    this.notes.remove(where);
                }
                dirty.run();
            }
        } else {
            this.at(where).whose = whose;
            dirty.run();
        }
    }

    public P nearestOwn(P from, double radius, Predicate<P> fits) {
        P best = null;
        double closest = radius * radius;

        for (Entry<P, Note> one : this.notes.entrySet()) {
            if (one.getValue().whose == Book.Whose.OWN) {
                double away = distance.applyAsDouble(one.getKey(), from);
                if (!(away > closest) && (fits == null || fits.test(one.getKey()))) {
                    closest = away;
                    best = one.getKey();
                }
            }
        }

        return best;
    }

    public Book.Whose whose(P where) {
        Note note = this.notes.get(where);
        return note == null ? Book.Whose.UNKNOWN : note.whose;
    }

    public void looked(P where, Set<String> found, long now) {
        Note note = this.at(where);
        note.lookedAt = now;
        note.found = found != null && !found.isEmpty() ? Set.copyOf(found) : Set.of();
        this.maybeTidy(now);
    }

    public long since(P where, long now) {
        Note note = this.notes.get(where);
        return note != null && note.lookedAt >= 0L && now - note.lookedAt <= FRESH ? now - note.lookedAt : -1L;
    }

    public boolean found(P where, String mark, long now) {
        return this.since(where, now) < 0L ? false : this.notes.get(where).found.contains(mark);
    }

    public P nearest(P from, String mark, long now) {
        P best = null;
        double closest = Double.MAX_VALUE;

        for (Entry<P, Note> one : this.notes.entrySet()) {
            if (one.getValue().found.contains(mark) && this.since(one.getKey(), now) >= 0L) {
                double away = distance.applyAsDouble(one.getKey(), from);
                if (away < closest) {
                    closest = away;
                    best = one.getKey();
                }
            }
        }

        return best;
    }

    private void maybeTidy(long now) {
        if (this.notes.size() > LIMIT || this.tidied == Long.MIN_VALUE || now - this.tidied >= TIDY_EVERY) {
            this.tidy(now);
        }
    }

    public void tidy(long now) {
        this.tidied = now;
        Iterator<Entry<P, Note>> walk = this.notes.entrySet().iterator();
        int shortOnes = 0;

        while (walk.hasNext()) {
            Note note = walk.next().getValue();
            if (note.lookedAt >= 0L && now - note.lookedAt > FRESH) {
                note.lookedAt = -1L;
                note.found = Set.of();
            }

            if (note.empty()) {
                walk.remove();
            } else if (note.lookedAt >= 0L) {
                shortOnes++;
            }
        }

        if (shortOnes > LIMIT) {
            this.notes
                .entrySet()
                .stream()
                .filter(one -> one.getValue().lookedAt >= 0L)
                .sorted((a, b) -> Long.compare(a.getValue().lookedAt, b.getValue().lookedAt))
                .limit(shortOnes - LIMIT)
                .collect(java.util.stream.Collectors.toList())
                .forEach(one -> {
                    one.getValue().lookedAt = -1L;
                    one.getValue().found = Set.of();
                    if (one.getValue().empty()) {
                        this.notes.remove(one.getKey());
                    }
                });
        }
    }

    public int size() {
        return this.notes.size();
    }

    void save(java.util.function.BiConsumer<P, String> write) {
        for (Entry<P, Note> entry : notes.entrySet()) {
            if (entry.getValue().whose != Book.Whose.UNKNOWN) write.accept(entry.getKey(), entry.getValue().whose.name());
        }
    }

    void clear() { notes.clear(); }

    void load(P position, String owner) {
        Book.Whose whose;
        try {
            whose = Book.Whose.valueOf(owner);
        } catch (IllegalArgumentException unknown) {
            return;
        }
        at(position).whose = whose;
    }

    private Note at(P where) {
        return this.notes.computeIfAbsent(freeze.apply(where), any -> new Note());
    }

    public String say(P where, long now) {
        Note note = this.notes.get(where);
        if (note == null) {
            return "ничего не знаю";
        }

        StringBuilder out = new StringBuilder();

        switch (note.whose) {
            case OWN: out.append("твой"); break;
            case FOREIGN: out.append("чужой"); break;
            default: out.append("чей — не знаю");
        }
        long since = this.since(where, now);
        if (since < 0L) {
            return out.append(", не заглядывал").toString();
        }

        out.append(", заглядывал ").append(since / 20L).append(" с назад");
        if (!note.found.isEmpty()) {
            out.append(", видел: ").append(String.join(", ", new HashSet<>(note.found)));
        } else {
            out.append(", пусто");
        }

        return out.toString();
    }

    private static final class Note {
        Book.Whose whose = Book.Whose.UNKNOWN;
        long lookedAt = -1L;
        Set<String> found = Set.of();

        boolean empty() {
            return this.whose == Book.Whose.UNKNOWN && this.lookedAt < 0L;
        }
    }

}
