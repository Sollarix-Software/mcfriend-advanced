package net.donila.friend.entity;

import net.donila.friend.task.Spots;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class MeetingWorld {
    private MeetingWorld() {}

    static long time(BoryaEntity who) { return who.level().getGameTime(); }
    static boolean grounded(BoryaEntity who) { return who.onGround(); }
    static boolean visible(BoryaEntity who, BoryaEntity other) { return who.hasLineOfSight(other); }
    static double distanceSquared(BoryaEntity who, BoryaEntity other) { return who.distanceToSqr(other); }
    static boolean together(BoryaEntity first, BoryaEntity second) {
        return first.level() == second.level() && !first.isRemoved() && !second.isRemoved();
    }

    static Iterable<BoryaEntity> nearby(BoryaEntity who, int range) {
        return who.level().getEntitiesOfClass(BoryaEntity.class, who.getBoundingBox().inflate(range));
    }

    static boolean aiEnabled(BoryaEntity who) {
        return !who.isNoAi();
    }

    static boolean hasVisitor(BoryaEntity who, int range) {
        return who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), range,
            entity -> entity instanceof Player && entity.isAlive() && !entity.isSpectator()
                && !who.ownedById(entity.getUUID()) && who.hasLineOfSight(entity)) != null;
    }

    static boolean hide(BoryaEntity first, BoryaEntity second, int inner, int outer) {
        ServerLevel level = (ServerLevel)first.level();
        BlockPos hidingPlace = Spots.near(level, Spots.of(level), first.blockPosition(),
            inner, outer, 1, 1, first.blockPosition(), first.getBbHeight(), pos ->
                level.clip(new ClipContext(second.getEyePosition(), Vec3.atBottomCenterOf(pos).add(0, first.getEyeHeight(), 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, second)).getType() == HitResult.Type.BLOCK);
        if (hidingPlace != null) first.sendTo(hidingPlace);
        return hidingPlace != null;
    }

    static void move(BoryaEntity who, BoryaEntity center, int inner, int outer) {
        ServerLevel level = (ServerLevel)who.level();
        BlockPos target = Spots.near(level, Spots.of(level), center.blockPosition(), inner, outer, 1, 1, who.blockPosition(), who.getBbHeight());
        if (target != null && level.isLoaded(target) && level.getFluidState(target).isEmpty()) who.sendTo(target);
    }
}
