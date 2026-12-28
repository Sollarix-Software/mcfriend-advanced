/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class JumpTest {
    private JumpTest() {}

    public static void start(ServerPlayerEntity player, BlockPos from, BlockPos to) {
        JumpTrial.start(new ProbeWorld(player, from, to));
    }

    public static boolean running() { return JumpTrial.running(); }
    public static void stop() { JumpTrial.stop(); }
    public static void tickAll() { JumpTrial.tickAll(); }
}
