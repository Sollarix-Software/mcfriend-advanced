package net.donila.friend.task;

import java.util.List;
import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Ears;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public class NothingToDo extends IdleRoutine<BlockPos, Vec3, ResourceLocation> {
    public NothingToDo() {
        this(false);
    }

    NothingToDo(boolean home2) {
        super(home2);
    }

    Vec3 playerPosition() { return ErrandWorld.position(focus.player); }
    Vec3 point(double x, double y, double z) { return new Vec3(x, y, z); }

    private Entity nearestBeast(BoryaEntity who) {
        return visibleAnimal(who.level().getEntities(who, who.getBoundingBox().inflate(10.0), Sights::alive),
                e -> visible(who, e), who.getRandom()::nextInt);
    }

    boolean fromHere(BoryaEntity who, Sights.Thing thing2) {
        double far = thing2.point().distanceTo(who.getEyePosition());
        return inView(far, thing2.animal(), e -> visible(who, e), e -> throughGlass(who, e));
    }

    private BlockPos whereGettingUp(BoryaEntity who, BlockPos where, Entity beast) {
        boolean rain = who.weather().inDryByRain() && who.level() instanceof ServerLevel;
        return viewpoint(beast != null, cell -> visibleFrom(who, cell, beast),
                cell -> !rain || Shelter.dry((ServerLevel)who.level(), cell),
                (min, max, up, down, accepts) -> Spots.near(who.level(), columns(who), where,
                        min, max, up, down, who.blockPosition(), who.getBbHeight(), accepts));
    }

    static String called(Entity beast) {
        return (Lines.know(beast) ? Lines.called(Lines.name(beast)) : beast.getType().getDescription().getString()).toLowerCase(Locale.ROOT);
    }

    static boolean wasHeard(BoryaEntity who, Ears.Sound z2) {
        return heard(z2.who2() == who, z2.where().distanceTo(ErrandWorld.eyes(who)),
                z2.thisName(GameEvent.BLOCK_PLACE),
                () -> who.level().getBlockState(BlockPos.containing(z2.where())).is(Blocks.TNT),
                z2.thisName(GameEvent.BLOCK_DESTROY), z2.thisName(GameEvent.CONTAINER_OPEN),
                z2.thisName(GameEvent.BLOCK_OPEN), z2.thisName(GameEvent.EAT));
    }

    Vec3 whereToLook(BoryaEntity who) {
        Vec3 eye2 = focus.player.getEyePosition();
        Vec3 thereTo = focus.player.getViewVector(1.0F).scale(REQUEST_WORD);
        HitResult block = focus.player.pick(REQUEST_WORD, 1.0F, false);
        double toBlock = block.getType() == Type.MISS ? REQUEST_WORD * REQUEST_WORD : block.getLocation().distanceToSqr(eye2);
        EntityHitResult who2 = ProjectileUtil.getEntityHitResult(
            focus.player,
            eye2,
            eye2.add(thereTo),
            focus.player.getBoundingBox().expandTowards(thereTo).inflate(1.0),
            e -> e != who && e != focus.player && e.isPickable(),
            toBlock
        );
        return gazeHit(who2 == null ? null : who2.getEntity().getBoundingBox().getCenter(),
                block.getType() == Type.MISS, block.getLocation());
    }

    static Vec3 towardSun(Level world3) {
        return towardLight(world3.getSunAngle(1.0F), Vec3::new);
    }

    static Vec3 towardMoon(Level world3) {
        return towardSun(world3).scale(-1.0);
    }

    private static boolean skyOpens(Level world3) {
        return clearSky(world3.dimensionType().hasSkyLight(), world3.dimensionType().hasCeiling(), world3.isRaining());
    }

    static boolean sunSaw(BoryaEntity who) {
        Level world3 = who.level();
        return lightVisible(skyOpens(world3), () -> true, () -> towardSun(world3),
                ray -> ray.y, ray -> Sights.skySaw(who, ray));
    }

    static boolean moonSaw(BoryaEntity who) {
        Level world3 = who.level();
        return lightVisible(skyOpens(world3), () -> world3.getMoonPhase() != 4, () -> towardMoon(world3),
                ray -> ray.y, ray -> Sights.skySaw(who, ray));
    }

    static ResourceLocation sawSky(BoryaEntity who) {
        return visibleLight(who, Lines.SUN, Lines.MOON);
    }

    private BlockPos standsBy(BoryaEntity who, BlockPos where) {
        return closestSide(Direction.Plane.HORIZONTAL, sides -> Spots.ground(
                who.level(), where.getX() + sides.getStepX(), where.getZ() + sides.getStepZ(), where.getY(), 2, 2, who.getBbHeight()
            ),
                cell -> cell.distToCenterSqr(who.position()));
    }

    boolean reached(BoryaEntity who, BlockPos spot) {
        return reachedSpot(who, spot.getX(), spot.getY(), spot.getZ());
    }

    Player player(BoryaEntity who) {
        return who.nearbyOwner(64.0);
    }

    boolean visible(BoryaEntity who, Entity what) {
        return Sights.saw22(who, what);
    }

    boolean throughGlass(BoryaEntity who, Entity what) {
        return Sights.saw22(who, what) && !who.hasLineOfSight(what);
    }

    boolean visibleFrom(BoryaEntity who, BlockPos where, Entity what) {
        return Sights.sawFromThere(who, where, what);
    }

    Spots.Columns columns(BoryaEntity who) {
        return Spots.of(who.level());
    }

    List<Sights.Thing> things(BoryaEntity who) {
        return Sights.around(who.level(), who, 12, 4);
    }

    void walkTo(BoryaEntity who, BlockPos spot) {
        who.sendTo(spot);
    }

    ResourceLocation order(BoryaEntity who) { return who.ordered2(); }
    boolean seesPlayer(BoryaEntity who) { return visible(who, focus.player); }
    double distance(BoryaEntity who, BlockPos pos) { return ErrandWorld.distanceHome(who, pos); }
    boolean mayVisit(BoryaEntity who, BlockPos spot) { return who.mine().mayThereTo(who, spot); }
    double distanceFromBed(BoryaEntity who, BlockPos spot) { return ErrandWorld.distanceSquared(spot, who.waitNightsBy()); }
    String label(BlockPos pos) { return pos.toShortString(); }

    Vec3 animalPosition() { return ErrandWorld.position(sight.animal()); }
    double animalShift() { return animalPosition().distanceTo(beastWas); }
    double rangeSquared(Sights.Thing thing, Vec3 anchor) { return thing.where().distToCenterSqr(anchor); }
    double animalDistanceSquared(BoryaEntity who, Sights.Thing thing) { return who.distanceToSqr(thing.animal()); }
    BlockPos approach(BoryaEntity who, Sights.Thing thing, boolean moving) {
        BlockPos at = moving ? ErrandWorld.block(thing.animal()) : thing.where();
        return whereGettingUp(who, at, thing.animal());
    }

    void findBeast(BoryaEntity who) { focus.lookOnPrep = nearestBeast(who); }
    boolean seesAnimal(BoryaEntity who) { return visible(who, sight.animal()); }
    void selectSky(ResourceLocation what) { focus.sky = what; }
    ResourceLocation visibleSky(BoryaEntity who) { return sawSky(who); }

    void skyDirection(BoryaEntity who, boolean MOON) {
        Vec3 thereTo = MOON ? towardMoon(who.level()) : towardSun(who.level());
        who.eyes().look2(who.getEyePosition().add(thereTo.scale(TO_SKY)), false);
    }

    void thoughtDirection(BoryaEntity who) {
        Vec3 toward = playerPosition().subtract(ErrandWorld.position(who)).multiply(1, 0, 1);
        Vec3 direction = thinkingDirection(toward.lengthSqr(), IdleWorld.yaw(who),
                IdleWorld.random(who)::nextDouble, IdleWorld.random(who)::nextBoolean, Vec3::new,
                angle -> toward.normalize().yRot(angle));
        who.eyes().look2(ErrandWorld.eyes(who).add(direction.scale(THOUGHT_IN_FAR)), false);
    }

    String keyPath(ResourceLocation key) { return key.getPath(); }

    Sights.Thing nearestRequested(BoryaEntity who, ResourceLocation kind, double radius) {
        return requested(who.level().getEntities(who, who.getBoundingBox().inflate(radius)), radius,
                e -> kind.equals(Lines.name(e)), who::distanceToSqr,
                e -> new Sights.Thing(e.getType().getDescription().getString(), null, e));
    }

    double gazeDistance(Vec3 destination) { return youLook.distanceTo(destination); }
    void shareGaze(BoryaEntity who, int ticks) { who.eyes().lookedAround2(youLook, ticks); }

    void faceDestination(BoryaEntity who, boolean ground) {
        lookAhead(who, ground, whereToGo.getX(), whereToGo.getY(), whereToGo.getZ(), Vec3::new,
                p -> who.eyes().look(p), p -> who.eyes().look2(p, false));
    }

    float turnError(BoryaEntity who) {
        return turnTo(who, whereToGo.getX(), whereToGo.getZ());
    }

    List<Sights.Notable> landmarks(BoryaEntity who) {
        return Sights.landmark2(who.level(), who, SIGHT_RADIUS, 3, IdleWorld.random(who));
    }
    double landmarkDistance(Sights.Notable mark, Vec3 anchor) { return mark.where().distToCenterSqr(anchor); }
    double playerDistance(Sights.Notable mark) { return mark.where().distToCenterSqr(focus.player.position()); }
    BlockPos standNear(BoryaEntity who, Sights.Notable mark) { return standsBy(who, mark.where()); }

    Vec3 wanderCenter(BoryaEntity who, boolean bed) {
        return chooseCenter(who, bed ? who.waitNightsBy() : who.sheltered2().hid2(),
                Vec3::atBottomCenterOf, () -> ErrandWorld.position(who));
    }

    BlockPos sample(BoryaEntity who, Vec3 center, double min, double max, double radius) {
        return Spots.wander(who.level(), columns(who), who, center, min, max, radius, WANDER_TRIES, WANDER_SPAN);
    }

    boolean dry(BoryaEntity who, BlockPos pos) { return Shelter.dry(Sleep.level(who), pos); }
}
