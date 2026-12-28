package net.donila.friend.task;
import net.donila.friend.platform.PositionText;

import java.util.List;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Zones;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Moves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Burrow extends BurrowPlan<ServerLevel, BlockPos, Direction, Mob> {
    static final BurrowBlocks<ServerLevel,BlockPos,Direction,BlockState,ItemStack> BLOCKS = new BurrowBlocks<ServerLevel,BlockPos,Direction,BlockState,ItemStack>() {
        BlockState state(ServerLevel w,BlockPos p) { return w.getBlockState(p); }
        boolean air(BlockState s) { return s.isAir(); }
        boolean dryState(BlockState s) { return s.getFluidState().isEmpty(); }
        boolean soft(BlockState s) { return s.canBeReplaced(); }
        boolean solid(ServerLevel w,BlockPos p,BlockState s) { return s.isCollisionShapeFullBlock(w,p); }
        boolean blockEntity(ServerLevel w,BlockPos p) { return w.getBlockEntity(p) != null; }
        boolean dryCell(ServerLevel w,BlockPos p) { return w.getFluidState(p).isEmpty(); }
        BlockPos next(BlockPos p,Direction d) { return p.relative(d); }
        Direction[] directions() { return Direction.values(); }
        boolean occupied(ServerLevel w,BlockPos p,BoryaEntity who) { return !w.getEntitiesOfClass(LivingEntity.class, new AABB(p), e -> e != who).isEmpty(); }
        double ticks(ServerLevel w,BlockPos p,BlockState s,ItemStack tool) { return Breaking.ticks(w,p,s,tool); }
        double speed(BlockState s,ItemStack t) { return Breaking.perHardness(s,t,0.0,1.0,true); }
        boolean mines(BlockState s,ItemStack t) { return Breaking.withMines(s,t); }
        boolean toolRequired(BlockState s) { return s.requiresCorrectToolForDrops(); }
        boolean correct(ItemStack t,BlockState s) { return t.isCorrectToolForDrops(s); }
        boolean usable(ItemStack t) { return Moves.canLayWith(t); }
        ItemStack item(BlockState s) { return new ItemStack(s.getBlock().asItem()); }
        ItemStack main(BoryaEntity who) { return who.getMainHandItem(); }
        int size(BoryaEntity who) { return who.bag().getContainerSize(); }
        ItemStack slot(BoryaEntity who,int i) { return who.bag().getItem(i); }
        int count(ItemStack t) { return t.getCount(); }
        float hardness(ServerLevel w,BlockPos p,BlockState s) { return s.getDestroySpeed(w,p); }
        void select(BoryaEntity who,BlockState s) { who.toolFor(s); }
        void face(BoryaEntity who,BlockPos p) { Gaze.eye3(who,ErrandWorld.center(p)); }
        void hit(BoryaEntity who,ServerLevel world3,BlockPos where,BlockState s) {
            Vec3 middle = ErrandWorld.center(where);
            who.swing(InteractionHand.MAIN_HAND);
            SoundType sound = s.getSoundType();
            world3.playSound(null, where, sound.getHitSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
            world3.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), middle.x, middle.y, middle.z, 6, 0.3, 0.3, 0.3, 0.02);
        }
        double duration(ServerLevel w,BlockPos p,BlockState s,BoryaEntity who) { return Breaking.ticksHowOnPrepGround(w,p,s,who); }
        void cracks(BoryaEntity who,ServerLevel w,BlockPos p,int stage) { w.destroyBlockProgress(who.getId(),p,stage); }
        boolean remove(BoryaEntity who,ServerLevel w,BlockPos p) { return w.destroyBlock(p,true,who); }
        void back(BoryaEntity who,BlockPos p) { who.underBack(p); }
        boolean missing(ItemStack t) { return t.isEmpty(); }
        ItemStack none() { return ItemStack.EMPTY; }
        BlockState asBlock(ItemStack t) { return ((BlockItem)t.getItem()).getBlock().defaultBlockState(); }
        boolean set(ServerLevel w,BlockPos p,BlockState s) { return w.setBlock(p,s,3); }
        void remember(BoryaEntity who,BlockPos where,BlockState s) { who.rememberBurrowBlock(where,s); }
        void placed(BoryaEntity who,ServerLevel world3,BlockPos where,BlockState s) {
            world3.playSound(null, where, s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
            world3.gameEvent(GameEvent.BLOCK_PLACE, where, Context.of(who, s));
            who.swing(InteractionHand.MAIN_HAND);
        }
        void spend(ItemStack stack) { stack.shrink(1); }
    };
    private static final BurrowSites<ServerLevel, BlockPos, Direction, Mob> SITES = new Sites();

    private Burrow(Kind kind, BlockPos stand, List<BlockPos> dig, BlockPos bed, Direction along, List<BlockPos> close, List<BlockPos> open) {
        super(SITES, kind, stand, dig, bed, along, close, open);
    }

    static Burrow found(BoryaEntity who, ServerLevel world3) {
        return SITES.find(who, world3, true);
    }

    static Burrow foundWithoutHome(BoryaEntity who, ServerLevel world3) {
        return SITES.find(who, world3, false);
    }

    public static Set<BlockPos> placeHome(BoryaEntity who, ServerLevel world3, double radius) {
        return SITES.placeHome(who, world3, radius);
    }

    static BlockPos middleHome(Set<BlockPos> places) { return SITES.middle(places); }

    private static final class Sites extends BurrowSites<ServerLevel, BlockPos, Direction, Mob> {
        Iterable<Direction> horizontal() { return Plane.HORIZONTAL; }
        Direction[] sides() { return Direction.values(); }
        Direction north() { return Direction.NORTH; }
        Direction opposite(Direction d) { return d.getOpposite(); }
        Direction clockwise(Direction d) { return d.getClockWise(); }
        BlockPos next(BlockPos p, Direction d) { return p.relative(d); }
        BlockPos offset(BlockPos p, int x, int y, int z) { return p.offset(x, y, z); }
        BlockPos feet(BoryaEntity who) { return who.blockPosition(); }
        double distance(BlockPos p, BlockPos q) { return p.distSqr(q); }
        double distance(BlockPos p, BoryaEntity who) { return p.distToCenterSqr(who.position()); }
        double x(BlockPos p) { return p.getX() + 0.5; }
        double z(BlockPos p) { return p.getZ() + 0.5; }

        Burrow create(Kind kind, BlockPos stand, List<BlockPos> dig, BlockPos bed, Direction along, List<BlockPos> close, List<BlockPos> open) {
            return new Burrow(kind, stand.immutable(), dig, bed.immutable(), along, close, open);
        }

        List<BlockPos> inside(ServerLevel world, Zones.Zone zone, BoryaEntity who) {
            return HomeGuess.place2(world, zone, who.getBbHeight());
        }
        boolean door(ServerLevel world, BlockPos p) { return world.getBlockState(p).getBlock() instanceof DoorBlock; }
        BlockPos frozen(BlockPos p) { return p.immutable(); }
        boolean supports(ServerLevel world, BlockPos p) { return world.getBlockState(p).isFaceSturdy(world, p, Direction.UP); }
        int y(BlockPos p) { return p.getY(); }
        String label(BlockPos p) { return PositionText.format(p); }

        boolean empty(ServerLevel world, BlockPos p) { return Burrow.empty(world, p); }
        boolean free(ServerLevel world, BoryaEntity who, List<BlockPos> positions) { return nobody(world, who, positions); }
        boolean hard(ServerLevel world, List<BlockPos> positions) { return Burrow.hard(world, positions); }
        boolean dry(ServerLevel world, List<BlockPos> positions) { return Burrow.dry(world, positions); }
        double cost(BoryaEntity who, ServerLevel world, List<BlockPos> dig) { return Burrow.time(who, world, dig); }
        int drops(BoryaEntity who, ServerLevel world, List<BlockPos> dig) { return willDrop(who, world, dig); }

        boolean walk(BoryaEntity who, BlockPos p) { return who.sendTo(p); }
        boolean air(ServerLevel world, BlockPos p) { return world.getBlockState(p).isAir(); }
        void lay(BoryaEntity who, BlockPos p, Direction d) { layHim(who, p, d); }
        boolean dig(BoryaEntity who, ServerLevel world, BlockPos p, Object owner) { return diggingOut(who, world, p, owner); }
        void remember(BoryaEntity who, List<BlockPos> open, List<BlockPos> close) {
            who.burrowOpens(open);
            who.burrowEntrance(close);
        }
        Mob angry(ServerLevel world, BlockPos p) { return angryIn(world, p); }
        void push(BoryaEntity who, Mob mob) { Bunker.pushOff(who, mob); }
        long time(ServerLevel world) { return world.getGameTime(); }
        void center(BoryaEntity who, BlockPos p) {
            who.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, who.getYRot(), who.getXRot());
            who.setDeltaMovement(Vec3.ZERO);
        }
        boolean intersects(BoryaEntity who, BlockPos p) { return who.getBoundingBox().intersects(new AABB(p)); }
        void align(BoryaEntity who, BlockPos own2) {
            who.moveTo(own2.getX() + 0.5, who.getY(), own2.getZ() + 0.5, who.getYRot(), who.getXRot());
        }
        boolean place(BoryaEntity who, ServerLevel world, BlockPos p) { return setDown2(who, world, p); }
        boolean hurt(BoryaEntity who) { return who.hurtTime > 0; }
    }

    static boolean inGrowth(BoryaEntity who) {
        BlockPos feet = who.blockPosition();
        return who.level().getBlockState(feet).getCollisionShape(who.level(), feet).isEmpty()
            && who.level().getBlockState(feet.above()).getCollisionShape(who.level(), feet.above()).isEmpty();
    }

    private static boolean nobody(ServerLevel world3, BoryaEntity who, List<BlockPos> where) {
        return BLOCKS.nobody(world3, who, where);
    }

    private static Mob angryIn(ServerLevel world3, BlockPos where) {
        List<Mob> angry2 = world3.getEntitiesOfClass(Mob.class, new AABB(where), who2 -> who2.isAlive() && Enemies.angry(who2));
        return angry2.isEmpty() ? null : angry2.get(0);
    }

    private static boolean empty(ServerLevel world3, BlockPos p) {
        return BLOCKS.empty(world3, p);
    }

    private static boolean hard(ServerLevel world3, List<BlockPos> where) {
        return BLOCKS.hard(world3, where);
    }

    private static boolean dry(ServerLevel world3, List<BlockPos> where) {
        return BLOCKS.dry(world3, where);
    }

    private static double time(BoryaEntity who, ServerLevel world3, List<BlockPos> where) {
        return BLOCKS.time(who, world3, where);
    }

    static ItemStack bestFor(BoryaEntity who, BlockState s) {
        return BLOCKS.bestFor(who, s);
    }

    private static int willDrop(BoryaEntity who, ServerLevel world3, List<BlockPos> where) {
        return BLOCKS.willDrop(who, world3, where);
    }

    static int block(BoryaEntity who) {
        return BLOCKS.block(who);
    }

    static boolean diggingOut(BoryaEntity who, ServerLevel world3, BlockPos where, Object whose) {
        return BLOCKS.diggingOut(who, world3, where, whose);
    }

    static boolean setDown2(BoryaEntity who, ServerLevel world3, BlockPos where) {
        return BLOCKS.setDown2(who, world3, where);
    }

    static void layHim(BoryaEntity who, BlockPos where, Direction along) {
        who.stop();
        who.setDeltaMovement(Vec3.ZERO);
        who.moveTo(where.getX() + 0.5, where.getY(), where.getZ() + 0.5, along.toYRot(), 0.0F);
        who.setYBodyRot(along.toYRot());
        who.setYHeadRot(along.toYRot());
    }

    static boolean opens2(BoryaEntity who, ServerLevel world3, Object whose) {
        return reopen(who.burrowOpens(), who::ownsBurrowBlock, who::burrowOpens, p -> diggingOut(who, world3, p, whose));
    }
}
