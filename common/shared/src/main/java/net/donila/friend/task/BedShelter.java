package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class BedShelter extends ShelterSearch<BlockPos> {
    BlockPos copyOrigin(BlockPos origin) { return Sleep.copy(origin); }
    BlockPos head(Place place) { return place.head(); }
    int manhattan(BlockPos a, BlockPos b) { return a.distManhattan(b); }

    Place scanColumn(BoryaEntity who, int dx, int dz) {
        return inPillar(Sleep.level(who), fromWhere.getX() + dx, fromWhere.getZ() + dz, who.getBbHeight());
    }

    Thinker startPath(BoryaEntity who, Place place) {
        return Thinker.start(who.level(), ErrandWorld.block(who), place.gettingUp(), who.body(), 0.0, false);
    }

    private BedShelter.Place inPillar(ServerLevel world3, int x, int z, double growth) {
        if (!world3.hasChunk(x >> 4, z >> 4)) {
            return null;
        }

        int top = world3.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return SITE.column(world3, x, z, growth, home, fromWhere, top);
    }

    static BedShelter.Place place3(ServerLevel world3, BlockPos head, double growth, HomeMemory.Home home, BlockPos fromWhere) {
        return SITE.place(world3, head, growth, home, fromWhere);
    }

    public static BlockPos fit(ServerLevel world3, BlockPos head, Direction look3, double growth) {
        BlockPos result = SITE.fit(world3, head, look3, growth);
        return result == null ? null : Sleep.copy(result);
    }

    static boolean cell(ServerLevel world3, BlockPos toward) {
        return SITE.cell(world3, toward);
    }

    static boolean underRoof(ServerLevel world3, BlockPos toward) {
        return world3.getHeightmapPos(Types.MOTION_BLOCKING, toward).getY() > toward.getY() + 1;
    }

    private static final BedSite<ServerLevel, BlockPos, Direction> SITE = new BedSite<ServerLevel, BlockPos, Direction>() {
        Iterable<Direction> directions() { return net.minecraft.core.Direction.Plane.HORIZONTAL; }
        BlockPos move(BlockPos p, Direction d) { return p.relative(d); }
        BlockPos feet(BlockPos p, Direction d) { return p.relative(d.getOpposite()); }
        BlockPos at(int x, int y, int z) { return new BlockPos(x, y, z); }
        int y(BlockPos p) { return p.getY(); }
        double distance(BlockPos p, BlockPos from) { return ErrandWorld.distanceSquared(p, from); }
        boolean inHome(HomeMemory.Home home, BlockPos head) { return BoryaBed.inHome(home, head); }
        boolean replaceable(ServerLevel world, BlockPos p) {
            BlockState s = world.getBlockState(p);
            return s.getFluidState().isEmpty() && !s.is(BlockTags.FIRE) && (s.isAir() || s.canBeReplaced());
        }
        boolean supported(ServerLevel world, BlockPos p) {
            BlockPos under = p.below();
            return world.getBlockState(under).isFaceSturdy(world, under, Direction.UP);
        }
        boolean covered(ServerLevel world, BlockPos p) { return underRoof(world, p); }
        boolean door(ServerLevel world, BlockPos p) {
            BlockState s = world.getBlockState(p);
            return s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FenceGateBlock || s.getBlock() instanceof TrapDoorBlock;
        }
        boolean stand(ServerLevel world, BlockPos p, double height) {
            return world.getFluidState(p).isEmpty() && Terrain.standable(world, p, height);
        }
        boolean emptyAbove(ServerLevel world, BlockPos p, int dy) { return empty(world, p.above(dy)); }
        Place create(BlockPos p, Direction d, BlockPos exit, boolean home, double distance) {
            return new Place(p, d, exit, home, distance);
        }
    };

    private static boolean empty(ServerLevel world3, BlockPos toward) {
        return world3.getBlockState(toward).getCollisionShape(world3, toward).isEmpty() && world3.getFluidState(toward).isEmpty();
    }

    record Place(BlockPos head, Direction look3, BlockPos gettingUp, boolean inHome, double far) {
        BlockPos feet() {
            return this.head.relative(this.look3.getOpposite());
        }

        String word() {
            return BedSite.label(head.toShortString(), inHome, far, gettingUp.equals(head));
        }
    }
}
