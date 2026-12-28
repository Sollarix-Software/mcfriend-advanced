package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.SpawnHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;

public final class HostilesAroundBorya {
    public static long gave;
    private final ServerWorld world3;

    private HostilesAroundBorya(ServerWorld world3) {
        this.world3 = world3;
    }

    public static double nearest(double player, World world3, double x, double y, double z) {
        return HostileSpawning.nearest(player, world3, x, y, z);
    }

    public static void tick(ServerWorld world3) {
        // 1.16.5: глобальный поиск по списку сущностей (2-arg), не по гигантскому Box (зависал сервер).
        List<BoryaEntity> BORYA = new ArrayList<BoryaEntity>();
        for (net.minecraft.entity.Entity e : world3.getEntitiesByType(ModEntities.BORYA, b -> b.isAlive())) {
            if (e instanceof BoryaEntity) BORYA.add((BoryaEntity) e);
        }
        HostileSpawning.tick(world3, BORYA, new HostilesAroundBorya(world3));
    }

    boolean monstersEnabled() {
        return world3.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING)
            && world3.getDifficulty() != Difficulty.PEACEFUL;
    }

    long seed() { return world3.random.nextLong(); }
    int capacity() { return SpawnGroup.MONSTER.getCapacity(); }

    void spawn(long toward, int[] angry, int bound) {
        WorldChunk piece3 = world3.getChunkManager().getWorldChunk(ChunkPos.getPackedX(toward), ChunkPos.getPackedZ(toward));
        if (piece3 == null) return;
        SpawnHelper.spawnEntitiesInChunk(SpawnGroup.MONSTER, world3, piece3, (type, place3, ch) -> angry[0] < bound, (mob, ch) -> {
            angry[0]++;
            gave++;
        });
    }

    public static Set<Long> piece2(ServerWorld world3, List<? extends BoryaEntity> companions) {
        return HostileSpawning.around(companions, new HostilesAroundBorya(world3));
    }

    boolean canSpawn(int x, int z) {
        ChunkPos toward = new ChunkPos(x, z);
        return world3.isChunkLoaded(toward.x, toward.z) && world3.getWorldBorder().contains(toward);
    }

    boolean nearPlayer(int x, int z) {
        for (ServerPlayerEntity player : world3.getPlayers()) {
            if (HostileSpawning.playerNearby(x, z, player.getX(), player.getZ(), player.isSpectator())) return true;
        }
        return false;
    }

    static int chunkX(long chunk) { return ChunkPos.getPackedX(chunk); }
    static int chunkZ(long chunk) { return ChunkPos.getPackedZ(chunk); }
    static long pack(int x, int z) { return new ChunkPos(x, z).toLong(); }

    public static int angry(ServerWorld world3, Set<Long> chunks) {
        return HostileSpawning.count(new HostilesAroundBorya(world3), chunks);
    }

    int countMonsters(Set<Long> piece2, int x0, int z0, int x1, int z1) {
        Box frameBox = new Box((double)x0 * 16.0, (double)0, (double)z0 * 16.0, (double)(x1 + 1) * 16.0, (double)world3.getHeight(), (double)(z1 + 1) * 16.0);
        return world3.getEntitiesByClass(MobEntity.class, frameBox, m -> m.getType().getSpawnGroup() == SpawnGroup.MONSTER && !m.isPersistent() && !m.cannotDespawn() && piece2.contains(new ChunkPos(m.getBlockPos()).toLong())).size();
    }
}

