package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;

public final class BedShelter extends ShelterSearch<BlockPos> {
    BlockPos copyOrigin(BlockPos origin) { return Sleep.copy(origin); }
    BlockPos head(Place place) { return place.head(); }
    int manhattan(BlockPos a, BlockPos b) { return a.getManhattanDistance(b); }

    Place scanColumn(BoryaEntity who, int dx, int dz) {
        return inPillar(Sleep.level(who), fromWhere.getX() + dx, fromWhere.getZ() + dz, who.getHeight());
    }

    Thinker startPath(BoryaEntity who, Place place) {
        return Thinker.start(who.getEntityWorld(), ErrandWorld.block(who), place.gettingUp(), who.body(), 0.0, false);
    }

    private Place inPillar(ServerWorld world3, int x, int z, double growth) {
        if (!world3.isChunkLoaded(x >> 4, z >> 4)) {
            return null;
        }
        int top = world3.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        return SITE.column(world3, x, z, growth, home, fromWhere, top);
    }

    static Place place3(ServerWorld world3, BlockPos head, double growth, HomeMemory.Home home, BlockPos fromWhere) {
        return SITE.place(world3, head, growth, home, fromWhere);
    }

    public static BlockPos fit(ServerWorld world3, BlockPos head, Direction look3, double growth) {
        BlockPos result = SITE.fit(world3, head, look3, growth);
        return result == null ? null : Sleep.copy(result);
    }

    static boolean cell(ServerWorld world3, BlockPos toward) {
        return SITE.cell(world3, toward);
    }

    static boolean underRoof(ServerWorld world3, BlockPos toward) {
        return world3.getTopPosition(Heightmap.Type.MOTION_BLOCKING, toward).getY() > toward.getY() + 1;
    }

    private static final BedSite<ServerWorld, BlockPos, Direction> SITE = new BedSite<ServerWorld, BlockPos, Direction>() {
        Iterable<Direction> directions() { return Direction.Type.HORIZONTAL; }
        BlockPos move(BlockPos p, Direction d) { return p.offset(d); }
        BlockPos feet(BlockPos p, Direction d) { return p.offset(d.getOpposite()); }
        BlockPos at(int x, int y, int z) { return new BlockPos(x, y, z); }
        int y(BlockPos p) { return p.getY(); }
        double distance(BlockPos p, BlockPos from) { return ErrandWorld.distanceSquared(p, from); }
        boolean inHome(HomeMemory.Home home, BlockPos head) { return BoryaBed.inHome(home, head); }
        boolean replaceable(ServerWorld world, BlockPos p) {
            BlockState s = world.getBlockState(p);
            return s.getFluidState().isEmpty() && !s.getBlock().isIn(BlockTags.FIRE) && (s.isAir() || s.getMaterial().isReplaceable());
        }
        boolean supported(ServerWorld world, BlockPos p) {
            BlockPos under = p.down();
            return world.getBlockState(under).isSideSolidFullSquare(world, under, Direction.UP);
        }
        boolean covered(ServerWorld world, BlockPos p) { return underRoof(world, p); }
        boolean door(ServerWorld world, BlockPos p) {
            BlockState s = world.getBlockState(p);
            return s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FenceGateBlock || s.getBlock() instanceof TrapdoorBlock;
        }
        boolean stand(ServerWorld world, BlockPos p, double height) {
            return world.getFluidState(p).isEmpty() && Terrain.standable(world, p, height);
        }
        boolean emptyAbove(ServerWorld world, BlockPos p, int dy) { return empty(world, p.up(dy)); }
        Place create(BlockPos p, Direction d, BlockPos exit, boolean home, double distance) {
            return new Place(p, d, exit, home, distance);
        }
    };

    private static boolean empty(ServerWorld world3, BlockPos toward) {
        return world3.getBlockState(toward).getCollisionShape((BlockView)world3, toward).isEmpty() && world3.getFluidState(toward).isEmpty();
    }

    record Place(BlockPos head, Direction look3, BlockPos gettingUp, boolean inHome, double far) {
        BlockPos feet() {
            return this.head.offset(this.look3.getOpposite());
        }

        String word() {
            return BedSite.label(PositionText.format(head), inHome, far, gettingUp.equals(head));
        }
    }
}

