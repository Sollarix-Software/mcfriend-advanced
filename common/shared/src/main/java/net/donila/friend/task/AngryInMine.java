package net.donila.friend.task;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Moves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AngryInMine {
    public static volatile boolean ALONG_AIR;
    private AngryInMine() {}

    private static final MineDanger<ServerLevel, BlockPos, Mob, Vec3, MutableBlockPos> RULES = new MineDanger<ServerLevel, BlockPos, Mob, Vec3, MutableBlockPos>() {
        ServerLevel world(BoryaEntity who) { return ErrandWorld.server(who) ? MinePort.server(who) : null; }
        MineState<BlockPos> state(BoryaEntity who) { return who.ownMine(); }
        int storey(OwnMine mine, BlockPos pos) { return mine.storeyCell(pos); }
        BlockPos platform(OwnMine mine, int index) { return mine.storey(index).platform(); }
        void record(OwnMine mine, BlockPos pos, List<BlockPos> wall, long tick) { mine.droveAway(pos, wall, tick); }
        long time(ServerLevel level) { return level.getGameTime(); }
        boolean underground(ServerLevel level, BlockPos point) { return Where.underGround(level, point); }
        int surface(ServerLevel level, BlockPos p) { return level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()); }
        Iterable<Mob> mobs(BoryaEntity who) { return who.enemy().angry2(); }
        Mob attacker(BoryaEntity who) { return who.enemy().aim(who); }
        boolean known(BoryaEntity who, Mob m) { return who.enemy().know(m); }
        boolean manageable(BoryaEntity who, Mob m) { return Fight.willTake(who, m); }
        boolean alive(Mob m) { return m.isAlive(); }
        UUID id(Mob m) { return m.getUUID(); }
        boolean sees(Mob m, BoryaEntity who) { return m.hasLineOfSight(who); }
        boolean shooter(Mob m) { return Enemies.arrow2(m); }
        boolean spider(Mob m) { return m instanceof Spider; }
        String name(Mob m) { return m.getType().getDescription().getString(); }
        double distance(Mob m, BoryaEntity who) { return m.distanceToSqr(who); }
        Vec3 location(Mob m) { return m.position(); }
        BlockPos at(Mob m) { return m.blockPosition(); }
        Target bounds(Mob m) { AABB b = m.getBoundingBox(); return new Target(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ); }
        BlockPos here(BoryaEntity who) { return ErrandWorld.block(who); }
        String label(BlockPos p) { return p.toShortString(); }
        boolean near(BlockPos p, BlockPos other, double radius) { return p.closerThan(other, radius); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        long pack(BlockPos pos) { return pos.asLong(); }
        long pack(int x, int y, int z) { return BlockPos.asLong(x, y, z); }
        BlockPos unpack(long key) { return BlockPos.of(key); }
        int unpackX(long key) { return BlockPos.getX(key); }
        int unpackY(long key) { return BlockPos.getY(key); }
        int unpackZ(long key) { return BlockPos.getZ(key); }
        BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.offset(dx, dy, dz); }
        MutableBlockPos cursor() { return new MutableBlockPos(); }
        MutableBlockPos setY(MutableBlockPos cursor, int y) { cursor.setY(y); return cursor; }
        MutableBlockPos set(MutableBlockPos cursor, int x, int y, int z) { return cursor.set(x, y, z); }
        boolean opens(ServerLevel level, BlockPos p) { return HostileMove.opens(level, p); }
        boolean occupied(ServerLevel level, BlockPos p) { return !level.getEntitiesOfClass(LivingEntity.class, new AABB(p)).isEmpty(); }
        boolean build(BoryaEntity who, ServerLevel level, BlockPos p) { if (!Burrow.setDown2(who, level, p)) return false; Placed.of(level).noteDown(p); return true; }
        int inHand(BoryaEntity who) { return Moves.canLayWith(who.getMainHandItem()) ? who.getMainHandItem().getCount() : 0; }
        Passage passageTo(ServerLevel level, BoryaEntity who, BlockPos p, List<HostileMove> moves, List<Vec3> mobs) { return new Passage(level, who, who.ownMine(), p, moves, mobs); }
        HostileMove route(ServerLevel level, BlockPos from, BlockPos to) { return HostileMove.offFrom(level, from, to); }
        boolean contains(HostileMove move, BlockPos pos) { return move.exists(pos); }
        int steps(HostileMove move, BlockPos pos) { return move.step2(pos); }
        void protect(HostileMove move, ServerLevel level, int stone, Set<BlockPos> wall) { move.wall2(level, stone, wall); }
    };

    public static boolean own(BoryaEntity who) {
        return RULES.own(who);
    }

    public static Mob angryBy(BoryaEntity who, BlockPos where, double r) {
        return RULES.angryBy(who, where, r);
    }

    static boolean inOwnMove(OwnMine sh, BoryaEntity who) {
        return RULES.inOwnMove(sh, who);
    }

    public static boolean behindWall(BoryaEntity who, Mob m) {
        return RULES.behindWall(who, m);
    }

    public static boolean moveExists() {
        return RULES.moveExists();
    }

    static Passage passage(BoryaEntity who, ServerLevel world3) {
        return RULES.passage(who, world3);
    }

    public static void moveAngry(BoryaEntity who, ServerLevel world3, int stone2) {
        RULES.moveAngry(who, world3, stone2);
    }

    public static boolean filledIn(BoryaEntity who, ServerLevel world3, Mob m) {
        return RULES.filledIn(who, world3, m);
    }

    public static BlockPos whereToRun(BoryaEntity who, ServerLevel world3, Mob m) {
        return RULES.whereToRun(who, world3, m);
    }

    public static BlockPos whereToRun(BoryaEntity who, ServerLevel world3, Mob m, boolean nearby) {
        return RULES.whereToRun(who, world3, m, nearby);
    }

    public static boolean homeOffFromEntrance(BoryaEntity who, ServerLevel world3, Mob m, BlockPos whereTo) {
        return RULES.homeOffFromEntrance(who, world3, m, whereTo);
    }

    public static Mob manyAngry(BoryaEntity who, ServerLevel world3) {
        return RULES.manyAngry(who, world3);
    }

    public static int angryNearby(BoryaEntity who) {
        return RULES.angryNearby(who);
    }

    static boolean willReach(BoryaEntity who, ServerLevel world3, Mob m) {
        return RULES.willReach(who, world3, m);
    }

    public static void notRanTo(BoryaEntity who, BlockPos whereTo) {
        RULES.notRanTo(who, whereTo);
    }

    public static boolean onPrepRun(BoryaEntity who, ServerLevel world3, Mob mob) {
        return RULES.onPrepRun(who, world3, mob);
    }

    public static boolean fromBoxUp(BoryaEntity who, ServerLevel world3, boolean quiet) {
        return RULES.fromBoxUp(who, world3, quiet);
    }
}
