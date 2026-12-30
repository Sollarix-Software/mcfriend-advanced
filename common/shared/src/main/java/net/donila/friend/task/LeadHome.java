package net.donila.friend.task;

import java.util.List;
import java.util.UUID;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Heat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class LeadHome extends HomeEscort<BlockPos, Vec3, ServerLevel, ServerPlayer, Direction> {
    @Override ServerLevel server(BoryaEntity who) { return who.level() instanceof ServerLevel ? (ServerLevel) who.level() : null; }
    @Override ServerPlayer player(BoryaEntity who, ServerLevel world3) {
        UUID whomGen = who.guidedHomePlayer();
        if (whomGen == null) {
            return null;
        }
        return world3.getPlayerByUUID(whomGen) instanceof ServerPlayer sp ? sp : null;
    }

    @Override boolean canGuide(BoryaEntity who, ServerPlayer player, HomeMemory.Home home) {
        return player.isAlive() && !player.isSpectator() && net.donila.friend.entity.SharedAccess.orders(who, player.getUUID());
    }
    @Override void look(BoryaEntity who, ServerPlayer player) { who.getLookControl().setLookAt(player, 30.0F, 30.0F); }
    @Override int age(BoryaEntity who) { return who.tickCount; }
    @Override double distance(BoryaEntity who, ServerPlayer player) { return who.distanceTo(player); }
    @Override Vec3 position(BoryaEntity who) { return who.position(); }
    @Override double progressSquared(BoryaEntity who, Vec3 point) { return who.position().distanceToSqr(point); }
    @Override boolean grounded(BoryaEntity who) { return who.onGround(); }
    @Override BlockPos feet(BoryaEntity who) { return who.blockPosition(); }
    @Override BlockPos playerFeet(ServerPlayer player) { return player.blockPosition(); }
    @Override List<BlockPos> crumbs(BoryaEntity who) { return who.pathCrumbs(); }
    @Override BlockPos homePoint(ServerLevel world3, HomeMemory.Home home) {
        int x = (int)Math.floor(home.x());
        int z = (int)Math.floor(home.z());
        int y = home.lower();
        if (y <= world3.getMinBuildHeight() + 1) {
            y = world3.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        }
        return new BlockPos(x, y, z);
    }

    @Override void send(BoryaEntity who, BlockPos target) { who.sendTo(target); }
    @Override void sendExact(BoryaEntity who, BlockPos target) { who.sendToExact(target); }
    @Override double squared(BlockPos from, BlockPos to) { return from.distSqr(to); }
    @Override int height(BlockPos p) { return p.getY(); }
    @Override String describe(BlockPos p) { return p.toShortString(); }
    @Override BlockPos column(BlockPos p) { return new BlockPos(p.getX(), 0, p.getZ()); }
    @Override boolean openSky(BoryaEntity who, BlockPos p) { return WalkerEntity.choice(who.level(), p); }
    @Override int terrain(ServerLevel world3, BlockPos p) { return Where.terrain(world3, p.getX(), p.getZ(), Types.OCEAN_FLOOR_WG); }
    @Override int surface(ServerLevel world3, BlockPos p) { return world3.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()); }
    @Override Iterable<Direction> horizontal() { return Direction.Plane.HORIZONTAL; }
    @Override Direction facing(BoryaEntity who) { return who.getDirection(); }
    @Override Direction towardHome(double dx, double dz) {
        return Math.abs(dx) >= Math.abs(dz)
            ? (dx >= 0.0 ? Direction.EAST : Direction.WEST)
            : (dz >= 0.0 ? Direction.SOUTH : Direction.NORTH);
    }

    @Override String directionName(Direction side) { return side.getName(); }
    @Override List<Direction> directions(Direction side, boolean allowReverse) {
        return allowReverse
            ? List.of(side, side.getClockWise(), side.getCounterClockWise(), side.getOpposite())
            : List.of(side, side.getClockWise(), side.getCounterClockWise());
    }

    @Override BlockPos adjacent(BlockPos from, Direction side) { return from.relative(side); }
    @Override BlockPos step(BlockPos from, Direction side) { return from.relative(side).above(); }
    @Override BlockPos below(BlockPos p) { return p.below(); }
    @Override List<BlockPos> stairCells(BlockPos from, BlockPos track) { return List.of(from.above(2), track.above(2), track.above(), track); }
    @Override boolean tooHot(ServerLevel world3, BlockPos track) {
        Heat heat = Heat.of(world3);
        return Math.min(Route.heatAfter(world3, heat, track), Route.heatAfter(world3, heat, track.above())) <= Heat.REACH;
    }

    @Override Cell inspect(BoryaEntity who, ServerLevel world3, BlockPos cell, boolean planning) {
        BlockState state = world3.getBlockState(cell);
        if (!state.getFluidState().isEmpty()) return Cell.WET;
        if (planning && Route.harms(state)) return Cell.HARMFUL;
        if (Route.empty(world3, cell, state)) return Cell.EMPTY;
        return Route.breaks(world3, who, who.ownMine(), Placed.of(world3), cell, state) ? Cell.DIG : Cell.PROTECTED;
    }

    @Override Floor floor(ServerLevel world3, BlockPos floor2) {
        BlockState state = world3.getBlockState(floor2);
        boolean solid = state.isFaceSturdy(world3, floor2, Direction.UP);
        if (!state.getFluidState().isEmpty()) return solid ? Floor.WATERLOGGED : Floor.WET;
        if (solid) return Floor.SOLID;
        return Route.empty(world3, floor2, state) ? Floor.EMPTY : Floor.BLOCKED;
    }

    @Override boolean empty(ServerLevel world3, BlockPos cell) { return Route.empty(world3, cell, world3.getBlockState(cell)); }
    @Override boolean falling(ServerLevel world3, BlockPos track) { return !world3.getEntitiesOfClass(FallingBlockEntity.class, new AABB(track).inflate(1.0, 6.0, 1.0)).isEmpty(); }
    @Override void dig(BoryaEntity who, ServerLevel world3, BlockPos cell) { Burrow.diggingOut(who, world3, cell, this); }
    @Override boolean place(BoryaEntity who, ServerLevel world3, BlockPos cell) { return Burrow.setDown2(who, world3, cell); }
    @Override boolean intersects(BoryaEntity who, BlockPos floor2) { return who.getBoundingBox().intersects(new AABB(floor2)); }
    @Override void center(BoryaEntity who, BlockPos from) {
        Vec3 v = who.getDeltaMovement();
        who.setDeltaMovement(0.0, v.y, 0.0);
        who.moveTo(from.getX() + 0.5, who.getY(), from.getZ() + 0.5, who.getYRot(), who.getXRot());
    }
}
