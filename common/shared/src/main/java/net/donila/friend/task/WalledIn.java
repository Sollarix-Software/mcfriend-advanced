package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

public final class WalledIn extends WallEscape {
    static final WallSearch<ServerLevel,BlockPos,Direction,Mob,Player> SEARCH = new WallSearch<ServerLevel,BlockPos,Direction,Mob,Player>() {
        BlockPos foot(BoryaEntity who) { return ErrandWorld.block(who); }
        BlockPos current(BoryaEntity who) { return who.walled(); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        long pack(BlockPos p) { return p.asLong(); }
        BlockPos unpack(long p) { return BlockPos.of(p); }
        BlockPos freeze(BlockPos p) { return p.immutable(); }
        BlockPos below(BlockPos p) { return p.below(); }
        BlockPos above(BlockPos p,int h) { return p.above(h); }
        double squared(BlockPos a,BlockPos b) { return ErrandWorld.distanceSquared(a,b); }
        Direction[] directions() { return Direction.values(); }
        Iterable<Direction> horizontal() { return Direction.Plane.HORIZONTAL; }
        BlockPos at(BlockPos p,Direction d) { return p.relative(d); }
        boolean dry(ServerLevel w,BlockPos p) { return w.getFluidState(p).isEmpty(); }
        boolean water(ServerLevel w,BlockPos p) { return w.getFluidState(p).is(Fluids.WATER); }
        boolean clear(ServerLevel w,BlockPos p,BlockPos skip) { return WalledIn.empty(w,p,skip); }
        BlockPos surface(ServerLevel w,int x,int z) { return new BlockPos(x,w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z),z); }
        Placed placed(ServerLevel w) { return Placed.of(w); }
        boolean built(Placed mark,BlockPos p) { return mark.exists(p); }
        boolean air(ServerLevel w,BlockPos p) { return w.getBlockState(p).isAir(); }
        float strength(ServerLevel w,BlockPos p) { return w.getBlockState(p).getDestroySpeed(w,p); }
        BlockPos player(Player u) { return u.blockPosition(); }
        boolean spectator(Player u) { return u.isSpectator(); }
        Iterable<Mob> enemies(BoryaEntity who) { return who.enemy().angry2(); }
        boolean living(Mob m) { return m.isAlive(); }
        double distance(Mob m,BoryaEntity who) { return m.distanceTo(who); }
        double range(Mob m,Player u) { return m.distanceTo(u); }
        Iterable<BlockPos> area(BlockPos p,int r) { return BlockPos.betweenClosed(p.offset(-r,-r,-r),p.offset(r,r,r)); }
        boolean hot(ServerLevel w,BlockPos p) {
            BlockState b = w.getBlockState(p);
            return b.getFluidState().is(FluidTags.LAVA) || b.is(BlockTags.FIRE);
        }
    };

    static final class Site {
        BlockPos goals2, broke2, outward, willSayBehind;
        BlockPos offFrom, your, where, whereTo, block, nearest;
        List<BlockPos> fresh;
        BlockState state;
        Vec3 center;
        Player leaveWhomDat, you;
    }

    static ServerLevel world(BoryaEntity who) { return (ServerLevel) ErrandWorld.level(who); }
    static boolean removed(BoryaEntity who) { return who.isRemoved(); }
    static Player nearby(BoryaEntity who) { return world(who).getNearestPlayer(who, 64.0); }
    static Player nearby(BoryaEntity who, BlockPos block) {
        return world(who).getNearestPlayer(block.getX() + 0.5, block.getY() + 0.5, block.getZ() + 0.5, 32.0, false);
    }

    static boolean adjacent(LongOpenHashSet tried, BlockPos block) {
        return SEARCH.adjacent(tried, block);
    }

    static void strike(BoryaEntity who, Site site) {
        who.swing(InteractionHand.MAIN_HAND);
        ServerLevel world3 = world(who);
        SoundType sound = site.state.getSoundType();
        world3.playSound(null, site.where, sound.getHitSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
    }

    static void progress(BoryaEntity who, BlockPos where, int stage) {
        world(who).destroyBlockProgress(who.getId(), where, stage);
    }
    static void destroy(BoryaEntity who, BlockPos where) { world(who).destroyBlock(where, true, who); }

    static Player who2(ServerLevel world3, BoryaEntity who) {
        return who.walledWho() == null ? world3.getNearestPlayer(who, 64.0) : world3.getPlayerByUUID(who.walledWho());
    }

    static BlockPos closes(ServerLevel world3, BoryaEntity who, List<BlockPos> fresh) {
        return SEARCH.closes(world3, who, fresh);
    }

    static BlockPos next(ServerLevel world3, BoryaEntity who) {
        return SEARCH.next(world3, who);
    }

    static List<BlockPos> wall2(BlockPos cell) {
        return SEARCH.wall2(cell);
    }

    static boolean mayDiggingOut(ServerLevel world3, BoryaEntity who) {
        return SEARCH.mayDiggingOut(world3, who);
    }

    static BlockPos up(ServerLevel world3, BlockPos feet) {
        return SEARCH.up(world3, feet);
    }

    static BlockPos alongNearest(ServerLevel world3, BoryaEntity who, BlockPos block) {
        return SEARCH.alongNearest(world3, who, block);
    }

    static boolean mayWithBreaks(ServerLevel world3, BlockPos where) {
        return SEARCH.mayWithBreaks(world3, where);
    }

    static boolean inside(LongOpenHashSet cell2, Player you) {
        return SEARCH.inside(cell2, you);
    }

    static boolean angryNearby(BoryaEntity who, Player you) {
        return SEARCH.angryNearby(who, you);
    }

    static boolean lavaBy(ServerLevel world3, BlockPos where) {
        return SEARCH.lavaBy(world3, where);
    }

    public static LongOpenHashSet closes2(ServerLevel world3, BlockPos feet, BlockPos WITHOUT) {
        return SEARCH.closes2(world3, feet, WITHOUT);
    }

    static boolean closesWithTop(ServerLevel world3, LongOpenHashSet cell2, BlockPos block) {
        return SEARCH.closesWithTop(world3, cell2, block);
    }

    static BlockPos roof(ServerLevel world3, BlockPos cell) {
        return SEARCH.roof(world3, cell);
    }

    static BlockPos outward(ServerLevel world3, BlockPos feet, BlockPos hole, LongOpenHashSet pocket) {
        return SEARCH.outward(world3, feet, hole, pocket);
    }

    static BlockPos goAround(ServerLevel world3, BlockPos feet, BlockPos WITHOUT, LongOpenHashSet saw, Predicate<BlockPos> grip2) {
        return SEARCH.goAround(world3, feet, WITHOUT, saw, grip2);
    }

    static void add(BlockPos where, LongOpenHashSet saw, ArrayDeque<BlockPos> queue) {
        SEARCH.add(where, saw, queue);
    }

    static boolean empty(ServerLevel world3, BlockPos where, BlockPos WITHOUT) {
        if (!where.equals(WITHOUT) && world3.isLoaded(where)) {
            BlockState block = world3.getBlockState(where);
            return block.getCollisionShape(world3, where).isEmpty()
                || block.is(BlockTags.WOODEN_DOORS)
                || block.is(BlockTags.FENCE_GATES)
                || block.is(BlockTags.WOODEN_TRAPDOORS);
        } else {
            return true;
        }
    }
}
