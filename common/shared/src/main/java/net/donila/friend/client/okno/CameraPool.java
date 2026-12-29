package net.donila.friend.client.okno;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/** Buffer indices follow the current chunk-layer order. A pool is either complete or absent. */
final class CameraPool<L, B> {
    private final Function<L, B> create;
    private final BiFunction<L, B, B> reset;
    private final Consumer<B> release;
    private List<L> layers = List.of();
    private List<B> buffers = List.of();

    CameraPool(Function<L, B> create, BiFunction<L, B, B> reset, Consumer<B> release) {
        this.create = create;
        this.reset = reset;
        this.release = release;
    }

    void allocate(List<L> requested) {
        if (layers.equals(requested)) return;
        close();
        List<L> order = List.copyOf(requested);
        List<B> next = new ArrayList<>(order.size());
        try {
            for (L layer : order) next.add(Objects.requireNonNull(create.apply(layer)));
        } catch (RuntimeException | Error failure) {
            if (release != null) releaseAll(next, failure);
            throw failure;
        }
        layers = order;
        buffers = next;
    }

    B get(int index) { return buffers.get(index); }

    void clear() {
        for (int i = 0; i < buffers.size(); i++) {
            buffers.set(i, reset.apply(layers.get(i), buffers.get(i)));
        }
    }

    void close() {
        // Old BufferBuilder has no explicit release. Reuse it across window sessions.
        if (release == null) return;
        List<B> old = buffers;
        layers = List.of();
        buffers = List.of();
        releaseAll(old, null);
    }

    private void releaseAll(List<B> resources, Throwable initial) {
        Throwable failure = initial;
        for (B buffer : resources) {
            try {
                release.accept(buffer);
            } catch (RuntimeException | Error problem) {
                if (failure == null) failure = problem;
                else if (failure != problem) failure.addSuppressed(problem);
            }
        }
        if (initial == null) {
            if (failure instanceof RuntimeException exception) throw exception;
            if (failure instanceof Error error) throw error;
        }
    }
}
