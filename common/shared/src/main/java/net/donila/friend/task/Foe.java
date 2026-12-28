package net.donila.friend.task;

import net.donila.friend.platform.GameCompat;
import java.util.List;
import java.util.Set;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.perception.Ears;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

public final class Foe extends HomeDefence<Mob, BlockPos, Vec3, Player, ServerLevel, ResourceLocation, Direction> {
    @Override Iterable<Direction> horizontal() { return Plane.HORIZONTAL; }
    @Override Direction[] directions() { return Direction.values(); }
    @Override Direction opposite(Direction d) { return d.getOpposite(); }
    @Override BlockPos neighbor(BlockPos p, Direction side, int dy) { return p.relative(side).above(dy); }
    @Override BlockPos openingCell(ServerLevel world, BlockPos p) {
        BlockState state = world.getBlockState(p);
        if (state.getBlock() instanceof DoorBlock) {
            return state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? p.immutable() : p.above();
        }
        return GameCompat.transparent(state.getBlock()) || state.getBlock() instanceof IronBarsBlock ? p.immutable() : null;
    }
    @Override Vec3 eyes(BoryaEntity who) { return who.getEyePosition(); }
    @Override Vec3 center(BlockPos p) { return Vec3.atCenterOf(p); }
    @Override boolean canSeeCell(BoryaEntity who, BlockPos p) { return Sights.sawInCell(who, p); }
    @Override List<Sights.Notable> landmarks(BoryaEntity who, ServerLevel world) { return Sights.landmark2(world, who, 6, 2, who.getRandom()); }
    @Override BlockPos landmarkCell(Sights.Notable point) { return point.where(); }
    @Override Direction doorFacing(ServerLevel world, BlockPos p) {
        BlockState state = world.getBlockState(p);
        return state.getBlock() instanceof DoorBlock ? (Direction)state.getValue(DoorBlock.FACING) : null;
    }
    @Override boolean lowerDoor(ServerLevel world, BlockPos door, Direction side) {
        BlockState state = world.getBlockState(door);
        return Terrain.openableDoor(state) && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
            && ((Direction)state.getValue(DoorBlock.FACING)).getAxis() == side.getAxis();
    }
    @Override boolean clearApproach(BoryaEntity who, BlockPos p, Search search) { return notPast(who, p, search.angry2); }
    @Override BlockPos[] pair(BlockPos door, BlockPos inside) { return new BlockPos[]{door.immutable(), inside}; }
    @Override Vec3 ownerView(Player you) { return you.getViewVector(1.0F); }
    @Override BlockPos shoulderCell(BoryaEntity who, Player you, int x, int z) {
        return Spots.ground(who.level(), x, z, you.getBlockY(), 3, 3, who.getBbHeight());
    }
    @Override BlockPos nearOwnerCell(BoryaEntity who, Player you) {
        return Spots.near(who.level(), Spots.of(who.level()), you.blockPosition(), 2, 4, 4, 3, who.blockPosition(), who.getBbHeight());
    }
    @Override BlockPos vertical(BlockPos p, int dy) { return p.above(dy); }
    @Override boolean water(BoryaEntity who, BlockPos p) { return Terrain.wet(who.level().getBlockState(p)); }

    @Override Mob integrationThreat(BoryaEntity who) { return IntegrationWorld.retreatFrom(who); }
    @Override boolean blocked(BoryaEntity who, Mob m) { return AngryInMine.behindWall(who, m); }
    @Override boolean wouldFight(BoryaEntity who, Mob m) { return Fight.willTake(who, m); }
    @Override boolean confident(BoryaEntity who, Mob m) { return notBacksAway(who, m); }
    @Override List<? extends Mob> summoners(BoryaEntity who) {
        return who.level().getEntitiesOfClass(Evoker.class, who.getBoundingBox().inflate(22.0), m -> m.isAlive() && m.getTarget() != null);
    }
    @Override double toOwner(Mob m, Player you) { return m.distanceTo(you); }
    @Override Vec3 positionOf(BoryaEntity who) { return who.position(); }
    @Override Vec3 bottom(BlockPos p) { return Vec3.atBottomCenterOf(p); }
    @Override Vec3 shifted(Player you, double x, double z) { return you.position().add(x, 0.0, z); }
    @Override BlockPos cell(Vec3 p) { return block(p); }

    static Vec3 noticedOnPrepRun(BoryaEntity who, Object whose) {
        return runningNotice(who, who.enemy(), m -> m.getType().getDescription().getString(), m ->
                announceRunner(who, whose, () -> Buildings.noticed(who, m, whose),
                    () -> Underground.inDark(who, m), () -> Underground.inDarkWillSay(who, m, whose),
                    () -> threatMarks(who, Enemies.aboutIt(m), Confidence.RULES.toneToBrawl(who, m)),
                    () -> who.underGround().willSayAboutIt(m)));
    }

    static boolean mayInBrawl(BoryaEntity who, Mob m) {
        return mayFightAfterLook(who, canRespond(who, m.distanceTo(who)), () -> who.enemy().noticed2(m));
    }

    @Override boolean mineRun(BoryaEntity who, ServerLevel w, Mob m) { return AngryInMine.onPrepRun(who, w, m); }
    @Override void mineFailed(BoryaEntity who, BlockPos p) { AngryInMine.notRanTo(who, p); }
    @Override void inspect(BoryaEntity who, Vec3 where, int ticks) { who.eyes().lookedAround2(where, ticks); }
    @Override BlockPos block(Vec3 where) { return BlockPos.containing(where); }
    @Override boolean doorAt(ServerLevel w, BlockPos p) { return w.getBlockState(p).getBlock() instanceof DoorBlock; }
    @Override boolean isOpen(ServerLevel w, BlockPos p) { return (Boolean)w.getBlockState(p).getValue(DoorBlock.OPEN); }
    @Override int randomInt(BoryaEntity who, int bound) { return who.getRandom().nextInt(bound); }
    @Override float randomFloat(BoryaEntity who) { return who.getRandom().nextFloat(); }
    @Override void watchOpening(BoryaEntity who, Vec3 where) { Gaze.eye3(who, where); }
    @Override Mob inside(BoryaEntity who, Set<BlockPos> rooms) { return who.enemy().inHome(who, rooms); }
    @Override void account(Foe.Search p, Mob m) { p.accountFor(m); }
    @Override BlockPos[] pending() { return SEARCH; }
    @Override Breach.Result breach(ServerLevel w, BlockPos pos, Foe.Search search, BlockPos[] room) {
        return Breach.found(w, pos, this.home, search.where, search.falls, search.excludedDoors(room));
    }
    @Override Mob attackerNow(BoryaEntity who) {
        return who.getLastHurtByMob() instanceof Mob ? (Mob)who.getLastHurtByMob() : null;
    }
    @Override boolean safeToPass(BoryaEntity who, BlockPos where, Mob aim) { return notPast(who, where, List.of(aim)); }
    @Override void closeDoor(BoryaEntity who) { who.closesDoor2(this.door, this.byDoor); }
    @Override double doorDistance(BoryaEntity who, BlockPos door) { return toDoor(who, door); }
    @Override Foe.Search beginSearch(BoryaEntity who, Set<BlockPos> past) { return new Foe.Search(who, past); }
    @Override boolean ownerAtDoor(ServerLevel w, BlockPos door) { return youBy(w, door); }
    @Override boolean mobCloser(BoryaEntity who, Foe.Search p, Breach.Result candidate) {
        Vec3 middle = Vec3.atCenterOf(candidate.door());
        double me = who.position().distanceTo(middle);
        return p.arrivesFirst(me, m -> m.position().distanceTo(middle));
    }
    @Override BlockPos entrance(Breach.Result result) { return result.door(); }
    @Override double insideDistance(BoryaEntity who, Breach.Result result) { return who.distanceToSqr(Vec3.atBottomCenterOf(result.fromInside())); }
    @Override BlockPos[] entrancePair(Breach.Result result) { return new BlockPos[]{result.door(), result.fromInside()}; }
    @Override void notifyHidden(BoryaEntity who, Player you) {
        you.displayClientMessage(Component.translatable(hiddenMessage(who), new Object[]{who.getBlockX(), who.getBlockY(), who.getBlockZ()}), false);
    }
    @Override boolean prone(BoryaEntity who) { return who.hasPose(Pose.SLEEPING); }
    @Override void lay(BoryaEntity who) { who.setPose(Pose.SLEEPING); }
    @Override void stopHorizontal(BoryaEntity who) { who.setDeltaMovement(0.0, who.getDeltaMovement().y, 0.0); }
    @Override void glanceAround(BoryaEntity who, float tilt, float turn) {
        Vec3 whereTo = who.getEyePosition().add(Vec3.directionFromRotation(tilt, who.yBodyRot + turn).scale(8.0));
        who.eyes().look2(whereTo, false);
    }
    @Override boolean entryOpen(BoryaEntity who, ServerLevel w) {
        return openingClear(who.burrowEntrance(), who.burrowOpens(), where -> w.getBlockState(where).isAir());
    }
    @Override BlockPos nearExitPoint(BoryaEntity who, Player you) {
        return Spots.near(who.level(), Spots.of(who.level()), you.blockPosition(), 1, 4, 4, 3, you.blockPosition(), who.getBbHeight());
    }
    @Override ResourceLocation homeWarning() { return Lines.FIGHT_IN_HOME; }

    @Override void lookAt(BoryaEntity who, Mob m) { who.eyes().look2(m); }
    @Override void heardAt(BoryaEntity who, Mob m) { who.eyes().look2(memory(who).eye(m), false); }
    @Override void glanceAt(BoryaEntity who, Mob m) { who.eyes().look(memory(who).eye(m)); }
    @Override void startle(BoryaEntity who, Mob m) { who.eyes().flinch(memory(who).eye(m), 2); }
    @Override void releaseLook(BoryaEntity who, Mob m) { Gaze.release2(who, m); }
    @Override boolean facing(BoryaEntity who, Mob m) { return turns(who, m); }
    @Override boolean announceBuilding(BoryaEntity who, Mob m) { return Buildings.noticed(who, m, this); }
    @Override boolean dark(BoryaEntity who, Mob m) { return Underground.inDark(who, m); }
    @Override boolean announceDark(BoryaEntity who, Mob m) { return Underground.inDarkWillSay(who, m, this); }
    @Override void rememberSpeech(BoryaEntity who, Mob m) { who.underGround().willSayAboutIt(m); }
    @Override Set<String> marks(BoryaEntity who, Mob m) { return threatMarks(who, Enemies.aboutIt(m), Confidence.RULES.toneToBrawl(who, m)); }
    @Override boolean stepBack(BoryaEntity who, Mob m) { return Fear.stepBack(who, m); }
    @Override boolean grounded(BoryaEntity who) { return who.onGround(); }
    @Override BlockPos escapePoint(BoryaEntity who, Mob m, double range, int shift) { return awayOffFrom(who, m, range, shift); }
    @Override double distanceToCell(BoryaEntity who, BlockPos p) { return who.position().distanceTo(Vec3.atBottomCenterOf(p)); }
    @Override Ears.Sound explosion(BoryaEntity who, long now) { return who.ears().found(now, z -> z.thisName(GameEvent.EXPLODE)); }
    @Override boolean familiar(BoryaEntity who, Ears.Sound s) { return s.who2() instanceof Creeper && who.enemy().remembers(s.who2().getUUID()); }
    @Override void startledBy(BoryaEntity who, Ears.Sound s) { Boom.flinchBorya(who, s); }
    @Override boolean beatsFuse(BoryaEntity who, Mob m) { return m instanceof Creeper && Fight.willManage(who, (Creeper)m); }
    @Override void face(BoryaEntity who, Mob m) { Fear.body(who, m); }
    @Override int attackedAt(BoryaEntity who) { return who.getLastHurtByMobTimestamp(); }
    @Override boolean hurtByEvoker(BoryaEntity who) { return who.getLastHurtByMob() instanceof Evoker; }
    @Override boolean evoker(Mob m) { return m instanceof Evoker; }
    @Override boolean hasTarget(Mob m) { return m.getTarget() != null; }

    @Override BlockPos ownerCell(Player you) { return you.blockPosition(); }
    @Override double squared(BlockPos from, BlockPos to) { return from.distSqr(to); }
    @Override Mob onOwner(BoryaEntity who, Player you) { return who.enemy().onPrepYouDat(you); }
    @Override boolean ownerThreatened(BoryaEntity who, Player you) { return who.enemy().angryBy(you); }
    @Override boolean canSeeOwner(BoryaEntity who, Player you) { return ErrandWorld.visible(who, you); }
    @Override boolean faceToward(BoryaEntity who, Mob m, BlockPos p) { return Fear.faceSkinToward(who, m, p); }
    @Override double ownerDistance(BoryaEntity who, Player you) { return you.distanceTo(who); }
    @Override Vec3 ownerLocation(Player you) { return you.position(); }
    @Override Vec3 offset(double x, double z) { return new Vec3(x, 0.0, z); }
    @Override boolean targetable(Player you) { return you.canBeSeenAsEnemy(); }
    @Override boolean targets(Mob m, BoryaEntity who) { return m.getTarget() == who; }
    @Override void setTarget(Mob m, Player you) { m.setTarget(you); }
    @Override boolean projectileHit(BoryaEntity who) {
        DamageSource than = who.getLastDamageSource();
        return than != null && who.hurtTime > 0 && than.is(DamageTypeTags.IS_PROJECTILE);
    }
    @Override Mob shooter(BoryaEntity who) {
        Entity source = who.getLastDamageSource().getEntity();
        return source instanceof Mob ? (Mob) source : null;
    }
    @Override Set<BlockPos> homeBlocks(BoryaEntity who, ServerLevel w) { return Burrow.placeHome(who, w, Double.MAX_VALUE); }
    @Override void checkHome(BoryaEntity who) {
        Player you = player(who, 64.0);
        if (you instanceof ServerPlayer) who.home().check(who, (ServerPlayer)you);
    }
    @Override boolean ownerAsleep(BoryaEntity who, ServerLevel w) { return Sleep.youLayDown(w, who); }
    @Override void lost(BoryaEntity who, Player far) {
        far.displayClientMessage(Component.translatable("mcfriend.escort.lost", new Object[]{who.getBlockX(), who.getBlockY(), who.getBlockZ()}), false);
    }
    @Override Player distantOwner(BoryaEntity who) { return who.nearbyOwner(512.0); }
    @Override boolean ownerAlive(Player you) { return you.isAlive(); }
    @Override boolean ownerSprints(Player you) { return you.isSprinting(); }
    @Override boolean inWater(BoryaEntity who) { return who.isInWater(); }

    @Override boolean blockedMine(BoryaEntity who, ServerLevel w, Mob m) { return AngryInMine.filledIn(who, w, m); }
    @Override ResourceLocation arrowWarning() { return Lines.FIGHT_ARROW; }
    @Override boolean warn(BoryaEntity who, ResourceLocation line, Mob m) { return Remark.say2(who, line, this, Enemies.aboutIt(m)); }
    @Override Set<BlockPos> homeArea(BoryaEntity who, ServerLevel w) { return homeNearby(who, w); }
    @Override boolean occupied(BoryaEntity who, Set<BlockPos> area) { return who.enemy().inHome(who, area) != null; }
    @Override BlockPos here(BoryaEntity who) { return who.blockPosition(); }
    @Override boolean specialWarning(BoryaEntity who, Mob m) { return m.getType() == EntityType.WARDEN && Buildings.noticed(who, m, this); }
    @Override BlockPos middle(Set<BlockPos> area) { return Burrow.middleHome(area); }
    @Override BlockPos mineExit(BoryaEntity who, ServerLevel w, Mob m) { return AngryInMine.whereToRun(who, w, m); }
    @Override boolean homeSafer(BoryaEntity who, ServerLevel w, Mob m, BlockPos p) { return AngryInMine.homeOffFromEntrance(who, w, m, p); }
    @Override String location(BlockPos p) { return p.toShortString(); }
    @Override Burrow findBurrow(BoryaEntity who, ServerLevel w) { return Burrow.foundWithoutHome(who, w); }
    @Override boolean underground(BoryaEntity who, ServerLevel w) { return Where.underGround(w, who.blockPosition()); }
    @Override double distance(BoryaEntity who, Mob m) { return m.distanceTo(who); }
    @Override void push(BoryaEntity who, Mob m) { Bunker.pushOff(who, m); }
    @Override boolean dig(BoryaEntity who, ServerLevel w) { return burrow.tick(who, w); }
    @Override Player owner(BoryaEntity who, double range) { return player(who, range); }
    @Override Set<String> about(Mob m) { return Enemies.aboutIt(m); }
    @Override String kind(Mob m) { return m.getType().getDescription().getString(); }
    @Override Bunker bunker(BoryaEntity who, ServerLevel w, Mob m) { return Bunker.around(who, w, m); }
    @Override void rememberBox(BoryaEntity who, ServerLevel w) {
        who.burrowOpens(rememberBreaks(who.burrowOpens(), box.whatBreaks(who, w)));
    }
    @Override boolean buildBox(BoryaEntity who, ServerLevel w) { return box.building3(who, w); }
    @Override boolean visible(BoryaEntity who, Mob m) { return who.hasLineOfSight(m); }
    @Override void watch(BoryaEntity who, Mob m) { Gaze.eye3(who, m); }
    @Override void watchOwner(BoryaEntity who, Player you) { Gaze.eye3(who, you); }
    @Override Pillar pillar(BoryaEntity who, ServerLevel w, Mob m) { return defensivePillar(m instanceof Zombie, () -> Pillar.under(who, w, m)); }
    @Override boolean buildPillar(BoryaEntity who, ServerLevel w) { return pillar2.building3(who, w); }
    @Override boolean dismantle(BoryaEntity who, ServerLevel w) { return pillar2.takesApart(who, w); }
    @Override Mob reaching(BoryaEntity who) { return Wood.tookOut2(who); }
    @Override boolean escapeMine(BoryaEntity who, ServerLevel w, boolean quiet) { return AngryInMine.fromBoxUp(who, w, quiet); }
    @Override boolean openExit(BoryaEntity who, ServerLevel w) { return Burrow.opens2(who, w, this); }
    @Override boolean fighting(Player you) { return youBrawl(you); }
    @Override List<Mob> nearExit(BoryaEntity who, Player you) { return who.enemy().byBurrow(who, you); }
    @Override BlockPos cover(BoryaEntity who, Mob m) { return sheltered2(who, m); }
    @Override boolean night(ServerLevel w) { return w.isNight(); }
    @Override boolean emptyWorld(ServerLevel w) { return nobodyWiggle(w); }
    @Override void afterFight(BoryaEntity who, Player you) { who.afterBrawl(you); }

    private static final BlockPos[] SEARCH = new BlockPos[0];

    @Override ServerLevel server(BoryaEntity who) {
        return who.level() instanceof ServerLevel ? (ServerLevel) who.level() : null;
    }
    @Override long time(BoryaEntity who) { return who.level().getGameTime(); }

    @Override EnemyMemory<Mob, Vec3> memory(BoryaEntity who) { return who.enemy(); }
    @Override boolean immediate(BoryaEntity who, Mob mob) { return canRespond(who, mob.distanceTo(who)); }
    @Override ResourceLocation woundedLine() { return Lines.FIGHT_WOUNDED; }

    @Override void releaseDoor(BoryaEntity who) { who.notCloses(this.door); }
    @Override BlockPos[] doorPair() { return new BlockPos[]{this.door, this.byDoor}; }
    @Override void stand(BoryaEntity who) { who.setPose(Pose.STANDING); }
    @Override boolean send(BoryaEntity who, BlockPos goal) { return who.sendTo(goal); }
    @Override void clearBurrow(BoryaEntity who, ServerLevel world) {
        removeBurrow(who.burrowOpens(), who::ownsBurrowBlock,
            pos -> world.destroyBlock(pos, true, who), who::underBack);
    }

    public static Player hidBehind(BoryaEntity who) {
        return hidingBehind(who.tasks().current(), task -> task.behindWhom);
    }

    private static boolean notBacksAway(BoryaEntity who, Mob m) {
        return faceEnemy(Threat.onPrepWhomGen(m) != null, () -> Enemies.notHostileNow(m),
            () -> Confidence.RULES.toneToBrawl(who, m));
    }

    static boolean turns(BoryaEntity who, Mob m) {
        Vec3 eye2 = m.getEyePosition();
        return canLookAt(who, eye2.x, eye2.y, eye2.z, who.getYHeadRot(), who.getXRot());
    }

    @Override boolean lastAttackByMob(BoryaEntity who) { return who.getLastHurtByMob() instanceof Mob; }
    @Override int lastAttack(BoryaEntity who) { return who.getLastHurtByMobTimestamp(); }

    @Override
    double squaredBetween(Vec3 a, Vec3 b) { return a.distanceToSqr(b); }

    private static boolean youBy(ServerLevel world3, BlockPos door) {
        return HomeDefence.<Player>doorOccupied(world3.players(), p -> !p.isSpectator() && p.isAlive(),
            p -> p.getX(), p -> p.getY(), p -> p.getZ(), door.getX(), door.getY(), door.getZ());
    }

    private static double toDoor(BoryaEntity who, BlockPos door) {
        return who.position().subtract(Vec3.atBottomCenterOf(door)).horizontalDistance();
    }

    @Override
    boolean hole(BoryaEntity who, ServerLevel world3) {
        return openingClear(java.util.Collections.emptyList(), who.burrowOpens(), where -> world3.getBlockState(where).isAir());
    }

    @Override boolean peaceful(ServerLevel level) { return level.getDifficulty() == Difficulty.PEACEFUL; }

    private static Set<BlockPos> homeNearby(BoryaEntity who, ServerLevel world3) {
        return searchHome(who,
                home -> world3.isLoaded(BlockPos.containing(home.x(), home.lower(), home.z())),
                range -> Burrow.placeHome(who, world3, range));
    }

    static BlockPos awayOffFrom(BoryaEntity who, Mob offFrom, double far, int shift) {
        double corner2 = escapeAngle(who.getX() - offFrom.getX(), who.getZ() - offFrom.getZ(),
            () -> who.getRandom().nextDouble());
        return EscapeRoute.escapePoint(who.getX(), who.getZ(), corner2, far, shift,
            (x, z) -> Spots.ground(who.level(), x, z, who.getBlockY(), 8, 8, who.getBbHeight()),
            cell -> Vec3.atBottomCenterOf(cell).distanceTo(offFrom.position()));
    }

    private static BlockPos sheltered2(BoryaEntity who, Mob arrow2) {
        Vec3 eye2 = arrow2.getEyePosition();

        return nearestCover(
            (dx, dz) -> Spots.ground(who.level(), who.getBlockX() + dx, who.getBlockZ() + dz, who.getBlockY(), 3, 3, who.getBbHeight()),
            cell -> {
                Vec3 lower = Vec3.atBottomCenterOf(cell);
                return protects(lower.distanceTo(ErrandWorld.position(arrow2)), who.getEyeHeight(), ErrandWorld.height(who),
                    dy -> closes2(who, eye2, lower.add(0, dy, 0), arrow2));
            });
    }

    private static boolean closes2(BoryaEntity who, Vec3 offFrom, Vec3 to, Mob arrow2) {
        return who.level().clip(new ClipContext(offFrom, to, Block.COLLIDER, Fluid.NONE, arrow2)).getType()
            != net.minecraft.world.phys.HitResult.Type.MISS;
    }

    static boolean openSky(BoryaEntity who) { return who.level().canSeeSky(BlockPos.containing(who.getEyePosition())); }

    static boolean youBrawl(Player you) {
        return recentlyFighting(you.getLastHurtMob() instanceof Enemy, you.tickCount - you.getLastHurtMobTimestamp());
    }

    private static boolean nobodyWiggle(ServerLevel world3) {
        return world3.getServer().getPlayerList().getPlayerCount() == 0;
    }

    // Игрок «в шахте, не достать» — но не тот, кого Боря сам выводит из-под земли: тот идёт следом по его лестнице
    static Player player(BoryaEntity who, double far) {
        return reachableOwner(who, far, who::nearbyOwner);
    }

    static final class Search extends DefenceSearch<Mob, BlockPos> {
        Search(BoryaEntity who, Set<BlockPos> excluded) {
            super(excluded);
            observe(who.enemy().angry2(), m -> m.isAlive() && who.enemy().know(m));
        }

        BlockPos position(Mob mob) { return ErrandWorld.block(mob); }
        int safeFall(Mob mob) { return mob.getMaxFallDistance(); }
    }

    @Override double verticalCoordinate(Vec3 at) { return at.y; }

    @Override List<Mob> otherThreats(BoryaEntity who, Mob offFrom, double radius) {
        return who.level().getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(radius), otherEnemies(offFrom, Mob::isAlive, Enemies::angry));
    }

    @Override BlockPos groundBehind(BoryaEntity who, Player you, int x, int z) {
        return Spots.ground(who.level(), x, z, you.getBlockY(), 1, 1, who.getBbHeight());
    }
}
