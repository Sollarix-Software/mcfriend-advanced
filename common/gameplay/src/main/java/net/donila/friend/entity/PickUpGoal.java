package net.donila.friend.entity;


public class PickUpGoal extends PickupPlatform {
    static final double SEARCH_RANGE = 10.0;
    static final double GRAB_RANGE = 3.2;
    static final int GIVE_UP_TICKS = 100;
    static final int CANDIDATES = 3;
    private int walkedTicks;
    private int failedMoves;

    public PickUpGoal(FriendEntity friend) {
        super(friend);
    }

    @Override
    boolean select() {
        target = candidates().stream().limit(CANDIDATES).filter(this::reachable).findFirst().orElse(null);
        return target != null;
    }

    @Override
    boolean pursuing() {
        return target != null && active() && walkedTicks < GIVE_UP_TICKS;
    }

    @Override
    public void start() {
        walkedTicks = 0;
        failedMoves = 0;
    }

    @Override
    public void stop() {
        target = null;
        stopWalking();
    }

    @Override
    public void tick() {
        if (target == null) return;
        look();
        if (rangeSquared() <= GRAB_RANGE * GRAB_RANGE) {
            friend.collect(target);
            target = null;
        } else {
            walkedTicks++;
            if (stuck() || idle() && !approach() && ++failedMoves > 3) target = null;
        }
    }
}
