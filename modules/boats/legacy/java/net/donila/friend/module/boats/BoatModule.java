package net.donila.friend.module.boats;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModule;
import net.donila.friend.module.FriendModules;
import net.donila.friend.task.Follow;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.world.World;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;

public final class BoatModule implements FriendModule {
    private static final String PILOT = "mcfriend.boat.pilot:";

    public static void registerSettings() {
        FriendModules.define("boats.boardDistance", "3");
        FriendModules.define("boats.leaveDistance", "6");
    }

    @Override
    public String id() {
        return "boats";
    }

    @Override
    public void tick(BoryaEntity borya) {
        String tag = pilotTag(borya);
        if (tag != null) {
            if (borya.getVehicle() instanceof BoatEntity boat) {
                tryLeave(borya, boat, tag);
                return;
            }
            borya.removeScoreboardTag(tag);
        }

        if (borya.isPassenger() || borya.inFaint() || borya.isSleeping() || borya.getTarget() != null
                || !(borya.tasks().current() instanceof Follow follow)) return;
        PlayerEntity player = follow.boatCompanion();
        if (player == null || !(player.getVehicle() instanceof BoatEntity boat)
                || boat.getPassengerList().size() != 1 || boat.getPassengerList().get(0) != player
                || borya.distanceTo(player) > FriendModules.integer("boats.boardDistance", 1, 5)
                || !borya.canSee(player)) return;
        if (borya.startRiding(boat)) {
            borya.addScoreboardTag(PILOT + player.getUuid());
            borya.stop();
        }
    }

    public static boolean passenger(BoryaEntity borya) {
        return borya.getVehicle() instanceof BoatEntity && pilotTag(borya) != null;
    }

    private static String pilotTag(BoryaEntity borya) {
        for (String tag : borya.getScoreboardTags()) {
            if (tag.startsWith(PILOT)) {
                try {
                    UUID.fromString(tag.substring(PILOT.length()));
                    return tag;
                } catch (IllegalArgumentException ignored) {
                    // Ignore a malformed tag from edited entity data.
                }
            }
        }
        return null;
    }

    private static void tryLeave(BoryaEntity borya, BoatEntity boat, String tag) {
        World level = borya.getEntityWorld();
        PlayerEntity player = level.getPlayerByUuid(UUID.fromString(tag.substring(PILOT.length())));
        // Keep the seat during a disconnect or a brief exit beside the boat.
        if (player == null || player.getVehicle() == boat
                || player.distanceTo(boat) <= FriendModules.integer("boats.leaveDistance", 3, 32)) return;

        BlockPos origin = boat.getBlockPos();
        BlockPos landing = null;
        double nearest = 25.0;
        for (BlockPos pos : BlockPos.iterate(origin.add(-4, -1, -4), origin.add(4, 2, 4))) {
            double distance = pos.getSquaredDistance(origin);
            if (distance >= nearest || !level.isChunkLoaded(pos) || !level.getWorldBorder().contains(pos)) continue;
            BlockPos floor = pos.down();
            BlockState ground = level.getBlockState(floor);
            if (!level.isAir(pos) || !level.isAir(pos.up())
                    || !ground.getFluidState().isEmpty() || ground.isOf(Blocks.MAGMA_BLOCK)
                    || !ground.isSideSolidFullSquare(level, floor, Direction.UP)) continue;
            double x = pos.getX() + 0.5;
            double y = pos.getY();
            double z = pos.getZ() + 0.5;
            if (!level.isSpaceEmpty(borya, borya.getBoundingBox().offset(x - borya.getX(), y - borya.getY(), z - borya.getZ()))) continue;
            landing = pos.toImmutable();
            nearest = distance;
        }
        if (landing != null) {
            borya.stopRiding();
            borya.setPos(landing.getX() + 0.5, landing.getY(), landing.getZ() + 0.5);
            borya.removeScoreboardTag(tag);
        }
    }
}
