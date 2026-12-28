package net.donila.friend.entity;

import net.donila.friend.task.Spots;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

final class MeetingWorld {
    private MeetingWorld() {}

    static long time(BoryaEntity who) { return who.getEntityWorld().getTime(); }
    static boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    static boolean visible(BoryaEntity who, BoryaEntity other) { return who.canSee(other); }
    static double distanceSquared(BoryaEntity who, BoryaEntity other) { return who.squaredDistanceTo(other); }
    static boolean together(BoryaEntity first, BoryaEntity second) {
        return first.getEntityWorld() == second.getEntityWorld() && !first.removed && !second.removed;
    }

    static Iterable<BoryaEntity> nearby(BoryaEntity who, int range) {
        return who.getEntityWorld().getNonSpectatingEntities(BoryaEntity.class, who.getBoundingBox().expand(range));
    }

    static boolean aiEnabled(BoryaEntity who) {
        return !who.isAiDisabled();
    }

    static boolean hasVisitor(BoryaEntity who, int range) {
        return who.getEntityWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), range,
            entity -> entity instanceof PlayerEntity && entity.isAlive() && !entity.isSpectator()
                && !who.ownedById(entity.getUuid()) && who.canSee(entity)) != null;
    }

    static boolean hide(BoryaEntity first, BoryaEntity second, int inner, int outer) {
        ServerWorld level = (ServerWorld)first.getEntityWorld();
        BlockPos hidingPlace = Spots.near(level, Spots.of(level), first.getBlockPos(),
            inner, outer, 1, 1, first.getBlockPos(), first.getHeight(), pos ->
                level.raycast(new RaycastContext(second.getCameraPosVec(1.0F), Vec3d.ofBottomCenter(pos).add(0, first.getStandingEyeHeight(), 0),
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, second)).getType() == HitResult.Type.BLOCK);
        if (hidingPlace != null) first.sendTo(hidingPlace);
        return hidingPlace != null;
    }

    static void move(BoryaEntity who, BoryaEntity center, int inner, int outer) {
        ServerWorld level = (ServerWorld)who.getEntityWorld();
        BlockPos target = Spots.near(level, Spots.of(level), center.getBlockPos(), inner, outer, 1, 1, who.getBlockPos(), who.getHeight());
        if (target != null && level.isChunkLoaded(target) && level.getFluidState(target).isEmpty()) who.sendTo(target);
    }
}
