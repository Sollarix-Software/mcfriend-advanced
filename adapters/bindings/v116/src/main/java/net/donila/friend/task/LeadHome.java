package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.List;
import java.util.UUID;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Heat;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.world.Heightmap.Type;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class LeadHome extends HomeEscort<BlockPos, Vec3d, ServerWorld, ServerPlayerEntity, Direction> {
    @Override ServerWorld server(BoryaEntity who) { return who.getEntityWorld() instanceof ServerWorld ? (ServerWorld) who.getEntityWorld() : null; }
    @Override ServerPlayerEntity player(BoryaEntity who, ServerWorld world3) {
        UUID whomGen = who.guidedHomePlayer();
        if (whomGen == null) {
            return null;
        }
        net.minecraft.entity.player.PlayerEntity player = world3.getPlayerByUuid(whomGen);
        return player instanceof ServerPlayerEntity && player.getEntityWorld() == world3 ? (ServerPlayerEntity) player : null;
    }

    @Override boolean canGuide(BoryaEntity who, ServerPlayerEntity player, HomeMemory.Home home) {
        return player.isAlive() && !player.isSpectator() && net.donila.friend.entity.SharedAccess.orders(who, player.getUuid())
            && (home.whose() == null || home.whose().equals(net.donila.friend.entity.SharedAccess.owner(who)));
    }
    @Override void look(BoryaEntity who, ServerPlayerEntity player) { who.getLookControl().lookAt(player, 30.0F, 30.0F); }
    @Override int age(BoryaEntity who) { return who.age; }
    @Override double distance(BoryaEntity who, ServerPlayerEntity player) { return who.distanceTo(player); }
    @Override Vec3d position(BoryaEntity who) { return who.getPos(); }
    @Override double progressSquared(BoryaEntity who, Vec3d point) { return who.getPos().squaredDistanceTo(point); }
    @Override boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    @Override BlockPos feet(BoryaEntity who) { return who.getBlockPos(); }
    @Override BlockPos playerFeet(ServerPlayerEntity player) { return player.getBlockPos(); }
    @Override List<BlockPos> crumbs(BoryaEntity who) { return who.pathCrumbs(); }
    @Override BlockPos homePoint(ServerWorld world3, HomeMemory.Home home) {
        int x = (int)Math.floor(home.x());
        int z = (int)Math.floor(home.z());
        int y = home.lower();
        if (y <= 0 + 1) {
            y = world3.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        }
        return new BlockPos(x, y, z);
    }

    @Override void send(BoryaEntity who, BlockPos target) { who.sendTo(target); }
    @Override void sendExact(BoryaEntity who, BlockPos target) { who.sendToExact(target); }
    @Override double squared(BlockPos from, BlockPos to) { return from.getSquaredDistance(to); }
    @Override int height(BlockPos p) { return p.getY(); }
    @Override String describe(BlockPos p) { return PositionText.format(p); }
    @Override BlockPos column(BlockPos p) { return new BlockPos(p.getX(), 0, p.getZ()); }
    @Override boolean openSky(BoryaEntity who, BlockPos p) { return WalkerEntity.choice(who.getEntityWorld(), p); }
    @Override int terrain(ServerWorld world3, BlockPos p) { return Where.terrain(world3, p.getX(), p.getZ(), Type.OCEAN_FLOOR_WG); }
    @Override int surface(ServerWorld world3, BlockPos p) { return world3.getTopY(Type.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()); }
    @Override Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
    @Override Direction facing(BoryaEntity who) { return who.getHorizontalFacing(); }
    @Override Direction towardHome(double dx, double dz) {
        return Math.abs(dx) >= Math.abs(dz)
            ? (dx >= 0.0 ? Direction.EAST : Direction.WEST)
            : (dz >= 0.0 ? Direction.SOUTH : Direction.NORTH);
    }

    @Override String directionName(Direction side) { return side.getName(); }
    @Override List<Direction> directions(Direction side, boolean allowReverse) {
        return allowReverse
            ? List.of(side, side.rotateYClockwise(), side.rotateYCounterclockwise(), side.getOpposite())
            : List.of(side, side.rotateYClockwise(), side.rotateYCounterclockwise());
    }

    @Override BlockPos adjacent(BlockPos from, Direction side) { return from.offset(side); }
    @Override BlockPos step(BlockPos from, Direction side) { return from.offset(side).up(); }
    @Override BlockPos below(BlockPos p) { return p.down(); }
    @Override List<BlockPos> stairCells(BlockPos from, BlockPos track) { return List.of(from.up(2), track.up(2), track.up(), track); }
    @Override boolean tooHot(ServerWorld world3, BlockPos track) {
        Heat heat = Heat.of(world3);
        return Math.min(Route.heatAfter(world3, heat, track), Route.heatAfter(world3, heat, track.up())) <= Heat.REACH;
    }

    @Override Cell inspect(BoryaEntity who, ServerWorld world3, BlockPos cell, boolean planning) {
        if (Pickaxe.supportsPlayer(world3, cell)) return Cell.OCCUPIED;
        BlockState state = world3.getBlockState(cell);
        if (!state.getFluidState().isEmpty()) return Cell.WET;
        if (planning && Route.harms(state)) return Cell.HARMFUL;
        if (Route.empty(world3, cell, state)) return Cell.EMPTY;
        return Route.breaks(world3, who, who.ownMine(), Placed.of(world3), cell, state) ? Cell.DIG : Cell.PROTECTED;
    }

    @Override Floor floor(ServerWorld world3, BlockPos floor2) {
        BlockState state = world3.getBlockState(floor2);
        boolean solid = state.isSideSolidFullSquare(world3, floor2, Direction.UP);
        if (!state.getFluidState().isEmpty()) return solid ? Floor.WATERLOGGED : Floor.WET;
        if (solid) return Floor.SOLID;
        return Route.empty(world3, floor2, state) ? Floor.EMPTY : Floor.BLOCKED;
    }

    @Override boolean empty(ServerWorld world3, BlockPos cell) { return Route.empty(world3, cell, world3.getBlockState(cell)); }
    @Override boolean falling(ServerWorld world3, BlockPos track) { return !world3.getNonSpectatingEntities(FallingBlockEntity.class, new Box(track).expand(1.0, 6.0, 1.0)).isEmpty(); }
    @Override void dig(BoryaEntity who, ServerWorld world3, BlockPos cell) { Burrow.diggingOut(who, world3, cell, this); }
    @Override boolean place(BoryaEntity who, ServerWorld world3, BlockPos cell) { return Burrow.setDown2(who, world3, cell); }
    @Override boolean intersects(BoryaEntity who, BlockPos floor2) { return who.getBoundingBox().intersects(new Box(floor2)); }
    @Override void center(BoryaEntity who, BlockPos from) {
        Vec3d v = who.getVelocity();
        who.setVelocity(0.0, v.y, 0.0);
        who.refreshPositionAndAngles(from.getX() + 0.5, who.getY(), from.getZ() + 0.5, who.yaw, who.pitch);
    }
}
