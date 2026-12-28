/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.wood;

import net.donila.friend.platform.PositionText;

import java.util.List;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.donila.friend.module.dynamictrees.DynamicTreesModule;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public final class Trees {
    private Trees() {
    }

    public static boolean log(BlockState s) {
        return s.getBlock().isIn(BlockTags.LOGS) || DynamicTreesModule.active() && DynamicTreesModule.branch(s);
    }

    private static boolean harvestLog(BlockState state) {
        return DynamicTreesModule.active() ? DynamicTreesModule.branch(state) : log(state);
    }

    private static boolean harvestBase(ServerWorld level, BlockPos pos, BlockState state) {
        return DynamicTreesModule.active() ? DynamicTreesModule.trunkBase(level, pos, state)
            : !level.getBlockState(pos.down()).isOf(state.getBlock());
    }

    public static boolean aliveLeaf(BlockState s) {
        return DynamicTreesModule.leaves(s) || s.getBlock() instanceof LeavesBlock && s.contains((Property)LeavesBlock.PERSISTENT) && (Boolean)s.get((Property)LeavesBlock.PERSISTENT) == false;
    }

    public static Tree lookOver(ServerWorld world3, BlockPos log, StringBuilder whySo) {
        return Trees.lookOver(world3, log, whySo, false);
    }

    public static Tree lookOver(ServerWorld world3, BlockPos log, StringBuilder whySo, boolean begun) {
        BlockState first = world3.getBlockState(log);
        boolean dynamic = DynamicTreesModule.active();
        Block species = first.getBlock();
        return new TreeSurvey<BlockPos, Direction, BlockState>() {
            private Placed marks;
            private Placed marks() {
                if (marks == null) marks = Placed.of(world3);
                return marks;
            }
            @Override BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
            @Override BlockPos unpack(long key) { return BlockPos.fromLong(key); }
            @Override long pack(BlockPos p) { return p.asLong(); }
            @Override int x(BlockPos p) { return p.getX(); }
            @Override int y(BlockPos p) { return p.getY(); }
            @Override int z(BlockPos p) { return p.getZ(); }
            @Override BlockPos offset(BlockPos p, int x, int y, int z) { return p.add(x, y, z); }
            @Override BlockPos relative(BlockPos p, Direction side) { return p.offset(side); }
            @Override Direction[] directions() { return Direction.values(); }
            @Override String describe(BlockPos p) { return PositionText.format(p); }
            @Override BlockState state(BlockPos p) { return world3.getBlockState(p); }
            @Override boolean loaded(BlockPos p) { return world3.canSetBlock(p); }
            @Override boolean same(BlockPos p) { return state(p).getBlock() == species; }
            @Override boolean unsupported(BlockPos p) {
                BlockState under = state(p.down());
                return under.isAir() || under.getBlock() instanceof FluidBlock;
            }
            @Override boolean placed(BlockPos p) { return marks().exists(p); }
            @Override boolean grown(BlockPos p) { return marks().grow(p); }
            @Override long[] nearby(BlockPos center, int radius) { return marks().nearby(center, radius); }
            @Override boolean structure(BlockPos p) { return Structures.existsParts(world3, p); }
            @Override boolean trunk(BlockPos pos) {
                return dynamic ? DynamicTreesModule.trunkBase(world3, pos, first) : Trees.log(first);
            }
            @Override boolean replaceable(BlockState s) { return s.getMaterial().isReplaceable(); }
            @Override boolean fluid(BlockState s) { return !s.getFluidState().isEmpty(); }
            @Override boolean vegetation(BlockState s) {
                return s.getBlock().isIn(BlockTags.LOGS) || s.getBlock().isIn(BlockTags.LEAVES)
                    || s.getBlock().isIn(BlockTags.SAPLINGS) || s.getBlock().isIn(BlockTags.FLOWERS)
                    || s.getBlock().isIn(BlockTags.CROPS) || s.isOf(Blocks.VINE)
                    || s.isOf(Blocks.COCOA) || s.isOf(Blocks.BEE_NEST);
            }
            @Override boolean ground(BlockState s) {
                return s.isOf(Blocks.DIRT) || s.isOf(Blocks.GRASS_BLOCK) || s.isOf(Blocks.COARSE_DIRT) || s.isOf(Blocks.PODZOL)
                    || s.getBlock().isIn(BlockTags.SAND) || s.getBlock().isIn(BlockTags.BASE_STONE_OVERWORLD)
                    || s.isOf(Blocks.GRAVEL) || s.isOf(Blocks.FARMLAND) || s.isOf(Blocks.GRASS_PATH)
                    || s.isOf(Blocks.SNOW_BLOCK) || s.isOf(Blocks.ICE);
            }
            @Override boolean torch(BlockState s) { return Trees.torch(s); }
            @Override boolean sapling(BlockState s) { return s.isIn(BlockTags.SAPLINGS); }
            @Override boolean air(BlockState s) { return s.isAir(); }
            @Override boolean aliveLeaf(BlockState s) { return Trees.aliveLeaf(s); }
            @Override boolean leaves(BlockState s) { return s.getBlock() instanceof LeavesBlock; }
            @Override boolean hive(BlockState s) { return s.isIn(BlockTags.BEEHIVES); }
            @Override Iterable<BlockPos> box(int x0, int y0, int z0, int x1, int y1, int z1) {
                return BlockPos.iterate(x0, y0, z0, x1, y1, z1);
            }
            @Override Tree result(BlockPos lower, List<BlockPos> logs, boolean giant, boolean yours) {
                return new Tree(lower, species, logs, giant, yours);
            }
        }.inspect(log.toImmutable(), whySo, begun, dynamic);
    }

    static boolean torch(BlockState s) {
        return s.isOf(Blocks.TORCH) || s.isOf(Blocks.WALL_TORCH) || s.isOf(Blocks.SOUL_TORCH) || s.isOf(Blocks.SOUL_WALL_TORCH);
    }

    public record Tree(BlockPos lower, Block species, List<BlockPos> log2, boolean giant, boolean your) {
        public int remained(ServerWorld world3) {
            return TreeSurvey.remaining(log2, pos -> world3.getBlockState(pos).getBlock() == species);
        }

        public Box frameBox() {
            return TreeSurvey.bounds(lower, log2, Box::new, Box::union)
                .expand(TreeSurvey.REACH, TreeSurvey.VERTICAL_REACH, TreeSurvey.REACH);
        }
    }

    public static final class Search extends TreeSearch<ServerWorld, BlockPos, WorldChunk, ChunkSection, BlockState> {
        public Search(BlockPos center, int radius) { super(center.getX(), center.getZ(), radius); }
        @Override WorldChunk chunk(ServerWorld world, int x, int z) {
            return world.getChunkManager().getWorldChunk(x, z);
        }
        @Override ChunkSection[] sections(WorldChunk chunk) { return chunk.getSectionArray(); }
        @Override boolean candidates(ChunkSection section) {
            return !section.isEmpty() && section.hasAny(Trees::harvestLog);
        }
        @Override int bottom(WorldChunk chunk, int index) {
            return ChunkSectionPos.getBlockCoord(index);
        }
        @Override BlockState state(ChunkSection section, int x, int y, int z) { return section.getBlockState(x, y, z); }
        @Override boolean harvest(BlockState s) { return harvestLog(s); }
        @Override BlockPos position(int x, int y, int z) { return new BlockPos(x, y, z); }
        @Override boolean base(ServerWorld world, BlockPos p, BlockState s) { return harvestBase(world, p, s); }
        @Override long pack(BlockPos p) { return p.asLong(); }
        @Override Tree inspect(ServerWorld world, BlockPos p, StringBuilder reason) { return lookOver(world, p, reason); }
        @Override List<BlockPos> logs(Tree tree) { return tree.log2(); }
        @Override boolean trunkBase(ServerWorld world, BlockPos p, Tree tree) {
            return !world.getBlockState(p.down()).isOf(tree.species());
        }
    }
}
