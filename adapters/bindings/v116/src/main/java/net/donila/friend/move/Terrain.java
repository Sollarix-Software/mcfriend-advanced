package net.donila.friend.move;

import net.donila.friend.module.SecurityCraftProtection;
import net.minecraft.block.AbstractPressurePlateBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.AbstractButtonBlock;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.InfestedBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.fluid.FluidState;
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.FluidTags;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

public final class Terrain {
    public static final int FALLING_STACK = TerrainRules.FALLING_STACK;
    public static final double SLIPPERY = TerrainRules.SLIPPERY;
    static final TerrainRules<BlockView, BlockPos, BlockState, Direction, ?, ?> RULES = new Native();

    private static final class Native extends TerrainRules<BlockView, BlockPos, BlockState, Direction, VoxelShape, Box> {
        @Override BlockState state(BlockView level, BlockPos pos) { return level.getBlockState(pos); }
        @Override int x(BlockPos p) { return p.getX(); }
        @Override int y(BlockPos p) { return p.getY(); }
        @Override int z(BlockPos p) { return p.getZ(); }
        @Override BlockPos shift(BlockPos p, int dx, int dy, int dz) { return p.add(dx, dy, dz); }
        @Override BlockPos vertical(BlockPos p, int dy) { return p.up(dy); }
        @Override BlockPos beside(BlockPos p, Direction side) { return p.offset(side); }
        @Override Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
        @Override boolean air(BlockState state) { return state.isAir(); }
        @Override boolean trap(BlockState state) { return SecurityCraftProtection.trap(state.getBlock()); }
        @Override boolean hazard(BlockView level, BlockPos pos, BlockState state) { return false; }
        @Override boolean stonePlate(BlockState state) { return state.isOf(Blocks.STONE_PRESSURE_PLATE); }
        @Override boolean fluid(BlockState state) { return !state.getFluidState().isEmpty(); }
        @Override boolean dry(BlockView level, BlockPos pos) { return level.getFluidState(pos).isEmpty(); }
        @Override double waterHeight(BlockView level, BlockPos pos) { return level.getFluidState(pos).getHeight(level, pos); }
        @Override boolean runningWater(BlockState state) { return state.getFluidState().isIn(FluidTags.WATER) && !state.getFluidState().isStill(); }
        @Override boolean runningAbove(BlockView level, BlockPos pos) { FluidState f = level.getFluidState(pos); return f.isIn(FluidTags.WATER) && !f.isStill(); }
        @Override boolean source(BlockState state) { return state.getFluidState().isStill(); }
        @Override boolean falling(BlockState state) { return state.getBlock() instanceof FallingBlock; }
        @Override boolean fallsThrough(BlockState state) { return FallingBlock.canFallThrough(state); }
        @Override boolean fragile(BlockState state) { return state.isOf(Blocks.ICE) || state.getBlock() instanceof InfestedBlock; }
        @Override double friction(BlockState state) { return state.getBlock().getSlipperiness(); }
        @Override boolean lever(BlockState state) { return state.getBlock() instanceof LeverBlock; }
        @Override boolean button(BlockState state) { return state.getBlock() instanceof AbstractButtonBlock; }
        @Override boolean tnt(BlockState state) { return state.isOf(Blocks.TNT); }
        @Override double horizontalSquared(BlockView level, BlockPos pos) { Vec3d v = Terrain.sweep(level, pos); return v.x * v.x + v.z * v.z; }
        @Override VoxelShape shape(BlockState state, BlockView level, BlockPos pos) { return state.getCollisionShape(level, pos); }
        @Override boolean empty(VoxelShape shape) { return shape.isEmpty(); }
        @Override double high(VoxelShape shape) { return shape.getMax(Direction.Axis.Y); }
        @Override double wide(VoxelShape shape) { return shape.getMax(Direction.Axis.X) - shape.getMin(Direction.Axis.X); }
        @Override double depth(VoxelShape shape) { return shape.getMax(Direction.Axis.Z) - shape.getMin(Direction.Axis.Z); }
        @Override Iterable<Box> boxes(VoxelShape shape) { return shape.getBoundingBoxes(); }
        @Override double maxY(Box part) { return part.maxY; }
        @Override double maxX(Box part) { return part.maxX; }
        @Override double minX(Box part) { return part.minX; }
        @Override double maxZ(Box part) { return part.maxZ; }
        @Override double minZ(Box part) { return part.minZ; }
        @Override int dx(Direction side) { return side.getOffsetX(); }
        @Override int dz(Direction side) { return side.getOffsetZ(); }
        @Override double minSide(VoxelShape shape, Direction side) { return shape.getMin(side.rotateYClockwise().getAxis()); }
        @Override double maxSide(VoxelShape shape, Direction side) { return shape.getMax(side.rotateYClockwise().getAxis()); }
        @Override double minAlong(VoxelShape shape, Direction side) { return shape.getMin(side.getAxis()); }
        @Override double maxAlong(VoxelShape shape, Direction side) { return shape.getMax(side.getAxis()); }
        @Override boolean forward(Direction side) { return side.getDirection() == Direction.AxisDirection.POSITIVE; }
        @Override boolean litCampfire(BlockState state) { return Terrain.litCampfire(state); }
        @Override boolean unknown(BlockState state) { return Terrain.unknown(state); }
        @Override boolean wet(BlockView level, BlockPos pos) { return Terrain.wet(level, pos); }
        @Override boolean wet(BlockState state) { return Terrain.wet(state); }
        @Override boolean burning(BlockView level, BlockPos pos) { return Terrain.burning(level, pos); }
        @Override boolean natural(BlockState state) { return Terrain.natural(state); }
        @Override boolean climbable(BlockView level, BlockPos pos) { return Terrain.climbable(level, pos); }
        @Override boolean climbable(BlockState state) { return Terrain.climbable(state); }
        @Override double top(BlockView level, BlockPos pos) { return Terrain.top(level, pos); }
        @Override double top(BlockView level, BlockPos pos, BlockState state) { return Terrain.top(level, pos, state); }
        @Override double bottom(BlockView level, BlockPos pos, BlockState state) { return Terrain.bottom(level, pos, state); }
        @Override boolean openableDoor(BlockState state) { return Terrain.openableDoor(state); }
        @Override boolean doorBlock(BlockState state) { return state.getBlock() instanceof DoorBlock; }
        @Override boolean openableGate(BlockState state) { return Terrain.openableGate(state); }
        @Override boolean shutGate(BlockView level, BlockPos pos) { return Terrain.shutGate(level, pos); }
        @Override boolean plate(BlockState state) { return Terrain.plate(state); }
        @Override BlockPos doorTwin(BlockView level, BlockPos pos) { return Terrain.doorTwin(level, pos); }
        @Override boolean shut(BlockState state) { return Terrain.shut(state); }
        @Override boolean hurts(BlockState state) { return Terrain.hurts(state); }
        @Override boolean burns(BlockState state) { return Terrain.burns(state); }
        @Override boolean contactDanger(BlockState state) { return Terrain.contactDanger(state); }
        @Override boolean floorDanger(BlockState state) { return Terrain.floorDanger(state); }
    }

    private Terrain() {
    }

    public static boolean passable(BlockView level, BlockPos pos) {
        return RULES.passable(level, pos);
    }

    public static boolean passable(BlockView level, BlockPos pos, BlockState state) {
        return RULES.passable(level, pos, state);
    }

    public static boolean fits(BlockView level, BlockPos feet, double height) {
        return RULES.fits(level, feet, height);
    }

    public static boolean fits(BlockView level, BlockPos feet, double height, BlockState state) {
        return RULES.fits(level, feet, height, state);
    }

    public static boolean litCampfire(BlockState state) {
        return state.getBlock() instanceof CampfireBlock && (Boolean)state.get((Property)CampfireBlock.LIT) != false;
    }

    public static boolean enters(BlockView level, BlockPos feet, double head) {
        return RULES.enters(level, feet, head);
    }

    public static boolean enters(BlockView level, BlockPos feet, double head, BlockState feetState) {
        return RULES.enters(level, feet, head, feetState);
    }

    public static double footHeight(BlockView level, BlockPos feet) {
        return RULES.footHeight(level, feet);
    }

    public static double footHeight(BlockView level, BlockPos feet, BlockState state) {
        return RULES.footHeight(level, feet, state);
    }

    public static boolean supported(BlockView level, BlockPos feet) {
        return RULES.supported(level, feet);
    }

    public static boolean unknown(BlockState state) {
        return state.isOf(Blocks.BARRIER);
    }

    public static boolean supported(BlockView level, BlockPos feet, BlockState state) {
        return RULES.supported(level, feet, state);
    }

    public static boolean clearBand(BlockView level, BlockPos column, double low, double high) {
        return RULES.clearBand(level, column, low, high);
    }

    public static boolean intrudes(BlockView level, BlockPos cell, double low, double high) {
        return RULES.intrudes(level, cell, low, high);
    }

    public static BlockPos footing(BlockView level, BlockPos pos, double height) {
        return RULES.footing(level, pos, height);
    }

    public static boolean standable(BlockView level, BlockPos feet, double height) {
        return RULES.standable(level, feet, height);
    }

    public static boolean standable(BlockView level, BlockPos feet, double height, BlockState state) {
        return RULES.standable(level, feet, height, state);
    }

    public static boolean underTrickle(BlockView level, BlockPos feet, BlockState state) {
        return RULES.underTrickle(level, feet, state);
    }

    public static boolean wet(BlockView level, BlockPos pos) {
        return level.getFluidState(pos).isIn(FluidTags.WATER);
    }

    public static boolean wet(BlockState state) {
        return state.getFluidState().isIn(FluidTags.WATER);
    }

    public static boolean flowing(BlockView level, BlockPos pos) {
        return RULES.flowing(level, pos);
    }

    public static Vec3d sweep(BlockView level, BlockPos pos) {
        FluidState fluid = level.getFluidState(pos);
        if (!fluid.isIn(FluidTags.WATER) || fluid.isStill()) {
            return Vec3d.ZERO;
        }
        Vec3d flow = fluid.getVelocity(level, pos);
        return new Vec3d(flow.x, 0.0, flow.z);
    }

    public static boolean burning(BlockView level, BlockPos pos) {
        return level.getFluidState(pos).isIn(FluidTags.LAVA);
    }

    public static boolean surface(BlockView level, BlockPos pos) {
        return RULES.surface(level, pos);
    }

    public static boolean pocket(BlockView level, BlockPos feet) {
        return RULES.pocket(level, feet);
    }

    public static boolean natural(BlockState state) {
        return (state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.COARSE_DIRT) || state.isOf(Blocks.PODZOL) || state.isOf(Blocks.MYCELIUM)) || state.getBlock().isIn(BlockTags.SAND) || state.getBlock().isIn(BlockTags.BASE_STONE_OVERWORLD) || state.getBlock().isIn(BlockTags.BASE_STONE_NETHER) || state.getBlock().isIn(BlockTags.LEAVES) || (state.isOf(Blocks.SNOW) || state.isOf(Blocks.SNOW_BLOCK)) || state.isOf(Blocks.GRAVEL) || state.isOf(Blocks.CLAY);
    }

    public static boolean leaky(BlockView level, BlockPos pos, BlockState state) {
        return RULES.leaky(level, pos, state);
    }

    public static boolean climbable(BlockView level, BlockPos pos) {
        return Terrain.climbable(level.getBlockState(pos));
    }

    public static boolean slippery(BlockView level, BlockPos feet) {
        return RULES.slippery(level, feet);
    }

    public static boolean climbable(BlockState state) {
        return state.getBlock().isIn(BlockTags.CLIMBABLE);
    }

    public static boolean climbTop(BlockView level, BlockPos pos) {
        return RULES.climbTop(level, pos);
    }

    public static boolean climbFoot(BlockView level, BlockPos pos) {
        return RULES.climbFoot(level, pos);
    }

    public static boolean climbSafe(BlockView level, BlockPos pos) {
        return RULES.climbSafe(level, pos);
    }

    public static boolean hanging(BlockView level, BlockPos pos) {
        return RULES.hanging(level, pos);
    }

    public static BlockPos support(BlockView level, BlockPos feet) {
        return RULES.support(level, feet);
    }

    public static double edgeHeight(BlockView level, BlockPos pos, Direction from) {
        return RULES.edgeHeight(level, pos, from);
    }

    public static double supportReach(BlockView level, BlockPos pos, double ux, double uz, double top) {
        return RULES.supportReach(level, pos, ux, uz, top);
    }

    public static double footingReach(BlockView level, BlockPos feet, double ux, double uz) {
        return RULES.footingReach(level, feet, ux, uz);
    }

    public static double supportReach(BlockView level, BlockPos pos, double ux, double uz) {
        return RULES.supportReach(level, pos, ux, uz);
    }

    static double top(BlockView level, BlockPos pos) {
        return Terrain.top(level, pos, level.getBlockState(pos));
    }

    private static double top(BlockView level, BlockPos pos, BlockState state) {
        if (state.isAir()) {
            return 0.0;
        }
        VoxelShape shape = state.getCollisionShape(level, pos);
        return shape.isEmpty() ? 0.0 : shape.getMax(Direction.Axis.Y);
    }

    private static double bottom(BlockView level, BlockPos pos, BlockState state) {
        if (state.isAir()) {
            return Double.MAX_VALUE;
        }
        VoxelShape shape = state.getCollisionShape(level, pos);
        return shape.isEmpty() ? Double.MAX_VALUE : shape.getMin(Direction.Axis.Y);
    }

    public static boolean openableDoor(BlockState state) {
        if (SecurityCraftProtection.protectedObject(state.getBlock())) return false;
        return state.getBlock() instanceof DoorBlock && DoorBlock.isWoodenDoor(state);
    }

    public static boolean door(BlockView level, BlockPos pos) {
        return RULES.door(level, pos);
    }

    public static boolean openableGate(BlockState state) {
        if (SecurityCraftProtection.protectedObject(state.getBlock())) return false;
        return state.getBlock() instanceof FenceGateBlock;
    }

    public static boolean shutGate(BlockView level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return Terrain.openableGate(state) && (Boolean)state.get((Property)FenceGateBlock.OPEN) == false;
    }

    public static BlockPos mechPos(BlockView level, BlockPos door, BlockPos from) {
        return RULES.mechPos(level, door, from);
    }

    public static boolean tntBelow(BlockView level, BlockPos plate) {
        return RULES.tntBelow(level, plate);
    }

    public static boolean plate(BlockState state) {
        return state.getBlock() instanceof AbstractPressurePlateBlock;
    }

    public static boolean mechNear(BlockView level, BlockPos door) {
        return RULES.mechNear(level, door);
    }

    public static boolean mechanism(BlockState state) {
        return RULES.mechanism(state);
    }

    public static BlockPos doorTwin(BlockView level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock)) {
            return null;
        }
        return state.get((Property)DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.up() : pos.down();
    }

    public static boolean shut(BlockState state) {
        return state.getBlock() instanceof DoorBlock && (Boolean)state.get((Property)DoorBlock.OPEN) == false;
    }

    public static boolean doorBars(BlockView level, BlockPos cell, Direction side, boolean entering, double width) {
        return RULES.doorBars(level, cell, side, entering, width);
    }

    public static boolean narrow(BlockView level, BlockPos pos) {
        return RULES.narrow(level, pos);
    }

    public static boolean uneven(BlockView level, BlockPos pos) {
        return RULES.uneven(level, pos);
    }

    private static boolean hurts(BlockState state) {
        if (SecurityCraftProtection.trap(state.getBlock())) return true;
        return state.isOf(Blocks.COBWEB) || state.isOf(Blocks.SWEET_BERRY_BUSH) || state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE) || state.isOf(Blocks.CACTUS) || state.isOf(Blocks.WITHER_ROSE) || Terrain.litCampfire(state) || state.isOf(Blocks.END_PORTAL) || state.isOf(Blocks.NETHER_PORTAL) || state.isOf(Blocks.BUBBLE_COLUMN);
    }

    public static boolean wounded(BlockView level, BlockPos cell) {
        return RULES.wounded(level, cell);
    }

    public static boolean painIn(BlockView level, BlockPos cell) {
        return RULES.painIn(level, cell);
    }

    public static boolean painUnder(BlockView level, BlockPos under) {
        return RULES.painUnder(level, under);
    }

    public static boolean painStands(BlockView level, BlockPos feet) {
        return RULES.painStands(level, feet);
    }

    public static boolean byThorns(BlockView level, BlockPos feet) {
        return RULES.byThorns(level, feet);
    }

    private static boolean burns(BlockState state) {
        return state.isOf(Blocks.MAGMA_BLOCK) || state.isOf(Blocks.CAMPFIRE) || state.isOf(Blocks.SOUL_CAMPFIRE) || state.isOf(Blocks.CACTUS) || state.isOf(Blocks.HONEY_BLOCK);
    }
    private static boolean contactDanger(BlockState state) {
        return state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE) || state.isOf(Blocks.CACTUS) || state.isOf(Blocks.SWEET_BERRY_BUSH) || state.isOf(Blocks.WITHER_ROSE) || Terrain.litCampfire(state);
    }
    private static boolean floorDanger(BlockState state) {
        return state.isOf(Blocks.MAGMA_BLOCK) || state.isOf(Blocks.CACTUS) || Terrain.litCampfire(state);
    }
}
