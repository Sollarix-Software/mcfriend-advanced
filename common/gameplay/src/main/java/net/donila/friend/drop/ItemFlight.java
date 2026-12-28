package net.donila.friend.drop;

/** Ballistics for a thrown item with per-tick drag and gravity. */
public abstract class ItemFlight {
    public static final float SPEED = 0.3F;
    public static final float LIFT = 0.1F;
    public static final int DELAY = 40;
    static final double FAR_ON_PREP_SPEED = 11.1;
    static final int UNDER_FEET_WAIT = 10;
    static final float UNDER_FEET_FAR = 0.5F;
    static final double UP_CLOSE = 1.2;
    static final double UP_NOT_SHARP = 1.0;
    static final double UP_ASIDE_NOT_SHARP = 0.6;

    interface Sweep<V> {
        V vector(double x, double y, double z);
        V plus(V start, double x, double y, double z);
        boolean clear(V pos);
        boolean free(V from, V to);
    }

    static float speed(double x, double z) {
        return (float)Math.min(UNDER_FEET_FAR, Math.hypot(x, z) / FAR_ON_PREP_SPEED);
    }

    static <V> V arc(Sweep<V> sweep, V hand, double dx, double dy, double dz) {
        boolean close = Math.hypot(dx, dz) <= UP_CLOSE;
        double asideX = close ? 0 : dx;
        double asideZ = close ? 0 : dz;
        double aside = Math.hypot(asideX, asideZ);
        double up = dy + 0.3;
        double g = 0.04;
        double d = 0.98;
        double bound = -g / (1.0 - d);

        for (int tick2 = 6; tick2 <= 40; tick2++) {
            double sum = (1.0 - Math.pow(d, tick2)) / (1.0 - d);
            double v0 = g + bound + (up - tick2 * bound) / sum;
            double w0 = aside / sum;
            double approach = bound + (v0 - g - bound) * Math.pow(d, tick2 - 1);
            if (!(approach > -0.05) && !(v0 > 1.0) && !(w0 > 0.6)) {
                double wx = aside < 1.0E-4 ? 0.0 : asideX / aside * w0;
                double wz = aside < 1.0E-4 ? 0.0 : asideZ / aside * w0;
                if (clean(sweep, hand, wx, v0, wz, tick2)) {
                    return sweep.vector(wx, v0, wz);
                }
            }
        }

        return null;
    }

    private static <V> boolean clean(Sweep<V> sweep, V offFrom, double wx, double vy, double wz, int tick2) {
        V was = offFrom;
        double x = wx;
        double y = vy;
        double z = wz;
        if (!sweep.clear(offFrom)) {
            return false;
        }

        for (int tr = 0; tr < tick2; tr++) {
            y -= 0.04;
            V became = sweep.plus(was, x, y, z);
            if (!sweep.free(was, became) || !sweep.clear(became)) {
                return false;
            }

            was = became;
            x *= 0.98;
            y *= 0.98;
            z *= 0.98;
        }

        return true;
    }

    static <S> S take(int slots, S empty, int amount, java.util.function.IntFunction<S> get,
            java.util.function.Predicate<S> compatible, java.util.function.ToIntFunction<S> count,
            java.util.function.BiFunction<S,Integer,S> copy, java.util.function.ObjIntConsumer<S> add,
            java.util.function.IntConsumer clear, Runnable changed) {
        S out = empty;
        for (int i = 0; i < slots && amount > 0; i++) {
            S stack = get.apply(i);
            if (count.applyAsInt(stack) == 0 || !compatible.test(stack)) continue;
            int taken = Math.min(amount, count.applyAsInt(stack));
            if (out == empty) out = copy.apply(stack, taken);
            else add.accept(out, taken);
            add.accept(stack, -taken);
            amount -= taken;
            if (count.applyAsInt(stack) == 0) clear.accept(i);
        }
        if (out != empty) changed.run();
        return out;
    }

    static String label(String name, int count) {
        return count > 1 ? name + " ×" + count : name;
    }
}
