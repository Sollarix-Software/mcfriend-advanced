package net.donila.friend.move;

import net.donila.friend.module.SecurityCraftProtection;
import net.donila.friend.module.CreateTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.core.Direction.Plane;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Terrain {
    public static final int FALLING_STACK = TerrainRules.FALLING_STACK;
    public static final double SLIPPERY = TerrainRules.SLIPPERY;
    static final TerrainRules<BlockGetter, BlockPos, BlockState, Direction, ?, ?> RULES = new Native();

    private static final class Native extends TerrainRules<BlockGetter, BlockPos, BlockState, Direction, VoxelShape, AABB> {
        @Override BlockState state(BlockGetter level, BlockPos pos) { return level.getBlockState(pos); }
        @Override int x(BlockPos p) { return p.getX(); }
        @Override int y(BlockPos p) { return p.getY(); }
        @Override int z(BlockPos p) { return p.getZ(); }
        @Override BlockPos shift(BlockPos p, int dx, int dy, int dz) { return p.offset(dx, dy, dz); }
        @Override BlockPos vertical(BlockPos p, int dy) { return p.above(dy); }
        @Override BlockPos beside(BlockPos p, Direction side) { return p.relative(side); }
        @Override Iterable<Direction> horizontal() { return Plane.HORIZONTAL; }
        @Override boolean air(BlockState state) { return state.isAir(); }
        @Override boolean trap(BlockState state) { return SecurityCraftProtection.trap(state.getBlock()); }
        @Override boolean hazard(BlockGetter level, BlockPos pos, BlockState state) { return CreateTerrain.dangerous(level, pos, state); }
        @Override boolean stonePlate(BlockState state) { return state.is(Blocks.STONE_PRESSURE_PLATE); }
        @Override boolean fluid(BlockState state) { return !state.getFluidState().isEmpty(); }
        @Override boolean dry(BlockGetter level, BlockPos pos) { return level.getFluidState(pos).isEmpty(); }
        @Override double waterHeight(BlockGetter level, BlockPos pos) { return level.getFluidState(pos).getHeight(level, pos); }
        @Override boolean runningWater(BlockState state) { return state.getFluidState().is(FluidTags.WATER) && !state.getFluidState().isSource(); }
        @Override boolean runningAbove(BlockGetter level, BlockPos pos) { FluidState f = level.getFluidState(pos); return f.is(FluidTags.WATER) && !f.isSource(); }
        @Override boolean source(BlockState state) { return state.getFluidState().isSource(); }
        @Override boolean falling(BlockState state) { return state.getBlock() instanceof FallingBlock; }
        @Override boolean fallsThrough(BlockState state) { return FallingBlock.isFree(state); }
        @Override boolean fragile(BlockState state) { return state.is(Blocks.ICE) || state.getBlock() instanceof InfestedBlock; }
        @Override double friction(BlockState state) { return state.getBlock().getFriction(); }
        @Override boolean lever(BlockState state) { return state.getBlock() instanceof LeverBlock; }
        @Override boolean button(BlockState state) { return state.getBlock() instanceof ButtonBlock; }
        @Override boolean tnt(BlockState state) { return state.is(Blocks.TNT); }
        @Override double horizontalSquared(BlockGetter level, BlockPos pos) { Vec3 v = Terrain.sweep(level, pos); return v.x * v.x + v.z * v.z; }
        @Override VoxelShape shape(BlockState state, BlockGetter level, BlockPos pos) { return state.getCollisionShape(level, pos); }
        @Override boolean empty(VoxelShape shape) { return shape.isEmpty(); }
        @Override double high(VoxelShape shape) { return shape.max(Axis.Y); }
        @Override double wide(VoxelShape shape) { return shape.max(Axis.X) - shape.min(Axis.X); }
        @Override double depth(VoxelShape shape) { return shape.max(Axis.Z) - shape.min(Axis.Z); }
        @Override Iterable<AABB> boxes(VoxelShape shape) { return shape.toAabbs(); }
        @Override double maxY(AABB part) { return part.maxY; }
        @Override double maxX(AABB part) { return part.maxX; }
        @Override double minX(AABB part) { return part.minX; }
        @Override double maxZ(AABB part) { return part.maxZ; }
        @Override double minZ(AABB part) { return part.minZ; }
        @Override int dx(Direction side) { return side.getStepX(); }
        @Override int dz(Direction side) { return side.getStepZ(); }
        @Override double minSide(VoxelShape shape, Direction side) { return shape.min(side.getClockWise().getAxis()); }
        @Override double maxSide(VoxelShape shape, Direction side) { return shape.max(side.getClockWise().getAxis()); }
        @Override double minAlong(VoxelShape shape, Direction side) { return shape.min(side.getAxis()); }
        @Override double maxAlong(VoxelShape shape, Direction side) { return shape.max(side.getAxis()); }
        @Override boolean forward(Direction side) { return side.getAxisDirection() == AxisDirection.POSITIVE; }
        @Override boolean litCampfire(BlockState state) { return Terrain.litCampfire(state); }
        @Override boolean unknown(BlockState state) { return Terrain.unknown(state); }
        @Override boolean wet(BlockGetter level, BlockPos pos) { return Terrain.wet(level, pos); }
        @Override boolean wet(BlockState state) { return Terrain.wet(state); }
        @Override boolean burning(BlockGetter level, BlockPos pos) { return Terrain.burning(level, pos); }
        @Override boolean natural(BlockState state) { return Terrain.natural(state); }
        @Override boolean climbable(BlockGetter level, BlockPos pos) { return Terrain.climbable(level, pos); }
        @Override boolean climbable(BlockState state) { return Terrain.climbable(state); }
        @Override double top(BlockGetter level, BlockPos pos) { return Terrain.top(level, pos); }
        @Override double top(BlockGetter level, BlockPos pos, BlockState state) { return Terrain.top(level, pos, state); }
        @Override double bottom(BlockGetter level, BlockPos pos, BlockState state) { return Terrain.bottom(level, pos, state); }
        @Override boolean openableDoor(BlockState state) { return Terrain.openableDoor(state); }
        @Override boolean doorBlock(BlockState state) { return state.getBlock() instanceof DoorBlock; }
        @Override boolean openableGate(BlockState state) { return Terrain.openableGate(state); }
        @Override boolean shutGate(BlockGetter level, BlockPos pos) { return Terrain.shutGate(level, pos); }
        @Override boolean plate(BlockState state) { return Terrain.plate(state); }
        @Override BlockPos doorTwin(BlockGetter level, BlockPos pos) { return Terrain.doorTwin(level, pos); }
        @Override boolean shut(BlockState state) { return Terrain.shut(state); }
        @Override boolean hurts(BlockState state) { return Terrain.hurts(state); }
        @Override boolean burns(BlockState state) { return Terrain.burns(state); }
        @Override boolean contactDanger(BlockState state) { return Terrain.contactDanger(state); }
        @Override boolean floorDanger(BlockState state) { return Terrain.floorDanger(state); }
    }

    private Terrain() {
    }

    public static boolean passable(BlockGetter level, BlockPos pos) {
        return RULES.passable(level, pos);
    }

    public static boolean passable(BlockGetter level, BlockPos pos, BlockState state) {
        return RULES.passable(level, pos, state);
    }

    public static boolean fits(BlockGetter level, BlockPos feet, double height) {
        return RULES.fits(level, feet, height);
    }

    public static boolean fits(BlockGetter level, BlockPos feet, double height, BlockState state) {
        return RULES.fits(level, feet, height, state);
    }

    public static boolean litCampfire(BlockState state) {
        return state.getBlock() instanceof CampfireBlock && (Boolean)state.getValue(CampfireBlock.LIT);
    }

    public static boolean enters(BlockGetter level, BlockPos feet, double head) {
        return RULES.enters(level, feet, head);
    }

    public static boolean enters(BlockGetter level, BlockPos feet, double head, BlockState feetState) {
        return RULES.enters(level, feet, head, feetState);
    }

    public static double footHeight(BlockGetter level, BlockPos feet) {
        return RULES.footHeight(level, feet);
    }

    public static double footHeight(BlockGetter level, BlockPos feet, BlockState state) {
        return RULES.footHeight(level, feet, state);
    }

    public static boolean supported(BlockGetter level, BlockPos feet) {
        return RULES.supported(level, feet);
    }

    public static boolean unknown(BlockState state) {
        return state.is(Blocks.BARRIER);
    }

    public static boolean supported(BlockGetter level, BlockPos feet, BlockState state) {
        return RULES.supported(level, feet, state);
    }

    public static boolean clearBand(BlockGetter level, BlockPos column, double low, double high) {
        return RULES.clearBand(level, column, low, high);
    }

    public static boolean intrudes(BlockGetter level, BlockPos cell, double low, double high) {
        return RULES.intrudes(level, cell, low, high);
    }

    public static BlockPos footing(BlockGetter level, BlockPos pos, double height) {
        return RULES.footing(level, pos, height);
    }

    public static boolean standable(BlockGetter level, BlockPos feet, double height) {
        return RULES.standable(level, feet, height);
    }

    public static boolean standable(BlockGetter level, BlockPos feet, double height, BlockState state) {
        return RULES.standable(level, feet, height, state);
    }

    public static boolean underTrickle(BlockGetter level, BlockPos feet, BlockState state) {
        return RULES.underTrickle(level, feet, state);
    }

    public static boolean wet(BlockGetter level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    public static boolean wet(BlockState state) {
        return state.getFluidState().is(FluidTags.WATER);
    }

    public static boolean flowing(BlockGetter level, BlockPos pos) {
        return RULES.flowing(level, pos);
    }

    public static Vec3 sweep(BlockGetter level, BlockPos pos) {
        FluidState fluid = level.getFluidState(pos);
        if (fluid.is(FluidTags.WATER) && !fluid.isSource()) {
            Vec3 flow = fluid.getFlow(level, pos);
            return new Vec3(flow.x, 0.0, flow.z);
        } else {
            return Vec3.ZERO;
        }
    }

    public static boolean burning(BlockGetter level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.LAVA);
    }

    public static boolean surface(BlockGetter level, BlockPos pos) {
        return RULES.surface(level, pos);
    }

    public static boolean pocket(BlockGetter level, BlockPos feet) {
        return RULES.pocket(level, feet);
    }

    public static boolean natural(BlockState state) {
        return state.is(BlockTags.DIRT)
            || state.is(BlockTags.SAND)
            || state.is(BlockTags.BASE_STONE_OVERWORLD)
            || state.is(BlockTags.BASE_STONE_NETHER)
            || state.is(BlockTags.LEAVES)
            || state.is(BlockTags.SNOW)
            || state.is(Blocks.GRAVEL)
            || state.is(Blocks.CLAY);
    }

    public static boolean leaky(BlockGetter level, BlockPos pos, BlockState state) {
        return RULES.leaky(level, pos, state);
    }

    public static boolean climbable(BlockGetter level, BlockPos pos) {
        return climbable(level.getBlockState(pos));
    }

    public static boolean slippery(BlockGetter level, BlockPos feet) {
        return RULES.slippery(level, feet);
    }

    public static boolean climbable(BlockState state) {
        return state.is(BlockTags.CLIMBABLE);
    }

    public static boolean climbTop(BlockGetter level, BlockPos pos) {
        return RULES.climbTop(level, pos);
    }

    public static boolean climbFoot(BlockGetter level, BlockPos pos) {
        return RULES.climbFoot(level, pos);
    }

    public static boolean climbSafe(BlockGetter level, BlockPos pos) {
        return RULES.climbSafe(level, pos);
    }

    public static boolean hanging(BlockGetter level, BlockPos pos) {
        return RULES.hanging(level, pos);
    }

    public static BlockPos support(BlockGetter level, BlockPos feet) {
        return RULES.support(level, feet);
    }

    public static double edgeHeight(BlockGetter level, BlockPos pos, Direction from) {
        return RULES.edgeHeight(level, pos, from);
    }

    public static double supportReach(BlockGetter level, BlockPos pos, double ux, double uz, double top) {
        return RULES.supportReach(level, pos, ux, uz, top);
    }

    public static double footingReach(BlockGetter level, BlockPos feet, double ux, double uz) {
        return RULES.footingReach(level, feet, ux, uz);
    }

    public static double supportReach(BlockGetter level, BlockPos pos, double ux, double uz) {
        return RULES.supportReach(level, pos, ux, uz);
    }

    static double top(BlockGetter level, BlockPos pos) {
        return top(level, pos, level.getBlockState(pos));
    }

    private static double top(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.isAir()) {
            return 0.0;
        }

        VoxelShape shape = state.getCollisionShape(level, pos);
        if (CreateTerrain.partial(state)) {
            double highest = 0.0;
            for (AABB part : shape.toAabbs()) {
                if (CreateTerrain.coversCenter(part)) highest = Math.max(highest, part.maxY);
            }
            return highest;
        }
        return shape.isEmpty() ? 0.0 : shape.max(Axis.Y);
    }

    private static double bottom(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.isAir()) {
            return Double.MAX_VALUE;
        }

        VoxelShape shape = state.getCollisionShape(level, pos);
        if (CreateTerrain.partial(state)) {
            double lowest = Double.MAX_VALUE;
            for (AABB part : shape.toAabbs()) {
                if (CreateTerrain.coversCenter(part)) lowest = Math.min(lowest, part.minY);
            }
            return lowest;
        }
        return shape.isEmpty() ? Double.MAX_VALUE : shape.min(Axis.Y);
    }

    public static boolean openableDoor(BlockState state) {
        if (SecurityCraftProtection.protectedObject(state.getBlock())) return false;
        return state.getBlock() instanceof DoorBlock && DoorBlock.isWoodenDoor(state);
    }

    public static boolean door(BlockGetter level, BlockPos pos) {
        return RULES.door(level, pos);
    }

    public static boolean openableGate(BlockState state) {
        if (SecurityCraftProtection.protectedObject(state.getBlock())) return false;
        return state.getBlock() instanceof FenceGateBlock;
    }

    public static boolean shutGate(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return openableGate(state) && !(Boolean)state.getValue(FenceGateBlock.OPEN);
    }

    public static BlockPos mechPos(BlockGetter level, BlockPos door, BlockPos from) {
        return RULES.mechPos(level, door, from);
    }

    public static boolean tntBelow(BlockGetter level, BlockPos plate) {
        return RULES.tntBelow(level, plate);
    }

    public static boolean plate(BlockState state) {
        return state.getBlock() instanceof BasePressurePlateBlock;
    }

    public static boolean mechNear(BlockGetter level, BlockPos door) {
        return RULES.mechNear(level, door);
    }

    public static boolean mechanism(BlockState state) {
        return RULES.mechanism(state);
    }

    public static BlockPos doorTwin(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock)) {
            return null;
        } else {
            return state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
        }
    }

    public static boolean shut(BlockState state) {
        return state.getBlock() instanceof DoorBlock && !(Boolean)state.getValue(DoorBlock.OPEN);
    }

    public static boolean doorBars(BlockGetter level, BlockPos cell, Direction side, boolean entering, double width) {
        return RULES.doorBars(level, cell, side, entering, width);
    }

    public static boolean narrow(BlockGetter level, BlockPos pos) {
        return RULES.narrow(level, pos);
    }

    public static boolean uneven(BlockGetter level, BlockPos pos) {
        return RULES.uneven(level, pos);
    }

    private static boolean hurts(BlockState state) {
        if (SecurityCraftProtection.trap(state.getBlock())) return true;
        return state.is(Blocks.COBWEB)
            || state.is(Blocks.BIG_DRIPLEAF)
            || state.is(Blocks.SWEET_BERRY_BUSH)
            || state.is(Blocks.POWDER_SNOW)
            || state.is(Blocks.FIRE)
            || state.is(Blocks.SOUL_FIRE)
            || state.is(Blocks.CACTUS)
            || state.is(Blocks.WITHER_ROSE)
            || litCampfire(state)
            || state.is(Blocks.END_PORTAL)
            || state.is(Blocks.NETHER_PORTAL)
            || state.is(Blocks.BUBBLE_COLUMN)
            || state.is(Blocks.POINTED_DRIPSTONE);
    }

    public static boolean wounded(BlockGetter level, BlockPos cell) {
        return RULES.wounded(level, cell);
    }

    public static boolean painIn(BlockGetter level, BlockPos cell) {
        return RULES.painIn(level, cell);
    }

    public static boolean painUnder(BlockGetter level, BlockPos under) {
        return RULES.painUnder(level, under);
    }

    public static boolean painStands(BlockGetter level, BlockPos feet) {
        return RULES.painStands(level, feet);
    }

    public static boolean byThorns(BlockGetter level, BlockPos feet) {
        return RULES.byThorns(level, feet);
    }

    private static boolean burns(BlockState state) {
        return state.is(Blocks.MAGMA_BLOCK)
            || state.is(Blocks.CAMPFIRE)
            || state.is(Blocks.SOUL_CAMPFIRE)
            || state.is(Blocks.CACTUS)
            || state.is(Blocks.HONEY_BLOCK);
    }
    private static boolean contactDanger(BlockState state) {
        return state.is(Blocks.FIRE)
                || state.is(Blocks.SOUL_FIRE)
                || state.is(Blocks.CACTUS)
                || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.WITHER_ROSE)
                || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.POINTED_DRIPSTONE)
                || litCampfire(state);
    }
    private static boolean floorDanger(BlockState state) {
        return state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.CACTUS)
                || state.is(Blocks.POINTED_DRIPSTONE)
                || litCampfire(state);
    }
}
