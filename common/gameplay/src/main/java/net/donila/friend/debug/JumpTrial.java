package net.donila.friend.debug;

import net.donila.friend.platform.PositionText;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;


final class JumpTrial extends MotionTrack {
    private static final int COUNTDOWN = 80;
    private static final double MIN_RUNUP = 5.0;
    private static final int MAX_RUNUP_TICKS = 300;
    private static final int MAX_AIR_TICKS = 60;
    private static JumpTrial active;
    private final List<double[]> flight = new ArrayList<>();
    private final List<String> summary = new ArrayList<>();
    private int legIndex;
    private JumpTrial.Phase phase;
    private int ticks;
    private Point last;
    private Point launchAt;
    private boolean airborne;
    private double launchSpeed;
    private double peak;

    private static boolean isWalker(JumpTrial.Leg leg) {
        return leg == JumpTrial.Leg.WALKER_WALK || leg == JumpTrial.Leg.WALKER_RUN;
    }

    private JumpTrial(ProbeWorld world) {
        super(world);
    }

    public static boolean running() {
        return active != null;
    }

    static void start(ProbeWorld world) {
        JumpTrial test = new JumpTrial(world);
        if (test.length < 5.0) {
            world.say("[прыжок] " + "Разбег коротковат: нужно хотя бы 5 блоков");
        } else {
            active = test;
            McFriend.LOGGER
                .info(
                    "=== ЗАМЕР ПРЫЖКА: разбег {} бл от {} до черты {} ===",
                    new Object[]{String.format("%.2f", test.length), PositionText.format(world.from), PositionText.format(world.to)}
                );
            McFriend.LOGGER.info("За чертой нужен ровный пол — он приземлится дальше неё");
            test.beginLeg(0);
        }
    }

    public static void stop() {
        if (active != null) {
            active.restoreWalker();
            active.release();
            active = null;
        }
    }

    public static void tickAll() {
        if (active != null) {
            active.tick();
        }
    }

    private void beginLeg(int index) {
        this.legIndex = index;
        this.phase = JumpTrial.Phase.COUNTDOWN;
        this.ticks = 0;
        this.flight.clear();
        this.last = null;
        this.launchAt = null;
        this.airborne = false;
        this.peak = 0.0;
        JumpTrial.Leg leg = JumpTrial.Leg.values()[index];
        if (isWalker(leg)) {
            if (this.walker == null) {
                this.walker = world.findWalker(true);
            }

            if (this.walker == null) {
                world.say("[прыжок] " + "Ходока рядом нет — пропускаю его отрезки");
                this.summary.add(this.name() + ": Ходок не найден");
                this.nextLeg();
                return;
            }

            world.speed(walker, leg == JumpTrial.Leg.WALKER_RUN ? 0.27738461538461534 : 0.3163);
            this.walker.setSprinting(leg == JumpTrial.Leg.WALKER_RUN);
            this.walker.stop();
            world.move(walker, this.start.x, world.from.getY(), this.start.z, this.yaw, 0.0F);
            world.face(walker, yaw);
            world.stopWalker(walker);
            world.teleport(this.start.x - this.axis.x * 4.0, world.from.getY(), this.start.z - this.axis.z * 4.0, this.yaw, 0.0F);
        } else {
            if (this.walker != null) {
                this.walker.stop();
                this.walker.setSprinting(false);
                world.move(walker, this.start.x - this.axis.x * 4.0, world.from.getY(), this.start.z - this.axis.z * 4.0, this.yaw, 0.0F);
                world.stopWalker(walker);
            }

            world.teleport(this.start.x, world.from.getY(), this.start.z, this.yaw, 0.0F);
            world.stopPlayer();
        }

        world.say("[прыжок] " + this.name() + " — приготовься, отпусти клавиши");
    }

    private void tick() {
        this.ticks++;
        switch (this.phase) {
            case COUNTDOWN:
                this.countdown();
                break;
            case RUNUP:
                this.runup();
                break;
            case FLIGHT:
                this.fly();
        }
    }

    private void countdown() {
        if (this.ticks % 20 == 0 && this.ticks < 80) {
            world.say("[прыжок] " + String.valueOf((80 - this.ticks) / 20));
        }

        if (this.ticks >= 80) {
            this.phase = JumpTrial.Phase.RUNUP;
            this.ticks = 0;
            this.last = world.position(isWalker(Leg.values()[legIndex]) ? walker : null);
            if (!isWalker(JumpTrial.Leg.values()[this.legIndex])) {
                Platform.get().sendToPlayer(world.player, new HoldKeys(true, JumpTrial.Leg.values()[this.legIndex] == JumpTrial.Leg.SPRINT, false));
            }

            world.say("[прыжок] " + "РАЗБЕГ");
        }
    }

    private void runup() {
        JumpTrial.Leg leg = JumpTrial.Leg.values()[this.legIndex];
        Point now = world.position(isWalker(Leg.values()[legIndex]) ? walker : null);
        if (isWalker(leg)) {
            double far = this.length + 12.0;
            world.walk(walker, this.start.x + this.axis.x * far, world.from.getY(), this.start.z + this.axis.z * far, 1.0);
            this.walker.setSprinting(leg == JumpTrial.Leg.WALKER_RUN);
        }

        double along = (now.x - this.start.x) * this.axis.x + (now.z - this.start.z) * this.axis.z;
        if (along >= this.length) {
            this.launchAt = now;
            this.launchSpeed = this.speedOf(now);
            this.peak = now.y;
            if (isWalker(leg)) {
                world.jump(walker);
            } else {
                Platform.get().sendToPlayer(world.player, new HoldKeys(true, leg == JumpTrial.Leg.SPRINT, true));
            }

            this.phase = JumpTrial.Phase.FLIGHT;
            this.ticks = 0;
            this.last = now;
        } else {
            this.last = now;
            if (this.ticks > 300) {
                world.say("[прыжок] " + "Разбег не дошёл до черты — обрываю");
                this.finish();
            }
        }
    }

    private void fly() {
        JumpTrial.Leg leg = JumpTrial.Leg.values()[this.legIndex];
        Point now = world.position(isWalker(Leg.values()[legIndex]) ? walker : null);
        double speed = this.speedOf(now);
        if (isWalker(leg)) {
            double far = this.length + 12.0;
            world.walk(walker, this.start.x + this.axis.x * far, world.from.getY(), this.start.z + this.axis.z * far, 1.0);
        } else if (this.ticks == 1) {
            Platform.get().sendToPlayer(world.player, new HoldKeys(true, leg == JumpTrial.Leg.SPRINT, false));
        }

        if (!this.airborne) {
            if (world.grounded(isWalker(Leg.values()[legIndex]) ? walker : null)) {
                if (this.ticks > 300) {
                    world.say("[прыжок] " + "Прыжок не сработал — обрываю");
                    this.finish();
                }

                this.launchAt = now;
                this.launchSpeed = speed;
                this.peak = now.y;
                this.last = now;
                return;
            }

            this.airborne = true;
            this.ticks = 1;
        }

        this.peak = Math.max(this.peak, now.y);
        double gone = Math.sqrt((now.x - this.launchAt.x) * (now.x - this.launchAt.x) + (now.z - this.launchAt.z) * (now.z - this.launchAt.z));
        this.flight.add(new double[]{gone, speed, now.y - this.launchAt.y});
        this.last = now;
        boolean landed = world.grounded(isWalker(Leg.values()[legIndex]) ? walker : null);
        if (landed || this.ticks > 60) {
            this.report(gone, now.y - this.launchAt.y);
            this.nextLeg();
        }
    }

    private double speedOf(Point now) {
        double dx = now.x - this.last.x;
        double dz = now.z - this.last.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private void nextLeg() {
        this.release();
        if (this.legIndex + 1 >= JumpTrial.Leg.values().length) {
            this.finish();
        } else {
            this.beginLeg(this.legIndex + 1);
        }
    }

    private void release() {
        Platform.get().sendToPlayer(world.player, new HoldKeys(false, false, false));
    }

    private void report(double distance, double drop) {
        McFriend.LOGGER.info("--- {} ---", this.name());
        McFriend.LOGGER.info("тик | пролетел бл | скорость бл/тик | высота над отрывом");

        for (int i = 0; i < this.flight.size(); i++) {
            double[] f = this.flight.get(i);
            McFriend.LOGGER
                .info(
                    "{} | {} | {} | {}",
                    new Object[]{String.format("%2d", i + 1), String.format("%7.3f", f[0]), String.format("%.4f", f[1]), String.format("%+.3f", f[2])}
                );
        }

        int air = this.flight.size();
        double up = this.peak - this.launchAt.y;
        McFriend.LOGGER
            .info("ИТОГ {}: скорость толчка {} бл/тик | в воздухе {} тиков", new Object[]{this.name(), String.format("%.4f", this.launchSpeed), air});
        McFriend.LOGGER
            .info(
                "улетел {} бл | поднялся на {} | сел на {} относительно отрыва",
                new Object[]{String.format("%.3f", distance), String.format("%.3f", up), String.format("%+.3f", drop)}
            );
        McFriend.LOGGER.info("скорость × тики = {} — сравни с настоящим {}", String.format("%.3f", this.launchSpeed * air), String.format("%.3f", distance));
        if (!this.flight.isEmpty()) {
            double first = this.flight.get(0)[1];
            double bonus = first - this.launchSpeed;
            McFriend.LOGGER
                .info(
                    "ПИНОК: первый тик {} против наземных {} — надбавка {} {}",
                    new Object[]{
                        String.format("%.4f", first),
                        String.format("%.4f", this.launchSpeed),
                        String.format("%+.4f", bonus),
                        bonus > 0.05 ? "← ЕСТЬ" : (bonus < -0.02 ? "← нет, наоборот просел" : "← нет")
                    }
                );
            this.summary.add(String.format("   надбавка при отрыве: %+.4f", bonus));
        }

        this.summary.add(String.format("%s: толчок %.4f бл/тик, %d тиков, улетел %.3f бл, подъём %.3f", this.name(), this.launchSpeed, air, distance, up));
    }

    private void finish() {
        McFriend.LOGGER.info("=== ЗАМЕР ПРЫЖКА ЗАКОНЧЕН ===");

        for (String line : this.summary) {
            McFriend.LOGGER.info(line);
        }

        world.say("[прыжок] " + "Замер прыжка закончен — числа в логе");
        this.restoreWalker();
        this.release();
        active = null;
    }

    private void restoreWalker() {
        if (this.walker != null) {
            world.speed(walker, 0.27738461538461534);
            this.walker.applyDefaultSpeed();
        }
    }

    private String name() {
        switch (JumpTrial.Leg.values()[this.legIndex]) {
            case WALK: return "ИГРОК пешком";
            case SPRINT: return "ИГРОК бегом";
            case WALKER_WALK: return "ХОДОК пешком";
            case WALKER_RUN: return "ХОДОК бегом";
            default: throw new AssertionError(legIndex);
        }
    }

    private enum Leg {
        WALK,
        SPRINT,
        WALKER_WALK,
        WALKER_RUN;
    }

    private enum Phase {
        COUNTDOWN,
        RUNUP,
        FLIGHT;
    }
}
