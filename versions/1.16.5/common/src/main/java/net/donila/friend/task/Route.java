/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Pickaxe;
import net.donila.friend.task.Underground;
import net.donila.friend.task.OwnMine;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;

final class Route extends StairRoute<BlockPos> {
    private final ServerWorld world3;
    private final BoryaEntity who;
    private final OwnMine mine;
    private final BlockPos startN;
    private final Heat heat;
    private final Placed your;
    private final BlockPos.Mutable cell = new BlockPos.Mutable();

    Route(ServerWorld world3, BoryaEntity who, OwnMine mine, BlockPos startN, int dir, int goalsY) {
        super(startN.getX(), startN.getY(), startN.getZ(), dir, goalsY);
        this.world3 = world3;
        this.who = who;
        this.mine = mine;
        this.startN = startN.toImmutable();
        this.heat = Heat.of((BlockView)world3);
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

    static int heatAfter(ServerWorld world3, Heat heat, BlockPos cell) {
        return COST.heatAfter(world3, heat, cell);
    }

    static boolean empty(ServerWorld world3, BlockPos p, BlockState s) {
        return s.isAir() || s.getCollisionShape((BlockView)world3, p).isEmpty();
    }

    static boolean harms(BlockState s) {
        return s.getBlock().isIn(BlockTags.FIRE) || s.isOf(Blocks.COBWEB) || s.isOf(Blocks.SWEET_BERRY_BUSH) || s.isOf(Blocks.WITHER_ROSE) || false;
    }

    static boolean breaks(ServerWorld world3, BoryaEntity who, OwnMine mine, Placed your, BlockPos p, BlockState s) {
        return Route.breaks(world3, who, mine, your, p, s, false);
    }

    static boolean breaks(ServerWorld world3, BoryaEntity who, OwnMine mine, Placed your, BlockPos p, BlockState s, boolean ownFloor) {
        return COST.breaks(world3, who, mine, your, p, s, ownFloor);
    }

    private static boolean natural(BlockState s) {
        return Terrain.natural(s) || s.getBlock() == Blocks.AIR /* copper cut */ || s.isOf(Blocks.BASALT) || (s.isOf(Blocks.TERRACOTTA)) || s.isOf(Blocks.SANDSTONE) || s.isOf(Blocks.RED_SANDSTONE) || s.isOf(Blocks.COBBLESTONE);
    }

    static final TunnelCost<ServerWorld,BlockPos,BlockPos.Mutable,BlockState,Direction> COST = new TunnelCost<ServerWorld,BlockPos,BlockPos.Mutable,BlockState,Direction>() {
        BlockState state(ServerWorld w,BlockPos p) { return w.getBlockState(p); }
        boolean dry(BlockState s) { return s.getFluidState().isEmpty(); }
        boolean lava(BlockState s) { return s.getFluidState().isIn(FluidTags.LAVA); }
        boolean magma(BlockState s) { return s.isOf(Blocks.MAGMA_BLOCK); }
        boolean empty(ServerWorld w,BlockPos p,BlockState s) { return Route.empty(w,p,s); }
        boolean harms(BlockState s) { return Route.harms(s); }
        boolean natural(BlockState s) { return Route.natural(s); }
        float hardness(ServerWorld w,BlockPos p,BlockState s) { return s.getHardness(w,p); }
        boolean falling(BlockState s) { return s.getBlock() instanceof FallingBlock; }
        boolean solid(ServerWorld w,BlockPos p,BlockState s) { return s.isSideSolidFullSquare(w,p,Direction.UP); }
        boolean leaky(ServerWorld w,BlockPos p,BlockState s) { return Terrain.leaky(w,p,s); }
        boolean placed(Placed placed,BlockPos p) { return placed.exists(p); }
        boolean own(OwnMine mine,BlockPos p) { return mine.own2(p); }
        boolean floor(OwnMine mine,BlockPos p) { return mine.floor2(p); }
        boolean loaded(ServerWorld w,BlockPos p) { return w.canSetBlock(p); }
        int bottom(ServerWorld w) { return 0; }
        int top(ServerWorld w) { return w.getHeight(); }
        BlockPos.Mutable cell() { return new BlockPos.Mutable(); }
        void set(BlockPos.Mutable cell,int x,int y,int z) { cell.set(x,y,z); }
        void neighbor(BlockPos.Mutable cell,BlockPos from,Direction d) { cell.set(from,d); }
        Direction[] directions() { return Direction.values(); }
        int temperature(Heat heat,BlockPos p) { return heat.at(p); }
        boolean ore(BlockState s) { return Underground.ore(s) != null; }
        boolean skilled(BlockState s) { return Pickaxe.alongSkill(s); }
        boolean tools(BoryaEntity who,BlockState s) { return Pickaxe.existsThan(who,s); }
        boolean occupied(HostileMove move,BlockPos p) { return move.exists(p); }
    };
}
