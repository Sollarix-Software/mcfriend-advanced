package net.donila.friend.task;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.box.StockRouting;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;

/** Stateless inventory adapter. An automatic unload rechecks the preferred destination
 * per stack. Explicit wheel orders use the same insertion rules but bind to one box. */
public abstract class StockTransfer<S, B, P, W> extends StockReserve {
    private static final int RANGE = 24;
    abstract void chunk(W world, int x, int z, List<P> positions);
    abstract boolean loaded(W world, P pos);
    abstract boolean atHome(HomeMemory.Home home, P pos);
    abstract boolean trapped(W world, P pos);
    abstract boolean allowed(BoryaEntity who, W world, P pos);
    abstract boolean chestBlock(W world, P pos);
    abstract boolean barrel(W world, P pos);
    abstract boolean meatBox(W world, P pos);
    abstract boolean accepts(S stack, boolean meat);
    abstract double distance(BoryaEntity who, P pos);
    abstract P fixed(P pos);
    abstract P other(W world, P pos);
    abstract boolean reachable(BoryaEntity who, W world, P pos);
    abstract B open(BoryaEntity who, W world, P pos);
    abstract int preference(BoryaEntity who, P pos, B box, S stack);
    abstract int size(B box);
    abstract int limit(B box);
    abstract S get(B box, int i);
    abstract void set(B box, int i, S stack);
    abstract boolean valid(B box, int i, S stack);
    abstract boolean same(S a, S b);
    abstract int count(S stack);
    abstract int max(S stack);
    abstract S copy(S stack, int n);
    abstract boolean empty(S stack);
    abstract void add(S stack, int n);
    abstract void remove(S stack, int n);
    abstract void changed(B box);
    abstract S bag(BoryaEntity who, int i);
    abstract S insert(BoryaEntity who, S stack);
    abstract void clear(BoryaEntity who, int i);
    abstract void remember(BoryaEntity who, P pos, S stack);

    abstract S nothing();
    abstract void toss(BoryaEntity who, S stack, double dx, double dz);

    final S discard(BoryaEntity who, double lookX, double lookZ) {
        int slot = discardSlot(who);
        if (slot < 0) return nothing();
        S stack = bag(who, slot);
        S item = copy(stack, count(stack));
        clear(who, slot);
        HouseholdAccess.changed(who);
        double lengthSquared = lookX * lookX + lookZ * lookZ;
        if (lengthSquared < 1.0E-4) toss(who, item, 1.3, 0.0);
        else {
            double length = Math.sqrt(lengthSquared);
            toss(who, item, -lookZ / length * 1.3, lookX / length * 1.3);
        }
        return item;
    }

    final List<P> positions(W world, int x, int z) {
        List<P> positions = new ArrayList<>();
        for (int cx = (x - RANGE) >> 4; cx <= (x + RANGE) >> 4; cx++) {
            for (int cz = (z - RANGE) >> 4; cz <= (z + RANGE) >> 4; cz++) {
                chunk(world, cx, cz, positions);
            }
        }
        return positions;
    }

    final List<S> surplus(BoryaEntity who) {
        List<S> all = new ArrayList<>();
        unload(who, who.hasBagOverflow(), (slot, amount) -> {
            all.add(copy(bag(who, slot), amount));
            return 0;
        });
        return all;
    }

    final boolean storageAt(BoryaEntity who, W world, P pos, boolean meat) {
        return meat || chestBlock(world, pos) || !who.hasBagOverflow() && barrel(world, pos);
    }

    final boolean available(BoryaEntity who, W world, P pos) {
        return pos != null && allowed(who, world, pos) && storageAt(who, world, pos, meatBox(world, pos));
    }

    final P destination(BoryaEntity who, W world, double far, Predicate<P> candidate, List<S> stacks) {
        HomeMemory.Home home = who.home().home();
        if (home == null || Math.hypot(who.getX() - home.x(), who.getZ() - home.z()) > far + RANGE
                || stacks.isEmpty()) return null;

        StockRouting<P> route = new StockRouting<>();
        for (P p : positions(world, (int)Math.floor(home.x()), (int)Math.floor(home.z()))) {
            if (!candidate.test(p) || !loaded(world, p) || !atHome(home, p) || trapped(world, p)) continue;
            boolean meat = meatBox(world, p);
            if (!storageAt(who, world, p, meat)) continue;
            double d = distance(who, p);
            if (!(d <= far * far)) continue;
            B box = open(who, world, p);
            if (box == null) continue;
            for (S stack : stacks) {
                if (room(box, Collections.singletonList(stack), meat)) {
                    route.consider(fixed(p), d, preference(who, p, box, stack));
                }
            }
        }
        return route.best();
    }

    final boolean room(B box, List<S> what, boolean meat) {
        for (int i = 0; i < size(box); i++) {
            S there = get(box, i);
            for (S stack : what) {
                if (!accepts(stack, meat)) continue;
                if ((empty(there) || same(there, stack) && count(there) < Math.min(max(there), limit(box)))
                        && valid(box, i, stack)) return true;
            }
        }
        return false;
    }

    final S fillBox(B box, S stack) {
        new Destination() {
            int size() { return StockTransfer.this.size(box); }
            int remaining() { return count(stack); }
            boolean empty(int i) { return StockTransfer.this.empty(get(box, i)); }
            boolean valid(int i) { return StockTransfer.this.valid(box, i, stack); }
            boolean compatible(int i) { return same(get(box, i), stack); }
            int room(int i) {
                S current = get(box, i);
                return Math.min(limit(box), max(StockTransfer.this.empty(current) ? stack : current)) - count(current);
            }
            void store(int i, int n, boolean vacant) {
                if (vacant) set(box, i, copy(stack, n));
                else add(get(box, i), n);
                remove(stack, n);
            }
        }.fill();
        return stack;
    }

    private int deposit(B box, S source, int amount) {
        int moved = amount - count(fillBox(box, copy(source, amount)));
        if (moved > 0) remove(source, moved);
        return moved;
    }

    final int automatic(BoryaEntity who, W world, B box, boolean meat, P target, double far) {
        boolean overflow = who.hasBagOverflow();
        int placed = unload(who, overflow, (i, amount) -> {
            S source = bag(who, i);
            if (!accepts(source, meat)) return 0;
            if (target != null && ErrandWorld.server(who)) {
                P best = destination(who, world, far, p -> !overflow || reachable(who, world, p),
                        Collections.singletonList(source));
                if (best == null || !best.equals(target) && !other(world, target).equals(best)) return 0;
            }
            int moved = deposit(box, source, amount);
            if (moved > 0 && empty(source)) clear(who, i);
            return moved;
        });
        HouseholdAccess.changed(who);
        changed(box);
        return placed;
    }

    final int take(BoryaEntity who, W world, P pos, Predicate<S> wanted, int limit) {
        B box = open(who, world, pos);
        if (box == null || who.hasBagOverflow()) return 0;
        int moved = 0;
        for (int i = 0; i < size(box) && moved < limit; i++) {
            S stack = get(box, i);
            if (empty(stack) || !wanted.test(stack)) continue;
            int n = Math.min(count(stack), limit - moved);
            int accepted = n - count(insert(who, copy(stack, n)));
            if (accepted <= 0) continue;
            remember(who, pos, stack);
            remove(stack, accepted);
            moved += accepted;
        }
        if (moved > 0) changed(box);
        return moved;
    }

    final int put(BoryaEntity who, W world, P pos, int slot, int limit) {
        B box = open(who, world, pos);
        if (box == null) return 0;
        S stack = bag(who, slot);
        int moved = deposit(box, stack, Math.min(limit, count(stack)));
        if (moved > 0) {
            HouseholdAccess.changed(who);
            changed(box);
        }
        return moved;
    }
}
