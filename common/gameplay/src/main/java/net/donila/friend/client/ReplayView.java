package net.donila.friend.client;

import java.util.function.ToDoubleFunction;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.platform.ClientOnly;

/** State and framing of the local spectator camera. */
@ClientOnly
public abstract class ReplayView {
    private static boolean on;
    private static double far = 6.0;

    public static String againKey() {
        on = !on;
        return on ? "Камера за Ходоком: вкл, " + (int)far + " бл. Режим наблюдателя: /gamemode spectator" : "Камера за Ходоком: выкл";
    }

    public static String installFar(double value) {
        far = value;
        on = true;
        return "Камера за Ходоком: вкл, " + (int)far + " бл";
    }

    protected static <E> E actor(Iterable<E> entities, ToDoubleFunction<E> distance) {
        if (!on) return null;
        E actor = null;
        double nearest = Double.MAX_VALUE;
        for (E entity : entities) {
            if (!(entity instanceof WalkerEntity) || entity instanceof BoryaEntity) continue;
            double d = distance.applyAsDouble(entity);
            if (d < nearest) {
                nearest = d;
                actor = entity;
            }
        }
        return actor;
    }

    protected static double axis(double value, double look) { return value - look * far; }
    protected static double height(double y, double height, double look, double eyes) {
        return axis(y + height * 0.8, look) - eyes;
    }
}
