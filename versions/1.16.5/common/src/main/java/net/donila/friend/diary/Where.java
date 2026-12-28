/*
 * Decompiled with CFR 0.152, ported to 1.16.5.
 * Логика описания места сохранена; биомы — через Biome.Category (BiomeTags нет в 1.16.5),
 * структуры — StructureFeature. Биомы 1.17+ (вишня/луг/мангр/пещерные) вырезаны.
 */
package net.donila.friend.diary;
import net.minecraft.util.registry.BuiltinRegistries;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

import java.util.EnumMap;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.feature.StructureFeature;

public final class Where {
    private static final Map<ServerWorld, EnumMap<Heightmap.Type, Long2IntOpenHashMap>> TERRAIN = new WeakHashMap<ServerWorld, EnumMap<Heightmap.Type, Long2IntOpenHashMap>>();
    static final int ROOF_FAR = 64;

    private Where() {
    }

    public static String word(ServerWorld world3, BlockPos feet) {
        return Where.takesApart(world3, feet).word();
    }

    public static Place takesApart(ServerWorld world3, BlockPos feet) {
        return new View(world3).describe(feet);
    }

    private static final class View extends Landscape<BlockPos> {
        final ServerWorld world;
        final BlockPos.Mutable cursor = new BlockPos.Mutable();
        View(ServerWorld world) { this.world = world; }
        int x(BlockPos pos) { return pos.getX(); }
        int y(BlockPos pos) { return pos.getY(); }
        int z(BlockPos pos) { return pos.getZ(); }
        BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
        boolean loaded(BlockPos pos) { return world.isChunkLoaded(pos); }
        int land(int x, int z) { return terrain(world, x, z, Heightmap.Type.WORLD_SURFACE_WG); }
        int top(int x, int z) { return world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z); }
        int surface(int x, int z) { return world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z); }
        boolean wet(BlockPos pos) { return world.getFluidState(pos).isIn(FluidTags.WATER); }
        boolean air(BlockPos pos) { return world.getBlockState(pos).isAir(); }
        boolean solid(int x, int y, int z) {
            BlockState block = world.getBlockState(cursor.set(x, y, z));
            return block.getMaterial().blocksMovement() && !(block.getBlock() instanceof LeavesBlock);
        }
        boolean mine(BlockPos pos) { return building2(world, pos, StructureFeature.MINESHAFT); }
        boolean village(BlockPos pos) { return building2(world, pos, StructureFeature.VILLAGE); }
        String edgeAt(BlockPos pos) { return edge(world.getBiome(pos)); }
        boolean waterside(BlockPos pos) { return water2(world.getBiome(pos)); }
        boolean caveAt(BlockPos pos) { return cave(world.getBiome(pos)); }
        Iterable<BlockPos> area(BlockPos feet) { return BlockPos.iterateOutwards(feet, 4, 2, 4); }
        BlockPos stable(BlockPos pos) { return pos.toImmutable(); }
        String biome(BlockPos pos) {
            Identifier key = BuiltinRegistries.BIOME.getId(world.getBiome(pos));
            return key == null ? "?" : key.getPath();
        }
        boolean ocean(BlockPos pos, boolean includeShore) {
            Biome biome = world.getBiome(pos);
            return biome.getCategory() == Biome.Category.OCEAN || biome.getCategory() == Biome.Category.BEACH
                || includeShore && biome == BuiltinRegistries.BIOME.get(BiomeKeys.STONE_SHORE);
        }
        boolean river(BlockPos pos) { return world.getBiome(pos).getCategory() == Biome.Category.RIVER; }
    }

    static String edge(Biome biome) {
        Biome.Category toward = biome.getCategory();
        if (toward == Biome.Category.RIVER) {
            return "у реки";
        }
        if (toward == Biome.Category.BEACH || biome == BuiltinRegistries.BIOME.get(BiomeKeys.STONE_SHORE)) {
            return "на берегу";
        }
        if (toward == Biome.Category.OCEAN) {
            return "у моря";
        }
        if (toward == Biome.Category.SWAMP) {
            return "на болоте";
        }
        if (Where.cave(biome)) {
            return "в пещере";
        }
        if (toward == Biome.Category.MUSHROOM) {
            return "на грибном острове";
        }
        if (toward == Biome.Category.DESERT) {
            return "в пустыне";
        }
        if (toward == Biome.Category.MESA) {
            return "в пустоши";
        }
        if (toward == Biome.Category.JUNGLE) {
            return "в джунглях";
        }
        if (toward == Biome.Category.SAVANNA) {
            return "в саванне";
        }
        if (toward == Biome.Category.EXTREME_HILLS) {
            return "в горах";
        }
        if (toward == Biome.Category.TAIGA) {
            return "в тайге";
        }
        if (toward == Biome.Category.FOREST) {
            return "в лесу";
        }
        if (toward == Biome.Category.ICY || biome == BuiltinRegistries.BIOME.get(BiomeKeys.ICE_SPIKES)) {
            return "на снежной равнине";
        }
        if (toward == Biome.Category.PLAINS) {
            return "в поле";
        }
        return "";
    }

    private static boolean water2(Biome biome) {
        Biome.Category toward = biome.getCategory();
        return toward == Biome.Category.RIVER || toward == Biome.Category.BEACH || toward == Biome.Category.OCEAN || biome == BuiltinRegistries.BIOME.get(BiomeKeys.STONE_SHORE);
    }

    // 1.16.5: пещерных биомов (dripstone/lush/deep_dark) нет; пещера определяется по воздуху.
    private static boolean cave(Biome biome) {
        return false;
    }

    private static boolean building2(ServerWorld world3, BlockPos feet, StructureFeature<?> genus) {
        StructureStart<?> began = world3.getStructureAccessor().getStructureAt(feet, true, genus);
        return began != null && began.hasChildren();
    }

    public static boolean inMine(ServerWorld world3, BlockPos feet) {
        return Where.underGround(world3, feet) || world3.getDimension().hasSkyLight() && Where.building2(world3, feet, StructureFeature.MINESHAFT);
    }

    public static boolean underGround(ServerWorld world3, BlockPos feet) {
        if (!world3.getDimension().hasSkyLight()) {
            return false;
        }
        int lower = Where.lowerTerrain(world3, feet);
        return Landscape.underground(lower, () -> new View(world3).roof(feet));
    }

    public static int lowerTerrain(ServerWorld world3, BlockPos feet) {
        return Where.terrain(world3, feet.getX(), feet.getZ(), Heightmap.Type.OCEAN_FLOOR_WG) - feet.getY();
    }

    public static synchronized int terrain(ServerWorld world3, int x, int z, Heightmap.Type type) {
        long cell;
        Long2IntOpenHashMap map = TERRAIN.computeIfAbsent(world3, m -> new EnumMap<Heightmap.Type, Long2IntOpenHashMap>(Heightmap.Type.class)).computeIfAbsent(type, tr -> {
            Long2IntOpenHashMap toward = new Long2IntOpenHashMap();
            toward.defaultReturnValue(Integer.MIN_VALUE);
            return toward;
        });
        int y = map.get(cell = (long)x << 32 | (long)z & 0xFFFFFFFFL);
        if (y == Integer.MIN_VALUE) {
            y = world3.getChunkManager().getChunkGenerator().getHeight(x, z, type);
            map.put(cell, y);
        }
        return y;
    }

    public static boolean underRoof(ServerWorld world3, BlockPos feet) {
        return new View(world3).roof(feet) > 0;
    }

    public record Place(String word, String biome, int roof, int lower, int air, int water2, int pit) {
    }
}
