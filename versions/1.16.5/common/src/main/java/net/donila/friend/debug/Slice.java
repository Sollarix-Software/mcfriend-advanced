package net.donila.friend.debug;

import net.donila.friend.shim.ServerValues;

import net.donila.friend.platform.PositionText;
import net.minecraft.text.LiteralText;

import java.util.ArrayList;
import net.donila.friend.move.Moves;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class Slice {
    private Slice() {
    }

    public static void dump(PlayerEntity player, BlockPos centre) {
        World level = player.getEntityWorld();
        Direction look = player.getHorizontalFacing();
        boolean alongX = look.getAxis() == Direction.Axis.X;
        TerrainSlice.dump(centre.getX(), centre.getY(), centre.getZ(), PositionText.format(centre), alongX, side(look),
            (x, y, z, found) -> {
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) return ".";
                VoxelShape shape = state.getCollisionShape(level, pos);
                boolean empty = shape.isEmpty();
                return TerrainSlice.describe(found, ServerValues.blockName(state.getBlock()).getString(), state.getHardness(level, pos),
                    empty, empty ? 0 : shape.getMax(Direction.Axis.Y), empty ? 0 : shape.getMin(Direction.Axis.Y));
            });
        player.sendMessage((Text)new LiteralText((String)("[срез вокруг " + PositionText.format(centre) + " — в логе]")), true);
    }

    public static String overJump(World level, BlockPos from, BlockPos to, Moves.Body body) {
        ArrayList<BlockPos> blocked = new ArrayList<BlockPos>(4);
        Moves.corridor((BlockView)level, from, to, body.height(), body.width(), blocked);
        return TerrainSlice.overJump(blocked, () -> Moves.clearing(level, from, to, body),
            cell -> ServerValues.blockName(level.getBlockState(cell).getBlock()).getString() + " " + PositionText.format(cell));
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

