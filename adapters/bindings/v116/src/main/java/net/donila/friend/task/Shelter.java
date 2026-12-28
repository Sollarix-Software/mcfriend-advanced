package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Zones;
import net.donila.friend.move.Terrain;
import net.donila.friend.perception.Weather;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

public final class Shelter extends ShelterRoutine {
    static final List<Block> FURNACE = List.of(Blocks.FURNACE, Blocks.SMOKER, Blocks.BLAST_FURNACE, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE);

    static final class Cells {
        BlockPos fromWhere;
        BlockPos hid2;
        final List<BlockPos> failure2 = new ArrayList<>();
        final Set<BlockPos> withoutExit = new HashSet<>();
        final Map<BlockPos, Long> bad = new HashMap<>();
    }

    public BlockPos hid2() {
        return cells.hid2;
    }

    void hid2(BlockPos where) {
        cells.hid2 = where;
    }

    public void failure(BoryaEntity who, BlockPos where) {
        cells.bad.put(where, who.getEntityWorld().getTime() + 1200L);
        this.search(who);
    }

    static Place inHome(BoryaEntity who) {
        return ErrandWorld.server(who)
            ? new Search(Sleep.level(who)).atHome(who, ErrandWorld.block(who)) : null;
    }

    public static boolean home2(BoryaEntity who) {
        return HomeShelter.inside(who);
    }

    public static BlockPos furnaceHome(BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        return home != null && ErrandWorld.server(who) ? new Search(Sleep.level(who)).furnace(home) : null;
    }

    private static final class Search extends HomeShelter<BlockPos> {
        private final ServerWorld world;
        Search(ServerWorld world) { this.world = world; }
        private final BlockPos.Mutable cursor = new BlockPos.Mutable();
        Iterable<BlockPos> positions(Zones.Zone zone, double height) { return HomeGuess.place2(world, zone, height); }
        double distance(BlockPos p, BlockPos q) { return ErrandWorld.distanceSquared(p, q); }
        double centerDistance(BlockPos p, double x, double y, double z) { return p.getSquaredDistance(x, y, z, false); }
        boolean hearth(int x, int y, int z) {
            return FURNACE.contains(world.getBlockState(cursor.set(x, y, z)).getBlock());
        }
        int roofHeight(BlockPos feet) { return world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, feet).getY(); }
        int cover(BlockPos feet, int y) {
            BlockState block = world.getBlockState(cursor.set(feet.getX(), y, feet.getZ()));
            if (block.getBlock() instanceof LeavesBlock) return 1;
            return block.getMaterial().blocksMovement() || !block.getFluidState().isEmpty() ? -1 : 0;
        }
        Place place(BlockPos p, Kind kind, double distance) { return new Place(p, kind, distance, 0); }
        int x(BlockPos pos) { return pos.getX(); }
        int y(BlockPos pos) { return pos.getY(); }
        int z(BlockPos pos) { return pos.getZ(); }
        BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
        boolean loaded(int x, int z) { return world.isChunkLoaded(x >> 4, z >> 4); }
        int top(int x, int z) { return world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z); }
        boolean stands(BlockPos p, double growth) { return Terrain.standable(world, p, growth); }
        boolean emptyFluid(BlockPos p) { return world.getFluidState(p).isEmpty(); }
        boolean dry(BlockPos p) { return Shelter.dry(world, p); }
        boolean roof(BlockPos p) { return underRoof(world, p); }
        boolean climber(BlockPos p) { return Shelter.climber(world, p); }
        boolean passable(BlockPos p) { return Terrain.passable(world, p); }
    }

    static BlockPos inPillar(ServerWorld world, BlockPos from, int x, int z, double growth) {
        return new Search(world).pillar(from, x, z, growth);
    }

    static BlockPos inDeeper(ServerWorld world, BlockPos cell, double growth) {
        return new Search(world).deeper(cell, growth);
    }

    static boolean dry(ServerWorld world3, BlockPos feet) {
        return Weather.falls((World)world3, feet) == Biome.Precipitation.NONE && Weather.falls((World)world3, feet.up()) == Biome.Precipitation.NONE && (Shelter.underRoof(world3, feet) || world3.isRaining());
    }

    static boolean underRoof(ServerWorld world3, BlockPos feet) {
        return world3.getTopPosition(Heightmap.Type.MOTION_BLOCKING, feet).getY() > feet.getY() + 1;
    }

    static boolean dryThere(BoryaEntity who) {
        ServerWorld world3;
        World world = who.getEntityWorld();
        return world instanceof ServerWorld && Shelter.dry(world3 = (ServerWorld)world, who.getBlockPos());
    }

    private boolean byFailure(BlockPos where) {
        return HomeShelter.nearFailure(cells.failure2, p -> p.getManhattanDistance(where));
    }

    private boolean exit(ServerWorld world, BlockPos start, double height) {
        return new Search(world).exit(cells.withoutExit, start, height);
    }

    private static boolean climber(ServerWorld world3, BlockPos where) {
        return world3.getBlockState(where).isIn(BlockTags.CLIMBABLE);
    }

    public record Place(BlockPos where, Kind kind, double far, int move) {
        public String word() {
            return this.kind == Kind.THERE ? this.kind.word2 : String.format(Locale.ROOT, "%s, %.0f бл, ходов %d", this.kind.word2, this.far, this.move);
        }
    }

    public static enum Kind {
        THERE("уже в укрытии"),
        HOME("дом"),
        HOME_BY_FURNACE("дом, у печки"),
        ROOF("под крышей"),
        LEAF("под листвой"),
        DRY("на сухом, где дождя нет");

        public final String word2;

        private Kind(String word2) {
            this.word2 = word2;
        }
    }

    @Override
    boolean failed(Place place) { return byFailure(place.where()); }

    @Override
    boolean hasExit(BoryaEntity who, Place place) {
        return exit((ServerWorld)who.getEntityWorld(), place.where(), who.getHeight());
    }

    @Override
    Place inspect(BoryaEntity who, int dx, int dz) {
        return new Search(Sleep.level(who)).inspect(cells.fromWhere, dx, dz, ErrandWorld.height(who), this::byFailure);
    }
}
