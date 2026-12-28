package net.donila.friend.task;
import net.donila.friend.shim.ServerValues;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;

public final class WalledIn extends WallEscape {
    static final WallSearch<ServerWorld,BlockPos,Direction,MobEntity,PlayerEntity> SEARCH = new WallSearch<ServerWorld,BlockPos,Direction,MobEntity,PlayerEntity>() {
        BlockPos foot(BoryaEntity who) { return ErrandWorld.block(who); }
        BlockPos current(BoryaEntity who) { return who.walled(); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        long pack(BlockPos p) { return p.asLong(); }
        BlockPos unpack(long p) { return BlockPos.fromLong(p); }
        BlockPos freeze(BlockPos p) { return p.toImmutable(); }
        BlockPos below(BlockPos p) { return p.down(); }
        BlockPos above(BlockPos p,int h) { return p.up(h); }
        double squared(BlockPos a,BlockPos b) { return ErrandWorld.distanceSquared(a,b); }
        Direction[] directions() { return Direction.values(); }
        Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
        BlockPos at(BlockPos p,Direction d) { return p.offset(d); }
        boolean dry(ServerWorld w,BlockPos p) { return w.getFluidState(p).isEmpty(); }
        boolean water(ServerWorld w,BlockPos p) { return w.getFluidState(p).getFluid() == Fluids.WATER; }
        boolean clear(ServerWorld w,BlockPos p,BlockPos skip) { return WalledIn.empty(w,p,skip); }
        BlockPos surface(ServerWorld w,int x,int z) { return new BlockPos(x,w.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z),z); }
        Placed placed(ServerWorld w) { return Placed.of(w); }
        boolean built(Placed mark,BlockPos p) { return mark.exists(p); }
        boolean air(ServerWorld w,BlockPos p) { return w.getBlockState(p).isAir(); }
        float strength(ServerWorld w,BlockPos p) { return w.getBlockState(p).getHardness(w,p); }
        BlockPos player(PlayerEntity u) { return u.getBlockPos(); }
        boolean spectator(PlayerEntity u) { return u.isSpectator(); }
        Iterable<MobEntity> enemies(BoryaEntity who) { return who.enemy().angry2(); }
        boolean living(MobEntity m) { return m.isAlive(); }
        double distance(MobEntity m,BoryaEntity who) { return m.distanceTo(who); }
        double range(MobEntity m,PlayerEntity u) { return m.distanceTo(u); }
        Iterable<BlockPos> area(BlockPos p,int r) { return BlockPos.iterate(p.add(-r,-r,-r),p.add(r,r,r)); }
        boolean hot(ServerWorld w,BlockPos p) {
            BlockState b = w.getBlockState(p);
            return b.getFluidState().isIn(FluidTags.LAVA) || b.getBlock().isIn(BlockTags.FIRE);
        }
    };

    static final class Site {
        BlockPos goals2, broke2, outward, willSayBehind;
        BlockPos offFrom, your, where, whereTo, block, nearest;
        List<BlockPos> fresh;
        BlockState state;
        Vec3d center;
        PlayerEntity leaveWhomDat, you;
    }

    static ServerWorld world(BoryaEntity who) { return (ServerWorld) ErrandWorld.level(who); }
    static boolean removed(BoryaEntity who) { return who.removed; }
    static PlayerEntity nearby(BoryaEntity who) { return world(who).getClosestPlayer(who, 64.0); }
    static PlayerEntity nearby(BoryaEntity who, BlockPos block) {
        return world(who).getClosestPlayer(block.getX() + 0.5, block.getY() + 0.5, block.getZ() + 0.5, 32.0, false);
    }

    static boolean adjacent(LongOpenHashSet tried, BlockPos block) {
        return SEARCH.adjacent(tried, block);
    }

    static void strike(BoryaEntity who, Site site) {
        who.swingHand(Hand.MAIN_HAND);
        BlockSoundGroup sound = site.state.getSoundGroup();
        world(who).playSound(null, site.where, ServerValues.hit(sound), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
    }

    static void progress(BoryaEntity who, BlockPos where, int stage) {
        world(who).setBlockBreakingInfo(who.getEntityId(), where, stage);
    }
    static void destroy(BoryaEntity who, BlockPos where) { world(who).breakBlock(where, true, who); }

    static PlayerEntity who2(ServerWorld world3, BoryaEntity who) {
        return who.walledWho() == null ? world3.getClosestPlayer((Entity)who, 64.0) : world3.getPlayerByUuid(who.walledWho());
    }

    static BlockPos closes(ServerWorld world3, BoryaEntity who, List<BlockPos> fresh) {
        return SEARCH.closes(world3, who, fresh);
    }

    static BlockPos next(ServerWorld world3, BoryaEntity who) {
        return SEARCH.next(world3, who);
    }

    static List<BlockPos> wall2(BlockPos cell) {
        return SEARCH.wall2(cell);
    }

    static boolean mayDiggingOut(ServerWorld world3, BoryaEntity who) {
        return SEARCH.mayDiggingOut(world3, who);
    }

    static BlockPos up(ServerWorld world3, BlockPos feet) {
        return SEARCH.up(world3, feet);
    }

    static BlockPos alongNearest(ServerWorld world3, BoryaEntity who, BlockPos block) {
        return SEARCH.alongNearest(world3, who, block);
    }

    static boolean mayWithBreaks(ServerWorld world3, BlockPos where) {
        return SEARCH.mayWithBreaks(world3, where);
    }

    static boolean inside(LongOpenHashSet cell2, PlayerEntity you) {
        return SEARCH.inside(cell2, you);
    }

    static boolean angryNearby(BoryaEntity who, PlayerEntity you) {
        return SEARCH.angryNearby(who, you);
    }

    static boolean lavaBy(ServerWorld world3, BlockPos where) {
        return SEARCH.lavaBy(world3, where);
    }

    public static LongOpenHashSet closes2(ServerWorld world3, BlockPos feet, BlockPos WITHOUT) {
        return SEARCH.closes2(world3, feet, WITHOUT);
    }

    static boolean closesWithTop(ServerWorld world3, LongOpenHashSet cell2, BlockPos block) {
        return SEARCH.closesWithTop(world3, cell2, block);
    }

    static BlockPos roof(ServerWorld world3, BlockPos cell) {
        return SEARCH.roof(world3, cell);
    }

    static BlockPos outward(ServerWorld world3, BlockPos feet, BlockPos hole, LongOpenHashSet pocket) {
        return SEARCH.outward(world3, feet, hole, pocket);
    }

    static BlockPos goAround(ServerWorld world3, BlockPos feet, BlockPos WITHOUT, LongOpenHashSet saw, Predicate<BlockPos> grip2) {
        return SEARCH.goAround(world3, feet, WITHOUT, saw, grip2);
    }

    static void add(BlockPos where, LongOpenHashSet saw, ArrayDeque<BlockPos> queue) {
        SEARCH.add(where, saw, queue);
    }

    static boolean empty(ServerWorld world3, BlockPos where, BlockPos WITHOUT) {
        if (where.equals(WITHOUT) || !world3.canSetBlock(where)) {
            return true;
        }
        BlockState block = world3.getBlockState(where);
        return block.getCollisionShape((BlockView)world3, where).isEmpty() || block.getBlock().isIn(BlockTags.WOODEN_DOORS) || block.getBlock().isIn(BlockTags.FENCE_GATES) || block.getBlock().isIn(BlockTags.WOODEN_TRAPDOORS);
    }
}
