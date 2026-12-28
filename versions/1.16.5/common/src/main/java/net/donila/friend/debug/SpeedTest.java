/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class SpeedTest {
    private SpeedTest() {}

    public static void start(ServerPlayerEntity player, BlockPos from, BlockPos to) {
        SpeedTrial.start(new ProbeWorld(player, from, to));
    }

    public static boolean running() { return SpeedTrial.running(); }
    public static void stop() { SpeedTrial.stop(); }
    public static void tickAll() { SpeedTrial.tickAll(); }
}
