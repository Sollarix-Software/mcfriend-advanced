package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Target selection and hearing timeouts. Ties keep the current target. */
public final class MobAttention {
    private MobAttention() {}

    public static boolean heard(boolean alive, boolean sameWorld, long now, long until) {
        return alive && sameWorld && now <= until;
    }

    public static boolean prefer(double candidate, boolean hasTarget, double current) {
        return !hasTarget || candidate < current;
    }

    public static boolean recheck(int age, int lastCheck) {
        return age - lastCheck >= 10;
    }

    public static boolean audible(boolean client, boolean silent) {
        return !client && !silent;
    }

    public static final int LISTEN_PRIORITY = 1;

    /** Snapshot player-look goals before the caller adds their companion counterparts. */
    public static <G> List<G> mirror(Iterable<G> goals, Predicate<G> watchesPlayer) {
        List<G> copy = new ArrayList<>();
        for (G goal : goals) {
            if (watchesPlayer.test(goal)) copy.add(goal);
        }
        return copy;
    }

    public static boolean canLook(boolean memoryRegistered, java.util.function.BooleanSupplier occupied) {
        return memoryRegistered && !occupied.getAsBoolean();
    }
}
