package net.donila.friend.diary;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

import java.util.EnumMap;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class Where {
    private static final Map<ServerLevel, EnumMap<Types, Long2IntOpenHashMap>> TERRAIN = new WeakHashMap<>();
    static final int ROOF_FAR = 64;

    private Where() {
    }

    public static String word(ServerLevel world3, BlockPos feet) {
        return takesApart(world3, feet).word();
    }

    public static Where.Place takesApart(ServerLevel world3, BlockPos feet) {
        return new View(world3).describe(feet);
    }

    private static final class View extends Landscape<BlockPos> {
        final ServerLevel world;
        final MutableBlockPos cursor = new MutableBlockPos();
        View(ServerLevel world) { this.world = world; }
        int x(BlockPos pos) { return pos.getX(); }
        int y(BlockPos pos) { return pos.getY(); }
        int z(BlockPos pos) { return pos.getZ(); }
        BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
        boolean loaded(BlockPos pos) { return world.hasChunkAt(pos); }
        int land(int x, int z) { return terrain(world, x, z, Types.WORLD_SURFACE_WG); }
        int top(int x, int z) { return world.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z); }
        int surface(int x, int z) { return world.getHeight(Types.WORLD_SURFACE, x, z); }
        boolean wet(BlockPos pos) { return world.getFluidState(pos).is(FluidTags.WATER); }
        boolean air(BlockPos pos) { return world.getBlockState(pos).isAir(); }
        boolean solid(int x, int y, int z) {
            BlockState block = world.getBlockState(cursor.set(x, y, z));
            return block.blocksMotion() && !(block.getBlock() instanceof LeavesBlock);
        }
        boolean mine(BlockPos pos) { return building2(world, pos, StructureTags.MINESHAFT); }
        boolean village(BlockPos pos) { return building2(world, pos, StructureTags.VILLAGE); }
        String edgeAt(BlockPos pos) { return edge(world.getBiome(pos)); }
        boolean waterside(BlockPos pos) { return water2(world.getBiome(pos)); }
        boolean caveAt(BlockPos pos) { return cave(world.getBiome(pos)); }
        Iterable<BlockPos> area(BlockPos feet) { return BlockPos.withinManhattan(feet, 4, 2, 4); }
        BlockPos stable(BlockPos pos) { return pos.immutable(); }
        String biome(BlockPos pos) { return world.getBiome(pos).unwrapKey().map(key -> key.location().getPath()).orElse("?"); }
        boolean ocean(BlockPos pos, boolean includeShore) {
            Holder<Biome> biome = world.getBiome(pos);
            return biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH) || includeShore && biome.is(Biomes.STONY_SHORE);
        }
        boolean river(BlockPos pos) { return world.getBiome(pos).is(BiomeTags.IS_RIVER); }
    }

    static String edge(Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_RIVER)) {
            return "у реки";
        } else if (biome.is(BiomeTags.IS_BEACH) || biome.is(Biomes.STONY_SHORE)) {
            return "на берегу";
        } else if (biome.is(BiomeTags.IS_OCEAN)) {
            return "у моря";
        } else if (biome.is(Biomes.SWAMP) || biome.is(Biomes.MANGROVE_SWAMP)) {
            return "на болоте";
        } else if (cave(biome)) {
            return "в пещере";
        } else if (biome.is(Biomes.MUSHROOM_FIELDS)) {
            return "на грибном острове";
        } else if (biome.is(Biomes.DESERT)) {
            return "в пустыне";
        } else if (biome.is(BiomeTags.IS_BADLANDS)) {
            return "в пустоши";
        } else if (biome.is(BiomeTags.IS_JUNGLE)) {
            return "в джунглях";
        } else if (biome.is(BiomeTags.IS_SAVANNA)) {
            return "в саванне";
        } else if (biome.is(Biomes.CHERRY_GROVE)) {
            return "в вишнёвой роще";
        } else if (biome.is(Biomes.MEADOW)) {
            return "на лугу";
        } else if (biome.is(BiomeTags.IS_MOUNTAIN)) {
            return "в горах";
        } else if (biome.is(BiomeTags.IS_TAIGA)) {
            return "в тайге";
        } else if (biome.is(BiomeTags.IS_FOREST)) {
            return "в лесу";
        } else if (biome.is(BiomeTags.IS_HILL)) {
            return "на холмах";
        } else if (biome.is(Biomes.SNOWY_PLAINS) || biome.is(Biomes.ICE_SPIKES)) {
            return "на снежной равнине";
        } else {
            return !biome.is(Biomes.PLAINS) && !biome.is(Biomes.SUNFLOWER_PLAINS) ? "" : "в поле";
        }
    }

    private static boolean water2(Holder<Biome> biome) {
        return biome.is(BiomeTags.IS_RIVER) || biome.is(BiomeTags.IS_BEACH) || biome.is(Biomes.STONY_SHORE) || biome.is(BiomeTags.IS_OCEAN);
    }

    private static boolean cave(Holder<Biome> biome) {
        return biome.is(Biomes.DRIPSTONE_CAVES) || biome.is(Biomes.LUSH_CAVES) || biome.is(Biomes.DEEP_DARK);
    }

    private static boolean building2(ServerLevel world3, BlockPos feet, TagKey<Structure> genus) {
        return world3.structureManager().getStructureWithPieceAt(feet, genus).isValid();
    }

    public static boolean inMine(ServerLevel world3, BlockPos feet) {
        return underGround(world3, feet) || world3.dimensionType().hasSkyLight() && building2(world3, feet, StructureTags.MINESHAFT);
    }

    public static boolean underGround(ServerLevel world3, BlockPos feet) {
        if (!world3.dimensionType().hasSkyLight()) {
            return false;
        }

        int lower = lowerTerrain(world3, feet);
        return Landscape.underground(lower, () -> new View(world3).roof(feet));
    }

    public static int lowerTerrain(ServerLevel world3, BlockPos feet) {
        return terrain(world3, feet.getX(), feet.getZ(), Types.OCEAN_FLOOR_WG) - feet.getY();
    }

    public static synchronized int terrain(ServerLevel world3, int x, int z, Types type) {
        Long2IntOpenHashMap map = TERRAIN.computeIfAbsent(world3, m -> new EnumMap<>(Types.class)).computeIfAbsent(type, tr -> {
            Long2IntOpenHashMap toward = new Long2IntOpenHashMap();
            toward.defaultReturnValue(Integer.MIN_VALUE);
            return toward;
        });
        long cell = (long)x << 32 | z & 4294967295L;
        int y = map.get(cell);
        if (y == Integer.MIN_VALUE) {
            y = world3.getChunkSource().getGenerator().getBaseHeight(x, z, type, world3, world3.getChunkSource().randomState());
            map.put(cell, y);
        }

        return y;
    }

    public static boolean underRoof(ServerLevel world3, BlockPos feet) {
        return new View(world3).roof(feet) > 0;
    }

    public record Place(String word, String biome, int roof, int lower, int air, int water2, int pit) {
    }
}
