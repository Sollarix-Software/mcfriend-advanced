package net.donila.friend.task;

import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;

/** Household supplies use the general bag slots. Tools may also be in equipment slots. */
abstract class HouseholdStock<W, P, S> {
    static final int SLOT_SACK = BoryaSack.USUALLY2;

    abstract S read(BoryaEntity who, int slot);
    abstract int count(S stack);
    abstract S empty();
    abstract void spend(BoryaEntity who, int slot, S item, int amount);
    abstract void damage(BoryaEntity who, int slot, S item);
    abstract void dirty(BoryaEntity who);
    abstract S insert(BoryaEntity who, S stack);
    abstract void drop(BoryaEntity who, S stack);
    abstract P nearOwner(BoryaEntity who, double radius);
    abstract P position(double x, double y, double z);
    abstract Iterable<P> area(int x, int z, int radius, int minY, int maxY);
    abstract boolean chest(W level, P pos, HomeMemory.Home home);
    abstract boolean contains(W level, P pos, HomeMemory.Home home, Predicate<S> filter);
    abstract double distance(BoryaEntity who, P pos);
    abstract P freeze(P pos);

    static boolean mayWork(BoryaEntity who) {
        return who.isAlive() && !who.perished() && !who.inFaint() && !who.isSleeping()
            && !ErrandWorld.wet(who) && !who.ordered() && !who.fightHimNow()
            && !who.runsAwayNow() && !Tiredness.rested(who);
    }

    final P workCenter(BoryaEntity who) {
        P nearby = nearOwner(who, 24.0);
        if (nearby != null) return nearby;
        HomeMemory.Home home = who.home().home();
        return home != null && who.byHome() ? position(home.x(), Math.round(who.getY()), home.z()) : null;
    }

    final int findSlot(BoryaEntity who, Predicate<S> filter) {
        for (int i = 0; i < BoryaSack.ALL; i++) {
            S item = read(who, i);
            if (count(item) > 0 && filter.test(item)) return i;
        }
        return -1;
    }

    final int available(BoryaEntity who, Predicate<S> filter) {
        int total = 0;
        for (int i = 0; i < BoryaSack.ALL; i++) {
            S item = read(who, i);
            int size = count(item);
            if (size > 0 && filter.test(item)) total += size;
        }
        return total;
    }

    final S first(BoryaEntity who, Predicate<S> filter) {
        int slot = findSlot(who, filter);
        return slot < 0 ? empty() : read(who, slot);
    }

    final boolean consume(BoryaEntity who, Predicate<S> filter, int amount) {
        int left = amount;
        for (int i = 0; i < SLOT_SACK && left > 0; i++) {
            S item = read(who, i);
            int size = count(item);
            if (size <= 0 || !filter.test(item)) continue;
            int n = Math.min(size, left);
            spend(who, i, item, n);
            left -= n;
        }
        if (left < amount) dirty(who);
        return left == 0;
    }

    final void wear(BoryaEntity who, Predicate<S> filter) {
        int slot = findSlot(who, filter);
        if (slot < 0) return;
        damage(who, slot, read(who, slot));
        dirty(who);
    }

    final P search(BoryaEntity who, W world, Predicate<S> filter) {
        HomeMemory.Home home = who.home().home();
        return closest(who, world, home, 32.0 * 32.0, p -> contains(world, p, home, filter));
    }

    final P closest(BoryaEntity who, W world, HomeMemory.Home home, double nearest, Predicate<P> fits) {
        int x = (int) Math.floor(home != null ? home.x() : who.getX());
        int z = (int) Math.floor(home != null ? home.z() : who.getZ());
        int y = (int) Math.floor(who.getY());
        int radius = home != null ? 24 : 16;
        int minY = home != null ? home.lower() - 1 : y - 4;
        int maxY = home != null ? home.top() + 1 : y + 4;
        P best = null;
        for (P p : area(x, z, radius, minY, maxY)) {
            if (!chest(world, p, home)) continue;
            double distance = distance(who, p);
            if (distance < nearest && fits.test(p)) {
                best = freeze(p);
                nearest = distance;
            }
        }
        return best;
    }

    final void storeAll(BoryaEntity who, List<S> loot) {
        for (S item : loot) store(who, item);
    }

    final void store(BoryaEntity who, S stack) {
        if (count(stack) <= 0) return;
        S remainder = insert(who, stack);
        if (count(remainder) > 0) drop(who, remainder);
    }
}
