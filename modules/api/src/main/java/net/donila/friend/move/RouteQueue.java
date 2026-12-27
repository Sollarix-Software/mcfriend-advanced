package net.donila.friend.move;

import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Bounded queue for route searches, with explicit release of cancelled snapshots. */
public final class RouteQueue {
    private static final int THREADS = Math.max(1, Integer.getInteger("mcfriend.thinkers", 1));
    private static final Set<Job> LIVE = ConcurrentHashMap.newKeySet();
    private static final ThreadPoolExecutor POOL = new ThreadPoolExecutor(THREADS, THREADS,
        30L, TimeUnit.SECONDS, new ArrayBlockingQueue<>(32), job -> {
            Thread thread = new Thread(job, "Ходок: поиск пути");
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY);
            return thread;
        });

    private RouteQueue() {}

    public static void clear() {
        for (Runnable queued : POOL.getQueue().toArray(new Runnable[0])) ((Job) queued).cancel();
        for (Job job : LIVE) job.cancel();
    }

    public static final class Job implements Runnable {
        private final Runnable search;
        private final Runnable abort;

        public Job(Runnable search, Runnable abort) {
            this.search = search;
            this.abort = abort;
        }

        public void submit() {
            LIVE.add(this);
            try {
                POOL.execute(this);
            } catch (RejectedExecutionException full) {
                cancel();
            }
        }

        public void cancel() {
            abort.run();
            POOL.remove(this);
            LIVE.remove(this);
        }

        @Override public void run() {
            try {
                if (LIVE.contains(this)) search.run();
            } finally {
                LIVE.remove(this);
            }
        }
    }
}
