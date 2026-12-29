package net.donila.friend.task;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipEvents;
import net.donila.friend.skills.FriendshipRules;

/** Топливо в печи, закрытие дверей и раскладка по помеченным сундукам. */
abstract class ChoreRoutine<P> implements Task {
    enum Work { FUEL, DOOR, SORT }
    private final HelpApproach approach = new HelpApproach();
    private long nextScan;
    private long lastHousehold;
    private long lastDoorClose;
    HomeMemory.Home home;
    P target;
    Work mode;
    int source;

    abstract Iterable<P> around(BoryaEntity who, int radius);
    abstract boolean loaded(BoryaEntity who, P pos);
    abstract HouseholdHelp.Stove stove(BoryaEntity who, P pos);
    private HouseholdHelp.Stove selectedStove;

    private int fuelSlot(BoryaEntity who, P pos) {
        HouseholdHelp.Stove candidate = stove(who, pos);
        if (candidate == null) return -1;
        int slot = candidate.select(who);
        if (slot >= 0) selectedStove = candidate;
        return slot;
    }
    abstract int sortable(BoryaEntity who, P pos, int best);
    private P sortTarget(BoryaEntity who) {
        return !tracksSlot() && hasSortable(who) ? center(who) : null;
    }
    abstract boolean canClose(BoryaEntity who, P pos);
    abstract P remember(BoryaEntity who, P pos);
    abstract boolean unchanged(BoryaEntity who);
    private boolean stillPresent(BoryaEntity who) {
        if (tracksSlot()) return unchanged(who);
        return mode != Work.FUEL || selectedStove.present();
    }
    abstract boolean visible(BoryaEntity who, P pos);
    abstract double distance(BoryaEntity who, double x, double y, double z);
    abstract void close(BoryaEntity who);
    abstract boolean tracksSlot();
    abstract boolean unlockedTarget();

    abstract void sortContents(BoryaEntity who);
    abstract P center(BoryaEntity who);

    private boolean accessible() {
        return !tracksSlot() || source < net.donila.friend.skills.BoryaSkills.bagSlots() && unlockedTarget();
    }

    private void refuel(BoryaEntity who) {
        if (!accessible()) return;
        if (tracksSlot()) selectedStove.refillSelected(HouseholdAccess.stack(who, source));
        else selectedStove.refillFromBag(who);
        if (tracksSlot()) HouseholdAccess.changed(who);
    }

    private void sort(BoryaEntity who) {
        if (!accessible()) return;
        if (!tracksSlot() && (who.home().home() == null || !HouseholdChests.mayWork(who))) return;
        sortContents(who);
    }

    final <S,B> void placeSelected(BoryaEntity who, StockTransfer<S,B,?,?> access, B into, S stack,
            java.util.function.IntSupplier rank, java.util.function.BiPredicate<S,S> same) {
        if (into == null || rank.getAsInt() < 0) {
            end(who);
            return;
        }
        sortStack(access, into, stack, same);
        HouseholdAccess.changed(who);
    }

    static <S,B> boolean deliverFuel(StockTransfer<S,B,?,?> access, B furnace, S stack,
            boolean coalBlock, java.util.function.BiPredicate<S,S> same, boolean dirtyOnMismatch) {
        return transferStack(access, furnace, 1, stack, fuelPortion(access.count(stack), coalBlock), same, dirtyOnMismatch);
    }

    final void execute(BoryaEntity who) {
        switch (mode) {
            case FUEL: refuel(who); break;
            case DOOR: close(who); break;
            case SORT: sort(who); break;
        }
    }

    static int firstFuel(java.util.function.IntPredicate usable) {
        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
            if (usable.test(i)) return i;
        }
        return -1;
    }

    static boolean hasSortable(BoryaEntity who) {
        for (int i = 2; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
            if (!HouseholdAccess.stack(who, i).isEmpty() && !HouseholdHelp.rescued(who, i)) return true;
        }
        return false;
    }

    final int bestSlot(BoryaEntity who, int best, java.util.function.IntUnaryOperator score,
                       java.util.function.IntPredicate fits) {
        int rank = -1;
        for (int i = 2; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
            if (HouseholdAccess.stack(who, i).isEmpty() || HouseholdHelp.rescued(who, i)) continue;
            int value = score.applyAsInt(i);
            if (value < 0 || value >= best || !fits.test(i)) continue;
            source = i;
            best = rank = value;
        }
        return rank;
    }

    static <S,B> void sortBag(BoryaEntity who, StockTransfer<S,B,?,?> access, B bag,
                               java.util.function.Function<S,B> find) {
        for (int i = 2; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++) {
            S stack = access.get(bag, i);
            if (access.empty(stack) || HouseholdHelp.rescued(who, i)) continue;
            B box = find.apply(stack);
            if (box == null) continue;
            S leftover = access.fillBox(box, access.copy(stack, access.count(stack)));
            access.changed(box);
            access.set(bag, i, leftover);
        }
        access.changed(bag);
    }

    static <S,B> void sortStack(StockTransfer<S,B,?,?> access, B into, S stack,
                                java.util.function.BiPredicate<S,S> same) {
        for (int slot = 0; slot < access.size(into) && !access.empty(stack); slot++) {
            transferStack(access, into, slot, stack, access.count(stack), same, true);
        }
    }

    /** Pay only for the increase visible after the container accepted a write. */
    static <S,B> boolean transferStack(StockTransfer<S,B,?,?> access, B into, int slot, S source, int limit,
                                      java.util.function.BiPredicate<S,S> same, boolean dirtyOnMismatch) {
        S old = access.get(into, slot);
        if (!access.valid(into, slot, source) || !access.empty(old) && !same.test(old, source)) return false;
        int before = access.count(old);
        int room = Math.min(access.limit(into), access.max(source)) - before;
        int amount = Math.min(room, Math.min(access.count(source), limit));
        if (amount <= 0) return false;
        access.set(into, slot, access.copy(source, before + amount));
        S actual = access.get(into, slot);
        boolean matched = same.test(actual, source);
        if (matched) access.remove(source, accepted(amount, before, access.count(actual)));
        if (matched || dirtyOnMismatch) access.changed(into);
        return matched;
    }

    static boolean closable(boolean door, boolean gate, java.util.function.BooleanSupplier open,
                            java.util.function.BooleanSupplier powered, java.util.function.BooleanSupplier clear) {
        return (door || gate) && open.getAsBoolean() && !powered.getAsBoolean() && clear.getAsBoolean();
    }

    static boolean safeFuel(String id, int count, boolean protectedStack) {
        return !protectedStack && FriendshipRules.safeFurnaceFuel(id, count);
    }

    abstract void release();
    abstract double x(P pos);
    abstract double y(P pos);
    abstract double z(P pos);

    @Override public String name() { return "Помощь по хозяйству"; }
    @Override public int rank() { return 8; }
    @Override public boolean done(BoryaEntity who) { return target == null; }
    @Override public void begin(BoryaEntity who) { approach.begin(who); }
    @Override public void end(BoryaEntity who) {
        selectedStove = null;
        release();
        mode = null;
        source = -1;
        target = null;
        home = null;
    }

    private static boolean allowed(BoryaEntity who) {
        return who.byHome() && HouseholdChests.mayWork(who)
            && FriendshipEvents.active(FriendshipRules.HOUSEHOLD_HELP, who, FriendshipOwner.owner(who));
    }

    @Override public boolean claims(BoryaEntity who) {
        if (HouseholdAccess.world(who) == null || !approach.ready(who)) return false;
        long now = ErrandWorld.time(who);
        if (now < nextScan || now < lastHousehold + 400 || !allowed(who)) return false;
        nextScan = now + 100;
        end(who);
        home = who.home().home();
        if (home == null || home.cornerX().length < 3 || home.cornerX().length != home.cornerZ().length) return false;

        int best = Integer.MAX_VALUE;
        for (P pos : around(who, 16)) {
            if (y(pos) < home.lower() || y(pos) > home.top() || !loaded(who, pos)) continue;
            int fuel = fuelSlot(who, pos);
            if (fuel >= 0) {
                target = remember(who, pos);
                source = fuel;
                mode = Work.FUEL;
                return true;
            }
            int rank = sortable(who, pos, best);
            if (rank >= 0 && rank < best) {
                best = rank;
                target = remember(who, pos);
                mode = Work.SORT;
            } else if (target == null && now >= lastDoorClose + 200 && canClose(who, pos)) {
                target = remember(who, pos);
                mode = Work.DOOR;
            }
        }
        if (target == null) {
            target = sortTarget(who);
            mode = Work.SORT;
        }
        if (target != null) return true;
        end(who);
        return false;
    }

    @Override public void tick(BoryaEntity who) {
        if (target == null || HouseholdAccess.world(who) == null || !allowed(who)
                || home != who.home().home() || !loaded(who, target) || !stillPresent(who)) {
            end(who);
            return;
        }
        double x = x(target) + 0.5, y = y(target), z = z(target) + 0.5;
        if (distance(who, x, y, z) > 6.25 || !visible(who, target)) {
            if (!approach.advance(who, x, y, z, 1.0)) end(who);
            return;
        }
        if (mode != Work.DOOR || canClose(who, target)) {
            execute(who);
            lastHousehold = ErrandWorld.time(who);
            if (mode == Work.DOOR) lastDoorClose = lastHousehold;
        }
        end(who);
    }

    static int fuelPortion(int count, boolean coalBlock) {
        return Math.max(0, Math.min(count, coalBlock ? 1 : 8));
    }

    static int accepted(int requested, int before, int after) {
        return Math.max(0, Math.min(requested, after - before));
    }

    /** A locked single-slot visit and a visit which can reselect fuel both recheck the same furnace. */
    abstract static class Refuelling<S, C> {
        final StockTransfer<S,C,?,?> access;
        final C furnace;
        final boolean selectedSlot;

        Refuelling(StockTransfer<S,C,?,?> access, C furnace, boolean selectedSlot) {
            this.access = access;
            this.furnace = furnace;
            this.selectedSlot = selectedSlot;
        }

        abstract boolean present();
        abstract boolean unlocked();
        abstract boolean burning();
        abstract boolean protectedFuel(BoryaEntity who, int slot, S stack);
        abstract boolean coalBlock(S stack);
        abstract boolean same(S a, S b);
        abstract String key(S stack);

        private boolean safe(BoryaEntity who, int slot, S stack) {
            return (selectedSlot || !access.empty(stack))
                && safeFuel(key(stack), access.count(stack), protectedFuel(who, slot, stack));
        }

        private boolean inputReady() {
            return !access.empty(access.get(furnace, 0));
        }

        private boolean acceptsSelected(S stack) {
            return inputReady() && access.empty(access.get(furnace, 1))
                && access.valid(furnace, 1, stack) && safe(null, -1, stack);
        }

        final int select(BoryaEntity who) {
            if (!unlocked()) return -1;
            if (selectedSlot) {
                return firstFuel(slot -> acceptsSelected(access.bag(who, slot)));
            }
            if (!inputReady() || !access.empty(access.get(furnace, 1)) || burning()) return -1;
            return firstFuel(slot -> safe(who, slot, access.bag(who, slot))) >= 0 ? 0 : -1;
        }

        final void refillSelected(S stack) {
            if (furnace != null && present() && unlocked() && acceptsSelected(stack)) {
                deliverFuel(access, furnace, stack, coalBlock(stack), this::same, true);
            }
        }

        final void refillFromBag(BoryaEntity who) {
            if (furnace == null || !present() || !unlocked() || !inputReady() || !HouseholdChests.mayWork(who)) return;
            int slot = firstFuel(i -> {
                S stack = access.bag(who, i);
                if (!safe(who, i, stack)) return false;
                S current = access.get(furnace, 1);
                return access.valid(furnace, 1, stack) && (access.empty(current) || same(current, stack));
            });
            if (slot < 0) return;
            S stack = access.bag(who, slot);
            if (deliverFuel(access, furnace, stack, coalBlock(stack), this::same, false)) HouseholdAccess.changed(who);
        }
    }

    static boolean unlocked(boolean loot, String lock) { return !net.donila.friend.box.ContainerProtection.locked(!lock.isEmpty(), loot); }

    static <S> void closeDoor(S lower, java.util.function.Predicate<S> open, java.util.function.BooleanSupplier powered,
            Runnable close, java.util.function.Predicate<S> door, Runnable upper, Runnable marked) {
        if (!open.test(lower) || powered.getAsBoolean()) return;
        close.run();
        if (door.test(lower)) upper.run();
        marked.run();
    }
}
