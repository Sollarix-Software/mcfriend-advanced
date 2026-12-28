package net.donila.friend.skills;
import net.minecraft.server.level.ServerLevel;

/** Read both clocks from the same world before advancing the active skill record. */
public final class SkillClock {
    private SkillClock() {}

    public static void boryaExists(ServerLevel world) {
        BoryaProgress.boryaExists(world.getDayTime());
    }

    public static void tick(ServerLevel world) {
        BoryaProgress.tickWorld(world.getDayTime(), world.getGameTime(),
            () -> world.players().stream().anyMatch(player -> player.isSleeping()));
    }

    public static void clockShift(ServerLevel world) {
        BoryaProgress.clockShift(world.getDayTime());
    }
}
