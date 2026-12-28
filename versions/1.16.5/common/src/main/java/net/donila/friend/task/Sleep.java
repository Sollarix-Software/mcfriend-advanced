package net.donila.friend.task;
import net.donila.friend.shim.ServerValues;

import net.donila.friend.shim.Poi;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.talk.Lines;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestType;

public final class Sleep extends SleepCycle {
    static final class Beds {
        PlayerEntity yieldsWhomDat;
        PlayerEntity yieldsWhomDat2;
        BlockPos yields2;
        BlockPos bed;
        BlockPos found;
        final Set<BlockPos> bad = new HashSet<BlockPos>();
        PlayerEntity grumblingStands;
        BlockPos pair;
        BlockPos other;
        Vec3d occupantLook;
        Identifier wish;
    }

    static ServerWorld level(BoryaEntity who) { return (ServerWorld)who.getEntityWorld(); }
    static boolean day(BoryaEntity who) { return who.getEntityWorld().isDay(); }
    static boolean hurt(BoryaEntity who) { return who.hurtTime > 0; }
    static boolean waitingBedExists(BoryaEntity who) {
        return level(who).getBlockState(who.waitNightsBy()).getBlock() instanceof BedBlock;
    }
    void findBed(BoryaEntity who) {
        ServerWorld world = level(who);
        beds.found = usableBed(whereToLieDown(world, who), p -> bad(world).contains(p));
    }

    private Vec3d middle(BoryaEntity who) {
        BlockState s = level(who).getBlockState(beds.bed);
        Vec3d middle = BoryaBed.middle(beds.bed, (Direction)s.get((Property)BedBlock.FACING));
        return middle;
    }

    void lookAtBed(BoryaEntity who) { this.look(who, middle(who)); }
    double bedAngle(BoryaEntity who) { return Gaze.asideTo(who, middle(who)); }

    String nearbyMonster(BoryaEntity who, boolean face) {
        return identifyThreat(monsterByBed(who), face, m -> look(who, ErrandWorld.eyes(m)),
                m -> m.getType().getName().getString());
    }

    static void wake(BoryaEntity who) { who.wakeUp(); }
    static void start(BoryaEntity who, BlockPos bed) { who.sleep(bed); }
    static BlockPos sleepingBed(BoryaEntity who) { return who.getSleepingPosition().orElse(null); }
    static BlockPos copy(BlockPos bed) { return bed.toImmutable(); }
    static boolean raining(BoryaEntity who) { return level(who).hasRain(who.getBlockPos().up()); }
    static double bedDistance(BoryaEntity who, BlockPos bed) { return who.getPos().distanceTo(Vec3d.ofBottomCenter(bed)); }

    static final boolean SPEAK_AFTER_RETALIATION = true;
    static PlayerEntity attackingPlayer(BoryaEntity who) {
        Entity attacker = who.getAttacker();
        return attacker instanceof PlayerEntity ? (PlayerEntity) attacker : null;
    }

    static boolean maySleep(ServerWorld world3) {
        return !world3.isDay();
    }

    public static boolean waitNearby(BoryaEntity who) {
        return waitingNearby(who, who.waitNightsBy(), BlockPos::getX, BlockPos::getZ);
    }

    static boolean youLayDown(ServerWorld world3, BoryaEntity who) {
        return playerResting(world3.getPlayers(), p -> p.isSleeping(), p -> p.squaredDistanceTo(who));
    }

    public static boolean existsWhereLieDown(BoryaEntity who) {
        ServerWorld world3;
        World world = who.getEntityWorld();
        return world instanceof ServerWorld && Sleep.whereToLieDown(world3 = (ServerWorld)world, who) != null;
    }

    public static boolean homeVeryFar(BoryaEntity who) {
        return remoteHome(who.bed().where(), p -> ErrandWorld.distanceSquared(p, ErrandWorld.block(who)));
    }

    static final class Choice {
        final ServerWorld world;
        BlockPos own;
        BlockPos result;

        Choice(ServerWorld world) { this.world = world; }
    }

    static BlockPos whereToLieDown(ServerWorld world, BoryaEntity who) {
        Choice choice = new Choice(world);
        chooseBed(choice, who, world.getTime());
        return choice.result;
    }

    public static BlockPos bedInMine(ServerWorld world, BoryaEntity who) {
        Choice choice = new Choice(world);
        chooseMineBed(choice, who, world.getTime());
        return choice.result;
    }

    static BlockPos tieNearby(ServerWorld world3, BoryaEntity who, long now2) {
        return Sleep.tieNearby(world3, who, now2, NEARBY_TIE, false, true);
    }

    static BlockPos tieNearby(ServerWorld world3, BoryaEntity who, long now2, int far, boolean yourMay, boolean villagerMay) {
        return search(world3, who).nearby(who.getBlockPos(), far, villagerMay,
                yourMay ? java.util.Collections.emptySet() : BoryaBed.bedYour(world3, who), now2);
    }

    static BlockPos withVillagerNearby(ServerWorld world3, BoryaEntity who, long now2, int far) {
        return search(world3, who).villagerBed(who.getBlockPos(), far, BoryaBed.bedYour(world3, who), now2);
    }

    static boolean occupiedVillager(ServerWorld world3, BlockPos where) {
        return Sleep.occupied(world3, where) instanceof VillagerEntity;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */

    static BlockPos whereToInPlace(ServerWorld world3, BoryaEntity who, BlockPos own2) {
        return search(world3, who).alternative(own2, paired(world3, own2), world3::getTime);
    }

    static BlockPos paired(ServerWorld world3, BlockPos head) {
        return new Geometry(world3).paired(head);
    }

    static LivingEntity occupied(ServerWorld world3, BlockPos where) {
        return SleepCycle.<BlockPos, LivingEntity>bedOccupant(where, world3.getPlayers(), LivingEntity::isSleeping,
                e -> e.getSleepingPosition().orElse(null),
                test -> world3.getEntitiesByClass(LivingEntity.class, new Box(where).expand(1.0), test));
    }

    void damageBed(BoryaEntity who, int stage, boolean swing) {
        ServerWorld world3 = level(who);
        BlockState s = world3.getBlockState(beds.bed);
        Direction look3 = (Direction)s.get((Property)BedBlock.FACING);
        BlockPos feet = beds.bed.offset(look3.getOpposite());
        this.look(who, BoryaBed.middle(beds.bed, look3));
        if (swing) {
            who.swingHand(Hand.MAIN_HAND);
            BlockSoundGroup sound = s.getSoundGroup();
            world3.playSound(null, beds.bed, ServerValues.hit(sound), SoundCategory.BLOCKS, (sound.getVolume() + 1.0f) / 8.0f, sound.getPitch() * 0.5f);
            Vec3d middle = BoryaBed.middle(beds.bed, look3);
            world3.spawnParticles((ParticleEffect)new BlockStateParticleEffect(ParticleTypes.BLOCK, s), middle.x, middle.y + 0.1, middle.z, 6, 0.3, 0.05, 0.3, 0.02);
        }
        world3.setBlockBreakingInfo(who.getEntityId(), beds.bed, stage);
        world3.setBlockBreakingInfo(-1 - who.getEntityId(), feet, stage);
    }

    void cracksAway(BoryaEntity who) {
        ServerWorld world3 = level(who);
        world3.setBlockBreakingInfo(who.getEntityId(), beds.bed, -1);
        BlockState s = world3.getBlockState(beds.bed);
        if (s.getBlock() instanceof BedBlock) {
            world3.setBlockBreakingInfo(-1 - who.getEntityId(), beds.bed.offset(((Direction)s.get((Property)BedBlock.FACING)).getOpposite()), -1);
        }
        who.bed().cracks(-1);
    }

    void faceOccupant(BoryaEntity who) {
        ServerWorld world3 = level(who);
        LivingEntity who2 = Sleep.occupied(world3, beds.bed);
        BlockState s = world3.getBlockState(beds.bed);
        Vec3d look2 = s.getBlock() instanceof BedBlock ? BoryaBed.middle(beds.bed, (Direction)s.get((Property)BedBlock.FACING)) : Vec3d.ofCenter((Vec3i)beds.bed);
        watchOccupant(who2, who2 instanceof ServerPlayerEntity, () -> who2.getName().getString(),
                () -> look(who, who2), () -> look(who, look2),
                name -> who.bed().grumbling3(who, world3, name));
        beds.occupantLook = look2;
    }

    boolean fallbackBed(BoryaEntity who) {
        ServerWorld world = level(who);
        return chooseFallback(who.bed().where(), own -> whereToInPlace(world, who, own),
                next -> bad(world).contains(next), next -> beds.bed = next);
    }

    private MobEntity monsterByBed(BoryaEntity who) {
        return closestThreat(who.getEntityWorld().getEntitiesByClass(MobEntity.class, new Box(beds.bed).expand(8.0, 5.0, 8.0),
                monster -> Enemies.angry(monster) && exposedToBed(who, beds.bed, monster)), who::squaredDistanceTo);
    }

    static boolean exposedToBed(BoryaEntity who, BlockPos bed, MobEntity monster) {
        return new Geometry(who.getEntityWorld()).exposed(who, bed, monster.getBoundingBox().getCenter(), ErrandWorld.eyes(monster));
    }

    boolean playerInPair(BoryaEntity who) {
        BlockPos pair = paired(level(who), beds.bed);
        return pair != null && sleeper(level(who).getPlayers(), p -> p.isSleeping(),
                p -> pair.equals(p.getSleepingPosition().orElse(null))) != null;
    }

    static ServerPlayerEntity whomDat(ServerWorld world3, BoryaEntity who) {
        return sleeperNearby(world3.getPlayers(), p -> p.isSleeping(), p -> p.distanceTo(who));
    }

    boolean faceVillager(BoryaEntity who) {
        LivingEntity occupant = occupied(level(who), beds.bed);
        if (!(occupant instanceof VillagerEntity)) return false;
        look(who, occupant);
        return true;
    }

    void wakeVillager(BoryaEntity who) {
        ServerWorld world3 = level(who);
        VillagerEntity villager = (VillagerEntity)gaze;
        villager.wakeUp();
        villager.getBrain().getOptionalMemory(MemoryModuleType.HOME).filter(home -> home.getPos().equals(beds.bed) && home.getDimension() == world3.getRegistryKey()).ifPresent(home -> {
            villager.getBrain().forget(MemoryModuleType.HOME);
            world3.getPointOfInterestStorage().releaseTicket(beds.bed);
        });
    }

    public static boolean wokeHim(BoryaEntity who, PlayerEntity you) {
        return wakeAndComplain(who, () -> who.grumbling2(Lines.WOKE_HIM,
                Set.of(Lines.markEnergy(who.meters().value("энергия"))), you));
    }

    static boolean youLeave(ServerWorld world3, BoryaEntity who) {
        return ownerLeft(world3.getPlayers(), p -> p.squaredDistanceTo(who),
                p -> p.isSpectator(), p -> p.isSleeping());
    }

    public static boolean yields3(BoryaEntity who, BlockPos bed, PlayerEntity you) {
        return yieldBed(who, bed, () -> who.getSleepingPosition().orElse(null), sleep -> sleep.beds.yieldsWhomDat = you);
    }

    void lookAtRequester(BoryaEntity who) {
        look(who, beds.yieldsWhomDat2);
    }

    void findAlternative(BoryaEntity who, long now2) {
        ServerWorld world = level(who);
        beds.other = search(world, who).afterYield(beds.yields2, now2, p -> bad(world).contains(p));
    }

    private void look(BoryaEntity who, Vec3d whereTo) {
        Gaze.eye3(who, whereTo);
        this.gaze = who.eyes().point();
    }

    private void look(BoryaEntity who, Entity who2) {
        Gaze.eye3(who, who2);
        this.gaze = who2;
    }

    private Set<BlockPos> bad(ServerWorld world) {
        resetBadBeds(world.getTimeOfDay());
        return beds.bad;
    }

    BlockPos anyNearby(ServerWorld world3, BoryaEntity who) {
        return search(world3, who).anyFree(who.getBlockPos(), BoryaBed.bedPlayer(world3), bad(world3));
    }

    static boolean occupiedPlayer(ServerWorld world3, BlockPos where) {
        return Sleep.occupied(world3, where) instanceof ServerPlayerEntity;
    }

    static boolean free(ServerWorld world3, BlockPos where) {
        BlockState s = world3.getBlockState(where);
        return s.getBlock() instanceof BedBlock && s.get((Property)BedBlock.PART) == BedPart.HEAD && (Boolean)s.get((Property)BedBlock.OCCUPIED) == false;
    }

    static boolean nearby(BoryaEntity who, BlockPos bed) {
        return new Geometry(who.getEntityWorld()).nearby(who, bed);
    }

    static boolean worldStorm(BoryaEntity who) {
        return ErrandWorld.server(who) && daylightStorm(level(who).isThundering(), () -> nights(level(who)));
    }

    static boolean youLayDownNearby(BoryaEntity who) {
        ServerWorld world3;
        World world = who.getEntityWorld();
        return world instanceof ServerWorld && Sleep.youLayDown(world3 = (ServerWorld)world, who);
    }

    static boolean nights(ServerWorld world3) {
        return sleepTime(world3.getTimeOfDay());
    }

    private static BedSearch<BlockPos> search(ServerWorld world, BoryaEntity who) {
        return new BedSearch<BlockPos>() {
            boolean free(BlockPos p) { return Sleep.free(world, p); }
            boolean villager(BlockPos p) { return Sleep.occupiedVillager(world, p); }
            boolean reachable(BlockPos p) { return who.bed().reachable(p, world); }
            boolean yielded(BlockPos p, long now) { return who.bed().yields22(p, now); }
            BlockPos closest(BlockPos center, int radius, boolean taken, java.util.function.Predicate<BlockPos> accepts) {
                return Poi.nearest(world, type -> type == PointOfInterestType.HOME, accepts, center, radius,
                        taken ? PointOfInterestStorage.OccupationStatus.ANY : PointOfInterestStorage.OccupationStatus.HAS_SPACE);
            }
        };
    }

    private static final class Geometry extends BedGeometry<BlockPos, Direction, Vec3d> {
        private final World world;
        Geometry(World world) { this.world = world; }

        Direction facing(BlockPos p) {
            BlockState s = world.getBlockState(p);
            return s.getBlock() instanceof BedBlock && s.contains(BedBlock.FACING) ? s.get(BedBlock.FACING) : null;
        }
        boolean head(BlockPos p) { return world.getBlockState(p).get(BedBlock.PART) == BedPart.HEAD; }
        BlockPos offset(BlockPos p, Direction side) { return p.offset(side); }
        Direction opposite(Direction d) { return d.getOpposite(); }
        Direction side(Direction d, boolean clockwise) { return clockwise ? d.rotateYClockwise() : d.rotateYCounterclockwise(); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        Vec3d above(BlockPos p, double height) { return Vec3d.ofBottomCenter(p).add(0.0, height, 0.0); }
        Vec3d eyes(BoryaEntity who) { return ErrandWorld.eyes(who); }
        BlockPos obstruction(BoryaEntity who, Vec3d from, Vec3d to) {
            BlockHitResult hit = world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, who));
            return hit.getType() == HitResult.Type.MISS ? null : hit.getBlockPos();
        }
    }
}
