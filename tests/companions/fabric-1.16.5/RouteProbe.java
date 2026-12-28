package net.donila.friend.move;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.Bootstrap;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.tag.RequiredTagListRegistry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

/** Run the shared planner against real 1.16.5 collision shapes, in a separate JVM. */
public final class RouteProbe implements BlockView {
    private final Map<BlockPos, BlockState> blocks = new HashMap<>();

    @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
    @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }

    @Override public BlockState getBlockState(BlockPos pos) {
        return blocks.getOrDefault(pos, pos.getY() < 64 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        Bootstrap.initialize();
        RequiredTagListRegistry.clearAllTags();
        RouteProbe world = new RouteProbe();
        BlockPos at = new BlockPos(-1, 64, -1);
        BlockPos next = at.east();
        Moves.Body body = new Moves.Body(5.0, 0.6, 1.8, true, 0.6);
        List<Move> moves = new ArrayList<>();
        require(Terrain.standable(world, at, body.height()), "flat ground");
        Moves.from(world, at, body, moves);
        require(moves.stream().anyMatch(m -> m.to().equals(next) && m.kind() == Move.Kind.WALK), "walk across zero");
        world.blocks.put(next.up(), Blocks.STONE.getDefaultState());
        require(!Terrain.standable(world, next, body.height()), "no headroom");
        List<BlockPos> obstacles = new ArrayList<>();
        Moves.broken(world, at, next, body.height(), body.width(), Move.Kind.WALK, obstacles);
        require(obstacles.contains(next.up()), "identify the obstructing block");
        world.blocks.clear();
        world.blocks.put(next, Blocks.STONE_PRESSURE_PLATE.getDefaultState());
        world.blocks.put(next.down(3).west(), Blocks.TNT.getDefaultState());
        require(!Terrain.passable(world, next), "reject a pressure plate connected to TNT");
        world.blocks.remove(next.down(3).west());
        world.blocks.put(next.down(4), Blocks.TNT.getDefaultState());
        require(Terrain.passable(world, next), "preserve the three-block detection depth");
        world.blocks.put(next, Blocks.CACTUS.getDefaultState());
        require(Terrain.painIn(world, next), "contact hazard");
        world.blocks.put(next.down(), Blocks.MAGMA_BLOCK.getDefaultState());
        require(Terrain.painUnder(world, next.down()), "floor hazard");
        System.out.println("CI_ROUTE_ADAPTER_OK");
    }
}
