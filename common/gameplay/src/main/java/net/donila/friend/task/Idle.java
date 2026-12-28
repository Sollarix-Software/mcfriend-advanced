package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;

final class Idle {
    private final boolean head;
    private final float turnRange;
    private static final double LOOK_DISTANCE = 8.0;
    private static final float TURN_MOST = 135.0F;
    private static final float PITCH_MOST = 35.0F;
    private static final float PITCH_STEP = 4.0F;
    private static final double STEP_SPEED = 0.8;
    private static final double STEP_DONE = 0.25;
    private static final double STEP_SLOW_FROM = 0.8;
    private static final double STEP_SLOWEST = 0.4;
    private static final int STEP_LIMIT = 40;
    private static final int AFTER_STEP_MIN = 8;
    private static final int AFTER_STEP_MAX = 20;
    private int nextTurn;
    private boolean looking;
    private float yaw;
    private float pitch;
    private float shownPitch;
    private final IdleWorld.Step step = new IdleWorld.Step();
    private int stepTicks;
    private Spots.Columns columns;

    Idle() {
        this(true);
    }

    Idle(boolean head) {
        this(head, TURN_MOST);
    }

    Idle(boolean head, float turnRange) {
        this.head = head;
        this.turnRange = turnRange;
    }

    void reset(BoryaEntity who, Spots.Columns columns) {
        this.columns = columns;
        this.looking = false;
        step.target = null;
        this.nextTurn = this.interval(who);
    }

    boolean stepping() {
        return step.target != null;
    }

    void halt() {
        step.target = null;
        this.looking = false;
    }

    void tick(BoryaEntity who, boolean mayStep) {
        if (who.eyes().lookedAround()) {
            step.target = null;
            this.looking = false;
        } else if (step.target != null) {
            this.shuffle(who);
        } else {
            if (--this.nextTurn <= 0) {
                this.nextTurn = this.interval(who);
                if (mayStep && IdleWorld.random(who).nextDouble() < Settings.get().idleStepAsideChance()) {
                    step.aside(who, columns);
                    if (step.target != null && who.weather().inDryByRain() && !(ErrandWorld.server(who) && Shelter.dry(Sleep.level(who), step.target))) {
                        step.target = null;
                    }

                    if (step.target != null) {
                        this.stepTicks = 0;
                        this.shuffle(who);
                        return;
                    }
                }

                this.turn(who);
            }

            if (this.looking && this.head) {
                shownPitch += Math.max(-PITCH_STEP, Math.min(PITCH_STEP, pitch - shownPitch));
                IdleWorld.look(who, shownPitch, yaw, LOOK_DISTANCE);
            }
        }
    }

    private void turn(BoryaEntity who) {
        this.yaw = IdleWorld.yaw(who) + (IdleWorld.random(who).nextFloat() * 2.0F - 1.0F) * this.turnRange;
        this.pitch = (IdleWorld.random(who).nextFloat() - IdleWorld.random(who).nextFloat()) * 35.0F;
        if (!this.looking) {
            this.shownPitch = IdleWorld.pitch(who);
            this.looking = true;
        }
    }

    private void shuffle(BoryaEntity who) {
        double dx = step.target.getX() + 0.5 - who.getX();
        double dz = step.target.getZ() + 0.5 - who.getZ();
        double gap = Math.sqrt(dx * dx + dz * dz);
        if (gap > STEP_DONE && ++stepTicks <= STEP_LIMIT) {
            double speed = STEP_SPEED * Math.max(STEP_SLOWEST, Math.min(1.0, gap / STEP_SLOW_FROM));
            step.move(who, speed, head);
        } else {
            step.target = null;
            this.looking = false;
            this.nextTurn = 8 + IdleWorld.random(who).nextInt(13);
        }
    }

    private int interval(BoryaEntity who) {
        Settings settings = Settings.get();
        int least = settings.idleLookAroundMinTicks();
        int most = settings.idleLookAroundMaxTicks();
        return least + IdleWorld.random(who).nextInt(most - least + 1);
    }
}
