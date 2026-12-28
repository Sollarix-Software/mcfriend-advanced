package net.donila.friend.entity;

/** One continuous mining attempt, independent of the loader's Goal lifecycle. */
final class MineAction<P, S> {
    static final double REACH = 3.2;
    private static final int SWING_TICKS = 6;
    private static final int GIVE_UP_TICKS = 100;

    interface Worker<P, S> {
        boolean hasTool();
        P wanted();
        boolean reachable(P pos);
        void forget(P pos);
        boolean ore(P pos);
        void halt();
        double distance(P pos);
        void look(P pos);
        boolean stuck();
        void walkIfIdle(P pos);
        S state(P pos);
        void swing(P pos, S state);
        double speed(P pos, S state);
        void cracks(P pos, int stage);
        void mine(P pos);
    }

    private final Worker<P, S> worker;
    private P target;
    private double progress;
    private int walkedTicks;
    private int sinceSwing;

    MineAction(Worker<P, S> worker) { this.worker = worker; }

    boolean canStart() {
        if (!worker.hasTool()) return false;
        P wanted = worker.wanted();
        if (wanted == null) return false;
        if (worker.reachable(wanted)) return true;
        worker.forget(wanted);
        return false;
    }

    boolean canContinue() {
        return target != null && worker.hasTool() && worker.ore(target) && walkedTicks < GIVE_UP_TICKS;
    }

    void start() {
        select(worker.wanted());
        sinceSwing = 0;
    }

    private void select(P next) {
        target = next;
        progress = 0;
        walkedTicks = 0;
    }

    void stop() {
        if (target != null) {
            worker.cracks(target, -1);
            if (walkedTicks >= GIVE_UP_TICKS) worker.forget(target);
        }
        target = null;
        worker.halt();
    }

    void tick() {
        if (target == null) return;
        worker.look(target);
        double distance = worker.distance(target);
        if (distance > REACH) {
            P current = worker.wanted();
            worker.cracks(target, -1);
            if (current != null && !current.equals(target) && worker.distance(current) < distance) {
                select(current);
                worker.halt();
                return;
            }
            walkedTicks++;
            progress = 0;
            if (worker.stuck()) {
                worker.forget(target);
                target = null;
            } else {
                worker.walkIfIdle(target);
            }
            return;
        }
        worker.halt();
        S state = worker.state(target);
        if (++sinceSwing >= SWING_TICKS) {
            sinceSwing = 0;
            worker.swing(target, state);
        }
        progress += worker.speed(target, state);
        worker.cracks(target, Math.min(9, (int)(progress * 10)));
        if (progress >= 1) {
            worker.mine(target);
            worker.cracks(target, -1);
            target = null;
        }
    }

    static double step(float hardness, float speed, boolean suitable) {
        if (hardness < 0) return 0;
        if (hardness == 0) return 1;
        return speed / hardness / (suitable ? 30.0 : 100.0);
    }
}
