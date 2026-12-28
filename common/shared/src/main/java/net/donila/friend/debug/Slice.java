package net.donila.friend.debug;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.donila.friend.move.Moves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Slice {
    private Slice() {
    }

    public static void dump(Player player, BlockPos centre) {
        Level level = player.level();
        Direction look = player.getDirection();
        boolean alongX = look.getAxis() == Axis.X;
        TerrainSlice.dump(centre.getX(), centre.getY(), centre.getZ(), centre.toShortString(), alongX, side(look),
            (x, y, z, found) -> {
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) return ".";
                VoxelShape shape = state.getCollisionShape(level, pos);
                boolean empty = shape.isEmpty();
                return TerrainSlice.describe(found, state.getBlock().getName().getString(), state.getDestroySpeed(level, pos),
                    empty, empty ? 0 : shape.max(Axis.Y), empty ? 0 : shape.min(Axis.Y));
            });
        player.displayClientMessage(Component.literal("[срез вокруг " + centre.toShortString() + " — в логе]"), true);
    }

    public static String overJump(Level level, BlockPos from, BlockPos to, Moves.Body body) {
        List<BlockPos> blocked = new ArrayList<>(4);
        Moves.corridor(level, from, to, body.height(), body.width(), blocked);
        return TerrainSlice.overJump(blocked, () -> Moves.clearing(level, from, to, body),
            cell -> level.getBlockState(cell).getBlock().getName().getString() + " " + cell.toShortString());
    }

    private static String side(Direction look) {
        return switch (look) {
            case NORTH -> "север";
            case SOUTH -> "юг";
            case WEST -> "запад";
            default -> "восток";
        };
    }
}
