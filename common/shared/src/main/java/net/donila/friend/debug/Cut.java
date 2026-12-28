package net.donila.friend.debug;

import java.io.IOException;
import net.donila.friend.move.Moves;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class Cut extends VolumeCapture {
    private Cut() {}

    private static Cell coordinates(BlockPos pos) {
        return new Cell(pos.getX(), pos.getY(), pos.getZ());
    }

    public static Cut.Done write(Level level, BlockPos a, BlockPos b, BlockPos start, BlockPos goal, Moves.Body body, String tool, String name) throws IOException {
        return capture((x, y, z) -> {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            return state.isAir() ? null : BlockStateParser.serialize(state);
        }, coordinates(a), coordinates(b), coordinates(start), coordinates(goal), body, tool, name);
    }

    public static long cells(BlockPos a, BlockPos b) {
        return volume(coordinates(a), coordinates(b));
    }

    public record Done(String name, int blocks, long cells) {
    }
}
