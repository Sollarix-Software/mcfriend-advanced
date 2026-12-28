package net.donila.friend.task;
import net.donila.friend.platform.PositionText;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

final class Pillar extends PillarPlan<ServerLevel,BlockPos,Mob,BlockState> {
    private Pillar() {}

    static Pillar under(BoryaEntity who, ServerLevel world, Mob enemy) {
        Pillar pillar = new Pillar();
        return pillar.prepare(who, world, enemy, 0) ? pillar : null;
    }

    static Pillar up(BoryaEntity who, ServerLevel world, int height) {
        Pillar pillar = new Pillar();
        return pillar.prepare(who, world, null, height) ? pillar : null;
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
    BlockPos up(BlockPos p, int dy) { return p.above(dy); }
    BlockPos beside(BlockPos p, int dx, int dz) { return p.offset(dx,0,dz); }
    BlockState state(ServerLevel w,BlockPos p) { return w.getBlockState(p); }
    boolean air(BlockState s) { return s.isAir(); }
    boolean soft(BlockState s) { return s.canBeReplaced(); }
    Object block(BlockState s) { return s.getBlock(); }
    String label(BlockPos p) { return PositionText.format(p); }
    Object dimension(ServerLevel w) { return w.dimension(); }
    boolean present(BoryaEntity who,ServerLevel w) { return who.level() == w; }
    double enemyHeight(Mob mob) { return mob.getBbHeight(); }
    double enemyY(Mob mob) { return mob.getY(); }
    double surface(ServerLevel w, BlockPos p) {
        VoxelShape form = w.getBlockState(p).getCollisionShape(w, p);
        return form.isEmpty() ? Double.NaN : form.max(Axis.Y);
    }
    void jumpNow(BoryaEntity who) { who.getJumpControl().jump(); }
    void clear(ServerLevel w, BoryaEntity who, BlockPos cell) { w.destroyBlock(cell, false, who); }
    boolean owns(BoryaEntity who, BlockPos cell) { return who.ownsBurrowBlock(cell); }
    void lift(BoryaEntity who, BlockPos p) { who.moveTo(p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5, who.getYRot(), who.getXRot()); }
    boolean dig(BoryaEntity who, ServerLevel w, BlockPos p) { return Burrow.diggingOut(who, w, p, this); }
    void look(BoryaEntity who, BlockPos under) {
        double turns = Math.toRadians(who.getYHeadRot());
        who.eyes().feet(new Vec3(under.getX() + 0.5 - Math.sin(turns) * 0.35, under.getY() + 1.0, under.getZ() + 0.5 + Math.cos(turns) * 0.35), true);
    }
}
