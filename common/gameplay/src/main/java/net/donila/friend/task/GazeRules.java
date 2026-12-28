package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;

/** The yaw convention and thresholds are the same for all native look controls. */
public abstract class GazeRules {
    public static final float HEAD_SLACK = 10.0F;
    static final float BODY_STEP = 9.0F;
    public static boolean BODY_BY_FEET = true;
    static final double THAT_SAME_POINT = 1.0E-4;

    private static float error(double dx, double dz, float yaw) {
        float desired = (float)(Gaze.angle(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        return Gaze.wrap(desired - yaw);
    }

    static double aside(double dx, double dz, float head) {
        return dx * dx + dz * dz < 1.0E-6 ? 0.0 : Math.abs(error(dx, dz, head));
    }

    interface Point<P> { P at(double x, double y, double z); }

    static <P> P pupil(P point, double x, double y, double z, double eyeX, double eyeZ,
                       float head, float movement, Point<P> create) {
        double dx = x - eyeX, dz = z - eyeZ;
        double far = Math.hypot(dx, dz);
        if (far < 0.001) return point;
        float past = error(dx, dz, head);
        float limit = movement * 0.9F;
        if (Math.abs(past) <= limit) return point;
        double turn = Math.toRadians(head + Math.copySign(limit, past));
        return create.at(eyeX - Math.sin(turn) * far, y, eyeZ + Math.cos(turn) * far);
    }

    static void turn(Object who, double dx, double dz, float body, int headLimit, java.util.function.DoubleConsumer set) {
        if (dx * dx + dz * dz < 1.0E-4) return;
        float off = error(dx, dz, body);
        float reach = headLimit - HEAD_SLACK;
        if (Math.abs(off) <= reach) return;
        if (BODY_BY_FEET && who instanceof WalkerEntity && ((WalkerEntity)who).feetInRidesBody()) return;
        if (who instanceof BoryaEntity && ((BoryaEntity)who).runOffFromAngry()) return;
        float turn = Math.max(-BODY_STEP, Math.min(BODY_STEP, off - Math.copySign(reach, off)));
        set.accept(body + turn);
    }

    static void release(BoryaEntity who, Object goal, double distanceSquared) {
        if (goal != null && (who.eyes().who2() == goal || distanceSquared <= THAT_SAME_POINT)) {
            who.eyes().release2();
        }
    }

    static <P> void trackPoint(P current, P point, java.util.function.ToDoubleBiFunction<P,P> squared,
                               java.util.function.Consumer<P> focus) {
        if (current == null || squared.applyAsDouble(current, point) > THAT_SAME_POINT) focus.accept(point);
    }

    static <E> void trackEntity(Object current, E target, java.util.function.Consumer<E> focus) {
        if (current != target) focus.accept(target);
    }

    static void face(Object who, boolean sleeping, Runnable look, double dx, double dz, float body,
                     int limit, java.util.function.DoubleConsumer set) {
        if (sleeping) return;
        look.run();
        turn(who, dx, dz, body, limit, set);
    }
}
