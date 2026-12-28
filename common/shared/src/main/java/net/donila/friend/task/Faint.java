package net.donila.friend.task;

import java.util.Comparator;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;

public final class Faint extends Exhaustion {
    static ServerLevel world(BoryaEntity who) { return (ServerLevel) ErrandWorld.level(who); }
    static boolean sleepPose(BoryaEntity who) { return who.getPose() == Pose.SLEEPING; }
    static boolean grounded(BoryaEntity who) { return who.onGround(); }
    static boolean climbing(BoryaEntity who) { return who.onClimbable(); }
    static void stopHorizontal(BoryaEntity who) {
        who.setDeltaMovement(0.0, who.getDeltaMovement().y, 0.0);
    }

    static void broadcast(BoryaEntity who, String message) {
        world(who).getServer().getPlayerList().broadcastSystemMessage(Component.translatable(message), false);
    }

    static boolean remove(BoryaEntity who, BlockPos where) {
        return world(who).destroyBlock(where, true, who);
    }

    static final class Target {
        Mob mob;
    }

    static void escapeTo(BoryaEntity who, double x, double z) {
        ErrandWorld.send(who, BlockPos.containing(x, who.getY(), z));
    }

    static Mob threat(BoryaEntity who) {
        return who.level()
            .getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(THREAT_NEAREST), Threat::threat)
            .stream()
            .min(Comparator.comparingDouble(who::distanceToSqr))
            .orElse(null);
    }
}
