package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.LongSupplier;
import net.donila.friend.mind.Settings;

/** Count only loaded chunks away from players and respect the normal per-chunk mob cap. */
final class HostileSpawning {
    private HostileSpawning() {}

    private static final double PLAYER_RADIUS = 128.0;
    private static final double PLAYER_RADIUS_SQUARED = PLAYER_RADIUS * PLAYER_RADIUS;

    static boolean playerNearby(int x, int z, double playerX, double playerZ, boolean spectator) {
        if (spectator) return false;
        double dx = (x * 16 + 8) - playerX;
        double dz = (z * 16 + 8) - playerZ;
        return dx * dx + dz * dz < PLAYER_RADIUS_SQUARED;
    }

    static void tick(Object level, List<? extends BoryaEntity> companions, HostilesAroundBorya world) {
        if (!remember(level, companions) || !world.monstersEnabled()) return;
        Set<Long> loaded = around(companions, world);
        if (loaded.isEmpty()) return;
        spawn(loaded, world.capacity(), count(world, loaded), world::seed, world::spawn);
    }

    static int count(HostilesAroundBorya world, Set<Long> chunks) {
        if (chunks.isEmpty()) return 0;
        int x0 = Integer.MAX_VALUE;
        int z0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z1 = Integer.MIN_VALUE;
        for (long chunk : chunks) {
            int x = HostilesAroundBorya.chunkX(chunk);
            int z = HostilesAroundBorya.chunkZ(chunk);
            x0 = Math.min(x0, x);
            z0 = Math.min(z0, z);
            x1 = Math.max(x1, x);
            z1 = Math.max(z1, z);
        }
        return world.countMonsters(chunks, x0, z0, x1, z1);
    }

    interface Attempt {
        void spawn(long chunk, int[] count, int limit);
    }

    static Set<Long> around(List<? extends BoryaEntity> companions, HostilesAroundBorya world) {
        int radius = Math.max(0, Settings.get().ownLoading() - 2);
        Set<Long> result = new LinkedHashSet<>();
        for (BoryaEntity who : companions) {
            int x = (int)Math.floor(who.getX()) >> 4;
            int z = (int)Math.floor(who.getZ()) >> 4;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int cx = x + dx;
                    int cz = z + dz;
                    if (!world.nearPlayer(cx, cz) && world.canSpawn(cx, cz)) {
                        result.add(HostilesAroundBorya.pack(cx, cz));
                    }
                }
            }
        }
        return result;
    }

    static void spawn(Set<Long> chunks, int perChunk, int present, LongSupplier seed, Attempt attempt) {
        int limit = perChunk * chunks.size() / 289;
        if (present >= limit) return;
        int[] count = {present};
        List<Long> order = new ArrayList<>(chunks);
        Collections.shuffle(order, new Random(seed.getAsLong()));
        for (long chunk : order) {
            if (count[0] >= limit) break;
            attempt.spawn(chunk, count, limit);
        }
    }

    // Store coordinates, never entities, so that an unloaded level can be collected.
    private static final java.util.Map<Object, double[]> POSITIONS = new java.util.WeakHashMap<>();

    static boolean remember(Object level, List<? extends BoryaEntity> companions) {
        if (companions.isEmpty()) {
            POSITIONS.remove(level);
            return false;
        }
        double[] positions = new double[companions.size() * 3];
        int i = 0;
        for (BoryaEntity who : companions) {
            positions[i++] = who.getX();
            positions[i++] = who.getY();
            positions[i++] = who.getZ();
        }
        POSITIONS.put(level, positions);
        return true;
    }

    static double nearest(double player, Object level, double x, double y, double z) {
        double[] positions = POSITIONS.get(level);
        if (positions == null) return player;
        double result = player;
        for (int i = 0; i < positions.length; i += 3) {
            double dx = positions[i] - x;
            double dy = positions[i + 1] - y;
            double dz = positions[i + 2] - z;
            result = Math.min(result, dx * dx + dy * dy + dz * dz);
        }
        return result;
    }
}
