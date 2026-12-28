package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.List;

/** Determine what blocks a route, when it is safe to leave, and which supports are usable. */
abstract class WalkerFooting<P, S, B, H, T> {
    final WalkerEntity who;

    WalkerFooting(WalkerEntity who) {
        this.who = who;
    }

    abstract P feet();
    abstract int y(P p);
    abstract P offset(P p, int dx, int dy, int dz);
    abstract P column(P p, int y);
    abstract P freeze(P p);
    abstract boolean stands(P p, double height);
    abstract boolean wet(P p);
    abstract boolean thorns(P p);
    abstract boolean supported();
    abstract double squared(P p);
    abstract S state(P p);
    abstract double top(P p);
    abstract H context();
    abstract B bounds();
    abstract B trim(B b, double by);
    abstract Iterable<P> between(P min, P max);
    abstract Iterable<P> cells(B b);
    abstract Iterable<B> parts(P p, H context);
    abstract Iterable<B> shape(P p);
    abstract boolean intersects(B piece, P p, B box);
    abstract double bottom(B box);
    abstract boolean overlaps(B b, double edge, double end);
    abstract boolean stickyBlock(P p);
    abstract boolean server();
    abstract boolean fallingNearby(double width, double height);
    abstract boolean scheduledFluid(P cell, S state);
    abstract boolean scheduledBlock(P cell, S state);
    abstract int slots();
    abstract T stack(int i);
    abstract T held();
    abstract double miningSpeed(T stack, S state);
    abstract double hardness(P cell, S state);
    abstract void exchange(int slot, T hand, T want);
    abstract double duration(P cell, S state);
    abstract void dig(P cell, S state);
    abstract double bodyHeight();
    abstract void lowerMotion(double y);

    final P standsOnPrepCannot() {
        if (!who.grounded() || who.inWater() || who.isInLava()) return null;
        P feet = feet();
        double growth = who.body().height();
        if (stands(feet, growth) || stands(offset(feet, 0, 1, 0), growth)) return null;
        P lower = offset(feet, 0, -1, 0);
        if (top(lower) < 1.0 && stands(lower, growth)) return null;
        if (supported()) return null;
        P under = Double.isNaN(top(feet)) ? lower : feet;
        return Double.isNaN(top(under)) ? null : under;
    }

    final List<P> inBlock() {
        B box = trim(bounds(), 0.01);
        H context = context();
        List<P> hinder = new ArrayList<>(2);
        for (P cell : cells(box)) {
            for (B piece : parts(cell, context)) {
                if (intersects(piece, cell, box)) {
                    hinder.add(freeze(cell));
                    break;
                }
            }
        }
        return hinder;
    }

    final List<P> sticky() {
        List<P> all = new ArrayList<>(2);
        for (P cell : cells(bounds())) if (stickyBlock(cell)) all.add(freeze(cell));
        return all;
    }

    static boolean preferExit(boolean safe, boolean clean, double far, double nearest) {
        return safe && !clean || safe == clean && far < nearest;
    }

    final P whereToExit() {
        P feet = feet();
        double growth = who.body().height();
        P best = null;
        double nearest = Double.MAX_VALUE;
        boolean clean = false;
        for (int dy = 1; dy >= -1; dy--) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0 && dy != 1) continue;
                    P cell = offset(feet, dx, dy, dz);
                    if (!stands(cell, growth) || wet(cell)) continue;
                    boolean safe = !thorns(cell);
                    double far = squared(cell);
                    if (best == null || preferExit(safe, clean, far, nearest)) {
                        nearest = far;
                        best = cell;
                        clean = safe;
                    }
                }
            }
        }
        return best;
    }

    final boolean notSettled() {
        if (!server()) return false;
        if (fallingNearby(2.0, 6.0)) return true;
        P feet = feet();
        for (P cell : between(offset(feet, -2, -1, -2), offset(feet, 2, 3, 2))) {
            S state = state(cell);
            if (scheduledFluid(cell, state) || scheduledBlock(cell, state)) return true;
        }
        return false;
    }

    final boolean fastBreaks(List<P> cells) {
        if (cells.isEmpty()) return false;
        for (P cell : cells) {
            S state = state(cell);
            if (hardness(cell, state) <= 0.0F) continue;
            boolean found = miningSpeed(held(), state) > 1.0F;
            for (int slot = 0; !found && slot < slots(); slot++) {
                found = miningSpeed(stack(slot), state) > 1.0F;
            }
            if (!found) return false;
        }
        return true;
    }

    final void takeBrick(T want) {
        if (held() == want) return;
        for (int i = 0; i < slots(); i++) {
            if (stack(i) != want) continue;
            exchange(i, held(), want);
            return;
        }
    }

    final boolean breakFree(P cell) {
        S state = state(cell);
        if (duration(cell, state) >= 1000000.0) return false;
        dig(cell, state);
        return true;
    }

    final boolean ledgeAhead(P to) {
        if (!wet(to)) return false;
        P under = offset(to, 0, -1, 0);
        return who.getY() < y(under) + top(under);
    }

    final boolean duck(P target) {
        int floor = y(target);
        double ceiling = Math.min(ceiling(feet(), floor), ceiling(target, floor));
        if (who.getY() + bodyHeight() <= ceiling - 0.05) return false;
        lowerMotion(Math.min(who.verticalSpeed(), -0.08));
        return true;
    }

    private double ceiling(P column, int floor) {
        double radius = who.stepWidth() / 2.0;
        for (int up = 1; up <= 3; up++) {
            P cell = column(column, floor + up);
            double lower = Double.MAX_VALUE;
            for (B piece : shape(cell)) {
                if (overlaps(piece, 0.5 - radius, 0.5 + radius)) lower = Math.min(lower, bottom(piece));
            }
            if (lower < Double.MAX_VALUE) return y(cell) + lower;
        }
        return Double.MAX_VALUE;
    }
}
