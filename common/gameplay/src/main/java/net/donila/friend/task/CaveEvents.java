package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.Underground.Ore;

/** Route server events to the right companion and distinguish the player's ore from loose blocks. */
abstract class CaveEvents<W, P, U, S, T, D, M, E> {
    abstract boolean spectator(U player);
    abstract boolean controls(BoryaEntity who, U player);
    abstract boolean privateGravelWarning();
    abstract Iterable<BoryaEntity> nearPlayer(W w, U player, double radius);
    abstract Iterable<BoryaEntity> nearOre(W w, P p, double radius);
    abstract P above(P p);
    abstract boolean gravel(W w, P p);
    abstract Ore veinType(W w, P p);
    abstract Ore type(S state);
    abstract Set<P> vein(W w, P p, Ore kind);
    abstract void warn(BoryaEntity who, P p);
    abstract void breaking(BoryaEntity who, P p, Set<P> blocks);
    abstract void broken(BoryaEntity who, U player, P p);
    abstract void mined(Underground memory, W world, P p);
    abstract boolean raw(T stack);
    abstract boolean mineral(T stack);
    abstract boolean oreBlock(T stack);
    abstract T item(Drops.Taken take);
    abstract void recordPickup(Underground memory, BoryaEntity who, T stack);
    abstract boolean stone(D item);
    abstract boolean below(D item);
    abstract boolean underground(BoryaEntity who);
    abstract U owner(BoryaEntity who);
    abstract boolean peaceful(BoryaEntity who);
    abstract boolean manageable(BoryaEntity who, M mob);
    abstract boolean dim(BoryaEntity who, M mob);
    abstract boolean warned(BoryaEntity who, M mob, Object whose);
    abstract double selfRange(BoryaEntity who, M mob);
    abstract double ownerRange(U player, M mob);
    abstract String recognizeMob(M mob);
    abstract String group(M mob);
    abstract String key(M mob);
    abstract boolean known(E beast);
    abstract boolean unseen(BoryaEntity who, E beast);

    final void attack(W world, U player, P pos) {
        if (spectator(player)) return;
        P top = above(pos);
        if (gravel(world, top)) {
            for (BoryaEntity who : nearPlayer(world, player, 16.0)) {
                if (!privateGravelWarning() || controls(who, player)) warn(who, top);
            }
        }
        Ore ore = veinType(world, pos);
        if (ore == null) return;
        Set<P> blocks = vein(world, pos, ore);
        for (BoryaEntity who : nearOre(world, pos, 18.0)) {
            if (controls(who, player)) breaking(who, pos, blocks);
        }
    }

    final void blockBroken(W world, U player, P pos, S state) {
        if (spectator(player)) return;
        for (BoryaEntity who : nearPlayer(world, player, 16.0)) {
            if (!controls(who, player)) continue;
            broken(who, player, pos);
            digging(who.underGround(), world, pos, state);
        }
    }

    final void digging(Underground memory, W world, P pos, S state) {
        if (type(state) != null) mined(memory, world, pos);
    }

    final boolean ore2(T stack) {
        return mineral(stack) || raw(stack) || oreBlock(stack);
    }

    final void pickedUp(Underground memory, BoryaEntity who, Drops.Taken take) {
        if (take.from() != null) return;
        T stack = item(take);
        if (ore2(stack)) recordPickup(memory, who, stack);
    }

    final boolean judgmentStone(D item) { return stone(item) && below(item); }
    final boolean excessStone(BoryaEntity who, D item) { return judgmentStone(item) && BlockStock.all2(who) >= 128; }

    final boolean listenSelf(BoryaEntity who) { return underground(who) && owner(who) != null; }

    final boolean notAfraid(BoryaEntity who, M mob) {
        return (Fight.always || OpenSkills.fight()) && !peaceful(who) && manageable(who, mob);
    }

    final boolean inDark(BoryaEntity who, M mob) {
        return mob != null && listenSelf(who) && dim(who, mob);
    }

    final boolean inDarkWillSay(BoryaEntity who, M mob, Object whose) {
        return inDark(who, mob) && warned(who, mob, whose);
    }

    final double toYouAll(BoryaEntity who, M mob) {
        U player = owner(who);
        return Math.min(selfRange(who, mob), player == null ? Double.MAX_VALUE : ownerRange(player, mob));
    }

    final String kindAngry(M mob) {
        String kind = recognizeMob(mob);
        if (kind != null) return kind;
        String group = group(mob);
        return group != null ? group : key(mob);
    }

    final boolean firstLeftBehind(BoryaEntity who, E beast) {
        return beast != null && underground(who) && known(beast) && unseen(who, beast);
    }
}
