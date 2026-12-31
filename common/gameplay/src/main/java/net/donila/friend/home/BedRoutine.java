package net.donila.friend.home;

import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;

/** Assignment, discovery, relocation and nightly limits are identical on every game version. */
public abstract class BedRoutine<W, P, D, B> {
    abstract W server(BoryaEntity who);
    abstract long time(BoryaEntity who);
    abstract long daylight(W world);
    abstract P frozen(P pos);
    abstract String point(P pos);
    abstract boolean reserved(BoryaEntity who, P head);
    abstract boolean exists(W world, P pos);
    abstract boolean inside(HomeMemory.Home home, P pos);
    abstract int beds(W world, HomeMemory.Home home);
    abstract P choose(W world, HomeMemory.Home home);
    abstract boolean noticed(BoryaEntity who, P pos, long seen);
    abstract boolean visible(BoryaEntity who, P pos);
    abstract void gaze(BoryaEntity who, P pos, Object topic);
    abstract P sleepingAt(BoryaEntity who);
    abstract double distanceSquared(BoryaEntity who, P pos);
    abstract boolean playerNearby(BoryaEntity who, double range);
    abstract boolean day(W world);
    abstract B remove(BoryaEntity who, W world, P head);
    abstract void equip(BoryaEntity who, B bed);
    abstract void clearHand(BoryaEntity who);
    abstract boolean store(BoryaEntity who, B bed);
    abstract void swing(BoryaEntity who, boolean offhand);
    abstract int slots(BoryaEntity who);
    abstract B bedAt(BoryaEntity who, int slot);
    abstract void consume(BoryaEntity who, int slot);
    abstract boolean install(W world, BoryaEntity who, B bed, P head, D facing);
    abstract P feet(P head, D facing);
    abstract Iterable<D> directions();
    abstract P offset(P pos, int x, int y, int z);
    abstract P origin(BoryaEntity who);
    abstract boolean suitable(W world, BoryaEntity who, P head, P foot);
    abstract boolean rains(W world, P pos);

    public static final String MY = "моя кровать";
    public static final String OCCUPIED = "ты лёг в мою кровать";
    public static final String BROKE = "сломали мою кровать";
    private static final Object WHERE_WAS = new Object();
    private static final Object NEW = new Object();
    public static final String TRANSFER = "перенёс кровать";
    public static final String WET = "сплю под дождём";
    public static final int TRANSFER2 = 2;
    private static final int NEARBY = 4;
    private static final int SEARCH = 48;
    P where;
    boolean assigned;
    private P unreachable;
    private long nightsUnreachable = -1L;
    B carry;
    P takeFromHere;
    P carryIn;
    D carryLook;
    private double pastTookOff = -1.0;
    private double pastSetDown = -1.0;
    private P yields2;
    private long yieldsTo = -1L;
    private double pastGrumbling = -1.0;
    private int cracks = -1;
    private int transfer;
    private long nightsTransfer = -1L;
    static final double SAW_PLACE = 16.0;
    private long wholeSaw = -1L;
    static final int ON_PREP_EYE = 40;
    static final double CLOSE = 2.5;
    private boolean newSay;
    private long newWith;
    private static final long NEW_REMEMBERS = 6000L;
    private static final double NEW_NEAREST = 6.0;
    private static final double NEW_YOU_NEAREST = 16.0;
    private P replacement;
    private long nightsReplacement = -1L;
    private long nightsGrumbling = -1L;

    public P where() {
        return this.where;
    }

    public void yields2(P where, long to) {
        this.yields2 = where == null ? null : frozen(where);
        this.yieldsTo = to;
    }

    public boolean yields22(P where, long now2) {
        return this.yields2 != null && this.yields2.equals(where) && now2 < this.yieldsTo;
    }

    public double pastTookOff() {
        return this.pastTookOff;
    }

    public double pastSetDown() {
        return this.pastSetDown;
    }

    public void pastTookOff(double degrees) {
        this.pastTookOff = degrees;
    }

    public void pastSetDown(double degrees) {
        this.pastSetDown = degrees;
    }

    public double pastGrumbling() {
        return this.pastGrumbling;
    }

    public void pastGrumbling(double degrees) {
        this.pastGrumbling = degrees;
    }

    public int cracks() {
        return this.cracks;
    }

    public void cracks(int stage) {
        this.cracks = stage;
    }

    public void unreachable(P bed, W world3) {
        this.unreachable = frozen(bed);
        this.nightsUnreachable = daylight(world3) / 24000L;
    }

    public boolean reachable(P bed, W world3) {
        return !bed.equals(this.unreachable) || daylight(world3) / 24000L != this.nightsUnreachable;
    }

    public boolean assigned() {
        return this.assigned;
    }

    public void assigned2(BoryaEntity who, P headboard) {
        if (reserved(who, headboard)) return;
        this.where = frozen(headboard);
        this.assigned = true;
        this.newSay = false;
        McFriend.LOGGER.info("Боря: моя кровать — {} (назначили)", point(this.where));
        written2(who, "моя кровать", "назначили");
    }

    public void check(BoryaEntity who) {
        W world3 = server(who);
        if (world3 != null && this.carry == null) {
            HomeMemory.Home home = who.home().home();
            if (this.where != null) {
                if (reserved(who, this.where)) {
                    this.lost(who, null, "кровать друга");
                } else if (!this.assigned && (home == null || !inside(home, this.where))) {
                    this.lost(who, null, "она не в главном доме");
                } else if (!exists(world3, this.where)) {
                    if (noticed(who, this.where, this.wholeSaw)) {
                        this.lost(who, "сломали мою кровать", "сломали");
                    }
                } else if (!this.assigned && beds(world3, home) < 2) {
                    this.lost(who, null, "кровать в доме одна — твоя");
                }
            }

            if (this.where == null && home != null) {
                P newName = choose(world3, home);
                if (newName != null && !reserved(who, newName)) {
                    this.where = newName;
                    this.assigned = false;
                    this.newSay = true;
                    this.newWith = time(who);
                    McFriend.LOGGER.info("Боря: моя кровать — {} (твоя вторая в доме)", point(newName));
                    written2(who, "моя кровать", "вторая в доме");
                }
            }
        }
    }

    public void look(BoryaEntity who) {
        W world3 = server(who);
        if (world3 != null && this.where != null && this.carry == null) {
            if (exists(world3, this.where)) {
                if (visible(who, this.where)) {
                    this.wholeSaw = time(who);
                }
            } else {
                if (noticed(who, this.where, this.wholeSaw)) {
                    this.lost(who, "сломали мою кровать", "сломали");
                }
            }
        }
    }

    public void noOnPrepPlace(BoryaEntity who) {
        W world3 = server(who);
        if (this.where != null && world3 != null && !exists(world3, this.where)) {
            this.lost(who, "сломали мою кровать", "сломали — пришёл, а её нет");
        }
    }

    private void lost(BoryaEntity who, String event, String whySo) {
        McFriend.LOGGER.info("Боря: кровать {} больше не моя — {}", point(this.where), whySo);
        if (event != null) {
            written2(who, event, whySo);
        }

        if ("сломали мою кровать".equals(event) && !who.isSleeping() && Remark.say2(who, Lines.BED_BROKE, WHERE_WAS)) {
            gaze(who, this.where, WHERE_WAS);
        }

        this.where = null;
        this.assigned = false;
        this.newSay = false;
    }

    public void sayAboutItNew(BoryaEntity who) {
        if (this.newSay && this.where != null) {
            if (this.where.equals(sleepingAt(who)) || time(who) - this.newWith > 6000L) {
                this.newSay = false;
            } else if (!who.isSleeping() && !who.inFaint() && !who.bubble().say()) {
                Task task2 = who.tasks().current();
                if (!who.angry()
                    && !who.fleeing()
                    && (task2 == null || task2 instanceof NothingToDo || task2 instanceof Sleep || "ходить за мной".equals(task2.name()))) {
                    if (distanceSquared(who, this.where) <= 36.0 && playerNearby(who, NEW_YOU_NEAREST)) {
                        if (Remark.say2(who, Lines.NEW_BED, NEW, java.util.Collections.singleton("сам"))) {
                            this.newSay = false;
                            gaze(who, this.where, NEW);
                        }
                    }
                }
            }
        }
    }

    private void written2(BoryaEntity who, String event, String how) {
        who.diary().write(time(who), event, how, "кровать", 1, "кровать");
    }

    public P replacement(W world3) {
        return daylight(world3) / 24000L == this.nightsReplacement ? this.replacement : null;
    }

    public void replacement(W world3, P where) {
        this.replacement = frozen(where);
        this.nightsReplacement = daylight(world3) / 24000L;
    }

    public void grumbling3(BoryaEntity who, W world3, String who2) {
        long nights = daylight(world3) / 24000L;
        if (nights != this.nightsGrumbling) {
            this.nightsGrumbling = nights;
            McFriend.LOGGER.info("Боря: в моей кровати {} — ворчу, лягу в другую", who2);
            written2(who, "ты лёг в мою кровать", who2);
        }
    }

    public boolean carry2() {
        return this.carry != null;
    }

    public B carry() {
        return this.carry;
    }

    public P takeFromHere() {
        return this.takeFromHere;
    }

    public P carryIn() {
        return this.carryIn;
    }

    public D carryLook() {
        return this.carryLook;
    }

    public void carryIn(P head, D look3) {
        this.carryIn = frozen(head);
        this.carryLook = look3;
    }

    public boolean mayAgainCarry(W world3) {
        return daylight(world3) / 24000L != this.nightsTransfer || this.transfer < 2;
    }

    public void take(BoryaEntity who, W world3, P whereTo, D look3) {
        P head = this.where;
        if (head == null || !exists(world3, head)) return;
        B bed = remove(who, world3, head);
        if (bed == null) return;
        long nights = daylight(world3) / 24000L;
        if (nights != nightsTransfer) {
            nightsTransfer = nights;
            transfer = 0;
        }
        transfer++;
        carry = bed;
        takeFromHere = frozen(head);
        carryIn(whereTo, look3);
        where = null;
        assigned = false;
        equip(who, bed);
        swing(who, false);
        McFriend.LOGGER.info("Боря: снял кровать {} — несу под навес в {}", point(head), point(whereTo));
    }

    public void setDown(BoryaEntity who, P head, String how) {
        this.where = frozen(head);
        this.assigned = true;
        this.carry = null;
        this.takeFromHere = null;
        this.carryIn = null;
        this.carryLook = null;
        clearHand(who);
        McFriend.LOGGER.info("Боря: поставил кровать {} — {}", point(head), how);
        written2(who, "перенёс кровать", how);
    }

    public void wet(BoryaEntity who, String whySo) {
        McFriend.LOGGER.info("Боря: сплю под дождём — {}", whySo);
        written2(who, "сплю под дождём", whySo);
    }

    private final class Place {
        final P head;
        final D facing;
        Place(P head, D facing) { this.head = head; this.facing = facing; }
    }

    public void placedNearby(BoryaEntity who, W world, String reason) {
        if (carry == null) return;
        Place place = placeNearby(who, world);
        if (place != null) {
            swing(who, true);
            if (install(world, who, carry, place.head, place.facing)) {
                setDown(who, place.head, "рядом с собой — " + reason);
            }
            return;
        }
        clearHand(who);
        if (store(who, carry)) {
            McFriend.LOGGER.info("Боря: кровать поставить негде — убрал в мешок, поставлю, как найду место ({})", reason);
        } else {
            McFriend.LOGGER.info("Боря: кровать поставить негде, мешок полон — бросил под ноги ({})", reason);
        }
        carry = null;
        takeFromHere = null;
        carryIn = null;
        carryLook = null;
    }

    public boolean fromSack(BoryaEntity who, W world) {
        if (where != null || carry != null || day(world)) return false;
        for (int i = 0; i < slots(who); i++) {
            B bed = bedAt(who, i);
            if (bed == null) continue;
            Place place = placeNearby(who, world);
            if (place == null) return false;
            swing(who, false);
            if (!install(world, who, bed, place.head, place.facing)) return false;
            consume(who, i);
            setDown(who, place.head, "из мешка");
            return true;
        }
        return false;
    }

    private Place placeNearby(BoryaEntity who, W world) {
        P by = origin(who), best = null;
        D facing = null;
        double score = Double.MAX_VALUE;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -NEARBY; dx <= NEARBY; dx++) {
                for (int dz = -NEARBY; dz <= NEARBY; dz++) {
                    P head = offset(by, dx, dy, dz);
                    for (D direction : directions()) {
                        P foot = feet(head, direction);
                        if (!suitable(world, who, head, foot)) continue;
                        boolean dry = !rains(world, head) && !rains(world, foot);
                        double distance = dx * dx + dy * dy + dz * dz - (dry ? 10000.0 : 0.0);
                        if (distance < score) {
                            score = distance;
                            best = head;
                            facing = direction;
                        }
                    }
                }
            }
        }
        return best == null ? null : new Place(frozen(best), facing);
    }

    static boolean inHome(HomeMemory.Home home, int bx, int by, int bz) {
        if (by < home.lower() - 1 || by > home.top()) return false;
        float[] x = home.cornerX(), z = home.cornerZ();
        double px = bx + 0.5, pz = bz + 0.5;
        if (x.length < 3) return false;
        for (int i = 0; i < x.length; i++) {
            int j = (i + 1) % x.length;
            if ((x[j] - x[i]) * (pz - z[i]) - (z[j] - z[i]) * (px - x[i]) < -1.0E-9) return false;
        }
        return true;
    }

    static <T> T closestOrigin(Set<T> player, java.util.function.Predicate<T> inside,
            java.util.function.Supplier<T> fallback) {
        for (T bed : player) if (inside.test(bed)) return bed;
        return fallback.get();
    }

    static boolean placeBoth(java.util.function.BooleanSupplier foot, java.util.function.BooleanSupplier intact,
            java.util.function.BooleanSupplier head, Runnable rollback) {
        if (!foot.getAsBoolean() || !intact.getAsBoolean()) return false;
        if (head.getAsBoolean() && intact.getAsBoolean()) return true;
        if (intact.getAsBoolean()) rollback.run();
        return false;
    }

    static {
        Diary.category2("моя кровать", Diary.Category.IMPRESSIONS);
        Diary.category2("ты лёг в мою кровать", Diary.Category.IMPRESSIONS);
        Diary.category2("сломали мою кровать", Diary.Category.IMPRESSIONS);
        Diary.category2("перенёс кровать", Diary.Category.IMPRESSIONS);
        Diary.category2("сплю под дождём", Diary.Category.IMPRESSIONS);
    }

}
