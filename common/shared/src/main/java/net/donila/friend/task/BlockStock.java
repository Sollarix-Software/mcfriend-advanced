package net.donila.friend.task;

import net.donila.friend.platform.GameCompat;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.platform.PositionText;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class BlockStock extends BlockReserve<ServerLevel> {
    private static final ExcavationSite<ServerLevel, BlockPos, Player, Direction> SITE = new ExcavationSite<ServerLevel, BlockPos, Player, Direction>() {
        BlockPos point(int x, int y, int z) { return new BlockPos(x, y, z); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        String label(BlockPos p) { return PositionText.format(p); }
        double px(Player u) { return u.getX(); }
        double py(Player u) { return u.getY(); }
        double pz(Player u) { return u.getZ(); }
        BlockPos below(BlockPos p, int amount) { return p.below(amount); }
        BlockPos above(BlockPos p) { return p.above(); }
        BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.offset(dx, dy, dz); }
        long time(ServerLevel w) { return w.getDayTime(); }
        int surface(ServerLevel w, int x, int z) { return w.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z); }
        int sky(ServerLevel w, int x, int z) { return w.getHeight(Types.MOTION_BLOCKING, x, z); }
        boolean loaded(ServerLevel w, BlockPos p) { return w.hasChunkAt(p); }
        boolean accessible(ServerLevel w, BlockPos p) { return w.isLoaded(p); }
        boolean snow(ServerLevel w, BlockPos p) { return w.getBlockState(p).is(Blocks.SNOW); }
        boolean ground(ServerLevel w, BlockPos p) { return Pit.ground(w.getBlockState(p)); }
        boolean clear(ServerLevel w, BlockPos p) { return Pit.withTopMay(w.getBlockState(p)); }
        boolean inside(HomeMemory.Home home, BlockPos p) { return BoryaBed.inHome(home, p); }
        boolean lava(ServerLevel w, BlockPos p) { return w.getFluidState(p).is(FluidTags.LAVA); }
        boolean natural(ServerLevel w, BlockPos p) { return Terrain.natural(w.getBlockState(p)); }
        boolean empty(ServerLevel w, BlockPos p) { return w.getBlockState(p).getCollisionShape(w, p).isEmpty(); }
        boolean dry(ServerLevel w, BlockPos p) { return w.getFluidState(p).isEmpty(); }
        Placed placed(ServerLevel w) { return Placed.of(w); }
        boolean nearby(Placed placed, BlockPos p, int distance) { return placed.existsNearby(p, distance); }
        boolean built(Placed placed, BlockPos p) { return placed.exists(p); }
        Direction door(ServerLevel w, BlockPos p) {
            BlockState s = w.getBlockState(p);
            return s.getBlock() instanceof DoorBlock && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                ? s.getValue(DoorBlock.FACING) : null;
        }
        Direction opposite(Direction f) { return f.getOpposite(); }
        Iterable<Direction> horizontal() { return Direction.Plane.HORIZONTAL; }
        BlockPos next(BlockPos p, Direction f) { return p.relative(f); }
        double distance(BoryaEntity who, BlockPos p) { return who.distanceToSqr(Vec3.atBottomCenterOf(p)); }
        BlockStock.Pit pit(BlockPos center, int bound, int layer, int[] top, int radius) { return new Pit(center, bound, layer, top, radius); }
        Player player(ServerLevel w, BoryaEntity who, double range) { return w.getNearestPlayer(who, range); }
        boolean ordinary(Player player) { return player instanceof ServerPlayer && !player.isSpectator(); }
        boolean sees(BoryaEntity who, Player player) { return who.hasLineOfSight(player); }
        boolean ask(BoryaEntity who, Player player) { return who.answer2(Lines.BLOCK_GIVE, player); }
    };

    static class Positions {
        BlockPos thereWhere, entrancePit, entrance, candidate, feet, test;
        Vec3 thereEmptyWhere;
        final List<BlockPos> bad = new ArrayList<>();
    }

    @Override void testSurface(ServerLevel world, int x, int z) {
        sites.test = new BlockPos(x, world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    @Override void select(ServerLevel world, BoryaEntity who, HomeMemory.Home home, boolean atEntrance) {
        sites.candidate = SITE.foundPlace(this, sites.bad, world, who, home, atEntrance ? sites.entrance : null);
    }

    static final int GO_AROUND = 60000;

    public static int all2(BoryaEntity who) {
        if (who.bag() instanceof BoryaSack sack) {
            ItemStack var3 = who.getMainHandItem();
            return sack.blockInCell() + sack.blockInSack() + (BoryaSack.block(var3) ? var3.getCount() : 0);
        } else {
            return 0;
        }
    }

    Player youNearest() { return observer.player; }
    BlockPos thereWhere() { return sites.thereWhere; }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) update((ServerLevel) who.level(), who, who.tickCount);
    }

    @Override boolean forFurnace(ServerLevel world, BoryaEntity who, BoryaEntity.PickedUp pickup) {
        return who.stockIron().stoneOnPrepFurnace(who, world, pickup);
    }

    @Override boolean requestBlocks(ServerLevel world, BoryaEntity who) {
        return SITE.requestBlocks(world, who);
    }

    static boolean day(ServerLevel world3) {
        return SITE.day(world3);
    }

    static boolean sunset(ServerLevel world3) {
        return SITE.sunset(world3);
    }

    static BlockPos behindDoor(ServerLevel world3, BoryaEntity who, HomeMemory.Home home) {
        return SITE.behindDoor(world3, who, home);
    }
    public void saved(CompoundTag tag) { write(new CompanionTag(tag)); }
    public void readIt(CompoundTag tag) { read(new CompanionTag(tag)); }

    @Override Pit restore(long center, int[] heights, int radius) {
        return new Pit(BlockPos.of(center), 8, 2, heights, radius);
    }

    static final class Pit extends Excavation<ServerLevel, BlockPos, Player> {
        Pit(BlockPos center, int bound, int layer, int[] top, int radius) {
            super(center.immutable(), bound, layer, top, radius);
        }

        @Override BlockPos cell(int dx, int y, int dz) { return new BlockPos(center.getX() + dx, y, center.getZ() + dz); }
        @Override boolean diggable(ServerLevel world, BlockPos pos, HomeMemory.Home home, Player player) {
            return mayDig(world, pos, home, player);
        }
        @Override long packed(BlockPos pos) { return pos.asLong(); }
        @Override double distance(BoryaEntity who, BlockPos pos) { return who.distanceToSqr(Vec3.atCenterOf(pos)); }

        static BlockStock.Pit tookOff(ServerLevel world3, BlockPos center, int bound, int layer, int radius) {
            return SITE.tookOff(world3, center, bound, layer, radius);
        }

        static BlockStock.Pit nearby(ServerLevel world3, BlockPos where) {
            return SITE.nearby(world3, where);
        }

        static BlockStock.Pit byFeet(ServerLevel world3, BlockPos where, int bound, int layer, int radius) {
            return SITE.byFeet(world3, where, bound, layer, radius);
        }

        static int topPillar(ServerLevel world3, int x, int z) {
            return SITE.topPillar(world3, x, z);
        }

        static boolean ground(BlockState s) {
            return s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.PODZOL) || s.is(Blocks.MYCELIUM);
        }

        static boolean withTopMay(BlockState s) {
            return s.isAir()
                || s.is(Blocks.SNOW)
                || s.is(GameCompat.shortGrass())
                || s.is(Blocks.TALL_GRASS)
                || s.is(Blocks.FERN)
                || s.is(Blocks.LARGE_FERN)
                || s.is(Blocks.DEAD_BUSH);
        }

        static boolean mayDig(ServerLevel world3, BlockPos toward, HomeMemory.Home home, Player you) {
            return SITE.mayDig(world3, toward, home, you);
        }
    }
}
