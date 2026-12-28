package net.donila.friend.perception;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModules;
import net.donila.friend.module.SeasonAccess;
import net.donila.friend.module.Weather2Module;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class Weather extends WeatherStudy<Level, BlockPos, Biome.Precipitation> {
    public static volatile Biome.Precipitation imposed;
    private static final Weather SCAN = new Weather();

    Level world(BoryaEntity who) { return who.level(); }
    BlockPos feet(BoryaEntity who) { return who.blockPosition(); }
    BlockPos headOf(BoryaEntity who) { return head(who); }
    boolean stormNearby(BoryaEntity who) { return Weather2Module.sheltering(who); }
    boolean raining(Level world) { return happensWeather(world) && world.isRaining(); }
    boolean loaded(Level world, int x, int z) { return world.hasChunk(x >> 4, z >> 4); }
    int x(BlockPos pos) { return pos.getX(); }
    int y(BlockPos pos) { return pos.getY(); }
    int z(BlockPos pos) { return pos.getZ(); }
    int height(Level world, int x, int z) { return world.getHeight(Types.MOTION_BLOCKING, x, z); }
    BlockPos at(int x, int y, int z) { return new BlockPos(x, y, z); }
    BlockPos top(Level world, BlockPos feet) { return world.getHeightmapPos(Types.MOTION_BLOCKING, feet); }
    long biomeKey(int x, int y, int z) { return BlockPos.asLong(x >> 2, y >> 2, z >> 2); }

    Biome.Precipitation sample(Level world3, int x, int y, int z) {
        BlockPos where = new BlockPos(x, y, z);
        return world3.getNoiseBiome(x >> 2, y >> 2, z >> 2).value().getPrecipitationAt(where);
    }

    Biome.Precipitation falling(Level world, BlockPos pos) { return falls(world, pos); }
    Biome.Precipitation biome(Level world, BlockPos pos) { return precipitationAt(world, pos); }
    Biome.Precipitation none() { return Biome.Precipitation.NONE; }
    Biome.Precipitation rain() { return Biome.Precipitation.RAIN; }
    Weather.Pillar pillar(BlockPos pos, Biome.Precipitation what, double far) { return new Weather.Pillar(pos, what, far); }
    Biome.Precipitation type(Weather.Pillar pillar) { return pillar.precipitation(); }
    boolean snow(Biome.Precipitation what) { return what == Biome.Precipitation.SNOW; }
    boolean thunder(Level world) { return world.isThundering(); }

    Weather.Roof cover(Level world, int x, int y, int z) {
        BlockState block = world.getBlockState(new BlockPos(x, y, z));
        return roof(block.getBlock() instanceof LeavesBlock, !block.getFluidState().isEmpty(),
                    block.blocksMotion());
    }

    public static Weather.Summary rate(Level level, BlockPos feet, BlockPos head) {
        return SCAN.evaluate(level, feet, head, SCAN.nearest(level, feet));
    }

    static Weather.Pillar nearest2(Level level, BlockPos feet) { return SCAN.nearest(level, feet); }

    public static BlockPos head(BoryaEntity who) {
        BlockPos feet = who.blockPosition();
        return BlockPos.containing(feet.getX(), who.getBoundingBox().maxY, feet.getZ());
    }

    private static boolean happensWeather(Level world3) {
        return world3.dimensionType().hasSkyLight() && !world3.dimensionType().hasCeiling();
    }

    public static Biome.Precipitation falls(Level world3, BlockPos where) {
        return world3.isRaining() && world3.canSeeSky(where) && world3.getHeightmapPos(Types.MOTION_BLOCKING, where).getY() <= where.getY()
            ? precipitationAt(world3, where)
            : Biome.Precipitation.NONE;
    }

    private static Biome.Precipitation precipitationAt(Level world, BlockPos pos) {
        var biome = world.getBiome(pos);
        Biome.Precipitation vanilla = biome.value().getPrecipitationAt(pos);
        if (world.isClientSide || !FriendModules.enabled("sereneseasons")
                || SeasonAccess.calendar(world, world.dimension(), world.getGameTime(), false) == null) return vanilla;
        return Biome.Precipitation.valueOf(SeasonAccess.precipitation(world, biome, null, pos, vanilla.name(), false));
    }

    record Pillar(BlockPos top, Biome.Precipitation precipitation, double far) {
    }
}
