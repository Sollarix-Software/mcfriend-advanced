package net.donila.friend.entity;

import java.util.function.BiConsumer;
import net.donila.friend.McFriend;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Moves;
import net.donila.friend.task.Pickaxe;

/** Inventory policy shared by the test walker and the companion. Native stack operations
 * keep the original items, including their components, when changing hands. */
abstract class WalkerEquipment<T, I, S, U, H> {
    private final WalkerEntity who;

    WalkerEquipment(WalkerEntity who) {
        this.who = who;
    }

    final int howMany(I item) {
        int count = amount(hand(), item);
        for (int i = 0; i < size(); i++) count += amount(slot(i), item);
        return count;
    }

    final void save(BiConsumer<Integer, T> write) {
        for (int i = 0; i < size(); i++) {
            T stack = slot(i);
            if (!empty(stack)) write.accept(i, stack);
        }
    }

    final void dropContents() {
        save((i, stack) -> drop(stack));
        clearSlots();
    }

    final boolean fits(int index, T stack) {
        return !empty(stack) && count(stack) <= limit(stack) && (sack() == null || fitsSlot(index, stack));
    }

    final Moves.Laying bricks() {
        if (!who.spreadAtAll()) return Moves.Laying.NO;
        T stack = brick();
        return empty(stack) ? Moves.Laying.NO : laying(stack);
    }

    final T brick() {
        T held = hand();
        if (usable(held)) return held;
        BoryaSack sack = sack();
        if (sack != null && (!(who instanceof BoryaEntity) || !((BoryaEntity)who).ordered())) {
            sack.completeBlock();
            for (int i : BoryaSack.BLOCK) {
                T stack = slot(i);
                if (usable(stack)) return stack;
            }
        } else {
            for (int i = 0; i < size(); i++) {
                T stack = slot(i);
                if (usable(stack)) return stack;
            }
        }
        return nothing();
    }

    final boolean notAlongStrength(T stack) {
        if (!(who instanceof BoryaEntity)) return false;
        return weakShovel(stack) || hidden(stack) || pick(stack)
            && (!strongEnough(stack) || !formerOwner(stack) && Pickaxe.masterNInDoes((BoryaEntity)who));
    }

    final void takeBestFor(S state) {
        double efficiency = Breaking.mining(who);
        T held = hand();
        boolean banned = notAlongStrength(held);
        T current = banned ? nothing() : held;
        double cheapest = cost(state, current, efficiency);
        boolean mines = harvests(state, current);
        int take = -1;
        for (int i = 0; i < size(); i++) {
            T tool = slot(i);
            if (empty(tool) || notAlongStrength(tool)) continue;
            double price = cost(state, tool, efficiency);
            boolean yields = harvests(state, tool);
            if (!Breaking.bestForMines(yields, price, mines, cheapest)) continue;
            cheapest = price;
            mines = yields;
            take = i;
        }
        if (take < 0) {
            if (banned) equip(stash(held));
            return;
        }
        T tool = slot(take);
        store(take, held);
        equip(tool);
        dropChance(2.0F);
        McFriend.LOGGER.info(who.label() + "Ходок: беру {} под {}", name(tool), blockName(state));
    }

    final void changed() {
        if (who.goal == null) return;
        McFriend.LOGGER.info(who.label() + "Ходок: в мешке что-то поменяли — пересчитываю");
        who.replan();
    }

    final boolean interact(U player, H side) {
        if (who.clientWorld()) return true;
        if (sneaks(player)) {
            open(player);
            return true;
        }
        T offered = offered(player, side);
        T held = hand();
        if (empty(offered) && empty(held)) return false;
        equip(empty(offered) ? nothing() : split(offered, 1));
        dropChance(2.0F);
        if (!empty(held)) giveBack(player, held);
        T now = hand();
        announce(player, empty(now) ? null : name(now));
        if (!empty(now)) received(player, now);
        if (who.goal != null) who.replan();
        return true;
    }

    abstract int amount(T t, I item);
    abstract T hand();
    abstract T nothing();
    abstract boolean empty(T t);
    abstract int count(T t);
    abstract int limit(T t);
    abstract int size();
    abstract T slot(int i);
    abstract void store(int i, T t);
    abstract void drop(T t);
    abstract void clearSlots();
    abstract BoryaSack sack();
    abstract boolean fitsSlot(int i, T t);
    abstract boolean usable(T t);
    abstract Moves.Laying laying(T t);
    abstract boolean weakShovel(T t);
    abstract boolean hidden(T t);
    abstract boolean pick(T t);
    abstract boolean strongEnough(T t);
    abstract boolean formerOwner(T t);
    abstract boolean harvests(S s, T t);
    abstract double cost(S s, T t, double speed);
    abstract void equip(T t);
    abstract void dropChance(float chance);
    abstract T stash(T t);
    abstract String name(T t);
    abstract String blockName(S state);
    abstract boolean sneaks(U p);
    abstract void open(U p);
    abstract T offered(U p, H h);
    abstract T split(T t, int n);
    abstract void giveBack(U p, T held);
    abstract void received(U p, T t);
    abstract void announce(U player, String item);
}
