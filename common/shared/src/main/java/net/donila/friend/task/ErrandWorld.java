package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Minecraft types and operations required by short errands. */
final class ErrandWorld {
    private ErrandWorld() {}

    static boolean activePlayer(BoryaEntity who, Player player) {
        return active(player) && !player.isSpectator() && sameLevel(who, player);
    }

    static final class Recipient {
        BlockPos current;
        Player player;
        BlockPos target;
    }

    static final class Dropped {
        ItemEntity item;
        String name() { return item.getItem().getHoverName().getString(); }
        String location() { return item.blockPosition().toShortString(); }
        void request(BoryaEntity who, long until) {
            ItemEntity expected = item;
            who.wanted("твоя руда", lying -> lying == expected, until);
        }
    }

    static final class Look {
        Vec3 point;
    }

    static boolean active(Entity mob) { return mob.isAlive() && !mob.isRemoved(); }
    static java.util.UUID id(Entity mob) { return mob.getUUID(); }
    static boolean goHome(BoryaEntity who, net.donila.friend.home.HomeMemory.Home home) {
        return send(who, BlockPos.containing(home.x(), home.lower(), home.z()));
    }

    static int age(BoryaEntity who) { return who.tickCount; }
    static long time(BoryaEntity who) { return who.level().getGameTime(); }
    static boolean server(BoryaEntity who) { return who.level() instanceof ServerLevel; }
    static boolean wet(BoryaEntity who) { return who.isInWater(); }
    static Vec3 eyes(Player player) { return player.getEyePosition(); }
    static Vec3 position(Entity entity) { return entity.position(); }
    static BlockPos block(Entity entity) { return entity.blockPosition(); }
    static Vec3 center(BlockPos pos) { return Vec3.atCenterOf(pos); }
    static double distanceSquared(BlockPos first, BlockPos second) { return first.distSqr(second); }
    static double distanceHome(BoryaEntity who, BlockPos home) { return Math.sqrt(home.distToCenterSqr(who.position())); }
    static boolean send(BoryaEntity who, BlockPos goal) { return who.sendTo(goal); }

    static BlockPos near(BoryaEntity who, Player player, int inner, int outer, int down, int up) {
        return Spots.near(who.level(), Spots.of(who.level()), player.blockPosition(), inner, outer,
            down, up, who.blockPosition(), who.getBbHeight());
    }

    static void lieDown(BoryaEntity who) { who.setPose(Pose.SLEEPING); }
    static void stand(BoryaEntity who) { who.setPose(Pose.STANDING); }
    static void keepDown(BoryaEntity who) {
        if (!who.hasPose(Pose.SLEEPING)) lieDown(who);
        who.setDeltaMovement(0.0, who.getDeltaMovement().y, 0.0);
        who.clearFire();
        who.setAirSupply(who.getMaxAirSupply());
    }

    static net.minecraft.world.level.Level level(BoryaEntity who) { return who.level(); }
    static double height(BoryaEntity who) { return who.getBbHeight(); }
    static boolean sameLevel(Entity first, Entity second) { return first.level() == second.level(); }
    static boolean visible(BoryaEntity who, Entity other) { return who.hasLineOfSight(other); }
    static boolean rainingAbove(Entity other) { return other.level().isRainingAt(other.blockPosition().above()); }
    static Vec3 eyes(Entity entity) { return entity.getEyePosition(); }
    static Vec3 bottom(BlockPos pos) { return Vec3.atBottomCenterOf(pos); }

    static boolean riding(BoryaEntity who) { return who.isPassenger(); }
    static boolean eatingInReach(BoryaEntity who, Player player) {
        return player != null && Eat.youFood(player) && visible(who, player);
    }
    static String description(Entity mob) { return mob.getType().getDescription().getString(); }
}
