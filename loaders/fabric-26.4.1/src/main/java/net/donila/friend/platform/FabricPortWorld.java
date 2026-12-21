package net.donila.friend.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.Level;

public final class FabricPortWorld {
    private FabricPortWorld() {
    }

    private static Holder<WorldClock> overworldClock(Level level) {
        return level.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD);
    }

    public static long dayTime(Level level) {
        return level.clockManager().getInstance(overworldClock(level)).totalTicks();
    }

    public static void setDayTime(ServerLevel level, long ticks) {
        level.clockManager().setTotalTicks(overworldClock(level), ticks);
    }

    public static float skyAngle(Level level, BlockPos position) {
        float turns = level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, position) / 360.0F;
        return turns - (float)Math.floor(turns);
    }
}
