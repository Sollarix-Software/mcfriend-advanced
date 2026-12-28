/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.Vecs;
import net.minecraft.world.event.GameEvent;
import net.minecraft.text.TranslatableText;

import java.util.List;
import java.util.Set;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.perception.Ears;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Boom;
import net.donila.friend.task.Breach;
import net.donila.friend.task.Bunker;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Pillar;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Threat;
import net.donila.friend.task.Wood;
import net.donila.friend.task.AngryInMine;
import net.donila.friend.task.Underground;
import net.donila.friend.task.Buildings;
import net.donila.friend.task.Confidence;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.Difficulty;
import net.minecraft.world.RaycastContext;

public final class Foe extends HomeDefence<MobEntity, BlockPos, Vec3d, PlayerEntity, ServerWorld, Identifier, Direction> {
    @Override Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
    @Override Direction[] directions() { return Direction.values(); }
    @Override Direction opposite(Direction d) { return d.getOpposite(); }
    @Override BlockPos neighbor(BlockPos p, Direction side, int dy) { return p.offset(side).up(dy); }
    @Override BlockPos openingCell(ServerWorld world, BlockPos p) {
        BlockState state = world.getBlockState(p);
        if (state.getBlock() instanceof DoorBlock) {
            return state.get((Property)DoorBlock.HALF) == DoubleBlockHalf.UPPER ? p.toImmutable() : p.up();
        }
        return state.getBlock() instanceof TransparentBlock || state.getBlock() instanceof PaneBlock ? p.toImmutable() : null;
    }
    @Override Vec3d eyes(BoryaEntity who) { return new Vec3d(who.getX(), who.getEyeY(), who.getZ()); }
    @Override Vec3d center(BlockPos p) { return Vec3d.ofCenter(p); }
    @Override boolean canSeeCell(BoryaEntity who, BlockPos p) { return Sights.sawInCell(who, p); }
    @Override List<Sights.Notable> landmarks(BoryaEntity who, ServerWorld world) { return Sights.landmark2(world, who, 6, 2, who.getEntityWorld().random); }
    @Override BlockPos landmarkCell(Sights.Notable point) { return point.where(); }
    @Override Direction doorFacing(ServerWorld world, BlockPos p) {
        BlockState state = world.getBlockState(p);
        return state.getBlock() instanceof DoorBlock ? (Direction)state.get((Property)DoorBlock.FACING) : null;
    }
    @Override boolean lowerDoor(ServerWorld world, BlockPos door, Direction side) {
        BlockState state = world.getBlockState(door);
        return Terrain.openableDoor(state) && state.get((Property)DoorBlock.HALF) == DoubleBlockHalf.LOWER
            && ((Direction)state.get((Property)DoorBlock.FACING)).getAxis() == side.getAxis();
    }
    @Override boolean clearApproach(BoryaEntity who, BlockPos p, Search search) { return notPast(who, p, search.angry2); }
    @Override BlockPos[] pair(BlockPos door, BlockPos inside) { return new BlockPos[]{door.toImmutable(), inside}; }
    @Override Vec3d ownerView(PlayerEntity you) { return you.getRotationVec(1.0F); }
    @Override BlockPos shoulderCell(BoryaEntity who, PlayerEntity you, int x, int z) {
        return Spots.ground(who.getEntityWorld(), x, z, you.getBlockPos().getY(), 3, 3, who.getHeight());
    }
    @Override BlockPos nearOwnerCell(BoryaEntity who, PlayerEntity you) {
        return Spots.near(who.getEntityWorld(), Spots.of(who.getEntityWorld()), you.getBlockPos(), 2, 4, 4, 3, who.getBlockPos(), who.getHeight());
    }
    @Override BlockPos vertical(BlockPos p, int dy) { return p.up(dy); }
    @Override boolean water(BoryaEntity who, BlockPos p) { return Terrain.wet(who.getEntityWorld().getBlockState(p)); }

    @Override MobEntity integrationThreat(BoryaEntity who) { return IntegrationWorld.retreatFrom(who); }
    @Override boolean blocked(BoryaEntity who, MobEntity m) { return AngryInMine.behindWall(who, m); }
    @Override boolean wouldFight(BoryaEntity who, MobEntity m) { return Fight.willTake(who, m); }
    @Override boolean confident(BoryaEntity who, MobEntity m) { return notBacksAway(who, m); }
    @Override List<? extends MobEntity> summoners(BoryaEntity who) {
        return who.getEntityWorld().getEntitiesByClass(EvokerEntity.class, who.getBoundingBox().expand(22.0), m -> m.isAlive() && m.getTarget() != null);
    }
    @Override double toOwner(MobEntity m, PlayerEntity you) { return m.distanceTo(you); }
    @Override Vec3d positionOf(BoryaEntity who) { return who.getPos(); }
    @Override Vec3d bottom(BlockPos p) { return Vec3d.ofBottomCenter(p); }
    @Override Vec3d shifted(PlayerEntity you, double x, double z) { return you.getPos().add(x, 0.0, z); }
    @Override BlockPos cell(Vec3d p) { return block(p); }

    static Vec3d noticedOnPrepRun(BoryaEntity who, Object whose) {
        return runningNotice(who, who.enemy(), m -> m.getType().getName().getString(), m ->
                announceRunner(who, whose, () -> Buildings.noticed(who, m, whose),
                    () -> Underground.inDark(who, m), () -> Underground.inDarkWillSay(who, m, whose),
                    () -> threatMarks(who, Enemies.aboutIt(m), Confidence.RULES.toneToBrawl(who, m)),
                    () -> who.underGround().willSayAboutIt(m)));
    }

    static boolean mayInBrawl(BoryaEntity who, MobEntity m) {
        return mayFightAfterLook(who, canRespond(who, m.distanceTo(who)), () -> who.enemy().noticed2(m));
    }

    @Override boolean mineRun(BoryaEntity who, ServerWorld w, MobEntity m) { return AngryInMine.onPrepRun(who, w, m); }
    @Override void mineFailed(BoryaEntity who, BlockPos p) { AngryInMine.notRanTo(who, p); }
    @Override void inspect(BoryaEntity who, Vec3d where, int ticks) { who.eyes().lookedAround2(where, ticks); }
    @Override BlockPos block(Vec3d where) { return new BlockPos(where); }
    @Override boolean doorAt(ServerWorld w, BlockPos p) { return w.getBlockState(p).getBlock() instanceof DoorBlock; }
    @Override boolean isOpen(ServerWorld w, BlockPos p) { return (Boolean)w.getBlockState(p).get((Property)DoorBlock.OPEN); }
    @Override int randomInt(BoryaEntity who, int bound) { return who.getEntityWorld().random.nextInt(bound); }
    @Override float randomFloat(BoryaEntity who) { return who.getEntityWorld().random.nextFloat(); }
    @Override void watchOpening(BoryaEntity who, Vec3d where) { Gaze.eye3(who, where); }
    @Override MobEntity inside(BoryaEntity who, Set<BlockPos> rooms) { return who.enemy().inHome(who, rooms); }
    @Override void account(Foe.Search p, MobEntity m) { p.accountFor(m); }
    @Override BlockPos[] pending() { return SEARCH; }
    @Override Breach.Result breach(ServerWorld w, BlockPos pos, Foe.Search search, BlockPos[] room) {
        return Breach.found(w, pos, this.home, search.where, search.falls, search.excludedDoors(room));
    }
    @Override MobEntity attackerNow(BoryaEntity who) {
        return who.getAttacker() instanceof MobEntity ? (MobEntity)who.getAttacker() : null;
    }
    @Override boolean safeToPass(BoryaEntity who, BlockPos where, MobEntity aim) { return notPast(who, where, List.of(aim)); }
    @Override void closeDoor(BoryaEntity who) { who.closesDoor2(this.door, this.byDoor); }
    @Override double doorDistance(BoryaEntity who, BlockPos door) { return toDoor(who, door); }
    @Override Foe.Search beginSearch(BoryaEntity who, Set<BlockPos> past) { return new Foe.Search(who, past); }
    @Override boolean ownerAtDoor(ServerWorld w, BlockPos door) { return youBy(w, door); }
    @Override boolean mobCloser(BoryaEntity who, Foe.Search p, Breach.Result candidate) {
        Vec3d middle = Vec3d.ofCenter(candidate.door());
        double me = who.getPos().distanceTo(middle);
        return p.arrivesFirst(me, m -> m.getPos().distanceTo(middle));
    }
    @Override BlockPos entrance(Breach.Result result) { return result.door(); }
    @Override double insideDistance(BoryaEntity who, Breach.Result result) { return who.squaredDistanceTo(Vec3d.ofBottomCenter(result.fromInside())); }
    @Override BlockPos[] entrancePair(Breach.Result result) { return new BlockPos[]{result.door(), result.fromInside()}; }
    @Override void notifyHidden(BoryaEntity who, PlayerEntity you) {
        you.sendMessage(new TranslatableText(hiddenMessage(who), who.getBlockPos().getX(), who.getBlockPos().getY(), who.getBlockPos().getZ()), false);
    }
    @Override boolean prone(BoryaEntity who) { return who.getPose() == EntityPose.SLEEPING; }
    @Override void lay(BoryaEntity who) { who.setPose(EntityPose.SLEEPING); }
    @Override void stopHorizontal(BoryaEntity who) { who.setVelocity(0.0, who.getVelocity().y, 0.0); }
    @Override void glanceAround(BoryaEntity who, float tilt, float turn) {
        Vec3d whereTo = new Vec3d(who.getX(), who.getEyeY(), who.getZ()).add(Vecs.fromPolar(tilt, who.bodyYaw + turn).multiply(8.0));
        who.eyes().look2(whereTo, false);
    }
    @Override boolean entryOpen(BoryaEntity who, ServerWorld w) {
        return openingClear(who.burrowEntrance(), who.burrowOpens(), where -> w.getBlockState(where).isAir());
    }
    @Override BlockPos nearExitPoint(BoryaEntity who, PlayerEntity you) {
        return Spots.near(who.getEntityWorld(), Spots.of(who.getEntityWorld()), you.getBlockPos(), 1, 4, 4, 3, you.getBlockPos(), who.getHeight());
    }
    @Override Identifier homeWarning() { return Lines.FIGHT_IN_HOME; }

    @Override void lookAt(BoryaEntity who, MobEntity m) { who.eyes().look2(m); }
    @Override void heardAt(BoryaEntity who, MobEntity m) { who.eyes().look2(memory(who).eye(m), false); }
    @Override void glanceAt(BoryaEntity who, MobEntity m) { who.eyes().look(memory(who).eye(m)); }
    @Override void startle(BoryaEntity who, MobEntity m) { who.eyes().flinch(memory(who).eye(m), 2); }
    @Override void releaseLook(BoryaEntity who, MobEntity m) { Gaze.release2(who, m); }
    @Override boolean facing(BoryaEntity who, MobEntity m) { return turns(who, m); }
    @Override boolean announceBuilding(BoryaEntity who, MobEntity m) { return Buildings.noticed(who, m, this); }
    @Override boolean dark(BoryaEntity who, MobEntity m) { return Underground.inDark(who, m); }
    @Override boolean announceDark(BoryaEntity who, MobEntity m) { return Underground.inDarkWillSay(who, m, this); }
    @Override void rememberSpeech(BoryaEntity who, MobEntity m) { who.underGround().willSayAboutIt(m); }
    @Override Set<String> marks(BoryaEntity who, MobEntity m) { return threatMarks(who, Enemies.aboutIt(m), Confidence.RULES.toneToBrawl(who, m)); }
    @Override boolean stepBack(BoryaEntity who, MobEntity m) { return Fear.stepBack(who, m); }
    @Override boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    @Override BlockPos escapePoint(BoryaEntity who, MobEntity m, double range, int shift) { return awayOffFrom(who, m, range, shift); }
    @Override double distanceToCell(BoryaEntity who, BlockPos p) { return who.getPos().distanceTo(Vec3d.ofBottomCenter(p)); }
    @Override Ears.Sound explosion(BoryaEntity who, long now) { return who.ears().found(now, z -> z.thisName((RegistryEntry.Reference<GameEvent>)GameEvent.EXPLODE)); }
    @Override boolean familiar(BoryaEntity who, Ears.Sound s) { return s.who2() instanceof CreeperEntity && who.enemy().remembers(s.who2().getUuid()); }
    @Override void startledBy(BoryaEntity who, Ears.Sound s) { Boom.flinchBorya(who, s); }
    @Override boolean beatsFuse(BoryaEntity who, MobEntity m) { return m instanceof CreeperEntity && Fight.willManage(who, (CreeperEntity)m); }
    @Override void face(BoryaEntity who, MobEntity m) { Fear.body(who, m); }
    @Override int attackedAt(BoryaEntity who) { return who.getLastAttackedTime(); }
    @Override boolean hurtByEvoker(BoryaEntity who) { return who.getAttacker() instanceof EvokerEntity; }
    @Override boolean evoker(MobEntity m) { return m instanceof EvokerEntity; }
    @Override boolean hasTarget(MobEntity m) { return m.getTarget() != null; }

    @Override BlockPos ownerCell(PlayerEntity you) { return you.getBlockPos(); }
    @Override double squared(BlockPos from, BlockPos to) { return from.getSquaredDistance(to); }
    @Override MobEntity onOwner(BoryaEntity who, PlayerEntity you) { return who.enemy().onPrepYouDat(you); }
    @Override boolean ownerThreatened(BoryaEntity who, PlayerEntity you) { return who.enemy().angryBy(you); }
    @Override boolean canSeeOwner(BoryaEntity who, PlayerEntity you) { return ErrandWorld.visible(who, you); }
    @Override boolean faceToward(BoryaEntity who, MobEntity m, BlockPos p) { return Fear.faceSkinToward(who, m, p); }
    @Override double ownerDistance(BoryaEntity who, PlayerEntity you) { return you.distanceTo(who); }
    @Override Vec3d ownerLocation(PlayerEntity you) { return you.getPos(); }
    @Override Vec3d offset(double x, double z) { return new Vec3d(x, 0.0, z); }
    @Override boolean targetable(PlayerEntity you) { return you.isAlive(); }
    @Override boolean targets(MobEntity m, BoryaEntity who) { return m.getTarget() == who; }
    @Override void setTarget(MobEntity m, PlayerEntity you) { m.setTarget(you); }
    @Override boolean projectileHit(BoryaEntity who) {
        DamageSource than = who.getRecentDamageSource();
        return than != null && who.hurtTime > 0 && than.isProjectile();
    }
    @Override MobEntity shooter(BoryaEntity who) {
        Entity source = who.getRecentDamageSource().getAttacker();
        return source instanceof MobEntity ? (MobEntity) source : null;
    }
    @Override Set<BlockPos> homeBlocks(BoryaEntity who, ServerWorld w) { return Burrow.placeHome(who, w, Double.MAX_VALUE); }
    @Override void checkHome(BoryaEntity who) {
        PlayerEntity you = player(who, 64.0);
        if (you instanceof ServerPlayerEntity) who.home().check(who, (ServerPlayerEntity)you);
    }
    @Override boolean ownerAsleep(BoryaEntity who, ServerWorld w) { return Sleep.youLayDown(w, who); }
    @Override void lost(BoryaEntity who, PlayerEntity far) {
        far.sendMessage(new TranslatableText("mcfriend.escort.lost", who.getBlockPos().getX(), who.getBlockPos().getY(), who.getBlockPos().getZ()), false);
    }
    @Override PlayerEntity distantOwner(BoryaEntity who) { return who.nearbyOwner(512.0); }
    @Override boolean ownerAlive(PlayerEntity you) { return you.isAlive(); }
    @Override boolean ownerSprints(PlayerEntity you) { return you.isSprinting(); }
    @Override boolean inWater(BoryaEntity who) { return who.isTouchingWater(); }

    @Override boolean blockedMine(BoryaEntity who, ServerWorld w, MobEntity m) { return AngryInMine.filledIn(who, w, m); }
    @Override Identifier arrowWarning() { return Lines.FIGHT_ARROW; }
    @Override boolean warn(BoryaEntity who, Identifier line, MobEntity m) { return Remark.say2(who, line, this, Enemies.aboutIt(m)); }
    @Override Set<BlockPos> homeArea(BoryaEntity who, ServerWorld w) { return homeNearby(who, w); }
    @Override boolean occupied(BoryaEntity who, Set<BlockPos> area) { return who.enemy().inHome(who, area) != null; }
    @Override BlockPos here(BoryaEntity who) { return who.getBlockPos(); }
    @Override boolean specialWarning(BoryaEntity who, MobEntity m) { return false; }
    @Override BlockPos middle(Set<BlockPos> area) { return Burrow.middleHome(area); }
    @Override BlockPos mineExit(BoryaEntity who, ServerWorld w, MobEntity m) { return AngryInMine.whereToRun(who, w, m); }
    @Override boolean homeSafer(BoryaEntity who, ServerWorld w, MobEntity m, BlockPos p) { return AngryInMine.homeOffFromEntrance(who, w, m, p); }
    @Override String location(BlockPos p) { return PositionText.format(p); }
    @Override Burrow findBurrow(BoryaEntity who, ServerWorld w) { return Burrow.foundWithoutHome(who, w); }
    @Override boolean underground(BoryaEntity who, ServerWorld w) { return Where.underGround(w, who.getBlockPos()); }
    @Override double distance(BoryaEntity who, MobEntity m) { return m.distanceTo(who); }
    @Override void push(BoryaEntity who, MobEntity m) { Bunker.pushOff(who, m); }
    @Override boolean dig(BoryaEntity who, ServerWorld w) { return burrow.tick(who, w); }
    @Override PlayerEntity owner(BoryaEntity who, double range) { return player(who, range); }
    @Override Set<String> about(MobEntity m) { return Enemies.aboutIt(m); }
    @Override String kind(MobEntity m) { return m.getType().getName().getString(); }
    @Override Bunker bunker(BoryaEntity who, ServerWorld w, MobEntity m) { return Bunker.around(who, w, m); }
    @Override void rememberBox(BoryaEntity who, ServerWorld w) {
        who.burrowOpens(rememberBreaks(who.burrowOpens(), box.whatBreaks(who, w)));
    }
    @Override boolean buildBox(BoryaEntity who, ServerWorld w) { return box.building3(who, w); }
    @Override boolean visible(BoryaEntity who, MobEntity m) { return who.canSee(m); }
    @Override void watch(BoryaEntity who, MobEntity m) { Gaze.eye3(who, m); }
    @Override void watchOwner(BoryaEntity who, PlayerEntity you) { Gaze.eye3(who, you); }
    @Override Pillar pillar(BoryaEntity who, ServerWorld w, MobEntity m) { return defensivePillar(m instanceof ZombieEntity, () -> Pillar.under(who, w, m)); }
    @Override boolean buildPillar(BoryaEntity who, ServerWorld w) { return pillar2.building3(who, w); }
    @Override boolean dismantle(BoryaEntity who, ServerWorld w) { return pillar2.takesApart(who, w); }
    @Override MobEntity reaching(BoryaEntity who) { return Wood.tookOut2(who); }
    @Override boolean escapeMine(BoryaEntity who, ServerWorld w, boolean quiet) { return AngryInMine.fromBoxUp(who, w, quiet); }
    @Override boolean openExit(BoryaEntity who, ServerWorld w) { return Burrow.opens2(who, w, this); }
    @Override boolean fighting(PlayerEntity you) { return youBrawl(you); }
    @Override List<MobEntity> nearExit(BoryaEntity who, PlayerEntity you) { return who.enemy().byBurrow(who, you); }
    @Override BlockPos cover(BoryaEntity who, MobEntity m) { return sheltered2(who, m); }
    @Override boolean night(ServerWorld w) { return w.isNight(); }
    @Override boolean emptyWorld(ServerWorld w) { return nobodyWiggle(w); }
    @Override void afterFight(BoryaEntity who, PlayerEntity you) { who.afterBrawl(you); }

    private static final BlockPos[] SEARCH = new BlockPos[0];

    @Override ServerWorld server(BoryaEntity who) {
        return who.getEntityWorld() instanceof ServerWorld ? (ServerWorld) who.getEntityWorld() : null;
    }
    @Override long time(BoryaEntity who) { return who.getEntityWorld().getTime(); }

    @Override EnemyMemory<MobEntity, Vec3d> memory(BoryaEntity who) { return who.enemy(); }
    @Override boolean immediate(BoryaEntity who, MobEntity mob) { return canRespond(who, mob.distanceTo(who)); }
    @Override Identifier woundedLine() { return Lines.FIGHT_WOUNDED; }

    @Override void releaseDoor(BoryaEntity who) { who.notCloses(this.door); }
    @Override BlockPos[] doorPair() { return new BlockPos[]{this.door, this.byDoor}; }
    @Override void stand(BoryaEntity who) { who.setPose(EntityPose.STANDING); }
    @Override boolean send(BoryaEntity who, BlockPos goal) { return who.sendTo(goal); }
    @Override void clearBurrow(BoryaEntity who, ServerWorld world) {
        removeBurrow(who.burrowOpens(), who::ownsBurrowBlock,
            pos -> world.breakBlock(pos, true, who), who::underBack);
    }

    public static PlayerEntity hidBehind(BoryaEntity who) {
        return hidingBehind(who.tasks().current(), task -> task.behindWhom);
    }

    private static boolean notBacksAway(BoryaEntity who, MobEntity m) {
        return faceEnemy(Threat.onPrepWhomGen(m) != null, () -> Enemies.notHostileNow(m),
            () -> Confidence.RULES.toneToBrawl(who, m));
    }

    static boolean turns(BoryaEntity who, MobEntity m) {
        Vec3d eye2 = new Vec3d(m.getX(), m.getEyeY(), m.getZ());
        return canLookAt(who, eye2.x, eye2.y, eye2.z, who.getHeadYaw(), who.getPitch(0.0f));
    }

    @Override boolean lastAttackByMob(BoryaEntity who) { return who.getAttacker() instanceof MobEntity; }
    @Override int lastAttack(BoryaEntity who) { return who.getLastAttackedTime(); }

    @Override
    double squaredBetween(Vec3d a, Vec3d b) { return a.squaredDistanceTo(b); }

    private static boolean youBy(ServerWorld world3, BlockPos door) {
        return HomeDefence.<PlayerEntity>doorOccupied(world3.getPlayers(), p -> !p.isSpectator() && p.isAlive(),
            p -> p.getX(), p -> p.getY(), p -> p.getZ(), door.getX(), door.getY(), door.getZ());
    }

    private static double toDoor(BoryaEntity who, BlockPos door) {
        return who.getPos().subtract(Vec3d.ofBottomCenter((Vec3i)door)).multiply(1.0, 0.0, 1.0).length();
    }

    @Override
    boolean hole(BoryaEntity who, ServerWorld world3) {
        return openingClear(java.util.Collections.emptyList(), who.burrowOpens(), where -> world3.getBlockState(where).isAir());
    }

    @Override boolean peaceful(ServerWorld level) { return level.getDifficulty() == Difficulty.PEACEFUL; }

    private static Set<BlockPos> homeNearby(BoryaEntity who, ServerWorld world3) {
        return searchHome(who,
                home -> world3.canSetBlock(new BlockPos(home.x(), home.lower(), home.z())),
                range -> Burrow.placeHome(who, world3, range));
    }

    static BlockPos awayOffFrom(BoryaEntity who, MobEntity offFrom, double far, int shift) {
        double corner2 = escapeAngle(who.getX() - offFrom.getX(), who.getZ() - offFrom.getZ(),
            () -> who.getEntityWorld().random.nextDouble());
        return EscapeRoute.escapePoint(who.getX(), who.getZ(), corner2, far, shift,
            (x, z) -> Spots.ground(who.getEntityWorld(), x, z, who.getBlockPos().getY(), 8, 8, who.getHeight()),
            cell -> Vec3d.ofBottomCenter(cell).distanceTo(offFrom.getPos()));
    }

    private static BlockPos sheltered2(BoryaEntity who, MobEntity arrow2) {
        Vec3d eye2 = new Vec3d(arrow2.getX(), arrow2.getEyeY(), arrow2.getZ());
        return nearestCover(
            (dx, dz) -> Spots.ground(who.getEntityWorld(), who.getBlockPos().getX() + dx, who.getBlockPos().getZ() + dz, who.getBlockPos().getY(), 3, 3, who.getHeight()),
            cell -> {
                Vec3d lower = Vec3d.ofBottomCenter(cell);
                return protects(lower.distanceTo(ErrandWorld.position(arrow2)), who.getStandingEyeHeight(), ErrandWorld.height(who),
                    dy -> closes2(who, eye2, lower.add(0, dy, 0), arrow2));
            });
    }

    private static boolean closes2(BoryaEntity who, Vec3d offFrom, Vec3d to, MobEntity arrow2) {
        return who.getEntityWorld().raycast(new RaycastContext(offFrom, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)arrow2)).getType() != HitResult.Type.MISS;
    }

    static boolean openSky(BoryaEntity who) { return who.getEntityWorld().isSkyVisible(new BlockPos(who.getX(), who.getEyeY(), who.getZ())); }

    static boolean youBrawl(PlayerEntity you) {
        return recentlyFighting(you.getAttacking() instanceof Monster, you.age - you.getLastAttackTime());
    }

    private static boolean nobodyWiggle(ServerWorld world3) {
        return world3.getServer().getPlayerManager().getCurrentPlayerCount() == 0;
    }

    static PlayerEntity player(BoryaEntity who, double far) {
        return reachableOwner(who, far, who::nearbyOwner);
    }

    static final class Search extends DefenceSearch<MobEntity, BlockPos> {
        Search(BoryaEntity who, Set<BlockPos> excluded) {
            super(excluded);
            observe(who.enemy().angry2(), m -> m.isAlive() && who.enemy().know(m));
        }

        BlockPos position(MobEntity mob) { return ErrandWorld.block(mob); }
        int safeFall(MobEntity mob) { return mob.getSafeFallDistance(); }
    }

    @Override double verticalCoordinate(Vec3d at) { return at.y; }

    @Override List<MobEntity> otherThreats(BoryaEntity who, MobEntity offFrom, double radius) {
        return who.getEntityWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(radius), otherEnemies(offFrom, MobEntity::isAlive, Enemies::angry));
    }

    @Override BlockPos groundBehind(BoryaEntity who, PlayerEntity you, int x, int z) {
        return Spots.ground((BlockView)who.getEntityWorld(), x, z, you.getBlockPos().getY(), 1, 1, who.getHeight());
    }
}
