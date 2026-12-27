package net.donila.friend.move;

import java.lang.ref.WeakReference;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Single-reader, bounded cache. Only the server thread may capture a column.
 * A queued search holds no chunks. Each visited column is frozen on first use. */
final class RouteColumns<W, C> {
    interface Capture<W, C> {
        C read(W world, int x, int z);
    }

    // Published copies only. The server is the sole writer and clears these
    // between ticks. A route keeps its own first observation across ticks.
    static final class TickCache<C> {
        private final ConcurrentHashMap<Long, C> copies = new ConcurrentHashMap<>();

        void clear() {
            copies.clear();
        }
    }

    private final TickCache<C> cache;
    private final WeakReference<W> world;
    private final WeakReference<Executor> server;
    private final Thread owner = Thread.currentThread();
    private final Capture<W, C> capture;
    private final int left, north, width, depth;
    private final Object[] columns;
    private static final Object MISSING = new Object();
    private volatile FutureTask<C> pending;
    private volatile boolean cancelled;
    private int count;

    RouteColumns(W world, Executor server, int x, int z, int radius, TickCache<C> cache, Capture<W, C> capture) {
        this.cache = cache;
        this.world = new WeakReference<>(world);
        this.server = new WeakReference<>(server);
        this.capture = capture;
        left = (x - radius) >> 4;
        north = (z - radius) >> 4;
        width = ((x + radius) >> 4) - left + 1;
        depth = ((z + radius) >> 4) - north + 1;
        columns = new Object[width * depth];
    }

    int size() {
        return count;
    }

    void cancel() {
        cancelled = true;
        FutureTask<C> task = pending;
        if (task != null) task.cancel(false);
    }

    @SuppressWarnings("unchecked")
    C get(int x, int z) {
        int dx = x - left, dz = z - north;
        if (dx < 0 || dz < 0 || dx >= width || dz >= depth) return null;
        int index = dz * width + dx;
        Object value = columns[index];
        if (value == null) {
            C column = fetch(x, z);
            if (column != null) count++;
            columns[index] = column == null ? MISSING : column;
            return column;
        }
        return value == MISSING ? null : (C) value;
    }

    private C read(int x, int z) {
        W level = world.get();
        if (cancelled || level == null || Thread.currentThread() != owner) throw new CancellationException();
        long key = key(x, z);
        C column = cache.copies.get(key);
        if (column == null) {
            column = capture.read(level, x, z);
            if (column != null && cache.copies.size() < 441) cache.copies.put(key, column);
        }
        return column;
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    private C fetch(int x, int z) {
        if (Thread.currentThread() == owner) return read(x, z);
        C cached = cache.copies.get(key(x, z));
        if (cached != null) return cached;
        Executor executor = server.get();
        if (executor == null) throw new CancellationException();
        FutureTask<C> task = new FutureTask<>(() -> read(x, z));
        pending = task;
        try {
            if (cancelled) throw new CancellationException();
            executor.execute(task);
            return task.get(2, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new CancellationException();
        } catch (TimeoutException timeout) {
            throw new CancellationException();
        } catch (ExecutionException failed) {
            if (failed.getCause() instanceof CancellationException) throw new CancellationException();
            throw new IllegalStateException(failed.getCause());
        } finally {
            task.cancel(false);
            pending = null;
        }
    }
}
