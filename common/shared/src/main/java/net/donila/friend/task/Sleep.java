package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Sleep extends SleepCycle {
    static final class Beds {
        Player yieldsWhomDat;
        Player yieldsWhomDat2;
        BlockPos yields2;
        BlockPos bed;
        BlockPos found;
        final Set<BlockPos> bad = new HashSet<BlockPos>();
        Player grumblingStands;
        BlockPos pair;
        BlockPos other;
        Vec3 occupantLook;
        ResourceLocation wish;
    }

    static ServerLevel level(BoryaEntity who) { return (ServerLevel)who.level(); }
    static boolean day(BoryaEntity who) { return who.level().isDay(); }
    static boolean hurt(BoryaEntity who) { return who.hurtTime > 0; }
    static boolean waitingBedExists(BoryaEntity who) {
        return level(who).getBlockState(who.waitNightsBy()).getBlock() instanceof BedBlock;
    }
    void findBed(BoryaEntity who) {
        ServerLevel world = level(who);
        beds.found = usableBed(whereToLieDown(world, who), p -> bad(world).contains(p));
    }

    private Vec3 middle(BoryaEntity who) {
        BlockState s = level(who).getBlockState(beds.bed);
        Vec3 middle = BoryaBed.middle(beds.bed, (Direction)s.getValue(BedBlock.FACING));
        return middle;
    }

    void lookAtBed(BoryaEntity who) { this.look(who, middle(who)); }
    double bedAngle(BoryaEntity who) { return Gaze.asideTo(who, middle(who)); }

    String nearbyMonster(BoryaEntity who, boolean face) {
        return identifyThreat(monsterByBed(who), face, m -> look(who, ErrandWorld.eyes(m)),
                m -> m.getType().getDescription().getString());
    }

    static void wake(BoryaEntity who) { who.stopSleeping(); }
    static void start(BoryaEntity who, BlockPos bed) { who.startSleeping(bed); }
    static BlockPos sleepingBed(BoryaEntity who) { return who.getSleepingPos().orElse(null); }
    static BlockPos copy(BlockPos bed) { return bed.immutable(); }
    static boolean raining(BoryaEntity who) { return level(who).isRainingAt(who.blockPosition().above()); }
    static double bedDistance(BoryaEntity who, BlockPos bed) { return who.position().distanceTo(Vec3.atBottomCenterOf(bed)); }

    static final boolean SPEAK_AFTER_RETALIATION = false;
    static Player attackingPlayer(BoryaEntity who) {
        Entity attacker = who.getLastHurtByMob();
        return attacker instanceof Player ? (Player) attacker : null;
    }

    static boolean maySleep(ServerLevel world3) {
        return !world3.isDay();
    }

    public static boolean waitNearby(BoryaEntity who) {
        return waitingNearby(who, who.waitNightsBy(), BlockPos::getX, BlockPos::getZ);
    }

    static boolean youLayDown(ServerLevel world3, BoryaEntity who) {
        return playerResting(world3.players(), p -> p.isSleeping(), p -> p.distanceToSqr(who));
    }

    public static boolean existsWhereLieDown(BoryaEntity who) {
        return who.level() instanceof ServerLevel world3 && whereToLieDown(world3, who) != null;
    }

    public static boolean homeVeryFar(BoryaEntity who) {
        return remoteHome(who.bed().where(), p -> ErrandWorld.distanceSquared(p, ErrandWorld.block(who)));
    }

    static final class Choice {
        final ServerLevel world;
        BlockPos own;
        BlockPos result;

        Choice(ServerLevel world) { this.world = world; }
    }

    static BlockPos whereToLieDown(ServerLevel world, BoryaEntity who) {
        Choice choice = new Choice(world);
        chooseBed(choice, who, world.getGameTime());
        return choice.result;
    }

    public static BlockPos bedInMine(ServerLevel world, BoryaEntity who) {
        Choice choice = new Choice(world);
        chooseMineBed(choice, who, world.getGameTime());
        return choice.result;
    }

    static BlockPos tieNearby(ServerLevel world3, BoryaEntity who, long now2) {
        return tieNearby(world3, who, now2, NEARBY_TIE, false, false);
    }

    static BlockPos tieNearby(ServerLevel world3, BoryaEntity who, long now2, int far, boolean yourMay, boolean villagerMay) {
        return search(world3, who).nearby(who.blockPosition(), far, villagerMay,
                yourMay ? java.util.Collections.emptySet() : BoryaBed.bedYour(world3, who), now2);
    }

    static BlockPos withVillagerNearby(ServerLevel world3, BoryaEntity who, long now2, int far) {
        return search(world3, who).villagerBed(who.blockPosition(), far, BoryaBed.bedYour(world3, who), now2);
    }

    static boolean occupiedVillager(ServerLevel world3, BlockPos where) {
        return occupied(world3, where) instanceof Villager;
    }

    static BlockPos whereToInPlace(ServerLevel world3, BoryaEntity who, BlockPos own2) {
        return search(world3, who).alternative(own2, paired(world3, own2), world3::getGameTime);
    }

    static BlockPos paired(ServerLevel world3, BlockPos head) {
        return new Geometry(world3).paired(head);
    }

    static LivingEntity occupied(ServerLevel world3, BlockPos where) {
        return SleepCycle.<BlockPos, LivingEntity>bedOccupant(where, world3.players(), LivingEntity::isSleeping,
                e -> e.getSleepingPos().orElse(null),
                test -> world3.getEntitiesOfClass(LivingEntity.class, new AABB(where).inflate(1.0), test));
    }

    void damageBed(BoryaEntity who, int stage, boolean swing) {
        ServerLevel world3 = level(who);
        BlockState s = world3.getBlockState(beds.bed);
        Direction look3 = (Direction)s.getValue(BedBlock.FACING);
        BlockPos feet = beds.bed.relative(look3.getOpposite());
        this.look(who, BoryaBed.middle(beds.bed, look3));
        if (swing) {
            who.swing(InteractionHand.MAIN_HAND);
            SoundType sound = s.getSoundType();
            world3.playSound(null, beds.bed, sound.getHitSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
            Vec3 middle = BoryaBed.middle(beds.bed, look3);
            world3.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), middle.x, middle.y + 0.1, middle.z, 6, 0.3, 0.05, 0.3, 0.02);
        }
        world3.destroyBlockProgress(who.getId(), beds.bed, stage);
        world3.destroyBlockProgress(-1 - who.getId(), feet, stage);
    }

    void cracksAway(BoryaEntity who) {
        ServerLevel world3 = level(who);
        world3.destroyBlockProgress(who.getId(), beds.bed, -1);
        BlockState s = world3.getBlockState(beds.bed);
        if (s.getBlock() instanceof BedBlock) {
            world3.destroyBlockProgress(-1 - who.getId(), beds.bed.relative(((Direction)s.getValue(BedBlock.FACING)).getOpposite()), -1);
        }

        who.bed().cracks(-1);
    }

    void faceOccupant(BoryaEntity who) {
        ServerLevel world3 = level(who);
        LivingEntity who2 = occupied(world3, beds.bed);
        BlockState s = world3.getBlockState(beds.bed);
        Vec3 look2 = who2 != null
            ? who2.getEyePosition()
            : (s.getBlock() instanceof BedBlock ? BoryaBed.middle(beds.bed, (Direction)s.getValue(BedBlock.FACING)) : Vec3.atCenterOf(beds.bed));
        watchOccupant(who2, who2 instanceof ServerPlayer, () -> who2.getName().getString(),
                () -> look(who, who2), () -> look(who, look2),
                name -> who.bed().grumbling3(who, world3, name));
        beds.occupantLook = look2;
    }

    boolean fallbackBed(BoryaEntity who) {
        ServerLevel world = level(who);
        return chooseFallback(who.bed().where(), own -> whereToInPlace(world, who, own),
                next -> bad(world).contains(next), next -> beds.bed = next);
    }

    private Mob monsterByBed(BoryaEntity who) {
        return closestThreat(who.level().getEntitiesOfClass(Mob.class, new AABB(beds.bed).inflate(8.0, 5.0, 8.0),
                monster -> Enemies.angry(monster) && exposedToBed(who, beds.bed, monster)), who::distanceToSqr);
    }

    // Зомби за стеной дома не мешает лечь: мешает только тот, до кого от кровати нет преграды (стекло и дверь - преграда).
    // С опасностью снаружи разбираются бой и «прислушивается».
    private static boolean exposedToBed(BoryaEntity who, BlockPos bed, Mob monster) {
        return new Geometry(who.level()).exposed(who, bed, monster.getBoundingBox().getCenter(), ErrandWorld.eyes(monster));
    }

    boolean playerInPair(BoryaEntity who) {
        BlockPos pair = paired(level(who), beds.bed);
        return pair != null && sleeper(level(who).players(), p -> p.isSleeping(),
                p -> pair.equals(p.getSleepingPos().orElse(null))) != null;
    }

    static ServerPlayer whomDat(ServerLevel world3, BoryaEntity who) {
        return sleeperNearby(world3.players(), p -> p.isSleeping(), p -> p.distanceTo(who));
    }

    boolean faceVillager(BoryaEntity who) {
        LivingEntity occupant = occupied(level(who), beds.bed);
        if (!(occupant instanceof Villager)) return false;
        look(who, occupant);
        return true;
    }

    void wakeVillager(BoryaEntity who) {
        ServerLevel world3 = level(who);
        Villager villager = (Villager)gaze;
        villager.stopSleeping();
        villager.getBrain()
            .getMemory(MemoryModuleType.HOME)
            .filter(home -> home.pos().equals(beds.bed) && home.dimension() == world3.dimension())
            .ifPresent(home -> {
                villager.getBrain().eraseMemory(MemoryModuleType.HOME);
                world3.getPoiManager().release(beds.bed);
            });
    }

    public static boolean wokeHim(BoryaEntity who, Player you) {
        return wakeAndComplain(who, () -> who.grumbling2(Lines.WOKE_HIM,
                Set.of(Lines.markEnergy(who.meters().value("энергия"))), you));
    }

    static boolean youLeave(ServerLevel world3, BoryaEntity who) {
        return ownerLeft(world3.players(), p -> p.distanceToSqr(who),
                p -> p.isSpectator(), p -> p.isSleeping());
    }

    public static boolean yields3(BoryaEntity who, BlockPos bed, Player you) {
        return yieldBed(who, bed, () -> who.getSleepingPos().orElse(null), sleep -> sleep.beds.yieldsWhomDat = you);
    }

    void lookAtRequester(BoryaEntity who) {
        look(who, beds.yieldsWhomDat2);
    }

    void findAlternative(BoryaEntity who, long now2) {
        ServerLevel world = level(who);
        beds.other = search(world, who).afterYield(beds.yields2, now2, p -> bad(world).contains(p));
    }

    private void look(BoryaEntity who, Vec3 whereTo) {
        Gaze.eye3(who, whereTo);
        this.gaze = who.eyes().point();
    }

    private void look(BoryaEntity who, Entity who2) {
        Gaze.eye3(who, who2);
        this.gaze = who2;
    }

    private Set<BlockPos> bad(ServerLevel world) {
        resetBadBeds(world.getDayTime());
        return beds.bad;
    }

    BlockPos anyNearby(ServerLevel world3, BoryaEntity who) {
        return search(world3, who).anyFree(who.blockPosition(), BoryaBed.bedPlayer(world3), bad(world3));
    }

    static boolean occupiedPlayer(ServerLevel world3, BlockPos where) {
        return occupied(world3, where) instanceof ServerPlayer;
    }

    static boolean free(ServerLevel world3, BlockPos where) {
        BlockState s = world3.getBlockState(where);
        return s.getBlock() instanceof BedBlock && s.getValue(BedBlock.PART) == BedPart.HEAD && !(Boolean)s.getValue(BedBlock.OCCUPIED);
    }

    static boolean nearby(BoryaEntity who, BlockPos bed) {
        return new Geometry(who.level()).nearby(who, bed);
    }

    // Одного расстояния мало: кровать за стеной в 2 блоках тоже «рядом», и Боря ложился сквозь стену.
    // Луч от глаз до кровати должен упереться в саму кровать (или её вторую половину), а не в стену.

    static boolean worldStorm(BoryaEntity who) {
        return ErrandWorld.server(who) && daylightStorm(level(who).isThundering(), () -> nights(level(who)));
    }

    static boolean youLayDownNearby(BoryaEntity who) {
        return who.level() instanceof ServerLevel world3 && youLayDown(world3, who);
    }

    static boolean nights(ServerLevel world3) {
        return sleepTime(world3.getDayTime());
    }

    private static BedSearch<BlockPos> search(ServerLevel world, BoryaEntity who) {
        return new BedSearch<BlockPos>() {
            boolean free(BlockPos p) { return Sleep.free(world, p); }
            boolean villager(BlockPos p) { return Sleep.occupiedVillager(world, p); }
            boolean reachable(BlockPos p) { return who.bed().reachable(p, world); }
            boolean yielded(BlockPos p, long now) { return who.bed().yields22(p, now); }
            BlockPos closest(BlockPos center, int radius, boolean taken, java.util.function.Predicate<BlockPos> accepts) {
                return world.getPoiManager().findClosest(type -> type.is(PoiTypes.HOME), accepts, center, radius,
                        taken ? Occupancy.ANY : Occupancy.HAS_SPACE).orElse(null);
            }
        };
    }

    private static final class Geometry extends BedGeometry<BlockPos, Direction, Vec3> {
        private final net.minecraft.world.level.Level world;
        Geometry(net.minecraft.world.level.Level world) { this.world = world; }

        Direction facing(BlockPos p) {
            BlockState s = world.getBlockState(p);
            return s.getBlock() instanceof BedBlock && s.hasProperty(BedBlock.FACING) ? s.getValue(BedBlock.FACING) : null;
        }
        boolean head(BlockPos p) { return world.getBlockState(p).getValue(BedBlock.PART) == BedPart.HEAD; }
        BlockPos offset(BlockPos p, Direction side) { return p.relative(side); }
        Direction opposite(Direction d) { return d.getOpposite(); }
        Direction side(Direction d, boolean clockwise) { return clockwise ? d.getClockWise() : d.getCounterClockWise(); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        Vec3 above(BlockPos p, double height) { return Vec3.atBottomCenterOf(p).add(0.0, height, 0.0); }
        Vec3 eyes(BoryaEntity who) { return ErrandWorld.eyes(who); }
        BlockPos obstruction(BoryaEntity who, Vec3 from, Vec3 to) {
            BlockHitResult hit = world.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
            return hit.getType() == HitResult.Type.MISS ? null : hit.getBlockPos();
        }
    }
}
