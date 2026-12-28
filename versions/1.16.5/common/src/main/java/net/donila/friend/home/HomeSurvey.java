package net.donila.friend.home;
import static net.donila.friend.home.HomeGuess.inside;
import net.donila.friend.home.HomeGuess.Score;
import net.donila.friend.home.HomeGuess.Features;
import net.donila.friend.home.HomeGuess.Material;
import net.minecraft.block.OreBlock;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.donila.friend.home.Presence;
import net.donila.friend.home.Structures;
import net.donila.friend.home.Zones;
import net.donila.friend.move.Terrain;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.AbstractSkullBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.TransparentBlock;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.chunk.WorldChunk;

public abstract class HomeSurvey extends SurveyPlan {
    HomeSurvey() {}

    public static List<HomeGuess.Score> rate(ServerWorld level, BlockPos center, int radius) {
        return rate(level, center, radius, null);
    }

    public static List<HomeGuess.Score> rate(ServerWorld level, BlockPos center, int radius, ServerPlayerEntity player) {
        return score(new Scan(level, center, player), radius);
    }

    public static Optional<HomeGuess.Score> home(ServerWorld level, BlockPos center, int radius) {
        return home(level, center, radius, null);
    }

    public static Optional<HomeGuess.Score> home(ServerWorld level, BlockPos center, int radius, ServerPlayerEntity player) {
        return best(rate(level, center, radius, player));
    }

    public static HomeGuess.Features features(ServerWorld level, Zones.Zone zones, LongOpenHashSet cell2) {
        return features(level, zones, cell2, null);
    }

    public static HomeGuess.Features features(ServerWorld level, Zones.Zone zones, LongOpenHashSet cell2, ServerPlayerEntity player) {
        return inspect(new Scan(level, null, player), zones, cell2);
    }

    public static List<BlockPos> place2(ServerWorld level, Zones.Zone zones, double growth) {
        LongArrayList points = places(new Scan(level, null, null), zones, growth);
        List<BlockPos> result = new ArrayList<>(points.size());
        for (int i = 0; i < points.size(); i++) result.add(BlockPos.fromLong(points.getLong(i)));
        return result;
    }

    static final class Scan {
        final ServerWorld level;
        final BlockPos center;
        final ServerPlayerEntity player;
        final BlockPos.Mutable feet = new BlockPos.Mutable();
        final BlockPos.Mutable head = new BlockPos.Mutable();
        final BlockPos.Mutable ray = new BlockPos.Mutable();

        Scan(ServerWorld level, BlockPos center, ServerPlayerEntity player) {
            this.level = level;
            this.center = center;
            this.player = player;
        }

        boolean loaded(int x, int z) {
            return level.getChunkManager().getWorldChunk(x >> 4, z >> 4) != null;
        }

        boolean structure(double x, int y, double z) {
            return Structures.existsParts(level, new BlockPos(x, y, z));
        }

        boolean standable(int x, int y, int z, double growth) {
            feet.set(x, y, z);
            BlockState state = block(level, feet);
            return gettingUp(level, feet) && !Terrain.wet(state) && Terrain.standable(level, feet, growth, state);
        }

        boolean sleeps(Zones.Zone zones) {
            BlockPos bed = player.getSpawnPointPosition();
            return bed != null && player.getSpawnPointDimension() == level.getRegistryKey()
                && SurveyBlocks.sleepHere(zones, bed.getX(), bed.getY(), bed.getZ());
        }

        double seconds(Zones.Zone zones) {
            return Presence.of(level).howMany(player.getUuid(), zones, 2, level.getTime());
        }

        boolean decorations(Zones.Zone zones, int x0, int x1, int z0, int z1) {
            return !level.getEntitiesByClass(AbstractDecorationEntity.class, new Box(
                x0, zones.lower(), z0, x1 + 1, zones.top(), z1 + 1), thing2 -> inside(zones, thing2.getX(), thing2.getZ())).isEmpty();
        }

        int identify(int x, int y, int z, int[] material) {
            WorldChunk piece3 = level.getChunkManager().getWorldChunk(x >> 4, z >> 4);
            if (piece3 == null) return 0;
            ray.set(x, y, z);
            return BLOCKS.identify(piece3.getBlockState(ray), piece3, ray, material);
        }
    }

    private static final SurveyBlocks<BlockState, WorldChunk, BlockPos> BLOCKS =
        new SurveyBlocks<BlockState, WorldChunk, BlockPos>() {
            boolean door(BlockState state) { return state.getBlock() instanceof DoorBlock; }
            boolean bed(BlockState state) { return state.getBlock() instanceof BedBlock; }
            boolean storage(BlockState state) { return state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock; }
            boolean full(WorldChunk chunk, BlockPos pos) {
                Object box = chunk.getBlockEntity(pos);
                return box instanceof Inventory && !((Inventory)box).isEmpty();
            }
            boolean furnace(BlockState state) { return furnace2(state); }
            boolean workplace(BlockState state) { return work(state); }
            boolean lit(BlockState state) { return state.getLuminance() > 0; }
            boolean window(BlockState state) {
                Block block = state.getBlock();
                return block instanceof TransparentBlock || block instanceof PaneBlock;
            }
            boolean decoration(BlockState state) { return decor(state); }
            boolean solid(BlockState state, WorldChunk chunk, BlockPos pos) {
                return !state.getCollisionShape(chunk, pos).isEmpty();
            }
            boolean handy(BlockState state) {
                return (state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.SAND) || state.isOf(Blocks.RED_SAND) || state.isOf(Blocks.GRAVEL) || state.isOf(Blocks.CLAY) || state.isOf(Blocks.SNOW_BLOCK) || state.isOf(Blocks.COARSE_DIRT) || state.isOf(Blocks.PODZOL)) || state.isOf(Blocks.NETHERRACK);
            }
            boolean stone(BlockState state) {
                return state.getBlock().isIn(BlockTags.BASE_STONE_OVERWORLD) || state.getBlock().isIn(BlockTags.BASE_STONE_NETHER) || state.isOf(Blocks.COBBLESTONE) || state.isOf(Blocks.MOSSY_COBBLESTONE);
            }
            boolean tree(BlockState state) {
                return state.getBlock().isIn(BlockTags.LOGS) || state.getBlock().isIn(BlockTags.PLANKS) || state.getBlock().isIn(BlockTags.WOODEN_SLABS) || state.getBlock().isIn(BlockTags.WOODEN_STAIRS) || state.getBlock().isIn(BlockTags.WOODEN_FENCES);
            }
        };

    public static HomeGuess.Material material(BlockState state) { return BLOCKS.material(state); }
    public static boolean furniture(BlockState state) { return BLOCKS.furniture(state); }

    private static boolean decor(BlockState state) {
        return state.getBlock().isIn(BlockTags.CARPETS) || state.getBlock().isIn(BlockTags.FLOWER_POTS) || state.getBlock().isIn(BlockTags.BANNERS) || state.getBlock().isIn(BlockTags.SIGNS) || state.isOf(Blocks.BOOKSHELF) || state.isOf(Blocks.LECTERN) || state.isOf(Blocks.JUKEBOX) || state.isOf(Blocks.CAKE) || state.getBlock() instanceof AbstractSkullBlock;
    }

    static boolean passed(ServerWorld level, BlockPos feet, BlockPos head) {
        Block block = block(level, feet).getBlock();
        boolean open = block instanceof DoorBlock || block instanceof FenceGateBlock;
        boolean clear = block(level, head).getBlock() instanceof DoorBlock || form(level, head).isEmpty();
        if (!clear || open) return clear;
        VoxelShape lower = form(level, feet);
        return SurveyBlocks.passable(lower.isEmpty(), lower.isEmpty() ? 0 : lower.getMax(Direction.Axis.Y),
            lower.isEmpty() && !form(level, feet.down()).isEmpty());
    }

    static boolean gettingUp(ServerWorld level, BlockPos feet) {
        VoxelShape lower = form(level, feet);
        return lower.isEmpty() || SurveyBlocks.step(lower.getMax(Direction.Axis.Y));
    }

    public static boolean nature(BlockState state) {
        // 1.16.5: SHOVEL_MINEABLE тега нет (аналог — явные блоки), CALCITE/DRIPSTONE/AMETHYST/MOSS вырезаны.
        return state.getBlock().isIn(BlockTags.BASE_STONE_OVERWORLD) || state.getBlock().isIn(BlockTags.BASE_STONE_NETHER) || state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.SAND) || state.isOf(Blocks.RED_SAND) || state.isOf(Blocks.GRAVEL) || state.isOf(Blocks.CLAY) || state.getBlock() instanceof OreBlock || state.isOf(Blocks.SANDSTONE) || state.isOf(Blocks.RED_SANDSTONE) || state.isOf(Blocks.OBSIDIAN) || state.isOf(Blocks.BEDROCK) || state.isOf(Blocks.ICE) || state.isOf(Blocks.PACKED_ICE) || state.isOf(Blocks.BLUE_ICE);
    }

    static BlockState block(ServerWorld level, BlockPos pos) {
        WorldChunk piece3 = level.getChunkManager().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4);
        return piece3 == null ? Blocks.AIR.getDefaultState() : piece3.getBlockState(pos);
    }

    private static VoxelShape form(ServerWorld level, BlockPos pos) {
        return block(level, pos).getCollisionShape((BlockView)level, pos);
    }

    static boolean hard(ServerWorld level, BlockPos pos) {
        return !form(level, pos).isEmpty();
    }

    static boolean furnace2(BlockState state) {
        return state.getBlock() instanceof AbstractFurnaceBlock;
    }

    static boolean work(BlockState state) {
        return state.isOf(Blocks.CRAFTING_TABLE) || state.getBlock() instanceof AbstractFurnaceBlock || state.isOf(Blocks.ANVIL) || state.isOf(Blocks.CHIPPED_ANVIL) || state.isOf(Blocks.DAMAGED_ANVIL) || state.isOf(Blocks.SMITHING_TABLE) || state.isOf(Blocks.STONECUTTER) || state.isOf(Blocks.LOOM) || state.isOf(Blocks.CARTOGRAPHY_TABLE) || state.isOf(Blocks.FLETCHING_TABLE) || state.isOf(Blocks.BREWING_STAND) || state.isOf(Blocks.ENCHANTING_TABLE) || state.isOf(Blocks.GRINDSTONE);
    }
}
