package net.donila.friend.debug;


import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

public final class SpeedTest {
    private SpeedTest() {}

    public static void start(ServerPlayer player, BlockPos from, BlockPos to) {
        SpeedTrial.start(new ProbeWorld(player, from, to));
    }

    public static boolean running() { return SpeedTrial.running(); }
    public static void stop() { SpeedTrial.stop(); }
    public static void tickAll() { SpeedTrial.tickAll(); }
}
