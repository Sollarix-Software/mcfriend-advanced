package net.donila.friend.move;

import java.util.Set;
import net.donila.friend.McFriend;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public final class Thinker {
    private final RouteQueue.Job job = new RouteQueue.Job(this::chew, this::abort);
    private static final int SNAPSHOT_RADIUS = 160;
    private static final double SLICE_MS = 20.0;
    private static final double HARD_MS = 8000.0;
    private static final int AIM_NODES = 300000;
    private static final int EDGE_ASKS = 20000;
    public static volatile boolean ALONG_WORK = false;
    private static final int WORK_AT_ONCE_NOW = 1000;
    private static final int WORK_FAR = 12000;
    private static final int WORK_TO_SUPPORT_N = 60000;
    private static final int WORK_PIECE = 250;
    private Router.Search search;
    private Snapshot world;
    private boolean running;
    private final BlockPos from;
    private volatile int chunks;
    private final double cap;
    private final boolean aiming;
    private volatile Route answer;
    private volatile boolean ready;
    private volatile boolean dropped;
    private volatile double spent;
    private volatile boolean edged;
    private volatile String chose = "";
    private static final double STICKY = 0.5;

    private Thinker(Router.Search search, Snapshot world, BlockPos from, int chunks, double cap, boolean aiming) {
        this.search = search;
        this.world = world;
        this.from = from;
        this.chunks = chunks;
        this.cap = cap;
        this.aiming = aiming;
    }

    public static Thinker start(Level level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming) {
        return start(level, from, goal, body, cap, aiming, Set.of());
    }

    public static Thinker start(Level level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming, Set<BlockPos> sticky) {
        return start(level, from, goal, body, cap, aiming, sticky, Set.of());
    }

    public static Thinker start(
        Level level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming, Set<BlockPos> sticky, Set<Router.Leap> banned
    ) {
        return start(level, from, goal, body, cap, aiming, sticky, banned, Set.of(), Set.of());
    }

    public static Thinker start(
        Level level,
        BlockPos from,
        BlockPos goal,
        Moves.Body body,
        double cap,
        boolean aiming,
        Set<BlockPos> sticky,
        Set<Router.Leap> banned,
        Set<BlockPos> gone,
        Set<BlockPos> put
    ) {
        return start(level, from, goal, body, cap, aiming, sticky, banned, gone, put, Set.of());
    }

    public static Thinker start(
        Level level,
        BlockPos from,
        BlockPos goal,
        Moves.Body body,
        double cap,
        boolean aiming,
        Set<BlockPos> sticky,
        Set<Router.Leap> banned,
        Set<BlockPos> gone,
        Set<BlockPos> put,
        Set<BlockPos> dry
    ) {
        Snapshot world = Snapshot.around(level, from, 160);
        Router.Search search = Router.begin(world, from, goal, body);
        if (!gone.isEmpty() || !put.isEmpty() || !dry.isEmpty()) {
            search.pending(gone, put, dry);
        }

        if (!sticky.isEmpty()) {
            search.sticky(sticky, 0.5);
        }

        if (!banned.isEmpty()) {
            search.avoid(banned);
        }

        if (aiming) {
            search.cap(300000);
        }

        Thinker thinker = new Thinker(search, world, from, world.size(), cap, aiming);
        thinker.job.submit();
        return thinker;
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
        if (ALONG_WORK) {
            this.grindByWork();
        } else {
            long began = System.nanoTime();

            while (!this.dropped) {
                boolean over = this.search.think(20.0);
                this.spent = (System.nanoTime() - began) / 1000000.0;
                if (over) {
                    break;
                }

                if (this.aiming && this.world.unknown() >= 20000) {
                    this.edged = true;
                    break;
                }

                if (this.aiming && this.spent >= 8000.0 || !(this.cap <= 0.0) && !(this.spent < this.cap) && !this.search.aiming().isEmpty()) {
                    break;
                }
            }

            if (!this.dropped) {
                this.answer = this.pick();
                this.chose = this.search.candidates();
                this.ready = true;
            }
        }
    }

    private void grindByWork() {
        long began = System.nanoTime();
        int soft = this.cap <= 0.0 ? Integer.MAX_VALUE : (this.cap < 1000.0 ? 1000 : 12000);

        while (!this.dropped) {
            boolean over = this.search.thinkUpTo(this.search.visited() + 250);
            this.spent = (System.nanoTime() - began) / 1000000.0;
            if (over) {
                break;
            }

            if (this.aiming && this.world.unknown() >= 20000) {
                this.edged = true;
                break;
            }

            if (this.aiming && this.search.visited() >= 60000 || this.search.visited() >= soft && !this.search.aiming().isEmpty()) {
                break;
            }
        }

        if (!this.dropped) {
            this.answer = this.pick();
            this.chose = this.search.candidates();
            this.ready = true;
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

    public BlockPos from() {
        return this.from;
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
