package net.donila.friend.task;

import java.util.HashMap;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.WorldSkills;

/** Apply one skill ladder to teaching, tool requests, durability and carried ore. */
abstract class MineTools<W,P,U,S,I,T> {
    abstract T main(BoryaEntity who);
    abstract int size(BoryaEntity who);
    abstract T stack(BoryaEntity who, int i);
    abstract I item(T stack);
    abstract int count(T stack);
    abstract boolean is(T stack, I item);
    abstract boolean pick(T toward);
    abstract boolean hidden(T stack);
    abstract boolean durable(T stack);
    abstract boolean suitable(T stack, S s);
    abstract boolean master(T stack);
    abstract T former();
    abstract T empty();
    abstract T wood();
    abstract T stone();
    abstract T iron();
    abstract T diamond();
    abstract T netherite();
    abstract boolean ore(S s);
    abstract boolean drop(T stack);
    abstract boolean exists(T stack);
    abstract boolean controls(BoryaEntity who, U player);
    abstract MineProspector<W,P,U,?,?,?,?> memory(BoryaEntity who);
    abstract void teach(W world, BoryaEntity who, U player, P pos, S state);
    abstract boolean inMine(W w, BoryaEntity who);
    abstract boolean playerMining(W w, U owner);
    abstract double distance(BoryaEntity who, U owner);

    void mined(W level, U owner, P pos, S state, boolean ore, Iterable<BoryaEntity> nearby) {
        for (BoryaEntity who : nearby) {
            memory(who).youBrokeBlock(level, pos);
            if (ore && controls(who, owner)) {
                try (WorldSkills.Scope scope = WorldSkills.activate(who)) {
                    teach(level, who, owner, pos, state);
                }
            }
        }
    }

    boolean inPlace(W level, BoryaEntity who, U owner) {
        return owner != null && distance(who, owner) <= 20.0 && inMine(level, who) && playerMining(level, owner);
    }

    int howManyByHim(BoryaEntity who, I what) {
        T hand = main(who);
        int n = is(hand, what) ? count(hand) : 0;
        for (int i = 0; i < size(who); i++) {
            T stack = stack(who, i);
            if (is(stack, what)) n += count(stack);
        }
        return n;
    }

    boolean masterNNotTake(BoryaEntity who, S s) {
        return Pickaxe.howWiggle() && Pickaxe.can() && existsMasterN(who) && !suitable(former(), s);
    }

    T reference() {
        switch (Pickaxe.trainedTier()) {
            case 5: return netherite();
            case 4: return diamond();
            case 3: return iron();
            case 2: return stone();
            default: return Pickaxe.can() ? wood() : empty();
        }
    }

    boolean alongSkill(S s) {
        T tool = reference();
        return exists(tool) && ore(s) && suitable(tool, s);
    }

    boolean existsThan(BoryaEntity who, S s) {
        if (fit(main(who), s)) return true;
        for (int i = 0; i < size(who); i++) {
            if (fit(stack(who, i), s)) return true;
        }
        return false;
    }

    private boolean fit(T toward, S state) {
        return pick(toward) && !hidden(toward) && durable(toward) && suitable(toward, state);
    }

    String whichNeed(S s) {
        if (suitable(wood(), s)) return Pickaxe.pickName(1);
        if (suitable(stone(), s)) return Pickaxe.pickName(2);
        return Pickaxe.pickName(suitable(iron(), s) ? 3 : 4);
    }

    boolean wasWould(BoryaEntity who, S s) {
        return Pickaxe.can() && alongSkill(s) && !existsThan(who, s);
    }

    Map<I, Integer> oreByHim(BoryaEntity who) {
        Map<I, Integer> carried = new HashMap<>();
        add(carried, main(who));
        for (int i = 0; i < size(who); i++) add(carried, stack(who, i));
        return carried;
    }

    private void add(Map<I, Integer> carried, T stack) {
        if (drop(stack)) carried.merge(item(stack), count(stack), Integer::sum);
    }

    boolean existsMasterN(BoryaEntity who) {
        if (master(main(who))) return true;
        for (int i = 0; i < size(who); i++) {
            if (master(stack(who, i))) return true;
        }
        return false;
    }
}
