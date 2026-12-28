package net.donila.friend.home;
import static net.donila.friend.home.HomeGuess.inside;
import static net.donila.friend.home.HomeGuess.max;
import net.donila.friend.platform.GameCompat;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class HomeSurvey extends SurveyPlan {
    HomeSurvey() {}

    public static List<HomeGuess.Score> rate(ServerLevel level, BlockPos center, int radius) {
        return rate(level, center, radius, null);
    }

    public static List<HomeGuess.Score> rate(ServerLevel level, BlockPos center, int radius, ServerPlayer player) {
        return score(new Scan(level, center, player), radius);
    }

    public static Optional<HomeGuess.Score> home(ServerLevel level, BlockPos center, int radius) {
        return home(level, center, radius, null);
    }

    public static Optional<HomeGuess.Score> home(ServerLevel level, BlockPos center, int radius, ServerPlayer player) {
        return best(rate(level, center, radius, player));
    }

    public static HomeGuess.Features features(ServerLevel level, Zones.Zone zones, LongOpenHashSet cell2) {
        return features(level, zones, cell2, null);
    }

    public static HomeGuess.Features features(ServerLevel level, Zones.Zone zones, LongOpenHashSet cell2, ServerPlayer player) {
        return inspect(new Scan(level, null, player), zones, cell2);
    }

    public static List<BlockPos> place2(ServerLevel level, Zones.Zone zones, double growth) {
        LongArrayList points = places(new Scan(level, null, null), zones, growth);
        List<BlockPos> result = new ArrayList<>(points.size());
        for (int i = 0; i < points.size(); i++) result.add(BlockPos.of(points.getLong(i)));
        return result;
    }

    static final class Scan {
        final ServerLevel level;
        final BlockPos center;
        final ServerPlayer player;
        final MutableBlockPos feet = new MutableBlockPos();
        final MutableBlockPos head = new MutableBlockPos();
        final MutableBlockPos ray = new MutableBlockPos();

        Scan(ServerLevel level, BlockPos center, ServerPlayer player) {
            this.level = level;
            this.center = center;
            this.player = player;
        }

        boolean loaded(int x, int z) {
            return level.getChunkSource().getChunkNow(x >> 4, z >> 4) != null;
        }

        boolean structure(double x, int y, double z) {
            return Structures.existsParts(level, BlockPos.containing(x, y, z));
        }

        boolean standable(int x, int y, int z, double growth) {
            feet.set(x, y, z);
            BlockState state = block(level, feet);
            return gettingUp(level, feet) && !Terrain.wet(state) && Terrain.standable(level, feet, growth, state);
        }

        boolean sleeps(Zones.Zone zones) {
            BlockPos bed = player.getRespawnPosition();
            return bed != null && player.getRespawnDimension() == level.dimension()
                && SurveyBlocks.sleepHere(zones, bed.getX(), bed.getY(), bed.getZ());
        }

        double seconds(Zones.Zone zones) {
            return Presence.of(level).howMany(player.getUUID(), zones, 2, level.getGameTime());
        }

        boolean decorations(Zones.Zone zones, int x0, int x1, int z0, int z1) {
            return !level.getEntitiesOfClass(HangingEntity.class, new AABB(
                x0, zones.lower(), z0, x1 + 1, zones.top(), z1 + 1), thing2 -> inside(zones, thing2.getX(), thing2.getZ())).isEmpty();
        }

        int identify(int x, int y, int z, int[] material) {
            LevelChunk piece3 = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (piece3 == null) return 0;
            ray.set(x, y, z);
            return BLOCKS.identify(piece3.getBlockState(ray), piece3, ray, material);
        }
    }

    private static final SurveyBlocks<BlockState, LevelChunk, BlockPos> BLOCKS =
        new SurveyBlocks<BlockState, LevelChunk, BlockPos>() {
            boolean door(BlockState state) { return state.getBlock() instanceof DoorBlock; }
            boolean bed(BlockState state) { return state.getBlock() instanceof BedBlock; }
            boolean storage(BlockState state) { return state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock; }
            boolean full(LevelChunk chunk, BlockPos pos) {
                Object box = chunk.getBlockEntity(pos);
                return box instanceof Container && !((Container)box).isEmpty();
            }
            boolean furnace(BlockState state) { return furnace2(state); }
            boolean workplace(BlockState state) { return work(state); }
            boolean lit(BlockState state) { return state.getLightEmission() > 0; }
            boolean window(BlockState state) {
                Block block = state.getBlock();
                return GameCompat.transparent(block) || block instanceof IronBarsBlock;
            }
            boolean decoration(BlockState state) { return decor(state); }
            boolean solid(BlockState state, LevelChunk chunk, BlockPos pos) {
                return !state.getCollisionShape(chunk, pos).isEmpty();
            }
            boolean handy(BlockState state) {
                return state.is(BlockTags.MINEABLE_WITH_SHOVEL) || state.is(Blocks.NETHERRACK);
            }
            boolean stone(BlockState state) {
                return state.is(BlockTags.BASE_STONE_OVERWORLD)
            || state.is(BlockTags.BASE_STONE_NETHER)
            || state.is(Blocks.COBBLESTONE)
            || state.is(Blocks.MOSSY_COBBLESTONE)
            || state.is(Blocks.COBBLED_DEEPSLATE);
            }
            boolean tree(BlockState state) {
                return state.is(BlockTags.LOGS)
                    || state.is(BlockTags.PLANKS)
                    || state.is(BlockTags.WOODEN_SLABS)
                    || state.is(BlockTags.WOODEN_STAIRS)
                    || state.is(BlockTags.WOODEN_FENCES);
            }
        };

    public static HomeGuess.Material material(BlockState state) { return BLOCKS.material(state); }
    public static boolean furniture(BlockState state) { return BLOCKS.furniture(state); }

    private static boolean decor(BlockState state) {
        return state.is(BlockTags.WOOL_CARPETS)
            || state.is(BlockTags.FLOWER_POTS)
            || state.is(BlockTags.BANNERS)
            || state.is(BlockTags.CANDLES)
            || state.is(BlockTags.ALL_SIGNS)
            || state.is(Blocks.BOOKSHELF)
            || state.is(Blocks.CHISELED_BOOKSHELF)
            || state.is(Blocks.DECORATED_POT)
            || state.is(Blocks.LECTERN)
            || state.is(Blocks.JUKEBOX)
            || state.is(Blocks.CAKE)
            || state.getBlock() instanceof AbstractSkullBlock;
    }

    static boolean passed(ServerLevel level, BlockPos feet, BlockPos head) {
        Block block = block(level, feet).getBlock();
        boolean open = block instanceof DoorBlock || block instanceof FenceGateBlock;
        boolean clear = block(level, head).getBlock() instanceof DoorBlock || form(level, head).isEmpty();
        if (!clear || open) return clear;
        VoxelShape lower = form(level, feet);
        return SurveyBlocks.passable(lower.isEmpty(), lower.isEmpty() ? 0 : lower.max(Axis.Y),
            lower.isEmpty() && !form(level, feet.below()).isEmpty());
    }

    static boolean gettingUp(ServerLevel level, BlockPos feet) {
        VoxelShape lower = form(level, feet);
        return lower.isEmpty() || SurveyBlocks.step(lower.max(Axis.Y));
    }

    public static boolean nature(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD)
            || state.is(BlockTags.BASE_STONE_NETHER)
            || state.is(BlockTags.MINEABLE_WITH_SHOVEL)
            || state.is(BlockTags.COAL_ORES)
            || state.is(BlockTags.IRON_ORES)
            || state.is(BlockTags.COPPER_ORES)
            || state.is(BlockTags.GOLD_ORES)
            || state.is(BlockTags.REDSTONE_ORES)
            || state.is(BlockTags.LAPIS_ORES)
            || state.is(BlockTags.DIAMOND_ORES)
            || state.is(BlockTags.EMERALD_ORES)
            || state.is(Blocks.SANDSTONE)
            || state.is(Blocks.RED_SANDSTONE)
            || state.is(Blocks.OBSIDIAN)
            || state.is(Blocks.BEDROCK)
            || state.is(Blocks.CALCITE)
            || state.is(Blocks.DRIPSTONE_BLOCK)
            || state.is(Blocks.AMETHYST_BLOCK)
            || state.is(Blocks.MOSS_BLOCK)
            || state.is(Blocks.ICE)
            || state.is(Blocks.PACKED_ICE)
            || state.is(Blocks.BLUE_ICE);
    }

    static BlockState block(ServerLevel level, BlockPos pos) {
        LevelChunk piece3 = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return piece3 == null ? Blocks.AIR.defaultBlockState() : piece3.getBlockState(pos);
    }

    private static VoxelShape form(ServerLevel level, BlockPos pos) {
        return block(level, pos).getCollisionShape(level, pos);
    }

    static boolean hard(ServerLevel level, BlockPos pos) {
        return !form(level, pos).isEmpty();
    }

    static boolean furnace2(BlockState state) {
        return state.getBlock() instanceof AbstractFurnaceBlock;
    }

    static boolean work(BlockState state) {
        return state.is(Blocks.CRAFTING_TABLE)
            || state.getBlock() instanceof AbstractFurnaceBlock
            || state.is(Blocks.ANVIL)
            || state.is(Blocks.CHIPPED_ANVIL)
            || state.is(Blocks.DAMAGED_ANVIL)
            || state.is(Blocks.SMITHING_TABLE)
            || state.is(Blocks.STONECUTTER)
            || state.is(Blocks.LOOM)
            || state.is(Blocks.CARTOGRAPHY_TABLE)
            || state.is(Blocks.FLETCHING_TABLE)
            || state.is(Blocks.BREWING_STAND)
            || state.is(Blocks.ENCHANTING_TABLE)
            || state.is(Blocks.GRINDSTONE);
    }
}
