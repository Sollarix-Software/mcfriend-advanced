package net.donila.friend.task;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

final class Bunker extends BunkerPlan<ServerLevel,BlockPos,Direction,Mob> {
    private Bunker() {}

    static Bunker around(BoryaEntity who, ServerLevel world, Mob mob) {
        Bunker box = new Bunker();
        return box.prepare(who, world, mob) ? box : null;
    }

    BlockPos feet(BoryaEntity who) { return ErrandWorld.block(who); }
    int x(BlockPos p) { return p.getX(); }
    int y(BlockPos p) { return p.getY(); }
    int z(BlockPos p) { return p.getZ(); }
    BlockPos freeze(BlockPos p) { return p.immutable(); }
    BlockPos down(BlockPos p) { return p.below(); }
    boolean empty(ServerLevel w, BlockPos p) { return w.getBlockState(p).getCollisionShape(w, p).isEmpty(); }
    boolean grounded(BoryaEntity who) { return who.onGround(); }
    double size(BoryaEntity who) { return who.getBbHeight(); }
    boolean place(BoryaEntity who, ServerLevel w, BlockPos p) { return Burrow.setDown2(who, w, p); }
    void center(BoryaEntity who, BlockPos p) {
        who.setDeltaMovement(0.0, who.getDeltaMovement().y, 0.0);
        who.moveTo(p.getX() + 0.5, who.getY(), p.getZ() + 0.5, who.getYRot(), who.getXRot());
    }
    boolean dry(ServerLevel w,BlockPos p) { return w.getFluidState(p).isEmpty(); }
    double ground(ServerLevel w,BlockPos p) { return Terrain.footHeight(w,p); }
    Iterable<Direction> horizontal() { return Direction.Plane.HORIZONTAL; }
    int dx(Direction f) { return f.getStepX(); }
    int dz(Direction f) { return f.getStepZ(); }
    double mx(Mob mob) { return mob.getX(); }
    double mz(Mob mob) { return mob.getZ(); }
    Mob enemy(BoryaEntity who) { return who.enemy().aim(who); }
    double distance(Mob mob, BlockPos p) { return mob.distanceToSqr(ErrandWorld.center(p)); }
    BlockPos adjacent(BlockPos p,Direction f) { return p.relative(f); }
    BlockPos point(int x,int y,int z) { return new BlockPos(x,y,z); }
    boolean full(ServerLevel w,BlockPos p) { return w.getBlockState(p).isCollisionShapeFullBlock(w,p); }
    boolean replaceable(ServerLevel w,BlockPos p) { return w.getBlockState(p).isAir() || w.getBlockState(p).canBeReplaced(); }
    Mob blocker(ServerLevel w,BlockPos p) {
        List<Mob> mobs = w.getEntitiesOfClass(Mob.class, new AABB(p), m -> m.isAlive() && Enemies.angry(m));
        return mobs.isEmpty() ? null : mobs.get(0);
    }
    void repel(BoryaEntity who, Mob mob) { pushOff(who, mob); }
    boolean blocked(BoryaEntity who,ServerLevel w,BlockPos p) { return occupied(who,w,p); }
    double ticks(ServerLevel w, BlockPos p, BoryaEntity who) {
        BlockState s = w.getBlockState(p);
        return Breaking.ticks(w,p,s,Burrow.bestFor(who,s));
    }

    static void pushOff(BoryaEntity who, Mob angry) {
        who.swing(InteractionHand.MAIN_HAND);
        who.playSound(SoundEvents.PLAYER_ATTACK_WEAK, 1.0F, 1.0F);
        Gaze.eye3(who, angry);
        angry.hurt(who.damageSources().mobAttack(who), 2.0F);
        McFriend.LOGGER.info("Боря: {} мешает спрятаться — ударил, чтобы отлетел", angry.getType().getDescription().getString());
    }

    private static boolean occupied(BoryaEntity who, ServerLevel world3, BlockPos where) {
        return !world3.getEntitiesOfClass(LivingEntity.class, new AABB(where), who2 -> who2.isAlive() && !who2.isSpectator()).isEmpty();
    }

}
