package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.debug.TryGift;
import net.donila.friend.entity.BoryaEntity;

public abstract class GiftTracker {
    public static final double THRESHOLD = 0.65;
    static final double BASIS = -3.0;
    static final double GAZE = 2.5;
    static final double NEAREST = 1.5;
    static final double FALLEN = 1.5;
    static final double STANDS = 1.0;
    static final double CORNER_YES = 15.0;
    static final double CORNER_NO = 60.0;
    static final double FAR_YES = 3.0;
    static final double FAR_NO = 8.0;
    static final double FALLEN_YES = 1.5;
    static final double FALLEN_NO = 3.5;
    static final double SPEED_YES = 1.0;
    static final double SPEED_NO = 5.0;
    static final double NOTICED = 16.0;
    static final int LIE_DOWN_LONG = 30;
    static final int LOOK = 20;
    static final double FORGETS_FAR = 24.0;
    static final int FORGETS_AFTER = 6000;
    static final int TRACK = 6;
    final Map<UUID, Throws.Throw> all = new LinkedHashMap<>();

    private final Map<UUID, ArrayDeque<Sample>> track = new HashMap<>();

    private static final class Sample {
        final double x, z;

        Sample(double x, double z) {
            this.x = x;
            this.z = z;
        }
    }

    abstract void observe(BoryaEntity who, long now);
    abstract boolean diagnostics(BoryaEntity who);

    final void sample(UUID id, double x, double z, double distance) {
        if (distance > 32.0) {
            track.remove(id);
            return;
        }
        ArrayDeque<Sample> samples = track.computeIfAbsent(id, key -> new ArrayDeque<>());
        samples.addLast(new Sample(x, z));
        if (samples.size() > TRACK) samples.removeFirst();
    }

    final double speedOf(UUID id) {
        ArrayDeque<Sample> samples = track.get(id);
        if (samples == null || samples.size() < 2) return 0;
        Sample first = samples.getFirst();
        Sample last = samples.getLast();
        return Math.hypot(last.x - first.x, last.z - first.z) * 20.0 / (samples.size() - 1);
    }

    final void consider(BoryaEntity who, Throws.Throw gift) {
        all.put(ErrandWorld.id(gift.thing2), gift);
        if (gift.judgment == Throws.Judgment.REQUEST_WORD) {
            Task current = who.tasks().current();
            boolean hungry = current instanceof Eat && !((Eat)current).asked3() && ((Eat)current).searchOneself(who);
            McFriend.LOGGER.info("Боря: {} от тебя — {}, беру без суда", gift.label(), hungry ? "голоден, ищу еду" : "это я сам просил");
        }
    }

    public final void tick(BoryaEntity who) {
        if (!ErrandWorld.server(who)) return;
        long now = ErrandWorld.time(who);
        observe(who, now);
        Iterator<Throws.Throw> it = all.values().iterator();
        while (it.hasNext()) {
            Throws.Throw gift = it.next();
            if (!gift.thing2.isAlive() || !ErrandWorld.sameLevel(gift.thing2, who)
                    || gift.thing2.distanceTo(who) > FORGETS_FAR || gift.age() > FORGETS_AFTER) {
                it.remove();
            } else if (gift.judgment == Throws.Judgment.FLIES && (gift.landed()
                    || gift.age() > 5 && gift.motion() < 4.0E-4 || gift.age() >= LIE_DOWN_LONG)) {
                judgment2(who, gift, now);
            }
        }
    }

    static double share2(double value, double yes, double no) {
        return Math.max(0, Math.min(1, (no - value) / (no - yes)));
    }

    static double probability(double gaze, double nearest, double nearby, double speed) {
        return 1.0 / (1.0 + Math.exp(-(BASIS + gaze + nearest + nearby + speed)));
    }

    final Throws.Throw recent(long now) {
        Throws.Throw latest = null;
        for (Throws.Throw gift : all.values()) {
            boolean look = gift.judgment == Throws.Judgment.FLIES
                || gift.judgment == Throws.Judgment.REQUEST_WORD && now - gift.throwIn <= 50L
                || gift.judgmentIn >= 0L && now - gift.judgmentIn <= LOOK;
            if (look && gift.thing2.isAlive() && (latest == null || gift.throwIn >= latest.throwIn)) latest = gift;
        }
        return latest;
    }

    final Throws.Throw closest(BoryaEntity who, Predicate<Throws.Throw> accepts) {
        Throws.Throw nearest = null;
        double distance = Double.MAX_VALUE;
        for (Throws.Throw gift : all.values()) {
            if (!gift.take2() || gift.cannotReach || !gift.thing2.isAlive() || !accepts.test(gift)
                    || !Pickup.lying(gift.thing2) || Pickup.tookOut2(who, gift.thing2)) continue;
            double far = gift.thing2.distanceTo(who);
            if (far <= FAR_NO && far < distance) {
                nearest = gift;
                distance = far;
            }
        }
        return nearest;
    }

    final int reclaim(Object player, BoryaEntity who, boolean convert) {
        int count = 0;
        for (Throws.Throw gift : all.values()) {
            if (gift.judgment == Throws.Judgment.TRASH && gift.who2 == player && gift.thing2.isAlive()
                    && gift.thing2.distanceTo(who) <= FAR_NO) {
                if (!convert) return 1;
                gift.judgment = Throws.Judgment.GIFT;
                gift.cannotReach = false;
                count++;
            }
        }
        McFriend.LOGGER.info("Боря: «Это тебе» — {} мусорных стали подарками", count);
        return count;
    }

    private void judgment2(BoryaEntity who, Throws.Throw b, long now2) {
        double dx = b.thing2.getX() - who.getX();
        double dz = b.thing2.getZ() - who.getZ();
        b.fallen = Math.sqrt(dx * dx + dz * dz);
        double gaze = GAZE * share2(b.corner2, CORNER_YES, CORNER_NO);
        double nearest = NEAREST * share2(b.far, FAR_YES, FAR_NO);
        double nearby = FALLEN * share2(b.fallen, FALLEN_YES, FALLEN_NO);
        double speed = STANDS * share2(b.speed, SPEED_YES, SPEED_NO);
        b.percent = probability(gaze, nearest, nearby, speed);
        b.judgment = b.percent >= THRESHOLD ? Throws.Judgment.GIFT : Throws.Judgment.TRASH;
        b.judgmentIn = now2;
        String what = b.label();
        McFriend.LOGGER
            .info(
                "Боря: {} — {} {}% (повёрнут {}°, ты в {} бл, легла в {} бл, шёл {} бл/с)",
                new Object[]{
                    what,
                    b.judgment == Throws.Judgment.GIFT ? "подарок" : "мусор, не беру",
                    Math.round(b.percent * 100.0),
                    String.format(Locale.ROOT, "%.0f", b.corner2),
                    String.format(Locale.ROOT, "%.1f", b.far),
                    String.format(Locale.ROOT, "%.1f", b.fallen),
                    String.format(Locale.ROOT, "%.1f", b.speed)
                }
            );
        if (diagnostics(who)) {
            TryGift.say2(b.who2, what, b.percent, b.judgment == Throws.Judgment.GIFT, b.corner2, gaze, b.far, nearest, b.fallen, nearby, b.speed, speed);
        }
    }

    static boolean requested(BoryaEntity who, Throws.Offering gift, long now) {
        if (gift.edible()) {
            Task current = who.tasks().current();
            if (current instanceof Eat) {
                Eat eat = (Eat)current;
                if (eat.asked3() || eat.searchOneself(who) && Eat.mayFromHand(gift.stack)) return true;
            }
            if (who.hunger().pieceWait(now)) return true;
        }
        if (gift.axe() && Tools.waitAxe(who)) return true;
        if (who.stockTree().asked3(who, gift.stack) || who.stockIron().asked3(who, gift.stack)) return true;
        if (who.gear().wait2() && (who.gear().waitArmor() ? gift.armor() : gift.sword())) return true;
        return Fish.fish(gift.stack) && who.fish().wait2(now);
    }

    final void observeDrops(BoryaEntity who, long now, Throws.Survey scan) {
        scan.players(player -> sample(ErrandWorld.id(player), player.getX(), player.getZ(), player.distanceTo(who)));
        scan.drops(who, item -> {
            if (all.containsKey(ErrandWorld.id(item))) return;
            scan.owned(item, player -> {
                if (player.isSpectator()) return;
                Throws.Judgment verdict = requested(who, scan.offering(item), now)
                    ? Throws.Judgment.REQUEST_WORD : Throws.Judgment.FLIES;
                consider(who, new Throws.Throw(item, player, Throws.corner2(player, who), player.distanceTo(who),
                    speedOf(ErrandWorld.id(player)), verdict, now));
            });
        });
    }

    static double throwAngle(double dx, double dz, double yaw) {
        if (dx * dx + dz * dz < 1.0E-4) return 0;
        double angle = (yaw - Math.toDegrees(Math.atan2(-dx, dz))) % 360.0;
        return Math.abs(angle >= 180 ? angle - 360 : angle < -180 ? angle + 360 : angle);
    }

    final boolean matches(UUID id, Throws.Judgment result) {
        Throws.Throw gift = all.get(id);
        return gift != null && gift.judgment == result;
    }

    // Requested items skip the ordinary gift dialogue. Only count a successful pickup.
    public final void receivedRequest(BoryaEntity who, UUID drop, net.donila.friend.drop.Drops.Taken item) {
        if (matches(drop, Throws.Judgment.REQUEST_WORD) && item.from() != null && !item.from().isSpectator()
                && ErrandWorld.server(who)) {
            who.relations().gift(ErrandWorld.id(item.from()), net.donila.friend.food.Food.edible(item.what()), ErrandWorld.time(who));
        }
    }

    final Boolean decided(UUID id) {
        Throws.Throw gift = all.get(id);
        return gift == null || gift.judgment == Throws.Judgment.FLIES ? null : gift.take2();
    }

    final void inaccessible(UUID id) {
        Throws.Throw gift = all.get(id);
        if (gift != null) gift.cannotReach = true;
    }

    static boolean accepted(Throws.Judgment decision) {
        return decision == Throws.Judgment.GIFT || decision == Throws.Judgment.REQUEST_WORD;
    }
}
