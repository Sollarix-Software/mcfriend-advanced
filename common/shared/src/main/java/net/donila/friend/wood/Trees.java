package net.donila.friend.wood;

import java.util.List;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.donila.friend.module.dynamictrees.DynamicTreesModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;

public final class Trees {
    private Trees() {
    }

    public static boolean log(BlockState s) {
        return s.is(BlockTags.LOGS) || DynamicTreesModule.active() && DynamicTreesModule.branch(s);
    }

    private static boolean harvestLog(BlockState state) {
        return DynamicTreesModule.active() ? DynamicTreesModule.branch(state) : log(state);
    }

    private static boolean harvestBase(ServerLevel level, BlockPos pos, BlockState state) {
        return DynamicTreesModule.active() ? DynamicTreesModule.trunkBase(level, pos, state)
            : !level.getBlockState(pos.below()).is(state.getBlock());
    }

    public static boolean aliveLeaf(BlockState s) {
        return DynamicTreesModule.leaves(s) || s.getBlock() instanceof LeavesBlock && s.hasProperty(LeavesBlock.PERSISTENT) && !(Boolean)s.getValue(LeavesBlock.PERSISTENT);
    }

    public static Trees.Tree lookOver(ServerLevel world3, BlockPos log, StringBuilder whySo) {
        return lookOver(world3, log, whySo, false);
    }

    public static Trees.Tree lookOver(ServerLevel world3, BlockPos log, StringBuilder whySo, boolean begun) {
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
            @Override BlockPos unpack(long key) { return BlockPos.of(key); }
            @Override long pack(BlockPos p) { return p.asLong(); }
            @Override int x(BlockPos p) { return p.getX(); }
            @Override int y(BlockPos p) { return p.getY(); }
            @Override int z(BlockPos p) { return p.getZ(); }
            @Override BlockPos offset(BlockPos p, int x, int y, int z) { return p.offset(x, y, z); }
            @Override BlockPos relative(BlockPos p, Direction side) { return p.relative(side); }
            @Override Direction[] directions() { return Direction.values(); }
            @Override String describe(BlockPos p) { return p.toShortString(); }
            @Override BlockState state(BlockPos p) { return world3.getBlockState(p); }
            @Override boolean loaded(BlockPos p) { return world3.isLoaded(p); }
            @Override boolean same(BlockPos p) { return state(p).is(species); }
            @Override boolean unsupported(BlockPos p) {
                BlockState under = state(p.below());
                return under.isAir() || under.getBlock() instanceof LiquidBlock;
            }
            @Override boolean placed(BlockPos p) { return marks().exists(p); }
            @Override boolean grown(BlockPos p) { return marks().grow(p); }
            @Override long[] nearby(BlockPos center, int radius) { return marks().nearby(center, radius); }
            @Override boolean structure(BlockPos p) { return Structures.existsParts(world3, p); }
            @Override boolean trunk(BlockPos pos) {
                return dynamic ? DynamicTreesModule.trunkBase(world3, pos, first) : Trees.log(first);
            }
            @Override boolean replaceable(BlockState s) { return s.canBeReplaced(); }
            @Override boolean fluid(BlockState s) { return !s.getFluidState().isEmpty(); }
            @Override boolean vegetation(BlockState s) {
                return s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES)
                    || s.is(BlockTags.SAPLINGS) || s.is(BlockTags.FLOWERS)
                    || s.is(BlockTags.CROPS) || s.is(Blocks.VINE)
                    || s.is(Blocks.COCOA) || s.is(Blocks.BEE_NEST);
            }
            @Override boolean ground(BlockState s) {
                return s.is(BlockTags.DIRT)
                    || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD)
                    || s.is(Blocks.GRAVEL) || s.is(Blocks.FARMLAND) || s.is(Blocks.DIRT_PATH)
                    || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.ICE);
            }
            @Override boolean torch(BlockState s) { return Trees.torch(s); }
            @Override boolean sapling(BlockState s) { return s.is(BlockTags.SAPLINGS); }
            @Override boolean air(BlockState s) { return s.isAir(); }
            @Override boolean aliveLeaf(BlockState s) { return Trees.aliveLeaf(s); }
            @Override boolean leaves(BlockState s) { return s.getBlock() instanceof LeavesBlock; }
            @Override boolean hive(BlockState s) { return s.is(BlockTags.BEEHIVES); }
            @Override Iterable<BlockPos> box(int x0, int y0, int z0, int x1, int y1, int z1) {
                return BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1);
            }
            @Override Tree result(BlockPos lower, List<BlockPos> logs, boolean giant, boolean yours) {
                return new Tree(lower, species, logs, giant, yours);
            }
        }.inspect(log.immutable(), whySo, begun, dynamic);
    }

    static boolean torch(BlockState s) {
        return s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH) || s.is(Blocks.SOUL_TORCH) || s.is(Blocks.SOUL_WALL_TORCH);
    }

    public record Tree(BlockPos lower, Block species, List<BlockPos> log2, boolean giant, boolean your) {
        public int remained(ServerLevel world3) {
            return TreeSurvey.remaining(log2, pos -> world3.getBlockState(pos).is(species));
        }

        public AABB frameBox() {
            return TreeSurvey.bounds(lower, log2, AABB::new, AABB::minmax)
                .inflate(TreeSurvey.REACH, TreeSurvey.VERTICAL_REACH, TreeSurvey.REACH);
        }
    }

    public static final class Search extends TreeSearch<ServerLevel, BlockPos, LevelChunk, LevelChunkSection, BlockState> {
        public Search(BlockPos center, int radius) { super(center.getX(), center.getZ(), radius); }
        @Override LevelChunk chunk(ServerLevel world, int x, int z) {
            return world.getChunkSource().getChunkNow(x, z);
        }
        @Override LevelChunkSection[] sections(LevelChunk chunk) { return chunk.getSections(); }
        @Override boolean candidates(LevelChunkSection section) {
            return !section.hasOnlyAir() && section.maybeHas(Trees::harvestLog);
        }
        @Override int bottom(LevelChunk chunk, int index) {
            return SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
        }
        @Override BlockState state(LevelChunkSection section, int x, int y, int z) { return section.getBlockState(x, y, z); }
        @Override boolean harvest(BlockState s) { return harvestLog(s); }
        @Override BlockPos position(int x, int y, int z) { return new BlockPos(x, y, z); }
        @Override boolean base(ServerLevel world, BlockPos p, BlockState s) { return harvestBase(world, p, s); }
        @Override long pack(BlockPos p) { return p.asLong(); }
        @Override Tree inspect(ServerLevel world, BlockPos p, StringBuilder reason) { return lookOver(world, p, reason); }
        @Override List<BlockPos> logs(Tree tree) { return tree.log2(); }
        @Override boolean trunkBase(ServerLevel world, BlockPos p, Tree tree) {
            return !world.getBlockState(p.below()).is(tree.species());
        }
    }
}
