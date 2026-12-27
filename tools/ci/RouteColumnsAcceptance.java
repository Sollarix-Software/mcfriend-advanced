package net.donila.friend.move;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CancellationException;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class RouteColumnsAcceptance {
    public static void main(String[] args) throws Exception {
        BlockingQueue<Runnable> tasks = new LinkedBlockingQueue<>();
        Executor server = tasks::add;
        Thread owner = Thread.currentThread();
        AtomicInteger world = new AtomicInteger(1);
        AtomicInteger reads = new AtomicInteger();
        RouteColumns.TickCache<Integer> cache = new RouteColumns.TickCache<>();
        RouteColumns.Capture<AtomicInteger, Integer> capture = (level, x, z) -> {
            if (Thread.currentThread() != owner) throw new AssertionError("off-thread world access");
            reads.incrementAndGet();
            return z == 1 ? null : level.get();
        };
        var first = new RouteColumns<>(world, server, -1, 0, 16, cache, capture);
        if (first.get(1, 0) != null || reads.get() != 0) throw new AssertionError("outside radius");
        if (first.get(-1, 1) != null || first.get(-1, 1) != null || reads.get() != 1)
            throw new AssertionError("unloaded chunk re-read");
        FutureTask<Integer> worker = new FutureTask<>(() -> first.get(-2, 0));
        new Thread(worker).start();
        tasks.poll(2, TimeUnit.SECONDS).run();
        if (worker.get() != 1 || first.size() != 1) throw new AssertionError("capture");
        var second = new RouteColumns<>(world, server, -1, 0, 16, cache, capture);
        if (second.get(-2, 0) != 1 || reads.get() != 2) throw new AssertionError("duplicate copy");
        world.incrementAndGet();
        cache.clear();
        var third = new RouteColumns<>(world, server, -1, 0, 16, cache, capture);
        if (third.get(-2, 0) != 2 || first.get(-2, 0) != 1) throw new AssertionError("tick isolation");

        FutureTask<Boolean> waiting = new FutureTask<>(() -> {
            try {
                first.get(0, 0);
                return false;
            } catch (CancellationException expected) {
                return true;
            }
        });
        new Thread(waiting).start();
        Runnable delayed = tasks.poll(2, TimeUnit.SECONDS);
        first.cancel();
        if (!waiting.get(1, TimeUnit.SECONDS)) throw new AssertionError("worker still waiting");
        delayed.run();
        if (reads.get() != 3) throw new AssertionError("read after cancellation");
        System.out.println("CI_ROUTE_COLUMNS_OK");
    }
}
