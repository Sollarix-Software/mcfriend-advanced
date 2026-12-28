package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.WoodenThings.Thing;
import net.donila.friend.task.WoodenThings.Tier;
import net.donila.friend.task.WoodenThings.Tree;

/** Choose usable tools, account for workshop materials, and spend only complete orders. */
abstract class WorkshopStock<W, P, C, S> {
    abstract C bag(BoryaEntity who);
    abstract C box(W level, HomeMemory.Home home, P pos);
    abstract List<P> storage(BoryaEntity who, W level);
    abstract S main(BoryaEntity who);
    abstract S off(BoryaEntity who);
    abstract int size(C box);
    abstract S get(C box, int i);
    abstract int count(S item);
    abstract int limit(S item);
    abstract boolean valid(C box, int slot, S item);
    abstract boolean same(S a, S b);
    abstract boolean stone(S item);
    abstract S empty();
    abstract boolean matches(Thing tool, S item);
    abstract boolean hidden(S item);
    abstract boolean sword(S item);
    abstract boolean strong(S item);
    abstract int swordWeight(S item);
    abstract int toolWeight(S item);
    abstract boolean damageable(S item);
    abstract int durability(S item);
    abstract boolean is(S item, Thing tool, Tier tier);
    abstract boolean log(S item);
    abstract boolean plank(S item);
    abstract boolean stick(S item);
    abstract boolean craftingTable(S item);
    abstract S prototype(Thing tool, Tier tier);
    abstract void spend(S item, int count);
    abstract void clear(C box, int slot);
    abstract int available(C box, Predicate<S> what);
    abstract S planks(W level, S log);
    abstract void store(BoryaEntity who, S result);

    final boolean can(Thing tool, Tier tier) {
        if (tier == Tier.STONE && !ToolOrders.stoneHowWiggle()) return false;
        if (tier == Tier.IRON && !ToolOrders.ironHowWiggle()) return false;
        return usable(tool, prototype(tool, tier));
    }

    private boolean usable(Thing tool, S item) {
        return tool == Thing.SWORD ? sword(item) : strong(item);
    }

    final boolean fit(Thing tool, S item) {
        return matches(tool, item) && !hidden(item) && usable(tool, item);
    }

    final int weight(Thing tool, S item) {
        return tool == Thing.SWORD ? swordWeight(item) : toolWeight(item);
    }

    final boolean worn(S item) {
        return damageable(item) && durability(item) < ToolOrders.ALMOST;
    }

    final Thing from(S item) {
        for (Thing tool : Thing.values()) {
            if (is(item, tool, Tier.TREE) || is(item, tool, Tier.STONE)) return tool;
        }
        return null;
    }

    final boolean tree(S item) {
        return log(item) || plank(item) || stick(item);
    }

    final boolean ownTree(S item) {
        return tree(item) || craftingTable(item);
    }

    final Tree wood(C box) {
        return new Tree(available(box, this::log), available(box, this::plank), available(box, this::stick));
    }

    final List<S> mine(BoryaEntity who, Thing tool) {
        List<S> tools = new ArrayList<>();
        S main = main(who), off = off(who);
        if (fit(tool, main)) tools.add(main);
        if (fit(tool, off)) tools.add(off);
        C bag = bag(who);
        for (int i = 0; i < size(bag); i++) {
            S item = get(bag, i);
            if (fit(tool, item)) tools.add(item);
        }
        return tools;
    }

    final boolean worse(Thing tool, List<S> tools, Tier tier) {
        int wanted = weight(tool, prototype(tool, tier));
        for (S item : tools) {
            if (weight(tool, item) >= wanted) return false;
        }
        return true;
    }

    final boolean replace(BoryaEntity who, Thing tool, Tier tier) {
        List<S> tools = mine(who, tool);
        return tools.isEmpty() || worse(tool, tools, tier) || tools.stream().allMatch(this::worn);
    }

    final S ready(C box, Thing tool, List<S> tools, Tier tier) {
        int score = Integer.MIN_VALUE;
        for (S item : tools) if (!worn(item)) score = Math.max(score, weight(tool, item));
        S best = empty();
        for (int i = 0; i < size(box); i++) {
            S item = get(box, i);
            if (!fit(tool, item) || worn(item)) continue;
            int value = weight(tool, item);
            if (value > score) {
                best = item;
                score = value;
            }
        }
        return tier != null && count(best) > 0 && score < weight(tool, prototype(tool, tier)) ? empty() : best;
    }

    final int stoneInBag(BoryaEntity who) {
        S hand = main(who);
        return available(bag(who), this::stone) + (stone(hand) ? count(hand) : 0);
    }

    final int stoneAtHome(BoryaEntity who, W level) {
        int total = 0;
        for (P p : storage(who, level)) {
            C box = box(level, who.home().home(), p);
            if (box != null) total += available(box, this::stone);
        }
        return total;
    }

    final Tree woodAtHome(BoryaEntity who, W level) {
        Tree result = new Tree(0, 0, 0);
        for (P p : storage(who, level)) {
            C box = box(level, who.home().home(), p);
            if (box != null) result = result.plus(wood(box));
        }
        return result;
    }

    final Tree owned(BoryaEntity who, W level, int borrowed) {
        Tree bag = wood(bag(who));
        Tree mine = new Tree(Math.max(0, bag.log() - borrowed), bag.plank2(), bag.stick());
        return who.home().home() == null ? mine : mine.plus(woodAtHome(who, level));
    }

    final P chest(BoryaEntity who, W level, Predicate<S> filter, boolean deposit) {
        for (P p : storage(who, level)) {
            C box = box(level, who.home().home(), p);
            if (box == null) continue;
            C source = deposit ? bag(who) : box;
            for (int i = 0; i < size(source); i++) {
                S item = get(source, i);
                if (count(item) > 0 && filter.test(item) && (!deposit || fits(box, item))) return p;
            }
        }
        return null;
    }

    private boolean fits(C box, S item) {
        for (int i = 0; i < size(box); i++) {
            S slot = get(box, i);
            if (valid(box, i, item) && (count(slot) == 0 || same(slot, item) && count(slot) < limit(slot))) return true;
        }
        return false;
    }

    final boolean takeStone(BoryaEntity who, int total) {
        return take(who, this::stone, total, true);
    }

    final boolean take(BoryaEntity who, Predicate<S> filter, int total, boolean includeHand) {
        C bag = bag(who);
        S hand = main(who);
        int held = includeHand && filter.test(hand) ? count(hand) : 0;
        if (available(bag, filter) + held < total) return false;
        int left = total;
        for (int i = 0; i < size(bag) && left > 0; i++) {
            S item = get(bag, i);
            if (!filter.test(item)) continue;
            int used = Math.min(left, count(item));
            spend(item, used);
            if (count(item) == 0) clear(bag, i);
            left -= used;
        }
        HouseholdAccess.changed(who);
        if (left > 0) spend(hand, left);
        return true;
    }

    final boolean convert(BoryaEntity who, W level, int slot) {
        C bag = bag(who);
        S log = get(bag, slot);
        S output = planks(level, log);
        if (count(output) == 0) return false;
        spend(log, 1);
        if (count(log) == 0) clear(bag, slot);
        HouseholdAccess.changed(who);
        store(who, output);
        return true;
    }
}
