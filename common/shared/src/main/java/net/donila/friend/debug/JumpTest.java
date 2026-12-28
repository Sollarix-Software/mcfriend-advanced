package net.donila.friend.debug;


import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

public final class JumpTest {
    private JumpTest() {}

    public static void start(ServerPlayer player, BlockPos from, BlockPos to) {
        JumpTrial.start(new ProbeWorld(player, from, to));
    }

    public static boolean running() { return JumpTrial.running(); }
    public static void stop() { JumpTrial.stop(); }
    public static void tickAll() { JumpTrial.tickAll(); }
}
