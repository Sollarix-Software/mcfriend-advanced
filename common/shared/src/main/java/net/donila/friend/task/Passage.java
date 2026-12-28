package net.donila.friend.task;

import java.util.List;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Heat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

final class Passage extends PassageSearch<BlockPos> {
    private final ServerLevel world3;
    private final BoryaEntity who;
    private final OwnMine mine;
    private final List<HostileMove> move22;
    private final List<Vec3> angry2;
    private final Heat heat;
    private final Placed your;
    private final MutableBlockPos cell = new MutableBlockPos();

    Passage(ServerLevel world3, BoryaEntity who, OwnMine mine, BlockPos startN, List<HostileMove> move22, List<Vec3> angry2) {
        this.world3 = world3;
        this.who = who;
        this.mine = mine;
        this.move22 = List.copyOf(move22);
        this.angry2 = List.copyOf(angry2);
        this.heat = Heat.of(world3);
        this.your = Placed.of(world3);
        start(startN.getX(), startN.getY(), startN.getZ());
    }

    @Override BlockPos position(int x, int y, int z) { return new BlockPos(x, y, z); }

    @Override int surface(int x, int z) {
        return this.world3.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    @Override boolean accessible(int x, int y, int z) {
        return TunnelCost.accessible(y, Where.terrain(world3, x, z, Types.OCEAN_FLOOR_WG),
            angry2, p -> p.distanceToSqr(x + 0.5, y, z + 0.5), move22, x, z);
    }

    @Override int counts(int x, int y, int z) {
        return Route.COST.passage(world3, who, mine, your, cell, x, y, z, move22);
    }

    @Override int floorCost(int x, int y, int z) {
        return Route.COST.floorCost(world3, null, cell, x, y, z);
    }

    @Override boolean spills(int x, int y, int z) {
        return this.world3.getBlockState(this.cell.set(x, y, z)).getBlock() instanceof FallingBlock;
    }

    @Override boolean heat2(int x, int y, int z) {
        return Route.COST.hot(world3, heat, cell, x, y, z);
    }
}
