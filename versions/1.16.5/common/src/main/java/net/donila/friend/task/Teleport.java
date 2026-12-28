package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.donila.friend.okno.BoryaWindow;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Road;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

public final class Teleport extends Landing<BlockPos> {
    private final ServerWorld level;
    private final Heat heat;

    Teleport(BoryaEntity who, PlayerEntity you) {
        super(who);
        route.player = you;
        level = Sleep.level(who);
        heat = Heat.of(level);
    }

    public static boolean alongNearest(BoryaEntity who, PlayerEntity you) {
        return ErrandWorld.server(who) && new Teleport(who, you).closer(null);
    }

    public static boolean behindBackN(BoryaEntity who, PlayerEntity you, double radius) {
        return ErrandWorld.server(who) && new Teleport(who, you).behind(radius);
    }

    public static boolean towardYouDatNoRoad(BoryaEntity who, PlayerEntity you, String whySo) {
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
    boolean loaded(BlockPos p) { return level.isChunkLoaded(p); }
    boolean painful(BlockPos p) { return Terrain.painStands(level, p); }
    boolean thorns(BlockPos p) { return Terrain.byThorns(level, p); }
    boolean web(BlockPos p) { return level.getBlockState(p).isOf(Blocks.COBWEB); }
    int heatDistance(BlockPos p) { return heat.body(p); }
    double gazeX() { return route.player.getRotationVec(1.0F).x; }
    double gazeZ() { return route.player.getRotationVec(1.0F).z; }

    int surface(int x, int z, boolean load) {
        if (load) level.getChunk(x >> 4, z >> 4);
        return level.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    BlockPos ground(int x, int z, int y) {
        return Spots.ground(level, x, z, y, 0, 0, ErrandWorld.height(who));
    }

    boolean standable(BlockPos p) { return Terrain.standable(level, p, ErrandWorld.height(who)); }
    boolean fluid(BlockPos p) { return !level.getFluidState(p).isEmpty(); }
    BlockPos below(BlockPos p) { return p.down(); }
    boolean climbable(BlockPos p) { return Terrain.climbable(level, p); }
    boolean door(BlockPos p) { return Terrain.door(level, p); }

    boolean seen(BlockPos p, boolean bottom) {
        return saw(route.player, bottom ? ErrandWorld.bottom(p)
            : new Vec3d(p.getX() + 0.5, Terrain.footHeight(level, p), p.getZ() + 0.5), ErrandWorld.height(who));
    }

    void visit(int limit, Predicate<BlockPos> pass, Predicate<BlockPos> accept) {
        double height = ErrandWorld.height(who);
        BlockPos start = Terrain.footing(level, ErrandWorld.block(route.player), height);
        if (Terrain.standable(level, start, height)) {
            Road.goAround(level, start, height, THERE_TO_AND_BACK, limit, false, pass, accept);
        }
    }

    void loadChunk(BlockPos center, int dx, int dz) {
        level.getChunk(center.add(dx, 0, dz));
    }

    BlockPos searchNear(BlockPos center, int radius, int vertical, Predicate<BlockPos> test) {
        return Spots.near(level, Spots.of(level), center, 0, radius, vertical, vertical, center, ErrandWorld.height(who), test);
    }

    String move(BlockPos p) {
        who.stop();
        moveTo(who, p);
        return PositionText.format(p);
    }

    public static boolean windowOpens(BoryaEntity who) {
        if (who.getServer() == null) {
            return false;
        }
        for (ServerPlayerEntity p : who.getServer().getPlayerManager().getPlayerList()) {
            BoryaWindow window;
            ScreenHandler screenHandler = p.currentScreenHandler;
            if (!(screenHandler instanceof BoryaWindow) || (window = (BoryaWindow)screenHandler).whose() != who) continue;
            return true;
        }
        return false;
    }

    public static boolean onPrepScreenN(PlayerEntity you, BoryaEntity who) {
        Vec3d feet = ErrandWorld.position(who);
        return visibleBody(ErrandWorld.height(who), dy -> pointVisible(you, feet.add(0, dy, 0), true));
    }

    static boolean saw(PlayerEntity you, Vec3d feet, double growth) {
        return visibleBody(growth, dy -> pointVisible(you, feet.add(0, dy, 0), false));
    }

    static boolean saw(PlayerEntity you, Vec3d point) {
        return pointVisible(you, point, false);
    }

    private static boolean pointVisible(PlayerEntity you, Vec3d point, boolean narrow) {
        Vec3d eye = ErrandWorld.eyes(you);
        Vec3d to = point.subtract(eye);
        return visiblePoint(to.length(), you.getRotationVec(1.0F).dotProduct(to), narrow,
            () -> Sights.sawPoint2(you, eye, point));
    }

    static void moveTo(BoryaEntity who, BlockPos to) {
        who.requestTeleport(to.getX() + 0.5, Terrain.footHeight(who.getEntityWorld(), to), to.getZ() + 0.5);
        who.setVelocity(Vec3d.ZERO);
        who.fallDistance = 0.0F;
    }
}
