package net.donila.friend.entity;

import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

public final class HostilesAroundBorya {
    public static long gave;
    private final ServerLevel world3;

    private HostilesAroundBorya(ServerLevel world3) {
        this.world3 = world3;
    }

    public static double nearest(double player, Level world3, double x, double y, double z) {
        return HostileSpawning.nearest(player, world3, x, y, z);
    }

    public static void tick(ServerLevel world3) {
        List<? extends BoryaEntity> BORYA = world3.getEntities(ModEntities.BORYA, b -> b.isAlive());
        HostileSpawning.tick(world3, BORYA, new HostilesAroundBorya(world3));
    }

    boolean monstersEnabled() {
        return world3.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
            && world3.getDifficulty() != Difficulty.PEACEFUL && world3.getServer().isSpawningMonsters();
    }

    long seed() { return world3.random.nextLong(); }
    int capacity() { return MobCategory.MONSTER.getMaxInstancesPerChunk(); }

    void spawn(long toward, int[] angry, int bound) {
        LevelChunk piece3 = world3.getChunkSource().getChunkNow(ChunkPos.getX(toward), ChunkPos.getZ(toward));
        if (piece3 == null) return;
        NaturalSpawner.spawnCategoryForChunk(MobCategory.MONSTER, world3, piece3, (type, place3, ch) -> angry[0] < bound, (mob, ch) -> {
            angry[0]++;
            gave++;
        });
    }

    public static Set<Long> piece2(ServerLevel world3, List<? extends BoryaEntity> companions) {
        return HostileSpawning.around(companions, new HostilesAroundBorya(world3));
    }

    boolean canSpawn(int x, int z) {
        ChunkPos toward = new ChunkPos(x, z);
        return world3.isNaturalSpawningAllowed(toward) && world3.getWorldBorder().isWithinBounds(toward);
    }

    boolean nearPlayer(int x, int z) {
        for (ServerPlayer player : world3.players()) {
            if (HostileSpawning.playerNearby(x, z, player.getX(), player.getZ(), player.isSpectator())) return true;
        }
        return false;
    }

    static int chunkX(long chunk) { return ChunkPos.getX(chunk); }
    static int chunkZ(long chunk) { return ChunkPos.getZ(chunk); }
    static long pack(int x, int z) { return new ChunkPos(x, z).toLong(); }

    public static int angry(ServerLevel world3, Set<Long> chunks) {
        return HostileSpawning.count(new HostilesAroundBorya(world3), chunks);
    }

    int countMonsters(Set<Long> piece2, int x0, int z0, int x1, int z1) {
        AABB frameBox = new AABB(x0 * 16.0, world3.getMinBuildHeight(), z0 * 16.0, (x1 + 1) * 16.0, world3.getMaxBuildHeight(), (z1 + 1) * 16.0);
        return world3.getEntitiesOfClass(
                Mob.class,
                frameBox,
                m -> m.getType().getCategory() == MobCategory.MONSTER
                    && !m.isPersistenceRequired()
                    && !m.requiresCustomPersistence()
                    && piece2.contains(ChunkPos.asLong(m.blockPosition()))
            )
            .size();
    }
}
