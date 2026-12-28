package net.donila.friend.task;

import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;

/** Unloading requests and the fallback when there is no space to take food. */
public abstract class BagRequests<W, B, S, E> {
    public static final double WITH_BUTTON = 32.0;
    public static final double WITHOUT_BUTTON = 64.0;
    public static final double YOU_NEAREST = 10.0;
    static final long TOSSED_BREAK_TIME = 1200L;
    static final long NOT_STEPPED_TO_BREAK_TIME = 2400L;
    static final int LOOK_EVERY = 40;
    private Inventory.Request request;
    boolean warned;
    private final java.util.Map<B, Long> blockedOverflowChests = new java.util.HashMap<>();
    long tossedPhraseIn = -4611686018427387904L;
    long notSteppedToTo = -4611686018427387904L;
    private long lookIn = -4611686018427387904L;

    private E ignored;
    private long ignoreUntil;

    abstract long time(W world);
    abstract B other(W world, B pos);
    abstract B storage(BoryaEntity who, W world, double far, Predicate<B> allowed);
    abstract boolean gift(E item);
    abstract boolean needed(BoryaEntity who, E item);
    abstract boolean food(E item);
    abstract boolean returnTool(BoryaEntity who, E item);
    abstract void pickUp(BoryaEntity who, E item);
    abstract Inventory.Request request(E item, long now, double radius, boolean follow);
    abstract S toss(BoryaEntity who);
    abstract boolean empty(S stack);
    abstract String description(S stack);
    abstract int count(S stack);

    public Inventory.Request request() {
        return this.request;
    }

    void tookOffRequest() {
        this.request = null;
    }

    void unloaded() {
        this.warned = false;
    }

    void notSteppedTo(long now2) {
        this.notSteppedToTo = now2 + NOT_STEPPED_TO_BREAK_TIME;
    }

    final void chestUnreachable(BoryaEntity who, B chest, long now) {
        if (who.hasBagOverflow() && chest != null) {
            blockedOverflowChests.put(chest, now + NOT_STEPPED_TO_BREAK_TIME);
        } else {
            notSteppedTo(now);
        }
    }

    final boolean reachable(W world, B pos) {
        long now = time(world);
        return blockedOverflowChests.getOrDefault(pos, Long.MIN_VALUE) <= now
            && blockedOverflowChests.getOrDefault(other(world, pos), Long.MIN_VALUE) <= now;
    }

    final B chest(BoryaEntity who, W world, double radius) {
        long now = time(world);
        if (who.hasBagOverflow()) {
            blockedOverflowChests.values().removeIf(until -> until <= now);
            return storage(who, world, radius, pos -> reachable(world, pos));
        }
        return now < notSteppedToTo ? null : storage(who, world, radius, pos -> true);
    }

    final boolean needsSpace(BoryaEntity who, W world) {
        if (!Excess.packed(who)) return false;
        long now = time(world);
        if (!warned && who.switched("ходить за мной") && now - lookIn >= LOOK_EVERY && !who.angry()) {
            Task current = who.tasks().current();
            if (current == null || current instanceof Follow) {
                lookIn = now;
                if (Inventory.you(who) != null && Excess.place(who) != 0 && chest(who, world, WITH_BUTTON) == null
                        && who.answer2(Lines.INV_PACKED, Inventory.you(who))) {
                    warned = true;
                }
            }
        }
        return request == null || now - request.whenName() > LOOK_EVERY;
    }

    static boolean unloadFor(boolean follow, boolean gift, boolean hungryForItem) {
        return follow || !gift || hungryForItem;
    }

    final void cannotFit(BoryaEntity who, W world, Iterable<E> items) {
        long now = time(world);
        for (E item : items) {
            if (ignored == item && now < ignoreUntil) continue;
            boolean gift = gift(item);
            if (!gift && !needed(who, item)) continue;
            boolean follow = who.switched("ходить за мной");
            double radius = follow ? WITH_BUTTON : WITHOUT_BUTTON;
            B destination = chest(who, world, radius);
            if (destination != null) {
                if (unloadFor(follow, gift, food(item) && Eat.hungryWithoutFood(who))) {
                    request = request(item, now, radius, follow);
                    McFriend.LOGGER.info("Боря: мешок забит — иду разгружаться в сундук {}", destination);
                    return;
                }
            } else if (!gift || !returnTool(who, item)) {
                S discarded = toss(who);
                if (!empty(discarded)) {
                    McFriend.LOGGER.info("Боря: мешок забит — выкинул {} ×{}", description(discarded), count(discarded));
                    pickUp(who, item);
                    reportToss(who, now);
                    return;
                }
            }
            ignored = item;
            ignoreUntil = now + 100L;
            return;
        }
    }

    private void reportToss(BoryaEntity who, long now) {
        if (now - tossedPhraseIn >= TOSSED_BREAK_TIME && !who.angry() && Inventory.you(who) != null
                && who.answer2(Lines.INV_TOSSED, Inventory.you(who))) {
            tossedPhraseIn = now;
        }
    }

    final boolean roomForFood(BoryaEntity who, W world, long now) {
        boolean follow = who.switched("ходить за мной");
        double radius = follow ? WITH_BUTTON : WITHOUT_BUTTON;
        B storage = chest(who, world, radius);
        if (storage != null) {
            request = new Inventory.Request(null, now, radius, follow);
            McFriend.LOGGER.info("Боря: голоден, мешок забит — схожу разгрузиться в сундук {}", storage);
            return true;
        }
        S discarded = toss(who);
        if (empty(discarded)) return false;
        McFriend.LOGGER.info("Боря: голоден, мешок забит — сундука с местом нет, выкинул {} ×{}",
                description(discarded), count(discarded));
        reportToss(who, now);
        return true;
    }
}
