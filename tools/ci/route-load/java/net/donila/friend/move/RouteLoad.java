package net.donila.friend.move;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadPoolExecutor;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.Heightmap;

/** Dedicated-server route churn only. No clients, rendering or unrelated AI goals. */
public final class RouteLoad implements ModInitializer {
    private static final int[] SIZES = {1, 10, 50, 100};
    private static final int WARMUP = 60, SAMPLES = 200, DRAIN = 40;
    private final long[] nanos = new long[SAMPLES];
    private final List<BoryaEntity> actors = new ArrayList<>();
    private final List<Thinker> requests = new ArrayList<>();
    private final List<Thinker> cancelled = new ArrayList<>();
    private final IdentityHashMap<Runnable, Integer> firstSeen = new IdentityHashMap<>();
    private ThreadPoolExecutor pool;
    private Field snapshot;
    private boolean bounded;
    private int phase, tick, peak, maxAge, unfinished, reached, columns;
    private long start;
    private BlockPos origin;

    @Override public void onInitialize() {
        // Loom launcher threads outlive the dedicated server even after world save.
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Runtime.getRuntime().halt(phase == SIZES.length ? 0 : 1));
        ServerTickEvents.START_SERVER_TICK.register(server -> {
            start = System.nanoTime();
            if (phase == SIZES.length) return;
            try {
                if (pool == null) setup(server);
                if (tick == 0) populate(server);
                if (tick < WARMUP + SAMPLES && tick % 10 == 0) {
                    cancel();
                    for (int i = 0; i < actors.size(); i++) {
                        var actor = actors.get(i);
                        int dx = (tick / 10 % 2 == 0) ? 30 : -30;
                        requests.add(Thinker.start(server.overworld(), actor.blockPosition(),
                            origin.offset(dx, 0, i % 10), actor.body(), 50.0, true));
                    }
                }
                if (tick == WARMUP + SAMPLES) cancel();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(this::record);
    }

    private void setup(MinecraftServer server) throws ReflectiveOperationException {
        Class<?> owner;
        try {
            owner = Class.forName("net.donila.friend.move.RouteQueue");
            bounded = true;
        } catch (ClassNotFoundException baseline) {
            owner = Thinker.class;
        }
        Field executor = owner.getDeclaredField("POOL");
        executor.setAccessible(true);
        pool = (ThreadPoolExecutor) executor.get(null);
        try {
            snapshot = Thinker.class.getDeclaredField("world");
        } catch (NoSuchFieldException sharedWorker) {
            snapshot = Thinker.class.getSuperclass().getDeclaredField("world");
        }
        snapshot.setAccessible(true);
        var level = server.overworld();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                level.setChunkForced(x, z, true);
                level.getChunk(x, z);
            }
        }
        origin = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.ZERO);
    }

    private void populate(MinecraftServer server) {
        actors.clear();
        cancelled.clear();
        firstSeen.clear();
        peak = maxAge = unfinished = reached = columns = 0;
        for (int i = 0; i < SIZES[phase]; i++) {
            var actor = java.util.Objects.requireNonNull(ModEntities.BORYA.create(server.overworld()));
            actor.moveTo(origin.offset(i % 10, 0, i / 10), 0, 0);
            actors.add(actor);
        }
    }

    private void cancel() {
        for (Thinker request : requests) {
            if (!request.ready()) unfinished++;
            else if (request.answer().reached()) reached++;
            request.drop();
            if (bounded && !request.answer().isEmpty()) throw new IllegalStateException("stale route");
            cancelled.add(request);
        }
        requests.clear();
    }

    private void record(MinecraftServer server) {
        if (phase == SIZES.length) return;
        if (tick >= WARMUP && tick < WARMUP + SAMPLES) nanos[tick - WARMUP] = System.nanoTime() - start;
        Set<Runnable> queued = Collections.newSetFromMap(new IdentityHashMap<>());
        queued.addAll(pool.getQueue());
        firstSeen.keySet().retainAll(queued);
        for (Runnable job : queued) {
            firstSeen.putIfAbsent(job, tick);
            maxAge = Math.max(maxAge, tick - firstSeen.get(job));
        }
        peak = Math.max(peak, queued.size());
        if (++tick < WARMUP + SAMPLES + DRAIN) return;
        int retained = 0;
        try {
            for (Thinker request : cancelled) {
                if (snapshot.get(request) != null) retained++;
                columns += request.chunks();
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        Arrays.sort(nanos);
        System.out.printf(Locale.ROOT,
            "CI_ROUTE_SAMPLE actors=%d median_ms=%.3f p95_ms=%.3f p99_ms=%.3f peak_queue=%d oldest_ticks=%d cancelled_pending=%d retained_snapshots=%d reached=%d columns=%d%n",
            actors.size(), percentile(50), percentile(95), percentile(99), peak, maxAge, unfinished, retained, reached, columns);
        if (bounded && (peak > 32 || retained != 0)) throw new IllegalStateException("route queue failed to drain");
        tick = 0;
        if (++phase == SIZES.length) {
            System.out.println("CI_ROUTE_LOAD_OK");
            server.halt(false);
        }
    }

    private double percentile(int value) {
        return nanos[(value * SAMPLES + 99) / 100 - 1] / 1_000_000.0;
    }
}
