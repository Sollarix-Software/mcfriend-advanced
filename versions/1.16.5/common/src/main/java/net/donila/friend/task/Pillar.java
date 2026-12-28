/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Burrow;
import net.minecraft.block.BlockState;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

final class Pillar extends PillarPlan<ServerWorld,BlockPos,MobEntity,BlockState> {
    private Pillar() {}

    static Pillar under(BoryaEntity who, ServerWorld world, MobEntity enemy) {
        Pillar pillar = new Pillar();
        return pillar.prepare(who, world, enemy, 0) ? pillar : null;
    }

    static Pillar up(BoryaEntity who, ServerWorld world, int height) {
        Pillar pillar = new Pillar();
        return pillar.prepare(who, world, null, height) ? pillar : null;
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
    BlockPos up(BlockPos p, int dy) { return p.up(dy); }
    BlockPos beside(BlockPos p, int dx, int dz) { return p.add(dx,0,dz); }
    BlockState state(ServerWorld w,BlockPos p) { return w.getBlockState(p); }
    boolean air(BlockState s) { return s.isAir(); }
    boolean soft(BlockState s) { return s.getMaterial().isReplaceable(); }
    Object block(BlockState s) { return s.getBlock(); }
    String label(BlockPos p) { return PositionText.format(p); }
    Object dimension(ServerWorld w) { return w.getRegistryKey(); }
    boolean present(BoryaEntity who,ServerWorld w) { return who.getEntityWorld() == w; }
    double enemyHeight(MobEntity mob) { return mob.getHeight(); }
    double enemyY(MobEntity mob) { return mob.getY(); }
    double surface(ServerWorld w, BlockPos p) {
        VoxelShape form = w.getBlockState(p).getCollisionShape(w, p);
        return form.isEmpty() ? Double.NaN : form.getMax(Direction.Axis.Y);
    }
    void jumpNow(BoryaEntity who) { who.getJumpControl().setActive(); }
    void clear(ServerWorld w, BoryaEntity who, BlockPos cell) { w.breakBlock(cell, false, who); }
    boolean owns(BoryaEntity who, BlockPos cell) { return who.ownsBurrowBlock(cell); }
    void lift(BoryaEntity who, BlockPos p) { who.refreshPositionAndAngles(p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5, who.getYaw(0.0f), who.getPitch(0.0f)); }
    boolean dig(BoryaEntity who, ServerWorld w, BlockPos p) { return Burrow.diggingOut(who, w, p, this); }
    void look(BoryaEntity who, BlockPos under) {
        double turns = Math.toRadians(who.getHeadYaw());
        who.eyes().feet(new Vec3d(under.getX() + 0.5 - Math.sin(turns) * 0.35, under.getY() + 1.0, under.getZ() + 0.5 + Math.cos(turns) * 0.35), true);
    }
}
