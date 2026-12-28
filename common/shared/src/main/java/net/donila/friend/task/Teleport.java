package net.donila.friend.task;

import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.donila.friend.okno.BoryaWindow;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class Teleport extends Landing<BlockPos> {
    private final ServerLevel level;
    private final Heat heat;

    Teleport(BoryaEntity who, Player you) {
        super(who);
        route.player = you;
        level = Sleep.level(who);
        heat = Heat.of(level);
    }

    public static boolean alongNearest(BoryaEntity who, Player you) {
        return ErrandWorld.server(who) && new Teleport(who, you).closer(null);
    }

    public static boolean behindBackN(BoryaEntity who, Player you, double radius) {
        return ErrandWorld.server(who) && new Teleport(who, you).behind(radius);
    }

    public static boolean towardYouDatNoRoad(BoryaEntity who, Player you, String whySo) {
        return ErrandWorld.server(who) && new Teleport(who, you).closer(whySo);
    }

    public static boolean inWorld(BoryaEntity who, BlockPos near, String whySo) {
        return ErrandWorld.server(who) && new Teleport(who, null).enterWorld(near, whySo);
    }

    public static boolean up(BoryaEntity who, BlockPos whereTo) {
        return ErrandWorld.server(who) && !windowOpens(who)
            && new Teleport(who, who.nearbyOwner(-1)).near(whereTo, "застрял внизу, сам наверх");
    }

    int x(BlockPos p) { return p.getX(); }
    int z(BlockPos p) { return p.getZ(); }
    BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
    boolean loaded(BlockPos p) { return level.hasChunkAt(p); }
    boolean painful(BlockPos p) { return Terrain.painStands(level, p); }
    boolean thorns(BlockPos p) { return Terrain.byThorns(level, p); }
    boolean web(BlockPos p) { return level.getBlockState(p).is(Blocks.COBWEB); }
    int heatDistance(BlockPos p) { return heat.body(p); }
    double gazeX() { return route.player.getViewVector(1.0F).x; }
    double gazeZ() { return route.player.getViewVector(1.0F).z; }

    int surface(int x, int z, boolean load) {
        if (load) level.getChunk(x >> 4, z >> 4);
        return level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    BlockPos ground(int x, int z, int y) {
        return Spots.ground(level, x, z, y, 0, 0, ErrandWorld.height(who));
    }

    boolean standable(BlockPos p) { return Terrain.standable(level, p, ErrandWorld.height(who)); }
    boolean fluid(BlockPos p) { return !level.getFluidState(p).isEmpty(); }
    BlockPos below(BlockPos p) { return p.below(); }
    boolean climbable(BlockPos p) { return Terrain.climbable(level, p); }
    boolean door(BlockPos p) { return Terrain.door(level, p); }

    boolean seen(BlockPos p, boolean bottom) {
        return saw(route.player, bottom ? ErrandWorld.bottom(p)
            : new Vec3(p.getX() + 0.5, Terrain.footHeight(level, p), p.getZ() + 0.5), ErrandWorld.height(who));
    }

    void visit(int limit, Predicate<BlockPos> pass, Predicate<BlockPos> accept) {
        double height = ErrandWorld.height(who);
        BlockPos start = Terrain.footing(level, ErrandWorld.block(route.player), height);
        if (Terrain.standable(level, start, height)) {
            Road.goAround(level, start, height, THERE_TO_AND_BACK, limit, false, pass, accept);
        }
    }

    void loadChunk(BlockPos center, int dx, int dz) {
        level.getChunk(center.offset(dx, 0, dz));
    }

    BlockPos searchNear(BlockPos center, int radius, int vertical, Predicate<BlockPos> test) {
        return Spots.near(level, Spots.of(level), center, 0, radius, vertical, vertical, center, ErrandWorld.height(who), test);
    }

    String move(BlockPos p) {
        who.stop();
        moveTo(who, p);
        return p.toShortString();
    }

    public static boolean windowOpens(BoryaEntity who) {
        if (who.getServer() == null) {
            return false;
        }

        for (ServerPlayer p : who.getServer().getPlayerList().getPlayers()) {
            if (p.containerMenu instanceof BoryaWindow window && window.whose() == who) {
                return true;
            }
        }

        return false;
    }

    public static boolean onPrepScreenN(Player you, BoryaEntity who) {
        Vec3 feet = ErrandWorld.position(who);
        return visibleBody(ErrandWorld.height(who), dy -> pointVisible(you, feet.add(0, dy, 0), true));
    }

    static boolean saw(Player you, Vec3 feet, double growth) {
        return visibleBody(growth, dy -> pointVisible(you, feet.add(0, dy, 0), false));
    }

    static boolean saw(Player you, Vec3 point) {
        return pointVisible(you, point, false);
    }

    private static boolean pointVisible(Player you, Vec3 point, boolean narrow) {
        Vec3 eye = ErrandWorld.eyes(you);
        Vec3 to = point.subtract(eye);
        return visiblePoint(to.length(), you.getViewVector(1.0F).dot(to), narrow,
            () -> Sights.sawPoint2(you, eye, point));
    }

    static void moveTo(BoryaEntity who, BlockPos to) {
        who.teleportTo(to.getX() + 0.5, Terrain.footHeight(who.level(), to), to.getZ() + 0.5);
        who.setDeltaMovement(Vec3.ZERO);
        who.resetFallDistance();
    }
}
