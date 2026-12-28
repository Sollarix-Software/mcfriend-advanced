package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;

@ClientOnly
abstract class MovementTrace {
    static final class Point {
        final double x;
        final double y;
        final double z;

        Point(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final int MAX_TICKS = 1200;
    private static final int STEADY = 6;
    private static boolean on;
    private static int tick;
    private static Point was;
    private static Point left;
    private static int leftAt;
    private static boolean leftJumping;
    private static double apex;
    private static final List<String> flights = new ArrayList<>();
    private static final List<Leg> legs = new ArrayList<>();
    private static boolean pending;
    private static int held;

    public static boolean isOn() {
        return on;
    }

    static void setTracing(boolean want, Point initial) {
        if (want != on) {
            on = want;
            if (on) {
                start(initial);
            } else {
                stop();
            }
        }
    }

    private static void start(Point initial) {
        tick = 0;
        was = initial;
        left = null;
        flights.clear();
        legs.clear();
        held = 0;
        McFriend.LOGGER.info("=== СЛЕЖКА ВКЛЮЧЕНА ===");
        McFriend.LOGGER.info(" тик        x       y       z   вперёд    вверх  клавиши   состояние            погр  воздух");
    }

    private static void stop() {
        McFriend.LOGGER.info("=== СЛЕЖКА ВЫКЛЮЧЕНА, тиков {} ===", tick);
        legs();
        McFriend.LOGGER.info("");
        if (flights.isEmpty()) {
            McFriend.LOGGER.info("полётов не было — с земли не сходил");
        }

        for (String line : flights) {
            McFriend.LOGGER.info(line);
        }
    }

    private static void legs() {
        if (!legs.isEmpty()) {
            McFriend.LOGGER.info("");
            McFriend.LOGGER.info("=== РАЗБОР ПО КУСКАМ ===");
            McFriend.LOGGER.info("");
            McFriend.LOGGER
                .info(String.format("%-10s %-7s %-8s %-9s %-8s %-9s %-12s %s", "что", "тики", "вбок", "тик/блок", "вверх", "тик/блок", "глубина", "прочее"));

            for (Leg leg : legs) {
                int ticks = leg.ended - leg.began;
                double flat = Math.sqrt((leg.to.x - leg.from.x) * (leg.to.x - leg.from.x) + (leg.to.z - leg.from.z) * (leg.to.z - leg.from.z));
                double lift = leg.to.y - leg.from.y;
                if (ticks >= 3 && (!(flat < 0.5) || !(Math.abs(lift) < 0.5))) {
                    String extra = leg.wet
                        ? String.format("%s, воздуха ушло %d", leg.swam ? "режим плаванья ВКЛЮЧАЛСЯ" : "плыл поверху", leg.airFrom - leg.airTo)
                        : "";
                    McFriend.LOGGER
                        .info(
                            String.format(
                                "%-10s %-7d %-8s %-9s %-8s %-9s %-12s %s",
                                leg.wet ? "ВПЛАВЬ" : "по суше",
                                ticks,
                                String.format("%.2f", flat),
                                flat >= 0.5 ? String.format("%.2f", ticks / flat) : "—",
                                String.format("%+.2f", lift),
                                Math.abs(lift) >= 0.5 ? String.format("%.2f", ticks / Math.abs(lift)) : "—",
                                leg.wet ? String.format("до %.2f", leg.deepest) : "",
                                extra
                            )
                        );
                }
            }
        }
    }

    static void sample(Point now, boolean ground, boolean wet, boolean under, boolean swims,
                       boolean jumpKey, double deep, int air, String keys) {
        if (tick >= MAX_TICKS) {
            McFriend.LOGGER.info("(предел {} тиков — выключаю сама)", MAX_TICKS);
            on = false;
            stop();
            return;
        }
        double dx = now.x - was.x;
        double dy = now.y - was.y;
        double dz = now.z - was.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        McFriend.LOGGER
            .info(
                "{}  {} {} {}  {} {}  {}  {}  {} {}",
                new Object[]{
                    String.format("%4d", tick),
                    String.format("%7.2f", now.x),
                    String.format("%7.2f", now.y),
                    String.format("%7.2f", now.z),
                    String.format("%7.4f", flat),
                    String.format("%8.4f", dy),
                    keys,
                    String.format("%-20s", state(ground, wet, under, swims)),
                    String.format("%5.2f", deep),
                    String.format("%4d", air)
                }
            );
        track(now, wet, swims, air);
        if (left == null && !ground) {
            left = was;
            leftAt = tick;
            leftJumping = jumpKey;
            apex = was.y;
        }

        if (left != null) {
            apex = Math.max(apex, now.y);
        }

        if (left != null && ground) {
            double step = left.y - now.y;
            double fell = apex - now.y;
            double went = Math.sqrt((now.x - left.x) * (now.x - left.x) + (now.z - left.z) * (now.z - left.z));
            flights.add(
                String.format(
                    "ПОЛЁТ %d: %d тиков, вперёд %.2f, спустился на %.2f, падал %.2f (урон %d), отрыв %s",
                    flights.size() + 1,
                    tick - leftAt,
                    went,
                    step,
                    fell,
                    fell > 3.0 ? (int)Math.ceil(fell - 3.0) : 0,
                    leftJumping ? "С ПРЫЖКОМ" : "без прыжка"
                )
            );
            left = null;
        }

        was = now;
        tick++;
    }

    private static void track(Point now, boolean wet, boolean swims, int air) {
        Leg last = legs.isEmpty() ? null : legs.get(legs.size() - 1);
        if (last == null) {
            last = new Leg(wet, tick, now, air);
            legs.add(last);
            pending = wet;
            held = 0;
        } else if (wet != last.wet) {
            if (wet == pending) {
                held++;
            } else {
                pending = wet;
                held = 1;
            }

            if (held >= STEADY) {
                last = new Leg(wet, tick - STEADY, now, air);
                legs.add(last);
                held = 0;
            }
        } else {
            pending = wet;
            held = 0;
        }

        last.ended = tick;
        last.to = now;
        last.airTo = air;
        last.deepest = Math.min(last.deepest, now.y);
        last.swam |= swims;
    }

    private static String state(boolean ground, boolean wet, boolean under, boolean swims) {
        StringBuilder out = new StringBuilder();
        out.append(ground ? "земля" : "     ");
        out.append(wet ? " вода" : "     ");
        out.append(under ? " С ГОЛОВОЙ" : "          ");
        out.append(swims ? " ПЛЫВЁТ" : "");
        return out.toString();
    }

    @ClientOnly
    private static final class Leg {
        private final boolean wet;
        private final int began;
        private final Point from;
        private int ended;
        private Point to;
        private double deepest;
        private boolean swam;
        private int airFrom;
        private int airTo;

        private Leg(boolean wet, int began, Point from, int air) {
            this.wet = wet;
            this.began = began;
            this.from = from;
            this.to = from;
            this.ended = began;
            this.airFrom = air;
            this.airTo = air;
            this.deepest = from.y;
        }
    }
}
