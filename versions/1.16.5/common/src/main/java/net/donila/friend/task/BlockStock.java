package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;

import net.donila.friend.task.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

public final class BlockStock extends BlockReserve<ServerWorld> {
    private static final ExcavationSite<ServerWorld, BlockPos, PlayerEntity, Direction> SITE = new ExcavationSite<ServerWorld, BlockPos, PlayerEntity, Direction>() {
        BlockPos point(int x, int y, int z) { return new BlockPos(x, y, z); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        String label(BlockPos p) { return PositionText.format(p); }
        double px(PlayerEntity u) { return u.getX(); }
        double py(PlayerEntity u) { return u.getY(); }
        double pz(PlayerEntity u) { return u.getZ(); }
        BlockPos below(BlockPos p, int amount) { return p.down(amount); }
        BlockPos above(BlockPos p) { return p.up(); }
        BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.add(dx, dy, dz); }
        long time(ServerWorld w) { return w.getTimeOfDay(); }
        int surface(ServerWorld w, int x, int z) { return w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z); }
        int sky(ServerWorld w, int x, int z) { return w.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z); }
        boolean loaded(ServerWorld w, BlockPos p) { return w.isChunkLoaded(p); }
        boolean accessible(ServerWorld w, BlockPos p) { return w.canSetBlock(p); }
        boolean snow(ServerWorld w, BlockPos p) { return w.getBlockState(p).isOf(net.minecraft.block.Blocks.SNOW); }
        boolean ground(ServerWorld w, BlockPos p) { return Pit.ground(w.getBlockState(p)); }
        boolean clear(ServerWorld w, BlockPos p) { return Pit.withTopMay(w.getBlockState(p)); }
        boolean inside(HomeMemory.Home home, BlockPos p) { return BoryaBed.inHome(home, p); }
        boolean lava(ServerWorld w, BlockPos p) { return w.getFluidState(p).isIn(FluidTags.LAVA); }
        boolean natural(ServerWorld w, BlockPos p) { return Terrain.natural(w.getBlockState(p)); }
        boolean empty(ServerWorld w, BlockPos p) { return w.getBlockState(p).getCollisionShape(w, p).isEmpty(); }
        boolean dry(ServerWorld w, BlockPos p) { return w.getFluidState(p).isEmpty(); }
        Placed placed(ServerWorld w) { return Placed.of(w); }
        boolean nearby(Placed placed, BlockPos p, int distance) { return placed.existsNearby(p, distance); }
        boolean built(Placed placed, BlockPos p) { return placed.exists(p); }
        Direction door(ServerWorld w, BlockPos p) {
            BlockState s = w.getBlockState(p);
            return s.getBlock() instanceof DoorBlock && s.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                ? s.get(DoorBlock.FACING) : null;
        }
        Direction opposite(Direction f) { return f.getOpposite(); }
        Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
        BlockPos next(BlockPos p, Direction f) { return p.offset(f); }
        double distance(BoryaEntity who, BlockPos p) { return who.squaredDistanceTo(Vec3d.ofBottomCenter(p)); }
        BlockStock.Pit pit(BlockPos center, int bound, int layer, int[] top, int radius) { return new Pit(center, bound, layer, top, radius); }
        PlayerEntity player(ServerWorld w, BoryaEntity who, double range) { return w.getClosestPlayer(who, range); }
        boolean ordinary(PlayerEntity player) { return player instanceof ServerPlayerEntity && !player.isSpectator(); }
        boolean sees(BoryaEntity who, PlayerEntity player) { return who.canSee(player); }
        boolean ask(BoryaEntity who, PlayerEntity player) { return who.answer2(Lines.BLOCK_GIVE, player); }
    };

    static class Positions {
        BlockPos thereWhere, entrancePit, entrance, candidate, feet, test;
        Vec3d thereEmptyWhere;
        final List<BlockPos> bad = new ArrayList<>();
    }

    @Override void testSurface(ServerWorld world, int x, int z) {
        sites.test = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    @Override void select(ServerWorld world, BoryaEntity who, HomeMemory.Home home, boolean atEntrance) {
        sites.candidate = SITE.foundPlace(this, sites.bad, world, who, home, atEntrance ? sites.entrance : null);
    }

    static final int GO_AROUND = 60000;

    public static int all2(BoryaEntity who) {
        Inventory inventory = who.bag();
        if (!(inventory instanceof BoryaSack)) {
            return 0;
        }
        BoryaSack sack = (BoryaSack)inventory;
        ItemStack hand = who.getMainHandStack();
        return sack.blockInCell() + sack.blockInSack() + (BoryaSack.block(hand) ? hand.getCount() : 0);
    }

    PlayerEntity youNearest() { return observer.player; }
    BlockPos thereWhere() { return sites.thereWhere; }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) update((ServerWorld) who.getEntityWorld(), who, who.age);
    }

    @Override boolean forFurnace(ServerWorld world, BoryaEntity who, BoryaEntity.PickedUp pickup) {
        return who.stockIron().stoneOnPrepFurnace(who, world, pickup);
    }

    @Override boolean requestBlocks(ServerWorld world, BoryaEntity who) {
        return SITE.requestBlocks(world, who);
    }

    static boolean day(ServerWorld world3) {
        return SITE.day(world3);
    }

    static boolean sunset(ServerWorld world3) {
        return SITE.sunset(world3);
    }

    static BlockPos behindDoor(ServerWorld world3, BoryaEntity who, HomeMemory.Home home) {
        return SITE.behindDoor(world3, who, home);
    }
    public void saved(NbtCompound tag) { write(new CompanionTag(tag)); }
    public void readIt(NbtCompound tag) { read(new CompanionTag(tag)); }

    @Override Pit restore(long center, int[] heights, int radius) {
        return new Pit(BlockPos.fromLong(center), 8, 2, heights, radius);
    }

    static final class Pit extends Excavation<ServerWorld, BlockPos, PlayerEntity> {
        Pit(BlockPos center, int bound, int layer, int[] top, int radius) {
            super(center.toImmutable(), bound, layer, top, radius);
        }

        @Override BlockPos cell(int dx, int y, int dz) { return new BlockPos(center.getX() + dx, y, center.getZ() + dz); }
        @Override boolean diggable(ServerWorld world, BlockPos pos, HomeMemory.Home home, PlayerEntity player) {
            return mayDig(world, pos, home, player);
        }
        @Override long packed(BlockPos pos) { return pos.asLong(); }
        @Override double distance(BoryaEntity who, BlockPos pos) { return who.squaredDistanceTo(Vec3d.ofCenter(pos)); }

        static Pit tookOff(ServerWorld world3, BlockPos center, int bound, int layer, int radius) {
            return SITE.tookOff(world3, center, bound, layer, radius);
        }

        static Pit nearby(ServerWorld world3, BlockPos where) {
            return SITE.nearby(world3, where);
        }

        static Pit byFeet(ServerWorld world3, BlockPos where, int bound, int layer, int radius) {
            return SITE.byFeet(world3, where, bound, layer, radius);
        }

        static int topPillar(ServerWorld world3, int x, int z) {
            return SITE.topPillar(world3, x, z);
        }

        static boolean ground(BlockState s) {
            return s.isOf(net.minecraft.block.Blocks.GRASS_BLOCK) || s.isOf(net.minecraft.block.Blocks.DIRT) || s.isOf(net.minecraft.block.Blocks.PODZOL) || s.isOf(net.minecraft.block.Blocks.MYCELIUM);
        }

        static boolean withTopMay(BlockState s) {
            return s.isAir() || s.isOf(net.minecraft.block.Blocks.SNOW) || s.isOf(net.minecraft.block.Blocks.GRASS) || s.isOf(net.minecraft.block.Blocks.TALL_GRASS) || s.isOf(net.minecraft.block.Blocks.FERN) || s.isOf(net.minecraft.block.Blocks.LARGE_FERN) || s.isOf(net.minecraft.block.Blocks.DEAD_BUSH);
        }

        static boolean mayDig(ServerWorld world3, BlockPos toward, HomeMemory.Home home, PlayerEntity you) {
            return SITE.mayDig(world3, toward, home, you);
        }
    }
}
