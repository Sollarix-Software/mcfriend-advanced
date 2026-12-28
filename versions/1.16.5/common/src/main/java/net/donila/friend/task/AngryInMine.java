/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Moves;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Passage;
import net.donila.friend.task.OwnMine;
import net.donila.friend.task.HostileMove;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

public final class AngryInMine {
    public static volatile boolean ALONG_AIR;
    private AngryInMine() {}

    private static final MineDanger<ServerWorld, BlockPos, MobEntity, Vec3d, BlockPos.Mutable> RULES = new MineDanger<ServerWorld, BlockPos, MobEntity, Vec3d, BlockPos.Mutable>() {
        ServerWorld world(BoryaEntity who) { return ErrandWorld.server(who) ? MinePort.server(who) : null; }
        MineState<BlockPos> state(BoryaEntity who) { return who.ownMine(); }
        int storey(OwnMine mine, BlockPos pos) { return mine.storeyCell(pos); }
        BlockPos platform(OwnMine mine, int index) { return mine.storey(index).platform(); }
        void record(OwnMine mine, BlockPos pos, List<BlockPos> wall, long tick) { mine.droveAway(pos, wall, tick); }
        long time(ServerWorld level) { return level.getTime(); }
        boolean underground(ServerWorld level, BlockPos point) { return Where.underGround(level, point); }
        int surface(ServerWorld level, BlockPos p) { return level.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()); }
        Iterable<MobEntity> mobs(BoryaEntity who) { return who.enemy().angry2(); }
        MobEntity attacker(BoryaEntity who) { return who.enemy().aim(who); }
        boolean known(BoryaEntity who, MobEntity m) { return who.enemy().know(m); }
        boolean manageable(BoryaEntity who, MobEntity m) { return Fight.willTake(who, m); }
        boolean alive(MobEntity m) { return m.isAlive(); }
        UUID id(MobEntity m) { return m.getUuid(); }
        boolean sees(MobEntity m, BoryaEntity who) { return m.canSee(who); }
        boolean shooter(MobEntity m) { return Enemies.arrow2(m); }
        boolean spider(MobEntity m) { return m instanceof SpiderEntity; }
        String name(MobEntity m) { return m.getType().getName().getString(); }
        double distance(MobEntity m, BoryaEntity who) { return m.squaredDistanceTo(who); }
        Vec3d location(MobEntity m) { return m.getPos(); }
        BlockPos at(MobEntity m) { return m.getBlockPos(); }
        Target bounds(MobEntity m) { Box b = m.getBoundingBox(); return new Target(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ); }
        BlockPos here(BoryaEntity who) { return ErrandWorld.block(who); }
        String label(BlockPos p) { return PositionText.format(p); }
        boolean near(BlockPos p, BlockPos other, double radius) { return p.isWithinDistance(other, radius); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        long pack(BlockPos pos) { return pos.asLong(); }
        long pack(int x, int y, int z) { return BlockPos.asLong(x, y, z); }
        BlockPos unpack(long key) { return BlockPos.fromLong(key); }
        int unpackX(long key) { return BlockPos.unpackLongX(key); }
        int unpackY(long key) { return BlockPos.unpackLongY(key); }
        int unpackZ(long key) { return BlockPos.unpackLongZ(key); }
        BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.add(dx, dy, dz); }
        BlockPos.Mutable cursor() { return new BlockPos.Mutable(); }
        BlockPos.Mutable setY(BlockPos.Mutable cursor, int y) { cursor.setY(y); return cursor; }
        BlockPos.Mutable set(BlockPos.Mutable cursor, int x, int y, int z) { return cursor.set(x, y, z); }
        boolean opens(ServerWorld level, BlockPos p) { return HostileMove.opens(level, p); }
        boolean occupied(ServerWorld level, BlockPos p) { return !level.getNonSpectatingEntities(LivingEntity.class, new Box(p)).isEmpty(); }
        boolean build(BoryaEntity who, ServerWorld level, BlockPos p) { if (!Burrow.setDown2(who, level, p)) return false; Placed.of(level).noteDown(p); return true; }
        int inHand(BoryaEntity who) { return Moves.canLayWith(who.getMainHandStack()) ? who.getMainHandStack().getCount() : 0; }
        Passage passageTo(ServerWorld level, BoryaEntity who, BlockPos p, List<HostileMove> moves, List<Vec3d> mobs) { return new Passage(level, who, who.ownMine(), p, moves, mobs); }
        HostileMove route(ServerWorld level, BlockPos from, BlockPos to) { return HostileMove.offFrom(level, from, to); }
        boolean contains(HostileMove move, BlockPos pos) { return move.exists(pos); }
        int steps(HostileMove move, BlockPos pos) { return move.step2(pos); }
        void protect(HostileMove move, ServerWorld level, int stone, Set<BlockPos> wall) { move.wall2(level, stone, wall); }
    };

    public static boolean own(BoryaEntity who) {
        return RULES.own(who);
    }

    public static MobEntity angryBy(BoryaEntity who, BlockPos where, double r) {
        return RULES.angryBy(who, where, r);
    }

    static boolean inOwnMove(OwnMine sh, BoryaEntity who) {
        return RULES.inOwnMove(sh, who);
    }

    public static boolean behindWall(BoryaEntity who, MobEntity m) {
        return RULES.behindWall(who, m);
    }

    public static boolean moveExists() {
        return RULES.moveExists();
    }

    static Passage passage(BoryaEntity who, ServerWorld world3) {
        return RULES.passage(who, world3);
    }

    public static void moveAngry(BoryaEntity who, ServerWorld world3, int stone2) {
        RULES.moveAngry(who, world3, stone2);
    }

    public static boolean filledIn(BoryaEntity who, ServerWorld world3, MobEntity m) {
        return RULES.filledIn(who, world3, m);
    }

    public static BlockPos whereToRun(BoryaEntity who, ServerWorld world3, MobEntity m) {
        return RULES.whereToRun(who, world3, m);
    }

    public static BlockPos whereToRun(BoryaEntity who, ServerWorld world3, MobEntity m, boolean nearby) {
        return RULES.whereToRun(who, world3, m, nearby);
    }

    public static boolean homeOffFromEntrance(BoryaEntity who, ServerWorld world3, MobEntity m, BlockPos whereTo) {
        return RULES.homeOffFromEntrance(who, world3, m, whereTo);
    }

    public static MobEntity manyAngry(BoryaEntity who, ServerWorld world3) {
        return RULES.manyAngry(who, world3);
    }

    public static int angryNearby(BoryaEntity who) {
        return RULES.angryNearby(who);
    }

    static boolean willReach(BoryaEntity who, ServerWorld world3, MobEntity m) {
        return RULES.willReach(who, world3, m);
    }

    public static void notRanTo(BoryaEntity who, BlockPos whereTo) {
        RULES.notRanTo(who, whereTo);
    }

    public static boolean onPrepRun(BoryaEntity who, ServerWorld world3, MobEntity mob) {
        return RULES.onPrepRun(who, world3, mob);
    }

    public static boolean fromBoxUp(BoryaEntity who, ServerWorld world3, boolean quiet) {
        return RULES.fromBoxUp(who, world3, quiet);
    }
}
