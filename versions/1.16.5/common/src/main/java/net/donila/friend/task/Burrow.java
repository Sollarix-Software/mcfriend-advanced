/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.ServerValues;

import java.util.List;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Zones;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Moves;
import net.donila.friend.task.Bunker;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Gaze;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;

public final class Burrow extends BurrowPlan<ServerWorld, BlockPos, Direction, MobEntity> {
    static final BurrowBlocks<ServerWorld,BlockPos,Direction,BlockState,ItemStack> BLOCKS = new BurrowBlocks<ServerWorld,BlockPos,Direction,BlockState,ItemStack>() {
        BlockState state(ServerWorld w,BlockPos p) { return w.getBlockState(p); }
        boolean air(BlockState s) { return s.isAir(); }
        boolean dryState(BlockState s) { return s.getFluidState().isEmpty(); }
        boolean soft(BlockState s) { return s.getMaterial().isReplaceable(); }
        boolean solid(ServerWorld w,BlockPos p,BlockState s) { return s.isFullCube(w,p); }
        boolean blockEntity(ServerWorld w,BlockPos p) { return w.getBlockEntity(p) != null; }
        boolean dryCell(ServerWorld w,BlockPos p) { return w.getFluidState(p).isEmpty(); }
        BlockPos next(BlockPos p,Direction d) { return p.offset(d); }
        Direction[] directions() { return Direction.values(); }
        boolean occupied(ServerWorld w,BlockPos p,BoryaEntity who) { return !w.getEntitiesByClass(LivingEntity.class, new Box(p), e -> e != who).isEmpty(); }
        double ticks(ServerWorld w,BlockPos p,BlockState s,ItemStack tool) { return Breaking.ticks(w,p,s,tool); }
        double speed(BlockState s,ItemStack t) { return Breaking.perHardness(s,t,0.0,1.0,true); }
        boolean mines(BlockState s,ItemStack t) { return Breaking.withMines(s,t); }
        boolean toolRequired(BlockState s) { return s.isToolRequired(); }
        boolean correct(ItemStack t,BlockState s) { return t.isSuitableFor(s); }
        boolean usable(ItemStack t) { return Moves.canLayWith(t); }
        ItemStack item(BlockState s) { return new ItemStack(s.getBlock().asItem()); }
        ItemStack main(BoryaEntity who) { return who.getMainHandStack(); }
        int size(BoryaEntity who) { return who.bag().size(); }
        ItemStack slot(BoryaEntity who,int i) { return who.bag().getStack(i); }
        int count(ItemStack t) { return t.getCount(); }
        float hardness(ServerWorld w,BlockPos p,BlockState s) { return s.getHardness(w,p); }
        void select(BoryaEntity who,BlockState s) { who.toolFor(s); }
        void face(BoryaEntity who,BlockPos p) { Gaze.eye3(who,ErrandWorld.center(p)); }
        void hit(BoryaEntity who,ServerWorld world3,BlockPos where,BlockState s) {
            Vec3d middle = ErrandWorld.center(where);
            who.swingHand(Hand.MAIN_HAND);
            BlockSoundGroup sound = s.getSoundGroup();
            world3.playSound(null, where, ServerValues.hit(sound), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
            world3.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, s), middle.x, middle.y, middle.z, 6, 0.3, 0.3, 0.3, 0.02);
        }
        double duration(ServerWorld w,BlockPos p,BlockState s,BoryaEntity who) { return Breaking.ticksHowOnPrepGround(w,p,s,who); }
        void cracks(BoryaEntity who,ServerWorld w,BlockPos p,int stage) { w.setBlockBreakingInfo(who.getEntityId(),p,stage); }
        boolean remove(BoryaEntity who,ServerWorld w,BlockPos p) { return w.breakBlock(p,true,who); }
        void back(BoryaEntity who,BlockPos p) { who.underBack(p); }
        boolean missing(ItemStack t) { return t.isEmpty(); }
        ItemStack none() { return ItemStack.EMPTY; }
        BlockState asBlock(ItemStack t) { return ((BlockItem)t.getItem()).getBlock().getDefaultState(); }
        boolean set(ServerWorld w,BlockPos p,BlockState s) { return w.setBlockState(p,s,3); }
        void remember(BoryaEntity who,BlockPos where,BlockState s) { who.rememberBurrowBlock(where,s); }
        void placed(BoryaEntity who,ServerWorld world3,BlockPos where,BlockState s) {
            world3.playSound(null, where, s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0F, 0.8F);
            who.swingHand(Hand.MAIN_HAND);
        }
        void spend(ItemStack stack) { stack.decrement(1); }
    };
    private static final BurrowSites<ServerWorld, BlockPos, Direction, MobEntity> SITES = new Sites();

    private Burrow(Kind kind, BlockPos stand, List<BlockPos> dig, BlockPos bed, Direction along, List<BlockPos> close, List<BlockPos> open) {
        super(SITES, kind, stand, dig, bed, along, close, open);
    }

    static Burrow found(BoryaEntity who, ServerWorld world3) {
        return SITES.find(who, world3, true);
    }

    static Burrow foundWithoutHome(BoryaEntity who, ServerWorld world3) {
        return SITES.find(who, world3, false);
    }

    public static Set<BlockPos> placeHome(BoryaEntity who, ServerWorld world3, double radius) {
        return SITES.placeHome(who, world3, radius);
    }

    static BlockPos middleHome(Set<BlockPos> places) { return SITES.middle(places); }

    private static final class Sites extends BurrowSites<ServerWorld, BlockPos, Direction, MobEntity> {
        Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
        Direction[] sides() { return Direction.values(); }
        Direction north() { return Direction.NORTH; }
        Direction opposite(Direction d) { return d.getOpposite(); }
        Direction clockwise(Direction d) { return d.rotateYClockwise(); }
        BlockPos next(BlockPos p, Direction d) { return p.offset(d); }
        BlockPos offset(BlockPos p, int x, int y, int z) { return p.add(x, y, z); }
        BlockPos feet(BoryaEntity who) { return who.getBlockPos(); }
        double distance(BlockPos p, BlockPos q) { return p.getSquaredDistance(q); }
        double distance(BlockPos p, BoryaEntity who) { return p.getSquaredDistance(who.getBlockPos()); }
        double x(BlockPos p) { return p.getX() + 0.5; }
        double z(BlockPos p) { return p.getZ() + 0.5; }

        Burrow create(Kind kind, BlockPos stand, List<BlockPos> dig, BlockPos bed, Direction along, List<BlockPos> close, List<BlockPos> open) {
            return new Burrow(kind, stand.toImmutable(), dig, bed.toImmutable(), along, close, open);
        }

        List<BlockPos> inside(ServerWorld world, Zones.Zone zone, BoryaEntity who) {
            return HomeGuess.place2(world, zone, who.getHeight());
        }
        boolean door(ServerWorld world, BlockPos p) { return world.getBlockState(p).getBlock() instanceof DoorBlock; }
        BlockPos frozen(BlockPos p) { return p.toImmutable(); }
        boolean supports(ServerWorld world, BlockPos p) { return world.getBlockState(p).isSideSolidFullSquare(world, p, Direction.UP); }
        int y(BlockPos p) { return p.getY(); }
        String label(BlockPos p) { return PositionText.format(p); }

        boolean empty(ServerWorld world, BlockPos p) { return Burrow.empty(world, p); }
        boolean free(ServerWorld world, BoryaEntity who, List<BlockPos> positions) { return nobody(world, who, positions); }
        boolean hard(ServerWorld world, List<BlockPos> positions) { return Burrow.hard(world, positions); }
        boolean dry(ServerWorld world, List<BlockPos> positions) { return Burrow.dry(world, positions); }
        double cost(BoryaEntity who, ServerWorld world, List<BlockPos> dig) { return Burrow.time(who, world, dig); }
        int drops(BoryaEntity who, ServerWorld world, List<BlockPos> dig) { return willDrop(who, world, dig); }

        boolean walk(BoryaEntity who, BlockPos p) { return who.WalkTo(p); }
        boolean air(ServerWorld world, BlockPos p) { return world.getBlockState(p).isAir(); }
        void lay(BoryaEntity who, BlockPos p, Direction d) { layHim(who, p, d); }
        boolean dig(BoryaEntity who, ServerWorld world, BlockPos p, Object owner) { return diggingOut(who, world, p, owner); }
        void remember(BoryaEntity who, List<BlockPos> open, List<BlockPos> close) {
            who.burrowOpens(open);
            who.burrowEntrance(close);
        }
        MobEntity angry(ServerWorld world, BlockPos p) { return angryIn(world, p); }
        void push(BoryaEntity who, MobEntity mob) { Bunker.pushOff(who, mob); }
        long time(ServerWorld world) { return world.getTime(); }
        void center(BoryaEntity who, BlockPos p) {
            who.refreshPositionAndAngles((double)p.getX() + 0.5, p.getY(), (double)p.getZ() + 0.5, who.getYaw(0.0f), who.getPitch(0.0f));
            who.setVelocity(Vec3d.ZERO);
        }
        boolean intersects(BoryaEntity who, BlockPos p) { return who.getBoundingBox().intersects(new Box(p)); }
        void align(BoryaEntity who, BlockPos own2) {
            who.refreshPositionAndAngles((double)own2.getX() + 0.5, who.getY(), (double)own2.getZ() + 0.5, who.getYaw(0.0f), who.getPitch(0.0f));
        }
        boolean place(BoryaEntity who, ServerWorld world, BlockPos p) { return setDown2(who, world, p); }
        boolean hurt(BoryaEntity who) { return who.hurtTime > 0; }
    }

    static boolean inGrowth(BoryaEntity who) {
        BlockPos feet = who.getBlockPos();
        return who.getEntityWorld().getBlockState(feet).getCollisionShape((BlockView)who.getEntityWorld(), feet).isEmpty() && who.getEntityWorld().getBlockState(feet.up()).getCollisionShape((BlockView)who.getEntityWorld(), feet.up()).isEmpty();
    }

    private static boolean nobody(ServerWorld world3, BoryaEntity who, List<BlockPos> where) {
        return BLOCKS.nobody(world3, who, where);
    }

    private static MobEntity angryIn(ServerWorld world3, BlockPos where) {
        List angry2 = world3.getEntitiesByClass(MobEntity.class, new Box(where), who2 -> who2.isAlive() && Enemies.angry(who2));
        return angry2.isEmpty() ? null : (MobEntity)angry2.get(0);
    }

    private static boolean empty(ServerWorld world3, BlockPos p) {
        return BLOCKS.empty(world3, p);
    }

    private static boolean hard(ServerWorld world3, List<BlockPos> where) {
        return BLOCKS.hard(world3, where);
    }

    private static boolean dry(ServerWorld world3, List<BlockPos> where) {
        return BLOCKS.dry(world3, where);
    }

    private static double time(BoryaEntity who, ServerWorld world3, List<BlockPos> where) {
        return BLOCKS.time(who, world3, where);
    }

    static ItemStack bestFor(BoryaEntity who, BlockState s) {
        return BLOCKS.bestFor(who, s);
    }

    private static int willDrop(BoryaEntity who, ServerWorld world3, List<BlockPos> where) {
        return BLOCKS.willDrop(who, world3, where);
    }

    static int block(BoryaEntity who) {
        return BLOCKS.block(who);
    }

    static boolean diggingOut(BoryaEntity who, ServerWorld world3, BlockPos where, Object whose) {
        return BLOCKS.diggingOut(who, world3, where, whose);
    }

    static boolean setDown2(BoryaEntity who, ServerWorld world3, BlockPos where) {
        return BLOCKS.setDown2(who, world3, where);
    }

    static void layHim(BoryaEntity who, BlockPos where, Direction along) {
        who.stop();
        who.setVelocity(Vec3d.ZERO);
        who.refreshPositionAndAngles((double)where.getX() + 0.5, where.getY(), (double)where.getZ() + 0.5, along.asRotation(), 0.0f);
        who.setBodyYaw(along.asRotation());
        who.setHeadYaw(along.asRotation());
    }

    static boolean opens2(BoryaEntity who, ServerWorld world3, Object whose) {
        return reopen(who.burrowOpens(), who::ownsBurrowBlock, who::burrowOpens, p -> diggingOut(who, world3, p, whose));
    }
}
