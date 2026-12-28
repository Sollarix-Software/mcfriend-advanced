package net.donila.friend.face;
import net.donila.friend.shim.Vecs;
import net.donila.friend.shim.Heads;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.task.Gaze;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import net.donila.friend.platform.CompanionTag;

public final class Eyes extends EyeMotion<Entity, Vec3d> {
    private final MobEntity who;
    private final TrackedData<NbtCompound> FACE;

    public Eyes(MobEntity who, TrackedData<NbtCompound> key) {
        this.who = who;
        this.FACE = key;
    }

    public Eyes headOwn(boolean own2) {
        this.headMy = own2;
        return this;
    }

    @Override public void look2(Entity who2) { super.look2(who2); }
    @Override public void look2(Vec3d whereTo, boolean alive) { super.look2(whereTo, alive); }
    @Override public void look(Vec3d whereTo) { super.look(whereTo); }
    @Override public void feet(Vec3d whereTo, boolean work) { super.feet(whereTo, work); }
    @Override public void flinch(Vec3d whereTo, int tick2) { super.flinch(whereTo, tick2); }
    @Override public void lookedAround2(Vec3d whereTo, int tick2) { super.lookedAround2(whereTo, tick2); }
    @Override public void lookHead(Vec3d whereTo, int tick2) { super.lookHead(whereTo, tick2); }
    @Override public void lookOver(Vec3d whereTo, int tick2) { super.lookOver(whereTo, tick2); }
    @Override public Vec3d whereToLookedAround() { return super.whereToLookedAround(); }
    @Override public void guards2(Entity whomGen) { super.guards2(whomGen); }
    @Override public Entity guards() { return super.guards(); }
    @Override public Vec3d resultGoals() { return super.resultGoals(); }
    @Override public Vec3d point() { return super.point(); }
    @Override public Entity who2() { return super.who2(); }

    public static NbtCompound began() {
        return Face.CALM.save().value();
    }

    public void hit(DamageSource source) {
        Entity attacker = source.getAttacker();
        reactToHit(attacker, attacker == null ? source.getPosition() : null);
    }

    public void numbers2(TrackedData<?> key) {
        if (this.FACE.equals(key)) {
            this.takesApartFaceSkin();
        }
    }

    void send(CompanionTag tag) { who.getDataTracker().set(FACE, tag.value()); }
    CompanionTag receive() { return new CompanionTag(who.getDataTracker().get(FACE)); }

    @Override BoryaEntity companion() {
        return who instanceof BoryaEntity ? (BoryaEntity)who : null;
    }

    @Override boolean poutsAt(Entity entity) { return companion().poutsOnPrep(entity); }
    @Override Entity poutTarget() { return companion().poutsOnPrepWhomGen(); }

    boolean bodyFollowsFeet() { return who instanceof WalkerEntity && ((WalkerEntity)who).feetInRidesBody(); }
    boolean living(Entity entity) { return entity instanceof LivingEntity; }
    boolean player(Entity entity) { return entity instanceof PlayerEntity; }
    boolean alive() { return who.isAlive(); }
    boolean sleeping() { return who.isSleeping(); }
    double posX() { return who.getX(); }
    double posY() { return who.getY(); }
    double posZ() { return who.getZ(); }
    double entityX(Entity entity) { return entity.getX(); }
    double entityZ(Entity entity) { return entity.getZ(); }
    double eyeHeight() { return who.getEyeY(); }
    Vec3d eye() { return eye(who); }
    double x(Vec3d point) { return point.x; }
    double y(Vec3d point) { return point.y; }
    double z(Vec3d point) { return point.z; }
    Vec3d vector(double x, double y, double z) { return new Vec3d(x, y, z); }
    double atan2(double y, double x) { return MathHelper.atan2(y, x); }
    float wrap(float angle) { return MathHelper.wrapDegrees(angle); }
    void aimAt(Vec3d point) { Gaze.at(who, point); }
    boolean clientSide() { return who.getEntityWorld().isClient; }
    long gameTime() { return who.getEntityWorld().getTime(); }
    int age() { return who.age; }
    float randomFloat() { return who.getEntityWorld().random.nextFloat(); }
    double randomDouble() { return who.getEntityWorld().random.nextDouble(); }
    boolean randomBoolean() { return who.getEntityWorld().random.nextBoolean(); }
    int id(Entity entity) { return entity.getEntityId(); }
    boolean valid(Entity entity) { return !entity.removed && entity.getEntityWorld() == who.getEntityWorld(); }
    Entity nearby(double distance) { return who.getEntityWorld().getClosestPlayer(who, distance); }
    Iterable<? extends Entity> players() { return who.getEntityWorld().getPlayers(); }
    Vec3d pointer() { return EyeWand.target(who.getEntityWorld()); }
    Vec3d eye(Entity entity) { return new Vec3d(entity.getX(), entity.getEyeY(), entity.getZ()); }
    Vec3d lerp(Vec3d from, Vec3d to, float share) { return Vecs.lerp(from, to, share); }
    double distanceSquared(Vec3d from, Vec3d to) { return from.squaredDistanceTo(to); }
    double prevX() { return who.prevX; }
    double prevZ() { return who.prevZ; }
    int headLimit() { return Heads.maxHeadRotation(who); }
    float headYaw() { return who.getHeadYaw(); }
    float bodyYaw() { return who.bodyYaw; }
    float pitch() { return who.getPitch(0.0F); }
    void pitch(float value) { who.pitch = value; }
    void resetHead() {
        who.pitch = 0.0F;
        who.prevPitch = 0.0F;
        who.setHeadYaw(who.bodyYaw);
        who.prevHeadYaw = who.bodyYaw;
    }

    Vec3d head(Entity who2) {
        Vec3d eye2 = new Vec3d(who2.getX(), who2.getEyeY(), who2.getZ());
        if (!(who2 instanceof AnimalEntity)) {
            return eye2;
        }
        double turns = Math.toRadians(who2.getHeadYaw());
        double AHEAD = (double)who2.getWidth() * 0.6;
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

