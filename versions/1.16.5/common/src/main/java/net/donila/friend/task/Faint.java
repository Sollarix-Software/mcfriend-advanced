package net.donila.friend.task;
import net.minecraft.util.Util;
import net.minecraft.network.MessageType;
import net.minecraft.text.TranslatableText;

import java.util.Comparator;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Threat;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class Faint extends Exhaustion {
    static ServerWorld world(BoryaEntity who) { return (ServerWorld) ErrandWorld.level(who); }
    static boolean sleepPose(BoryaEntity who) { return who.getPose() == EntityPose.SLEEPING; }
    static boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    static boolean climbing(BoryaEntity who) { return who.isClimbing(); }
    static void stopHorizontal(BoryaEntity who) {
        who.setVelocity(0.0, who.getVelocity().y, 0.0);
    }

    static void broadcast(BoryaEntity who, String message) {
        world(who).getServer().getPlayerManager().broadcastChatMessage(new TranslatableText(message), MessageType.CHAT, Util.NIL_UUID);
    }

    static boolean remove(BoryaEntity who, BlockPos where) {
        return world(who).breakBlock(where, true, who);
    }

    static final class Target {
        MobEntity mob;
    }

    static void escapeTo(BoryaEntity who, double x, double z) {
        ErrandWorld.send(who, new BlockPos(x, who.getY(), z));
    }

    static MobEntity threat(BoryaEntity who) {
        return who.getEntityWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(THREAT_NEAREST), Threat::threat).stream().min(Comparator.comparingDouble(arg_0 -> ((BoryaEntity)who).squaredDistanceTo(arg_0))).orElse(null);
    }
}
