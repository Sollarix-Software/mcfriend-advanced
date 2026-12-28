package net.donila.friend.skills;
import net.minecraft.server.world.ServerWorld;

/** Read both clocks from the same world before advancing the active skill record. */
public final class SkillClock {
    private SkillClock() {}

    public static void boryaExists(ServerWorld world) {
        BoryaProgress.boryaExists(world.getTimeOfDay());
    }

    public static void tick(ServerWorld world) {
        BoryaProgress.tickWorld(world.getTimeOfDay(), world.getTime(),
            () -> world.getPlayers().stream().anyMatch(player -> player.isSleeping()));
    }

    public static void clockShift(ServerWorld world) {
        BoryaProgress.clockShift(world.getTimeOfDay());
    }
}
