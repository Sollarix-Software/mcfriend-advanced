package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;

/** A portable crafting table changes hands only after the world accepts the change. */
abstract class Workbench<W,P,S,T,U,B> {
    abstract P here(BoryaEntity who);
    abstract P at(double x, int y, double z);
    abstract P above(P p);
    abstract boolean nearby(W world, P p);
    abstract boolean packed(BoryaEntity who);
    abstract S state(W world, P p);
    abstract boolean replaceable(S s);
    abstract boolean empty(W world, P p, S s);
    abstract boolean dry(S s);
    abstract boolean sturdy(W world, P p);
    abstract B bounds(P p);
    abstract boolean intersects(BoryaEntity who, B cell);
    abstract boolean touches(U player, B cell);
    abstract Iterable<? extends U> players(W world);
    abstract T reserve(BoryaEntity who);
    abstract boolean missing(T stack);
    abstract S table();
    abstract boolean tableAt(W world, P p);
    abstract boolean set(W world, P p, S s);
    abstract void placed(W world, BoryaEntity who, P p, S s);
    abstract void swing(BoryaEntity who);
    abstract boolean remove(W world, BoryaEntity who, P p);
    abstract T tableItem();
    abstract T stow(BoryaEntity who, T stack);
    abstract void drop(BoryaEntity who, T remainder);
    abstract U player(BoryaEntity who, double range);
    abstract boolean spectator(U player);
    abstract boolean alive(U player);

    final boolean craftingTableExists(BoryaEntity who, W world) {
        HomeMemory.Home home = who.home().home();
        P origin = home == null ? here(who) : at(home.x(), home.lower(), home.z());
        return nearby(world, origin) || packed(who);
    }

    final boolean stands(W world, P feet) {
        S state = state(world, feet);
        if (!empty(world, feet, state)) return false;
        P head = above(feet);
        return empty(world, head, state(world, head)) && dry(state) && sturdy(world, feet);
    }

    final boolean maySetDown(W world, BoryaEntity who, P p) {
        S state = state(world, p);
        if (!replaceable(state) || !dry(state) || !sturdy(world, p)) return false;
        B cell = bounds(p);
        if (intersects(who, cell)) return false;
        for (U player : players(world)) {
            if (touches(player, cell)) return false;
        }
        return true;
    }

    final boolean setDownCraftingTable(BoryaEntity who, W world, P p) {
        if (!maySetDown(world, who, p)) return false;
        T reserved = reserve(who);
        if (missing(reserved)) return false;
        S table = table();
        if (!set(world, p, table)) {
            store(who, reserved);
            return false;
        }
        placed(world, who, p, table);
        swing(who);
        return true;
    }

    final boolean tookAwayCraftingTable(BoryaEntity who, W world, P p) {
        if (p == null || !tableAt(world, p)) return false;
        swing(who);
        if (!remove(world, who, p)) return false;
        store(who, tableItem());
        return true;
    }

    final void store(BoryaEntity who, T stack) {
        T remainder = stow(who, stack);
        if (!missing(remainder)) drop(who, remainder);
    }

    final U youNearby(BoryaEntity who) {
        U you = player(who, ToolOrders.YOU_NEARBY);
        return you != null && !spectator(you) && alive(you) ? you : null;
    }
}
