package net.donila.friend.face;

import net.donila.friend.platform.GameCompat;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.task.Gaze;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import net.donila.friend.platform.CompanionTag;

public final class Eyes extends EyeMotion<Entity, Vec3> {
    private final Mob who;
    private final EntityDataAccessor<CompoundTag> FACE;

    public Eyes(Mob who, EntityDataAccessor<CompoundTag> key) {
        this.who = who;
        this.FACE = key;
    }

    public Eyes headOwn(boolean own2) {
        this.headMy = own2;
        return this;
    }

    @Override public void look2(Entity who2) { super.look2(who2); }
    @Override public void look2(Vec3 whereTo, boolean alive) { super.look2(whereTo, alive); }
    @Override public void look(Vec3 whereTo) { super.look(whereTo); }
    @Override public void feet(Vec3 whereTo, boolean work) { super.feet(whereTo, work); }
    @Override public void flinch(Vec3 whereTo, int tick2) { super.flinch(whereTo, tick2); }
    @Override public void lookedAround2(Vec3 whereTo, int tick2) { super.lookedAround2(whereTo, tick2); }
    @Override public void lookHead(Vec3 whereTo, int tick2) { super.lookHead(whereTo, tick2); }
    @Override public void lookOver(Vec3 whereTo, int tick2) { super.lookOver(whereTo, tick2); }
    @Override public Vec3 whereToLookedAround() { return super.whereToLookedAround(); }
    @Override public void guards2(Entity whomGen) { super.guards2(whomGen); }
    @Override public Entity guards() { return super.guards(); }
    @Override public Vec3 resultGoals() { return super.resultGoals(); }
    @Override public Vec3 point() { return super.point(); }
    @Override public Entity who2() { return super.who2(); }

    public static CompoundTag began() {
        return Face.CALM.save().value();
    }

    public void hit(DamageSource source) {
        Entity attacker = source.getEntity();
        reactToHit(attacker, attacker == null ? source.getSourcePosition() : null);
    }

    public void numbers2(EntityDataAccessor<?> key) {
        if (this.FACE.equals(key)) {
            this.takesApartFaceSkin();
        }
    }

    public void numbers(List<DataValue<?>> list2) {
        for (DataValue<?> ch : list2) {
            if (ch.id() == GameCompat.dataId(this.FACE)) {
                this.takesApartFaceSkin();
                return;
            }
        }
    }

    void send(CompanionTag tag) { who.getEntityData().set(FACE, tag.value()); }
    CompanionTag receive() { return new CompanionTag(who.getEntityData().get(FACE)); }

    @Override BoryaEntity companion() {
        return who instanceof BoryaEntity ? (BoryaEntity)who : null;
    }

    @Override boolean poutsAt(Entity entity) { return companion().poutsOnPrep(entity); }
    @Override Entity poutTarget() { return companion().poutsOnPrepWhomGen(); }

    boolean bodyFollowsFeet() { return who instanceof WalkerEntity && ((WalkerEntity)who).feetInRidesBody(); }
    boolean living(Entity entity) { return entity instanceof LivingEntity; }
    boolean player(Entity entity) { return entity instanceof Player; }
    boolean alive() { return who.isAlive(); }
    boolean sleeping() { return who.isSleeping(); }
    double posX() { return who.getX(); }
    double posY() { return who.getY(); }
    double posZ() { return who.getZ(); }
    double entityX(Entity entity) { return entity.getX(); }
    double entityZ(Entity entity) { return entity.getZ(); }
    double eyeHeight() { return who.getEyeY(); }
    Vec3 eye() { return eye(who); }
    double x(Vec3 point) { return point.x; }
    double y(Vec3 point) { return point.y; }
    double z(Vec3 point) { return point.z; }
    Vec3 vector(double x, double y, double z) { return new Vec3(x, y, z); }
    double atan2(double y, double x) { return Mth.atan2(y, x); }
    float wrap(float angle) { return Mth.wrapDegrees(angle); }
    void aimAt(Vec3 point) { Gaze.at(who, point); }
    boolean clientSide() { return who.level().isClientSide; }
    long gameTime() { return who.level().getGameTime(); }
    int age() { return who.tickCount; }
    float randomFloat() { return who.getRandom().nextFloat(); }
    double randomDouble() { return who.getRandom().nextDouble(); }
    boolean randomBoolean() { return who.getRandom().nextBoolean(); }
    int id(Entity entity) { return entity.getId(); }
    boolean valid(Entity entity) { return !entity.isRemoved() && entity.level() == who.level(); }
    Entity nearby(double distance) { return who.level().getNearestPlayer(who, distance); }
    Iterable<? extends Entity> players() { return who.level().players(); }
    Vec3 pointer() { return EyeWand.target(who.level()); }
    Vec3 eye(Entity entity) { return entity.getEyePosition(); }
    Vec3 lerp(Vec3 from, Vec3 to, float share) { return from.lerp(to, share); }
    double distanceSquared(Vec3 from, Vec3 to) { return from.distanceToSqr(to); }
    double prevX() { return who.xo; }
    double prevZ() { return who.zo; }
    int headLimit() { return who.getMaxHeadYRot(); }
    float headYaw() { return who.getYHeadRot(); }
    float bodyYaw() { return who.yBodyRot; }
    float pitch() { return who.getXRot(); }
    void pitch(float value) { who.setXRot(value); }
    void resetHead() {
        who.setXRot(0.0F);
        who.xRotO = 0.0F;
        who.setYHeadRot(who.yBodyRot);
        who.yHeadRotO = who.yBodyRot;
    }

    Vec3 head(Entity who2) {
        Vec3 eye2 = who2.getEyePosition();
        if (!(who2 instanceof Animal)) {
            return eye2;
        }

        double turns = Math.toRadians(who2.getYHeadRot());
        double AHEAD = who2.getBbWidth() * 0.6;
        return eye2.add(-Math.sin(turns) * AHEAD, 0.0, Math.cos(turns) * AHEAD);
    }

    public static final class Doll {
        public final float[][] pupil = new float[2][2];
        public float top = Face.CALM.leftUp();
        public float lower = Face.CALM.leftDown();
        public float width = Face.CALM.pupilW();
        public float height = Face.CALM.pupilH();
        public float blink;
    }
}
