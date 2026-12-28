package net.donila.friend.perception;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModules;
import net.donila.friend.module.SeasonAccess;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

public final class Weather extends WeatherStudy<World, BlockPos, Biome.Precipitation> {
    public static volatile Biome.Precipitation imposed;
    private static final Weather SCAN = new Weather();

    World world(BoryaEntity who) { return who.getEntityWorld(); }
    BlockPos feet(BoryaEntity who) { return who.getBlockPos(); }
    BlockPos headOf(BoryaEntity who) { return head(who); }
    boolean stormNearby(BoryaEntity who) { return false; }
    boolean raining(World world) { return happensWeather(world) && world.isRaining(); }
    boolean loaded(World world, int x, int z) { return world.isChunkLoaded(x >> 4, z >> 4); }
    int x(BlockPos pos) { return pos.getX(); }
    int y(BlockPos pos) { return pos.getY(); }
    int z(BlockPos pos) { return pos.getZ(); }
    int height(World world, int x, int z) { return world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z); }
    BlockPos at(int x, int y, int z) { return new BlockPos(x, y, z); }
    BlockPos top(World world, BlockPos feet) { return world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, feet); }
    long biomeKey(int x, int y, int z) { return BlockPos.asLong(x >> 2, y >> 2, z >> 2); }

    Biome.Precipitation sample(World world3, int x, int y, int z) {
        return world3.getBiomeForNoiseGen(x >> 2, y >> 2, z >> 2).getPrecipitation();
    }

    Biome.Precipitation falling(World world, BlockPos pos) { return falls(world, pos); }
    Biome.Precipitation biome(World world, BlockPos pos) { return precipitationAt(world, pos); }
    Biome.Precipitation none() { return Biome.Precipitation.NONE; }
    Biome.Precipitation rain() { return Biome.Precipitation.RAIN; }
    Weather.Pillar pillar(BlockPos pos, Biome.Precipitation what, double far) { return new Weather.Pillar(pos, what, far); }
    Biome.Precipitation type(Weather.Pillar pillar) { return pillar.precipitation(); }
    boolean snow(Biome.Precipitation what) { return what == Biome.Precipitation.SNOW; }
    boolean thunder(World world) { return world.isThundering(); }

    Weather.Roof cover(World world, int x, int y, int z) {
        BlockState block = world.getBlockState(new BlockPos(x, y, z));
        return roof(block.getBlock() instanceof LeavesBlock, !block.getFluidState().isEmpty(),
                    block.getMaterial().blocksMovement());
    }

    public static Weather.Summary rate(World level, BlockPos feet, BlockPos head) {
        return SCAN.evaluate(level, feet, head, SCAN.nearest(level, feet));
    }

    static Weather.Pillar nearest2(World level, BlockPos feet) { return SCAN.nearest(level, feet); }

    public static BlockPos head(BoryaEntity who) {
        BlockPos feet = who.getBlockPos();
        return new BlockPos((double)feet.getX(), (double)who.getBoundingBox().maxY, (double)feet.getZ());
    }

    private static boolean happensWeather(World world3) {
        return world3.getDimension().hasSkyLight() && !world3.getDimension().hasCeiling();
    }

    public static Biome.Precipitation falls(World world3, BlockPos where) {
        if (!world3.isRaining() || !world3.isSkyVisible(where) || world3.getTopPosition(Heightmap.Type.MOTION_BLOCKING, where).getY() > where.getY()) {
            return Biome.Precipitation.NONE;
        }
        return precipitationAt(world3, where);
    }

    private static Biome.Precipitation precipitationAt(World world, BlockPos pos) {
        Biome biome = world.getBiome(pos);
        Biome.Precipitation vanilla = biome.getPrecipitation();
        if (world.isClient || !FriendModules.enabled("sereneseasons")
                || SeasonAccess.calendar(world, world.getRegistryKey(), world.getTime(), true) == null) return vanilla;
        Object key = world.getRegistryManager().get(Registry.BIOME_KEY).getKey(biome).orElse(null);
        return Biome.Precipitation.valueOf(SeasonAccess.precipitation(world, biome, key, pos, vanilla.name(), true));
    }

    record Pillar(BlockPos top, Biome.Precipitation precipitation, double far) {
    }
}
