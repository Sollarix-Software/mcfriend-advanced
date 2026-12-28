/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.minecraft.entity.damage.DamageSource;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Gaze;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

final class Bunker extends BunkerPlan<ServerWorld,BlockPos,Direction,MobEntity> {
    private Bunker() {}

    static Bunker around(BoryaEntity who, ServerWorld world, MobEntity mob) {
        Bunker box = new Bunker();
        return box.prepare(who, world, mob) ? box : null;
    }

    BlockPos feet(BoryaEntity who) { return ErrandWorld.block(who); }
    int x(BlockPos p) { return p.getX(); }
    int y(BlockPos p) { return p.getY(); }
    int z(BlockPos p) { return p.getZ(); }
    BlockPos freeze(BlockPos p) { return p.toImmutable(); }
    BlockPos down(BlockPos p) { return p.down(); }
    boolean empty(ServerWorld w, BlockPos p) { return w.getBlockState(p).getCollisionShape(w, p).isEmpty(); }
    boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    double size(BoryaEntity who) { return who.getHeight(); }
    boolean place(BoryaEntity who, ServerWorld w, BlockPos p) { return Burrow.setDown2(who, w, p); }
    void center(BoryaEntity who, BlockPos p) {
        who.setVelocity(0.0, who.getVelocity().y, 0.0);
        who.refreshPositionAndAngles(p.getX() + 0.5, who.getY(), p.getZ() + 0.5, who.getYaw(0.0f), who.getPitch(0.0f));
    }
    boolean dry(ServerWorld w,BlockPos p) { return w.getFluidState(p).isEmpty(); }
    double ground(ServerWorld w,BlockPos p) { return Terrain.footHeight(w,p); }
    Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
    int dx(Direction f) { return f.getOffsetX(); }
    int dz(Direction f) { return f.getOffsetZ(); }
    double mx(MobEntity mob) { return mob.getX(); }
    double mz(MobEntity mob) { return mob.getZ(); }
    MobEntity enemy(BoryaEntity who) { return who.enemy().aim(who); }
    double distance(MobEntity mob, BlockPos p) { return mob.squaredDistanceTo(ErrandWorld.center(p)); }
    BlockPos adjacent(BlockPos p,Direction f) { return p.offset(f); }
    BlockPos point(int x,int y,int z) { return new BlockPos(x,y,z); }
    boolean full(ServerWorld w,BlockPos p) { return w.getBlockState(p).isFullCube(w,p); }
    boolean replaceable(ServerWorld w,BlockPos p) { return w.getBlockState(p).isAir() || w.getBlockState(p).getMaterial().isReplaceable(); }
    MobEntity blocker(ServerWorld w,BlockPos p) {
        List<MobEntity> mobs = w.getEntitiesByClass(MobEntity.class, new Box(p), m -> m.isAlive() && Enemies.angry(m));
        return mobs.isEmpty() ? null : mobs.get(0);
    }
    void repel(BoryaEntity who, MobEntity mob) { pushOff(who, mob); }
    boolean blocked(BoryaEntity who,ServerWorld w,BlockPos p) { return occupied(who,w,p); }
    double ticks(ServerWorld w, BlockPos p, BoryaEntity who) {
        BlockState s = w.getBlockState(p);
        return Breaking.ticks(w,p,s,Burrow.bestFor(who,s));
    }

    static void pushOff(BoryaEntity who, MobEntity angry) {
        who.swingHand(Hand.MAIN_HAND);
        who.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, 1.0f, 1.0f);
        Gaze.eye3(who, (Entity)angry);
        angry.damage(DamageSource.mob((LivingEntity)who), 2.0f);
        McFriend.LOGGER.info("Боря: {} мешает спрятаться — ударил, чтобы отлетел", angry.getType().getName().getString());
    }

    private static boolean occupied(BoryaEntity who, ServerWorld world3, BlockPos where) {
        return !world3.getEntitiesByClass(LivingEntity.class, new Box(where), who2 -> who2.isAlive() && !who2.isSpectator()).isEmpty();
    }

}
