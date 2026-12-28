package net.donila.friend.move;

import net.donila.friend.module.CreateTerrain;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

public final class Moves extends MovementPhysics {
    private static final NativeSteps STEPS = new NativeSteps();

    private static final class NativeSteps extends StepSearch<BlockGetter, BlockPos, Direction, BlockState, Vec3, MutableBlockPos> {
        @Override Iterable<Direction> horizontal() {
            return Plane.HORIZONTAL;
        }
        @Override Direction clockwise(Direction side) {
            return side.getClockWise();
        }
        @Override Direction opposite(Direction side) {
            return side.getOpposite();
        }
        @Override BlockPos adjacent(BlockPos p, Direction side) {
            return p.relative(side);
        }
        @Override BlockPos above(BlockPos p) {
            return p.above();
        }
        @Override BlockPos below(BlockPos p, int depth) {
            return p.below(depth);
        }
        @Override BlockPos pos(int x, int y, int z) {
            return new BlockPos(x, y, z);
        }
        @Override BlockPos offset(BlockPos p, int dx, int dz) {
            return p.offset(dx, 0, dz);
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
        @Override BlockGetter carved(BlockGetter level, Set<BlockPos> blocks) {
            return new Carved(level, blocks);
        }
        @Override BlockState state(BlockGetter level, BlockPos cell) {
            return level.getBlockState(cell);
        }
        @Override boolean leaves(BlockGetter level, BlockPos cell) {
            return level.getBlockState(cell).is(BlockTags.LEAVES);
        }
        @Override boolean trickle(BlockGetter level, BlockPos cell) {
            return Terrain.underTrickle(level, cell, level.getBlockState(cell));
        }
        @Override Vec3 sweep(BlockGetter level, BlockPos p) {
            return Terrain.sweep(level, p);
        }
        @Override Vec3 add(Vec3 a, Vec3 b) {
            return a.add(b);
        }
        @Override double flowX(Vec3 v) {
            return v.x;
        }
        @Override double flowZ(Vec3 v) {
            return v.z;
        }
        @Override double length(Vec3 v) {
            return v.length();
        }
        @Override double lengthSquared(Vec3 v) {
            return v.lengthSqr();
        }
        @Override boolean clearStep(BlockGetter level, BlockPos from, BlockPos to, double floor, double height, double width) {
            return CreateTerrain.clearStep(level, from, to, floor, height, width);
        }
        @Override TerrainRules<BlockGetter, BlockPos, BlockState, Direction, ?, ?> terrain() { return Terrain.RULES; }
        @Override boolean waterFluid(BlockGetter level, BlockPos p) {
            return level.getFluidState(p).getType().isSame(Fluids.WATER);
        }
        @Override boolean still(BlockGetter level, BlockPos p) { return level.getFluidState(p).isSource(); }
        @Override boolean solid(BlockGetter level, BlockPos p) {
            return !level.getBlockState(p).getCollisionShape(level, p).isEmpty();
        }
        @Override MutableBlockPos cursor() { return new MutableBlockPos(); }
        @Override void set(MutableBlockPos cell, int x, int y, int z) { cell.set(x, y, z); }
        @Override double ticks(BlockGetter level, BlockPos at, BlockState state, Moves.Digging digs) {
            return Breaking.ticks(level, at, state, digs.kit().best(state), digs.mining(), digs.haste(), true);
        }
        @Override boolean cheap(BlockState state) {
            return state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.BASE_STONE_NETHER)
                || state.is(BlockTags.STONE_ORE_REPLACEABLES)
                || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)
                || state.is(BlockTags.DIRT)
                || state.is(BlockTags.SAND)
                || state.is(BlockTags.SNOW)
                || state.is(BlockTags.TERRACOTTA)
                || state.is(BlockTags.LEAVES)
                || state.is(Blocks.GRAVEL)
                || state.is(BlockTags.COAL_ORES)
                    || state.is(BlockTags.IRON_ORES)
                    || state.is(BlockTags.COPPER_ORES)
                    || state.is(BlockTags.GOLD_ORES)
                    || state.is(BlockTags.REDSTONE_ORES)
                    || state.is(BlockTags.LAPIS_ORES)
                    || state.is(BlockTags.DIAMOND_ORES)
                    || state.is(BlockTags.EMERALD_ORES);
        }
        @Override boolean soft(BlockState state) {
            return state.is(BlockTags.DIRT)

                || state.is(BlockTags.SAND)

                || state.is(Blocks.GRAVEL)

                || state.is(Blocks.SUSPICIOUS_GRAVEL)

                || state.is(Blocks.CLAY);
        }
        @Override boolean solidFloor(BlockGetter level, BlockPos p) {
            return level.getBlockState(p).isFaceSturdy(level, p, Direction.UP);
        }
        @Override BlockState dirt() {
            return Blocks.DIRT.defaultBlockState();
        }
        @Override BlockPos fixed(BlockPos p) {
            return p.immutable();
        }
        @Override boolean lava(BlockGetter level, int x, int y, int z) {
            return level.getFluidState(new BlockPos(x, y, z)).is(FluidTags.LAVA);
        }
        @Override List<BlockPos> breaks(Move move) {
            return move.breaks();
        }
        @Override BlockGetter placedWorld(BlockGetter level, BlockPos p, Moves.Laying laying) {
            return new Carved(level, Set.of(), Set.of(p.immutable()), laying.state());
        }
        @Override BlockGetter carved(BlockGetter level, Set<BlockPos> gone, Set<BlockPos> walls, BlockState dirt, Set<BlockPos> drained) {
            return new Carved(level, gone, walls, dirt, drained);
        }
        @Override boolean fullBlock(BlockState state) { return Block.isShapeFullBlock(state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)); }
        @Override boolean replaceable(BlockState state) { return state.canBeReplaced(); }
    }

    private Moves() {
    }

    public static void from(BlockGetter level, BlockPos at, Moves.Body body, List<Move> out) {
        STEPS.from(level, at, body, out);
    }

    public static List<BlockPos> shaftWalls(BlockGetter level, BlockPos at) {
        return STEPS.shaftWalls(level, at);
    }

    public static BlockPos leanOn(BlockGetter level, BlockPos cell, BlockPos from) {
        return STEPS.leanOn(level, cell, from);
    }

    public static boolean canLayWith(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem)) return false;
        Block block = ((BlockItem)stack.getItem()).getBlock();
        return STEPS.canLayWith(block.defaultBlockState());
    }

    public static BlockPos placed(Move move) {
        return STEPS.placed(move);
    }

    static void rungBlocked(BlockGetter level, BlockPos from, BlockPos through, BlockPos to, double height, List<BlockPos> out) {
        STEPS.rungBlocked(level, from, through, to, height, out);
    }

    public static double rungFloor(BlockGetter level, BlockPos to) {
        return STEPS.rungFloor(level, to);
    }

    public static void corridor(BlockGetter level, BlockPos at, BlockPos landing, double height, double width, List<BlockPos> out) {
        STEPS.corridor(level, at, landing, height, width, out);
    }

    public static void slide(BlockGetter level, BlockPos at, BlockPos landing, double height, double width, List<BlockPos> out) {
        STEPS.slide(level, at, landing, height, width, out);
    }

    public static double clearing(BlockGetter level, BlockPos at, BlockPos landing, Moves.Body body) {
        return STEPS.clearing(level, at, landing, body);
    }

    public static double clearing(BlockGetter level, BlockPos at, BlockPos landing, Moves.Body body, boolean rising) {
        return STEPS.clearing(level, at, landing, body, rising);
    }

    public static double clearing(BlockGetter level, BlockPos at, BlockPos landing, Moves.Body body, boolean rising, List<BlockPos> blocked) {
        return STEPS.clearing(level, at, landing, body, rising, blocked);
    }

    public static void broken(BlockGetter level, BlockPos from, BlockPos to, double height, List<BlockPos> out) {
        STEPS.broken(level, from, to, height, out);
    }

    public static void broken(BlockGetter level, BlockPos from, BlockPos to, double height, double width, Move.Kind kind, List<BlockPos> out) {
        STEPS.broken(level, from, to, height, width, kind, out);
    }

    public record Body(
        double walkCost,
        double stepHeight,
        double height,
        boolean canJump,
        double width,
        boolean honest,
        double airKeep,
        Moves.Digging digging,
        Moves.Laying laying,
        boolean fearsWater,
        boolean hops,
        Danger danger
    ) implements MovementProfile {
        public Body(
            double walkCost,
            double stepHeight,
            double height,
            boolean canJump,
            double width,
            boolean honest,
            double airKeep,
            Moves.Digging digging,
            Moves.Laying laying,
            boolean fearsWater,
            boolean hops
        ) {
            this(walkCost, stepHeight, height, canJump, width, honest, airKeep, digging, laying, fearsWater, hops, Danger.NONE);
        }

        public Body(
            double walkCost,
            double stepHeight,
            double height,
            boolean canJump,
            double width,
            boolean honest,
            double airKeep,
            Moves.Digging digging,
            Moves.Laying laying
        ) {
            this(walkCost, stepHeight, height, canJump, width, honest, airKeep, digging, laying, false);
        }

        public Body(
            double walkCost,
            double stepHeight,
            double height,
            boolean canJump,
            double width,
            boolean honest,
            double airKeep,
            Moves.Digging digging,
            Moves.Laying laying,
            boolean fearsWater
        ) {
            this(walkCost, stepHeight, height, canJump, width, honest, airKeep, digging, laying, fearsWater, false);
        }

        public Body(double walkCost, double stepHeight, double height, boolean canJump, double width) {
            this(walkCost, stepHeight, height, canJump, width, false, 0.818, Moves.Digging.NO, Moves.Laying.NO);
        }

        public Body(double walkCost, double stepHeight, double height, boolean canJump, double width, double airKeep) {
            this(walkCost, stepHeight, height, canJump, width, false, airKeep, Moves.Digging.NO, Moves.Laying.NO);
        }

        public Body(double walkCost, double stepHeight, double height, boolean canJump, double width, boolean honest, double airKeep, Moves.Digging digging) {
            this(walkCost, stepHeight, height, canJump, width, honest, airKeep, digging, Moves.Laying.NO);
        }

    }

    public record Digging(
        boolean allowed,
        ItemStack tool,
        double mining,
        double haste,
        Tools kit,
        Moves.Only only,
        boolean underfoot,
        boolean shaft,
        Set<BlockPos> own,
        Set<BlockPos> foreign
    ) {
        public static final Moves.Digging NO = new Moves.Digging(false, ItemStack.EMPTY, 0.0, 1.0);

        public Digging(
            boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Moves.Only only, boolean underfoot, boolean shaft, Set<BlockPos> own
        ) {
            this(allowed, tool, mining, haste, kit, only, underfoot, shaft, own, Set.of());
        }

        public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Moves.Only only, boolean underfoot, boolean shaft) {
            this(allowed, tool, mining, haste, kit, only, underfoot, shaft, Set.of());
        }

        public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Moves.Only only, boolean underfoot) {
            this(allowed, tool, mining, haste, kit, only, underfoot, false);
        }

        public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit, Moves.Only only) {
            this(allowed, tool, mining, haste, kit, only, false);
        }

        public Digging(boolean allowed, ItemStack tool, double mining, double haste, Tools kit) {
            this(allowed, tool, mining, haste, kit, Moves.Only.ANY);
        }

        public Digging(boolean allowed, ItemStack tool, double mining, double haste) {
            this(allowed, tool, mining, haste, tool.isEmpty() ? Tools.BARE : Tools.of(List.of(tool), mining));
        }

        public Moves.Digging withShaft() {
            return new Moves.Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, this.only, this.underfoot, true, this.own, this.foreign);
        }

        public Moves.Digging underfootOnly() {
            return new Moves.Digging(false, this.tool, this.mining, this.haste, this.kit, this.only, true, this.shaft, this.own, this.foreign);
        }

        public Moves.Digging lastResort() {
            return new Moves.Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, this.only, true, this.shaft, this.own, this.foreign);
        }

        public Moves.Digging only(Moves.Only what) {
            return new Moves.Digging(this.allowed, this.tool, this.mining, this.haste, this.kit, what, this.underfoot, this.shaft, this.own, this.foreign);
        }

        public Moves.Digging own(Collection<BlockPos> cells) {
            return new Moves.Digging(
                this.allowed, this.tool, this.mining, this.haste, this.kit, this.only, this.underfoot, this.shaft, Set.copyOf(cells), this.foreign
            );
        }

        public Moves.Digging foreign(Collection<BlockPos> cells) {
            return new Moves.Digging(
                this.allowed, this.tool, this.mining, this.haste, this.kit, this.only, this.underfoot, this.shaft, this.own, Set.copyOf(cells)
            );
        }

        public boolean lets(BlockPos cell, BlockState state) {
            return STEPS.permits(this, cell, state);
        }
    }

    public record Laying(boolean allowed, ItemStack brick, BlockState state, int stock, boolean careful) {
        public static final Moves.Laying NO = new Moves.Laying(false, ItemStack.EMPTY, null, 0);

        public Laying(boolean allowed, ItemStack brick, BlockState state, int stock) {
            this(allowed, brick, state, stock, false);
        }

        public Laying(boolean allowed, ItemStack brick, BlockState state) {
            this(allowed, brick, state, Integer.MAX_VALUE);
        }

        public Moves.Laying cautious() {
            return new Moves.Laying(this.allowed, this.brick, this.state, this.stock, true);
        }
    }

    public enum Only {
        ANY,
        NATURE,
        SOFT;

        public boolean lets(BlockState state) {
            return STEPS.mayDig(this, state);
        }
    }
}
