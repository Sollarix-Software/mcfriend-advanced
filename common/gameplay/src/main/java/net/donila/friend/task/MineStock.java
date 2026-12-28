package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.task.MinePreparation.Supply;

/** Scan loaded inventory positions, never holding live slots while walking. */
abstract class MineStock<P, I, S> {
    final MinePreparation<P> order;

    MineStock(MinePreparation<P> order) {
        this.order = order;
    }

    abstract Iterable<P> positions();
    abstract P other(P pos);
    abstract Object entity(P pos);
    abstract I open(P pos);
    abstract double distance(P pos);
    abstract boolean overflow();
    abstract int held(Supply wanted);
    abstract int size(I source);
    abstract S stack(I source, int index);
    abstract int count(S stack);
    abstract Supply kind(S stack);
    abstract int move(I source, int index, int limit, P pos);

    int count(I source, Supply wanted) {
        int total = 0;
        int slots = size(source);
        for (int i = 0; i < slots; i++) {
            S item = stack(source, i);
            if (kind(item) == wanted) total += count(item);
        }
        return total;
    }

    boolean ironAvailable() {
        int iron = held(Supply.IRON);
        if (iron >= 3) return true;
        Set<P> seen = new HashSet<>();
        for (P pos : positions()) {
            if (seen.contains(pos)) continue;
            I box = open(pos);
            if (box == null) continue;
            seen.add(other(pos));
            iron += count(box, Supply.IRON);
            if (iron >= 3) return true;
        }
        return false;
    }

    boolean planVisit(UUID owner, long now, OwnMine.Goal goal, Supply wanted) {
        // A chest visited for food can also hold iron or torches for the next step.
        if ((order.supply == Supply.FOOD && wanted != Supply.FOOD)
                || (order.supply == Supply.IRON && wanted == Supply.TORCH)) order.tried.clear();
        if (overflow()) return false;
        int fuel = held(Supply.FUEL);
        int sticks = held(Supply.STICK);
        int needed = Math.max(0, 4 - held(Supply.TORCH));
        int available = 0;
        P best = null, coal = null, wood = null;
        Set<P> seen = new HashSet<>();
        for (P pos : positions()) {
            if (order.tried.contains(pos) || seen.contains(pos)) continue;
            I box = open(pos);
            if (box == null) continue;
            seen.add(other(pos));
            int amount = count(box, wanted);
            available += amount;
            if (amount > 0 && (best == null || distance(pos) < distance(best))) best = pos;
            if (wanted != Supply.TORCH) continue;
            if (fuel == 0 && count(box, Supply.FUEL) > 0 && (coal == null || distance(pos) < distance(coal))) coal = pos;
            if (sticks == 0 && count(box, Supply.STICK) > 0 && (wood == null || distance(pos) < distance(wood))) wood = pos;
        }
        if (wanted == Supply.TORCH && available < needed && (fuel > 0 || coal != null) && (sticks > 0 || wood != null)) {
            if (fuel == 0) { best = coal; wanted = Supply.FUEL; }
            else if (sticks == 0) { best = wood; wanted = Supply.STICK; }
        }
        if (best == null) return false;
        order.stage(MinePreparation.Phase.FETCH, owner, now, goal);
        order.supply = wanted;
        order.target = best;
        order.selected = entity(best);
        order.second = entity(other(best));
        order.tried.add(best);
        order.tried.add(other(best));
        return true;
    }

    int transfer(I source, Supply wanted, int limit, P pos) {
        int moved = 0;
        for (int i = 0; i < size(source) && moved < limit; i++) {
            if (kind(stack(source, i)) == wanted) moved += move(source, i, limit - moved, pos);
        }
        return moved;
    }

    void collectVisit() {
        P pos = order.target;
        if (pos == null || order.selected == null || distance(pos) > 10.24 || overflow()) return;
        I box = open(pos);
        if (box == null || entity(pos) != order.selected || entity(other(pos)) != order.second) return;
        if (order.supply == Supply.FOOD) {
            if (held(Supply.FOOD) == 0) transfer(box, Supply.FOOD, 8, pos);
        } else if (order.supply == Supply.IRON) {
            transfer(box, Supply.IRON, 3 - held(Supply.IRON), pos);
        } else if (held(Supply.TORCH) < 4) {
            transfer(box, Supply.TORCH, 16 - held(Supply.TORCH), pos);
            if (held(Supply.TORCH) < 4) {
                transfer(box, Supply.FUEL, 1 - held(Supply.FUEL), pos);
                transfer(box, Supply.STICK, 1 - held(Supply.STICK), pos);
            }
        }
    }
}
