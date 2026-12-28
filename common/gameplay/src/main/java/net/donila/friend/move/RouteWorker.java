package net.donila.friend.move;

import net.donila.friend.McFriend;

/** Owns the snapshot until cancellation or the last worker slice. */
public abstract class RouteWorker {
    final RouteQueue.Job job = new RouteQueue.Job(this::chew, this::abort);
    static final int SNAPSHOT_RADIUS = 160;
    private static final double SLICE_MS = 20.0;
    private static final double HARD_MS = 8000.0;
    static final int AIM_NODES = 300000;
    private static final int EDGE_ASKS = 20000;
    public static volatile boolean ALONG_WORK = false;
    private static final int WORK_AT_ONCE_NOW = 1000;
    private static final int WORK_FAR = 12000;
    private static final int WORK_TO_SUPPORT_N = 60000;
    private static final int WORK_PIECE = 250;
    private Router.Search search;
    private Snapshot world;
    private boolean running;
    private volatile int chunks;
    private final double cap;
    private final boolean aiming;
    private volatile Route answer;
    private volatile boolean ready;
    private volatile boolean dropped;
    private volatile double spent;
    private volatile boolean edged;
    private volatile String chose = "";
    static final double STICKY = 0.5;

    RouteWorker(Router.Search search, Snapshot world, int chunks, double cap, boolean aiming) {
        this.search = search;
        this.world = world;
        this.chunks = chunks;
        this.cap = cap;
        this.aiming = aiming;
    }

    private void chew() {
        synchronized (this) {
            if (this.dropped) return;
            running = true;
        }
        try {
            this.grind();
        } catch (java.util.concurrent.CancellationException stopped) {
            abort();
        } catch (Throwable trouble) {
            McFriend.LOGGER.error("Ходок: ПОИСК УПАЛ В СВОЁМ ПОТОКЕ (снимок мира, {} кусков)", this.chunks, trouble);
            this.answer = Route.NONE;
            this.ready = true;
        } finally {
            synchronized (this) {
                running = false;
                releaseSearch();
            }
        }
    }

    // Only the route and counters are needed after the worker finishes.
    private void releaseSearch() {
        if (world != null) chunks = world.size();
        search = null;
        world = null;
    }

    private void grind() {
        boolean byWork = ALONG_WORK;
        long began = System.nanoTime();
        int soft = cap <= 0 ? Integer.MAX_VALUE : (cap < 1000 ? WORK_AT_ONCE_NOW : WORK_FAR);
        while (!dropped) {
            boolean over = byWork ? search.thinkUpTo(search.visited() + WORK_PIECE) : search.think(SLICE_MS);
            spent = (System.nanoTime() - began) / 1_000_000.0;
            if (over) break;
            if (aiming && world.unknown() >= EDGE_ASKS) {
                edged = true;
                break;
            }
            if (aiming && (byWork ? search.visited() >= WORK_TO_SUPPORT_N : spent >= HARD_MS)) break;
            boolean enough = byWork ? search.visited() >= soft : cap > 0 && spent >= cap;
            if (enough && !search.aiming().isEmpty()) break;
        }
        if (!dropped) {
            answer = pick();
            chose = search.candidates();
            ready = true;
        }
    }

    private Route pick() {
        if (this.search.reached()) {
            return this.search.route();
        }

        if (this.aiming) {
            Route aimed = this.search.aiming();
            if (!aimed.isEmpty()) {
                return aimed;
            }
        }

        return this.search.route();
    }

    public boolean ready() {
        return this.ready;
    }

    public Route answer() {
        return this.dropped || this.answer == null ? Route.NONE : this.answer;
    }

    public double spent() {
        return this.spent;
    }

    public int chunks() {
        return this.chunks;
    }

    public boolean edged() {
        return this.edged;
    }

    public String chose() {
        return this.chose;
    }

    public void drop() {
        this.job.cancel();
    }

    private synchronized void abort() {
        if (world != null) world.cancel();
        if (!running) releaseSearch();
        this.dropped = true;
        this.answer = Route.NONE;
        this.ready = true;
    }
}
