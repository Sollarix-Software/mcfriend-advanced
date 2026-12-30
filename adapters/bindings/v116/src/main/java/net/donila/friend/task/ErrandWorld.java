package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Minecraft types and operations required by short errands. */
final class ErrandWorld {
    private ErrandWorld() {}

    static boolean activePlayer(BoryaEntity who, PlayerEntity player) {
        return active(player) && !player.isSpectator() && sameLevel(who, player);
    }

    static final class Recipient {
        BlockPos current;
        PlayerEntity player;
        BlockPos target;
    }

    static final class Dropped {
        ItemEntity item;
        String name() { return item.getStack().getName().getString(); }
        String location() { return PositionText.format(item.getBlockPos()); }
        void request(BoryaEntity who, long until) {
            ItemEntity expected = item;
            who.wanted("твоя руда", lying -> lying == expected, until);
        }
    }

    static final class Look {
        Vec3d point;
    }

    static boolean active(Entity mob) { return mob.isAlive() && !mob.removed; }
    static java.util.UUID id(Entity mob) { return mob.getUuid(); }
    static boolean goHome(BoryaEntity who, net.donila.friend.home.HomeMemory.Home home) {
        return send(who, new BlockPos(home.x(), home.lower(), home.z()));
    }

    static int age(BoryaEntity who) { return who.age; }
    static long time(BoryaEntity who) { return who.getEntityWorld().getTime(); }
    static boolean server(BoryaEntity who) { return who.getEntityWorld() instanceof ServerWorld; }
    static boolean wet(BoryaEntity who) { return who.isTouchingWater(); }
    static Vec3d eyes(PlayerEntity player) { return new Vec3d(player.getX(), player.getEyeY(), player.getZ()); }
    static Vec3d position(Entity entity) { return entity.getPos(); }
    static BlockPos block(Entity entity) { return entity.getBlockPos(); }
    static Vec3d center(BlockPos pos) { return Vec3d.ofCenter(pos); }
    static double distanceSquared(BlockPos first, BlockPos second) { return first.getSquaredDistance(second); }
    static double distanceHome(BoryaEntity who, BlockPos home) { return Math.sqrt(home.getSquaredDistance(who.getBlockPos())); }
    static boolean send(BoryaEntity who, BlockPos goal) { return who.WalkTo(goal); }

    static BlockPos near(BoryaEntity who, PlayerEntity player, int inner, int outer, int down, int up) {
        return Spots.near(who.getEntityWorld(), Spots.of(who.getEntityWorld()), player.getBlockPos(), inner, outer,
            down, up, who.getBlockPos(), who.getHeight());
    }

    static void lieDown(BoryaEntity who) { who.setPose(EntityPose.SLEEPING); }
    static void stand(BoryaEntity who) { who.setPose(EntityPose.STANDING); }
    static void keepDown(BoryaEntity who) {
        if (who.getPose() != EntityPose.SLEEPING) lieDown(who);
        who.setVelocity(0.0, who.getVelocity().y, 0.0);
        who.extinguish();
        who.setAir(who.getMaxAir());
    }

    static net.minecraft.world.World level(BoryaEntity who) { return who.getEntityWorld(); }
    static double height(BoryaEntity who) { return who.getHeight(); }
    static boolean sameLevel(Entity first, Entity second) { return first.getEntityWorld() == second.getEntityWorld(); }
    static boolean visible(BoryaEntity who, Entity other) { return who.canSee(other); }
    static boolean rainingAbove(Entity other) { return other.getEntityWorld().hasRain(other.getBlockPos().up()); }
    static Vec3d eyes(Entity entity) { return new Vec3d(entity.getX(), entity.getEyeY(), entity.getZ()); }
    static Vec3d bottom(BlockPos pos) { return Vec3d.ofBottomCenter(pos); }

    static boolean riding(BoryaEntity who) { return who.hasVehicle(); }
    static boolean eatingInReach(BoryaEntity who, PlayerEntity player) {
        return player != null && Eat.youFood(player) && visible(who, player);
    }
    static String description(Entity mob) { return mob.getType().getName().getString(); }
}
