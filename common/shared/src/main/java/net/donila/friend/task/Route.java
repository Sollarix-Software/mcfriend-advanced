package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

final class Route extends StairRoute<BlockPos> {
    private final ServerLevel world3;
    private final BoryaEntity who;
    private final OwnMine mine;
    private final BlockPos startN;
    private final Heat heat;
    private final Placed your;
    private final MutableBlockPos cell = new MutableBlockPos();

    Route(ServerLevel world3, BoryaEntity who, OwnMine mine, BlockPos startN, int dir, int goalsY) {
        super(startN.getX(), startN.getY(), startN.getZ(), dir, goalsY);
        this.world3 = world3;
        this.who = who;
        this.mine = mine;
        this.startN = startN.immutable();
        this.heat = Heat.of(world3);
        this.your = Placed.of(world3);
    }

    @Override BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
    @Override int danger(int x, int y, int z) { return mine.priceDanger(x, y, z, startN); }

    static int sides(BlockPos offFrom, BlockPos toward) {
        return TunnelCost.direction(toward.getX() - offFrom.getX(), toward.getZ() - offFrom.getZ());
    }

    @Override int counts(int x, int y, int z, int height) {
        return COST.stairs(world3, who, mine, your, heat, cell, x, y, z, height);
    }

    static int heatAfter(ServerLevel world3, Heat heat, BlockPos cell) {
        return COST.heatAfter(world3, heat, cell);
    }

    static boolean empty(ServerLevel world3, BlockPos p, BlockState s) {
        return s.isAir() || s.getCollisionShape(world3, p).isEmpty();
    }

    static boolean harms(BlockState s) {
        return s.is(BlockTags.FIRE) || s.is(Blocks.COBWEB) || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.WITHER_ROSE) || s.is(Blocks.POWDER_SNOW);
    }

    static boolean breaks(ServerLevel world3, BoryaEntity who, OwnMine mine, Placed your, BlockPos p, BlockState s) {
        return breaks(world3, who, mine, your, p, s, false);
    }

    static boolean breaks(ServerLevel world3, BoryaEntity who, OwnMine mine, Placed your, BlockPos p, BlockState s, boolean ownFloor) {
        return COST.breaks(world3, who, mine, your, p, s, ownFloor);
    }

    private static boolean natural(BlockState s) {
        return Terrain.natural(s)
                    || s.is(BlockTags.COPPER_ORES)
                    || s.is(Blocks.CALCITE)
                    || s.is(Blocks.DRIPSTONE_BLOCK)
                    || s.is(Blocks.SMOOTH_BASALT)
                    || s.is(Blocks.AMETHYST_BLOCK)
                    || s.is(BlockTags.TERRACOTTA)
                    || s.is(Blocks.SANDSTONE)
                    || s.is(Blocks.RED_SANDSTONE)
                    || s.is(Blocks.COBBLESTONE)
                    || s.is(Blocks.COBBLED_DEEPSLATE)
                    || s.is(Blocks.RAW_COPPER_BLOCK)
                    || s.is(Blocks.RAW_IRON_BLOCK);
    }

    static final TunnelCost<ServerLevel,BlockPos,MutableBlockPos,BlockState,Direction> COST = new TunnelCost<ServerLevel,BlockPos,MutableBlockPos,BlockState,Direction>() {
        BlockState state(ServerLevel w,BlockPos p) { return w.getBlockState(p); }
        boolean dry(BlockState s) { return s.getFluidState().isEmpty(); }
        boolean lava(BlockState s) { return s.getFluidState().is(FluidTags.LAVA); }
        boolean magma(BlockState s) { return s.is(Blocks.MAGMA_BLOCK); }
        boolean empty(ServerLevel w,BlockPos p,BlockState s) { return Route.empty(w,p,s); }
        boolean harms(BlockState s) { return Route.harms(s); }
        boolean natural(BlockState s) { return Route.natural(s); }
        float hardness(ServerLevel w,BlockPos p,BlockState s) { return s.getDestroySpeed(w,p); }
        boolean falling(BlockState s) { return s.getBlock() instanceof FallingBlock; }
        boolean solid(ServerLevel w,BlockPos p,BlockState s) { return s.isFaceSturdy(w,p,Direction.UP); }
        boolean leaky(ServerLevel w,BlockPos p,BlockState s) { return Terrain.leaky(w,p,s); }
        boolean placed(Placed placed,BlockPos p) { return placed.exists(p); }
        boolean own(OwnMine mine,BlockPos p) { return mine.own2(p); }
        boolean floor(OwnMine mine,BlockPos p) { return mine.floor2(p); }
        boolean loaded(ServerLevel w,BlockPos p) { return w.isLoaded(p); }
        int bottom(ServerLevel w) { return w.getMinBuildHeight(); }
        int top(ServerLevel w) { return w.getMaxBuildHeight(); }
        MutableBlockPos cell() { return new MutableBlockPos(); }
        void set(MutableBlockPos cell,int x,int y,int z) { cell.set(x,y,z); }
        void neighbor(MutableBlockPos cell,BlockPos from,Direction d) { cell.setWithOffset(from,d); }
        Direction[] directions() { return Direction.values(); }
        int temperature(Heat heat,BlockPos p) { return heat.at(p); }
        boolean ore(BlockState s) { return Underground.ore(s) != null; }
        boolean skilled(BlockState s) { return Pickaxe.alongSkill(s); }
        boolean tools(BoryaEntity who,BlockState s) { return Pickaxe.existsThan(who,s); }
        boolean occupied(HostileMove move,BlockPos p) { return move.exists(p); }
    };
}
