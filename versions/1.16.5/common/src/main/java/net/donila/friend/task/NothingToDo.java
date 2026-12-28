package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.Raycasts;
import net.donila.friend.shim.ServerValues;

import net.minecraft.world.event.GameEvent;

import java.util.List;
import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Ears;
import net.donila.friend.talk.Lines;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class NothingToDo extends IdleRoutine<BlockPos, Vec3d, Identifier> {
    public NothingToDo() {
        this(false);
    }

    NothingToDo(boolean home2) {
        super(home2);
    }

    Vec3d playerPosition() { return ErrandWorld.position(focus.player); }
    Vec3d point(double x, double y, double z) { return new Vec3d(x, y, z); }

    private Entity nearestBeast(BoryaEntity who) {
        return visibleAnimal(who.getEntityWorld().getOtherEntities((Entity)who, who.getBoundingBox().expand(10.0), Sights::alive),
                e -> visible(who, e), who.getEntityWorld().random::nextInt);
    }

    boolean fromHere(BoryaEntity who, Sights.Thing thing2) {
        double far = thing2.point().distanceTo(new Vec3d(who.getX(), who.getEyeY(), who.getZ()));
        return inView(far, thing2.animal(), e -> visible(who, e), e -> throughGlass(who, e));
    }

    private BlockPos whereGettingUp(BoryaEntity who, BlockPos where, Entity beast) {
        boolean rain = who.weather().inDryByRain() && who.getEntityWorld() instanceof ServerWorld;
        return viewpoint(beast != null, cell -> visibleFrom(who, cell, beast),
                cell -> !rain || Shelter.dry((ServerWorld)who.getEntityWorld(), cell),
                (min, max, up, down, accepts) -> Spots.near(who.getEntityWorld(), columns(who), where,
                        min, max, up, down, who.getBlockPos(), who.getHeight(), accepts));
    }

    static String called(Entity beast) {
        return (Lines.know(beast) ? Lines.called(Lines.name(beast)) : beast.getType().getName().getString()).toLowerCase(Locale.ROOT);
    }

    static boolean wasHeard(BoryaEntity who, Ears.Sound z2) {
        return heard(z2.who2() == who, z2.where().distanceTo(ErrandWorld.eyes(who)),
                z2.thisName((RegistryEntry.Reference<GameEvent>)GameEvent.BLOCK_PLACE),
                () -> false,
                z2.thisName((RegistryEntry.Reference<GameEvent>)GameEvent.BLOCK_DESTROY), z2.thisName((RegistryEntry.Reference<GameEvent>)GameEvent.CONTAINER_OPEN),
                z2.thisName((RegistryEntry.Reference<GameEvent>)GameEvent.BLOCK_OPEN), z2.thisName((RegistryEntry.Reference<GameEvent>)GameEvent.EAT));
    }

    Vec3d whereToLook(BoryaEntity who) {
        Vec3d eye2 = new Vec3d(focus.player.getX(), focus.player.getEyeY(), focus.player.getZ());
        Vec3d thereTo = focus.player.getRotationVec(1.0f).multiply(REQUEST_WORD);
        HitResult block = focus.player.raycast(REQUEST_WORD, 1.0f, false);
        double toBlock = block.getType() == HitResult.Type.MISS ? REQUEST_WORD * REQUEST_WORD : block.getPos().squaredDistanceTo(eye2);
        EntityHitResult who2 = Raycasts.entity((Entity)focus.player, (Vec3d)eye2, (Vec3d)eye2.add(thereTo), (Box)focus.player.getBoundingBox().stretch(thereTo).expand(1.0), e -> e != who && e != focus.player && (e.isAlive() && !e.isSpectator()), (double)toBlock);
        return gazeHit(who2 == null ? null : who2.getEntity().getBoundingBox().getCenter(),
                block.getType() == HitResult.Type.MISS, block.getPos());
    }

    static Vec3d towardSun(World world3) {
        return towardLight(world3.getSkyAngleRadians(1.0f), Vec3d::new);
    }

    static Vec3d towardMoon(World world3) {
        return NothingToDo.towardSun(world3).multiply(-1.0);
    }

    private static boolean skyOpens(World world3) {
        return clearSky(world3.getDimension().hasSkyLight(), world3.getDimension().hasCeiling(), world3.isRaining());
    }

    static boolean sunSaw(BoryaEntity who) {
        World world3 = who.getEntityWorld();
        return lightVisible(skyOpens(world3), () -> true, () -> towardSun(world3),
                ray -> ray.y, ray -> Sights.skySaw(who, ray));
    }

    static boolean moonSaw(BoryaEntity who) {
        World world3 = who.getEntityWorld();
        return lightVisible(skyOpens(world3), () -> ServerValues.phase(world3) != NEW_MOON, () -> towardMoon(world3),
                ray -> ray.y, ray -> Sights.skySaw(who, ray));
    }

    static Identifier sawSky(BoryaEntity who) {
        return visibleLight(who, Lines.SUN, Lines.MOON);
    }

    private BlockPos standsBy(BoryaEntity who, BlockPos where) {
        return closestSide(Direction.Type.HORIZONTAL, sides -> Spots.ground((BlockView)who.getEntityWorld(), where.getX() + sides.getOffsetX(), where.getZ() + sides.getOffsetZ(), where.getY(), 2, 2, who.getHeight()),
                cell -> cell.getSquaredDistance(who.getBlockPos()));
    }

    boolean reached(BoryaEntity who, BlockPos spot) {
        return reachedSpot(who, spot.getX(), spot.getY(), spot.getZ());
    }

    PlayerEntity player(BoryaEntity who) {
        return who.nearbyOwner(64.0);
    }

    boolean visible(BoryaEntity who, Entity what) {
        return Sights.saw22((Entity)who, what);
    }

    boolean throughGlass(BoryaEntity who, Entity what) {
        return Sights.saw22((Entity)who, what) && !who.canSee(what);
    }

    boolean visibleFrom(BoryaEntity who, BlockPos where, Entity what) {
        return Sights.sawFromThere((Entity)who, where, what);
    }

    Spots.Columns columns(BoryaEntity who) {
        return Spots.of(who.getEntityWorld());
    }

    List<Sights.Thing> things(BoryaEntity who) {
        return Sights.around(who.getEntityWorld(), (Entity)who, 12, 4);
    }

    void walkTo(BoryaEntity who, BlockPos spot) {
        who.WalkTo(spot);
    }

    Identifier order(BoryaEntity who) { return who.ordered2(); }
    boolean seesPlayer(BoryaEntity who) { return visible(who, focus.player); }
    double distance(BoryaEntity who, BlockPos pos) { return ErrandWorld.distanceHome(who, pos); }
    boolean mayVisit(BoryaEntity who, BlockPos spot) { return who.mine().mayThereTo(who, spot); }
    double distanceFromBed(BoryaEntity who, BlockPos spot) { return ErrandWorld.distanceSquared(spot, who.waitNightsBy()); }
    String label(BlockPos pos) { return PositionText.format(pos); }

    Vec3d animalPosition() { return ErrandWorld.position(sight.animal()); }
    double animalShift() { return animalPosition().distanceTo(beastWas); }
    double rangeSquared(Sights.Thing thing, Vec3d anchor) { return thing.where().getSquaredDistance(anchor.x, anchor.y, anchor.z, false); }
    double animalDistanceSquared(BoryaEntity who, Sights.Thing thing) { return who.squaredDistanceTo(thing.animal()); }
    BlockPos approach(BoryaEntity who, Sights.Thing thing, boolean moving) {
        BlockPos at = moving ? ErrandWorld.block(thing.animal()) : thing.where();
        return whereGettingUp(who, at, thing.animal());
    }

    void findBeast(BoryaEntity who) { focus.lookOnPrep = nearestBeast(who); }
    boolean seesAnimal(BoryaEntity who) { return visible(who, sight.animal()); }
    void selectSky(Identifier what) { focus.sky = what; }
    Identifier visibleSky(BoryaEntity who) { return sawSky(who); }

    void skyDirection(BoryaEntity who, boolean MOON) {
        Vec3d thereTo = MOON ? NothingToDo.towardMoon(who.getEntityWorld()) : NothingToDo.towardSun(who.getEntityWorld());
        who.eyes().look2(new Vec3d(who.getX(), who.getEyeY(), who.getZ()).add(thereTo.multiply(TO_SKY)), false);
    }

    void thoughtDirection(BoryaEntity who) {
        Vec3d toward = playerPosition().subtract(ErrandWorld.position(who)).multiply(1, 0, 1);
        Vec3d direction = thinkingDirection(toward.lengthSquared(), IdleWorld.yaw(who),
                IdleWorld.random(who)::nextDouble, IdleWorld.random(who)::nextBoolean, Vec3d::new,
                angle -> toward.normalize().rotateY(angle));
        who.eyes().look2(ErrandWorld.eyes(who).add(direction.multiply(THOUGHT_IN_FAR)), false);
    }

    String keyPath(Identifier key) { return key.getPath(); }

    Sights.Thing nearestRequested(BoryaEntity who, Identifier kind, double radius) {
        return requested(who.getEntityWorld().getOtherEntities(who, who.getBoundingBox().expand(radius)), radius,
                e -> kind.equals(Lines.name(e)), who::squaredDistanceTo,
                e -> new Sights.Thing(e.getType().getName().getString(), null, e));
    }

    double gazeDistance(Vec3d destination) { return youLook.distanceTo(destination); }
    void shareGaze(BoryaEntity who, int ticks) { who.eyes().lookedAround2(youLook, ticks); }

    void faceDestination(BoryaEntity who, boolean ground) {
        lookAhead(who, ground, whereToGo.getX(), whereToGo.getY(), whereToGo.getZ(), Vec3d::new,
                p -> who.eyes().look(p), p -> who.eyes().look2(p, false));
    }

    float turnError(BoryaEntity who) {
        return turnTo(who, whereToGo.getX(), whereToGo.getZ());
    }

    List<Sights.Notable> landmarks(BoryaEntity who) {
        return Sights.landmark2(who.getEntityWorld(), who, SIGHT_RADIUS, 3, IdleWorld.random(who));
    }
    double landmarkDistance(Sights.Notable mark, Vec3d anchor) { return mark.where().getSquaredDistance(anchor.x, anchor.y, anchor.z, false); }
    double playerDistance(Sights.Notable mark) { return mark.where().getSquaredDistance(focus.player.getBlockPos()); }
    BlockPos standNear(BoryaEntity who, Sights.Notable mark) { return standsBy(who, mark.where()); }

    Vec3d wanderCenter(BoryaEntity who, boolean bed) {
        return chooseCenter(who, bed ? who.waitNightsBy() : who.sheltered2().hid2(),
                Vec3d::ofBottomCenter, () -> ErrandWorld.position(who));
    }

    BlockPos sample(BoryaEntity who, Vec3d center, double min, double max, double radius) {
        return Spots.wander(who.getEntityWorld(), columns(who), who, center, min, max, radius, WANDER_TRIES, WANDER_SPAN);
    }

    boolean dry(BoryaEntity who, BlockPos pos) { return Shelter.dry(Sleep.level(who), pos); }
}
