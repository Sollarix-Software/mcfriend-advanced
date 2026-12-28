package net.donila.friend.move;
import net.minecraft.block.OreBlock;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Carved;
import net.donila.friend.move.Danger;
import net.donila.friend.move.Move;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Tools;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.EmptyBlockView;

public final class Moves extends MovementPhysics {
    private static final NativeSteps STEPS = new NativeSteps();

    private static final class NativeSteps extends StepSearch<BlockView, BlockPos, Direction, BlockState, Vec3d, BlockPos.Mutable> {
        @Override Iterable<Direction> horizontal() {
            return Direction.Type.HORIZONTAL;
        }
        @Override Direction clockwise(Direction side) {
            return side.rotateYClockwise();
        }
        @Override Direction opposite(Direction side) {
            return side.getOpposite();
        }
        @Override BlockPos adjacent(BlockPos p, Direction side) {
            return p.offset(side);
        }
        @Override BlockPos above(BlockPos p) {
            return p.up();
        }
        @Override BlockPos below(BlockPos p, int depth) {
            return p.down(depth);
        }
        @Override BlockPos pos(int x, int y, int z) {
            return new BlockPos(x, y, z);
        }
        @Override BlockPos offset(BlockPos p, int dx, int dz) {
            return p.add(dx, 0, dz);
        }
        @Override int x(BlockPos p) {
            return p.getX();
        }
        @Override int y(BlockPos p) {
            return p.getY();
        }
        @Override int z(BlockPos p) {
            return p.getZ();
        }
        @Override BlockPos to(Move move) {
            return move.to();
        }
        @Override BlockPos origin(Move move) {
            return move.from();
        }
        @Override Move move(BlockPos from, BlockPos to, double cost, Move.Kind kind) {
            return new Move(from, to, cost, kind);
        }
        @Override Move breaking(Move move, List<BlockPos> blocks) {
            return move.breaking(blocks);
        }
        @Override BlockView carved(BlockView level, Set<BlockPos> blocks) {
            return new Carved(level, blocks);
        }
        @Override BlockState state(BlockView level, BlockPos cell) {
            return level.getBlockState(cell);
        }
        @Override boolean leaves(BlockView level, BlockPos cell) {
            return level.getBlockState(cell).isIn(BlockTags.LEAVES);
        }
        @Override boolean trickle(BlockView level, BlockPos cell) {
            return Terrain.underTrickle(level, cell, level.getBlockState(cell));
        }
        @Override Vec3d sweep(BlockView level, BlockPos p) {
            return Terrain.sweep(level, p);
        }
        @Override Vec3d add(Vec3d a, Vec3d b) {
            return a.add(b);
        }
        @Override double flowX(Vec3d v) {
            return v.x;
        }
        @Override double flowZ(Vec3d v) {
            return v.z;
        }
        @Override double length(Vec3d v) {
            return v.length();
        }
        @Override double lengthSquared(Vec3d v) {
            return v.lengthSquared();
        }
        @Override boolean clearStep(BlockView level, BlockPos from, BlockPos to, double floor, double height, double width) {
            return true;
        }
        @Override TerrainRules<BlockView, BlockPos, BlockState, Direction, ?, ?> terrain() { return Terrain.RULES; }
        @Override boolean waterFluid(BlockView level, BlockPos p) {
            return level.getFluidState(p).getFluid().matchesType(Fluids.WATER);
        }
        @Override boolean still(BlockView level, BlockPos p) { return level.getFluidState(p).isStill(); }
        @Override boolean solid(BlockView level, BlockPos p) {
            return !level.getBlockState(p).getCollisionShape(level, p).isEmpty();
        }
        @Override BlockPos.Mutable cursor() { return new BlockPos.Mutable(); }
        @Override void set(BlockPos.Mutable cell, int x, int y, int z) { cell.set(x, y, z); }
        @Override double ticks(BlockView level, BlockPos at, BlockState state, Moves.Digging digs) {
            return Breaking.ticks(level, at, state, digs.kit().best(state), digs.mining(), digs.haste(), true);
        }
        @Override boolean cheap(BlockState state) {
            return state.getBlock().isIn(BlockTags.BASE_STONE_OVERWORLD)
                || state.getBlock().isIn(BlockTags.BASE_STONE_NETHER)
                || state.isOf(Blocks.DIRT)
                || state.isOf(Blocks.GRASS_BLOCK)
                || state.isOf(Blocks.COARSE_DIRT)
                || state.isOf(Blocks.PODZOL)
                || state.getBlock().isIn(BlockTags.SAND)
                || (state.isOf(Blocks.SNOW)
                || state.isOf(Blocks.SNOW_BLOCK))
                || state.isOf(Blocks.TERRACOTTA)
                || state.getBlock().isIn(BlockTags.LEAVES)
                || state.isOf(Blocks.GRAVEL)

                || state.getBlock() instanceof OreBlock;
        }
        @Override boolean soft(BlockState state) {
            return state.getBlock().isIn(BlockTags.SAND)
                || state.isOf(Blocks.GRAVEL)
                || state.isOf(Blocks.CLAY)
                || state.isOf(Blocks.DIRT)
                || state.isOf(Blocks.GRASS_BLOCK)
                || state.isOf(Blocks.COARSE_DIRT)
                || state.isOf(Blocks.PODZOL);
        }
        @Override boolean solidFloor(BlockView level, BlockPos p) {
            return level.getBlockState(p).isSideSolidFullSquare(level, p, Direction.UP);
        }
        @Override BlockState dirt() {
            return Blocks.DIRT.getDefaultState();
        }
        @Override BlockPos fixed(BlockPos p) {
            return p.toImmutable();
        }
        @Override boolean lava(BlockView level, int x, int y, int z) {
            return level.getFluidState(new BlockPos(x, y, z)).isIn(FluidTags.LAVA);
        }
        @Override List<BlockPos> breaks(Move move) {
            return move.breaks();
        }
        @Override BlockView placedWorld(BlockView level, BlockPos p, Moves.Laying laying) {
            return new Carved(level, Set.of(), Set.of(p.toImmutable()), laying.state());
        }
        @Override BlockView carved(BlockView level, Set<BlockPos> gone, Set<BlockPos> walls, BlockState dirt, Set<BlockPos> drained) {
            return new Carved(level, gone, walls, dirt, drained);
        }
        @Override boolean fullBlock(BlockState state) { return Block.isShapeFullCube(state.getCollisionShape(EmptyBlockView.INSTANCE, BlockPos.ORIGIN)); }
        @Override boolean replaceable(BlockState state) { return state.getMaterial().isReplaceable(); }
    }

    private Moves() {
    }

    public static void from(BlockView level, BlockPos at, Body body, List<Move> out) {
        STEPS.from(level, at, body, out);
    }

    public static List<BlockPos> shaftWalls(BlockView level, BlockPos at) {
        return STEPS.shaftWalls(level, at);
    }

    public static BlockPos leanOn(BlockView level, BlockPos cell, BlockPos from) {
        return STEPS.leanOn(level, cell, from);
    }

    public static boolean canLayWith(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem)) return false;
        Block block = ((BlockItem)stack.getItem()).getBlock();
        return STEPS.canLayWith(block.getDefaultState());
    }

    public static BlockPos placed(Move move) {
        return STEPS.placed(move);
    }

    static void rungBlocked(BlockView level, BlockPos from, BlockPos through, BlockPos to, double height, List<BlockPos> out) {
        STEPS.rungBlocked(level, from, through, to, height, out);
    }

    public static double rungFloor(BlockView level, BlockPos to) {
        return STEPS.rungFloor(level, to);
    }

    public static void corridor(BlockView level, BlockPos at, BlockPos landing, double height, double width, List<BlockPos> out) {
        STEPS.corridor(level, at, landing, height, width, out);
    }

    public static void slide(BlockView level, BlockPos at, BlockPos landing, double height, double width, List<BlockPos> out) {
        STEPS.slide(level, at, landing, height, width, out);
    }

    public static double clearing(BlockView level, BlockPos at, BlockPos landing, Body body) {
        return STEPS.clearing(level, at, landing, body);
    }

    public static double clearing(BlockView level, BlockPos at, BlockPos landing, Body body, boolean rising) {
        return STEPS.clearing(level, at, landing, body, rising);
    }

    public static double clearing(BlockView level, BlockPos at, BlockPos landing, Body body, boolean rising, List<BlockPos> blocked) {
        return STEPS.clearing(level, at, landing, body, rising, blocked);
    }

    public static void broken(BlockView level, BlockPos from, BlockPos to, double height, List<BlockPos> out) {
        STEPS.broken(level, from, to, height, out);
    }

    public static void broken(BlockView level, BlockPos from, BlockPos to, double height, double width, Move.Kind kind, List<BlockPos> out) {
        STEPS.broken(level, from, to, height, width, kind, out);
    }

    public record Body(double walkCost, double stepHeight, double height, boolean canJump, double width, boolean honest, double airKeep, Digging digging, Laying laying, boolean fearsWater, boolean hops, Danger danger) implements MovementProfile {
        public Body(double walkCost, double stepHeight, double height, boolean canJump, double width, boolean honest, double airKeep, Digging digging, Laying laying, boolean fearsWater, boolean hops) {
            this(walkCost, stepHeight, height, canJump, width, honest, airKeep, digging, laying, fearsWater, hops, Danger.NONE);
        }

        public Body(double walkCost, double stepHeight, double height, boolean canJump, double width, boolean honest, double airKeep, Digging digging, Laying laying) {
            this(walkCost, stepHeight, height, canJump, width, honest, airKeep, digging, laying, false);
        }

        public Body(double walkCost, double stepHeight, double height, boolean canJump, double width, boolean honest, double airKeep, Digging digging, Laying laying, boolean fearsWater) {
            this(walkCost, stepHeight, height, canJump, width, honest, airKeep, digging, laying, fearsWater, false);
        }

        public Body(double walkCost, double stepHeight, double height, boolean canJump, double width) {
            this(walkCost, stepHeight, height, canJump, width, false, 0.818, Digging.NO, Laying.NO);
        }

        public Body(double walkCost, double stepHeight, double height, boolean canJump, double width, double airKeep) {
            this(walkCost, stepHeight, height, canJump, width, false, airKeep, Digging.NO, Laying.NO);
        }

        public Body(double walkCost, double stepHeight, double height, boolean canJump, double width, boolean honest, double airKeep, Digging digging) {
            this(walkCost, stepHeight, height, canJump, width, honest, airKeep, digging, Laying.NO);
        }

    }

    public record Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Only only, boolean underfoot, boolean shaft, Set<BlockPos> own, Set<BlockPos> foreign) {
        public static final Digging NO = new Digging(false, ItemStack.EMPTY, 0.0, 1.0);

        public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Only only, boolean underfoot, boolean shaft, Set<BlockPos> own) {
            this(allowed, tool, mining, haste, kit, only, underfoot, shaft, own, Set.of());
        }

        public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Only only, boolean underfoot, boolean shaft) {
            this(allowed, tool, mining, haste, kit, only, underfoot, shaft, Set.of());
        }

        public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Only only, boolean underfoot) {
            this(allowed, tool, mining, haste, kit, only, underfoot, false);
        }

        public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Only only) {
            this(allowed, tool, mining, haste, kit, only, false);
        }

        public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit) {
            this(allowed, tool, mining, haste, kit, Only.ANY);
        }

        public Digging(boolean allowed, ItemStack tool, double mining, double haste) {
            this(allowed, tool, mining, haste, tool.isEmpty() ? Tools.BARE : Tools.of(List.of(tool), mining));
        }

        public Digging withShaft() {
            return new Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, this.only, this.underfoot, true, this.own, this.foreign);
        }

        public Digging underfootOnly() {
            return new Digging(false, this.tool, this.mining, this.haste, this.kit, this.only, true, this.shaft, this.own, this.foreign);
        }

        public Digging lastResort() {
            return new Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, this.only, true, this.shaft, this.own, this.foreign);
        }

        public Digging only(Only what) {
            return new Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, what, this.underfoot, this.shaft, this.own, this.foreign);
        }

        public Digging own(Collection<BlockPos> cells) {
            return new Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, this.only, this.underfoot, this.shaft, Set.copyOf(cells), this.foreign);
        }

        public Digging foreign(Collection<BlockPos> cells) {
            return new Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, this.only, this.underfoot, this.shaft, this.own, Set.copyOf(cells));
        }

        public boolean lets(BlockPos cell, BlockState state) {
            return STEPS.permits(this, cell, state);
        }
    }

    public record Laying(boolean allowed, ItemStack brick, BlockState state, int stock, boolean careful) {
        public static final Laying NO = new Laying(false, ItemStack.EMPTY, null, 0);

        public Laying(boolean allowed, ItemStack brick, BlockState state, int stock) {
            this(allowed, brick, state, stock, false);
        }

        public Laying(boolean allowed, ItemStack brick, BlockState state) {
            this(allowed, brick, state, Integer.MAX_VALUE);
        }

        public Laying cautious() {
            return new Laying(this.allowed, this.brick, this.state, this.stock, true);
        }
    }

    public static enum Only {
        ANY,
        NATURE,
        SOFT;

        public boolean lets(BlockState state) {
            return STEPS.mayDig(this, state);
        }
    }
}
