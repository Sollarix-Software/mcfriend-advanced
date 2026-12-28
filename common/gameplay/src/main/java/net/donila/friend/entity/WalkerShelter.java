package net.donila.friend.entity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.move.Move;
import net.donila.friend.move.Walking;
import net.donila.friend.platform.PositionText;

/** Underwater breathing, constructing a dry shaft and keeping its door out of the route. */
abstract class WalkerShelter<P, D, S, B> extends DryShaft<P> {
    private final WalkerEntity who;
    private final ArrayDeque<P> ownDoors = new ArrayDeque<>();

    WalkerShelter(WalkerEntity who) {
        this.who = who;
    }

    final boolean breather(Move move) {
        P feet = end(move);
        P head = above(feet);
        return Walking.needsAir(move) || supported(feet) || !fluid(head) && emptyShape(head);
    }

    final boolean bubbleThere(P at, int air) {
        if (who.getEyeY() > y(at) + 1.9) {
            towardMiddle();
            sink();
        } else if (door(at)) {
            McFriend.LOGGER.info(who.label() + "Ходок: воздуха {} из {} — дверь-пузырь в {}", air, capacity(), at);
            who.dive = false;
            rememberBubble(at);
            hold();
        } else {
            towardMiddle();
        }
        return true;
    }

    private static double correction(double offset) {
        return Math.max(-0.1, Math.min(0.1, offset * 0.5));
    }

    private void stopHere() {
        who.getNavigation().stop();
        who.approachPlacement(who.getX(), who.getZ(), 1.0);
    }

    final void towardMiddle() {
        stopHere();
        who.steerAir(correction(who.walkCell().getX() + 0.5 - who.getX()), correction(who.walkCell().getZ() + 0.5 - who.getZ()));
    }

    @Override final void hold() {
        stopHere();
        velocity(0.0, Math.min(who.verticalSpeed(), 0.0), 0.0);
    }

    @Override final boolean supported(P at) {
        P top = above(at);
        return sturdy(below(at)) && (replaceable(at) || fluid(at)) && (replaceable(top) || fluid(top));
    }

    @Override final boolean door(P at) {
        List<B> exit = exitFromCell(at);
        List<B> body = java.util.Collections.singletonList(bounds(0.01));
        for (int strict = 1; strict >= 0; strict--) {
            for (D side : sides()) {
                S lower = lowerDoor(side);
                if (grazes(lower, at, body) || strict == 1 && grazes(lower, at, exit)) continue;
                placeDoor(at, lower);
                ownDoors.addLast(copy(at));
                while (ownDoors.size() > 16) ownDoors.removeFirst();
                who.swingTool();
                sound(at, lower, 1.0F);
                return true;
            }
        }
        return false;
    }

    private void placeDoor(P at, S lower) {
        set(at, lower);
        set(above(at), upperHalf(lower));
    }

    private List<B> exitFromCell(P at) {
        int dx = 0;
        int dz = 0;
        for (int i = who.step; i < Math.min(who.route.size(), who.step + 4) && dx == 0 && dz == 0; i++) {
            Move next = who.route.move(i);
            dx = Integer.signum(next.to().getX() - x(at));
            dz = Integer.signum(next.to().getZ() - z(at));
        }
        if (dx == 0 && dz == 0 && who.goal != null) {
            dx = Integer.signum(who.goal.getX() - x(at));
            dz = Integer.signum(who.goal.getZ() - z(at));
        }
        return stripeExit(at, dx, dz);
    }

    private List<B> stripeExit(P at, int dx, int dz) {
        ArrayList<B> zones = new ArrayList<B>();
        double x = x(at);
        double y = y(at);
        double z = z(at);
        double half = (double)width() / 2.0;
        if (dx != 0) {
            zones.add(box(dx < 0 ? x : x + 1.0 - half, y, z + 0.5 - half, dx < 0 ? x + half : x + 1.0, y + 2.0, z + 0.5 + half));
        }
        if (dz != 0) {
            zones.add(box(x + 0.5 - half, y, dz < 0 ? z : z + 1.0 - half, x + 0.5 + half, y + 2.0, dz < 0 ? z + half : z + 1.0));
        }
        return zones;
    }

    private boolean grazes(S state, P at, List<B> boxes) {
        for (B shutter : shapes(state, at)) {
            B top = lift(shutter);
            for (B toward : boxes) {
                if (intersects(shutter, toward) || intersects(top, toward)) return true;
            }
        }
        return false;
    }

    final void shutterWithRoad(Move move) {
        P at = cell();
        S there = state(at);
        if (!oak(there)) return;
        P bottom = upper(there) ? below(at) : at;
        S lower = state(bottom);
        if (!oak(lower) || !ownDoors.contains(bottom)) return;
        int dx = Integer.signum(move.to().getX() - x(at));
        int dz = Integer.signum(move.to().getZ() - z(at));
        if (dx == 0 && dz == 0) return;
        List<B> exit = stripeExit(bottom, dx, dz);
        if (!grazes(lower, bottom, exit)) return;
        List<B> body = java.util.Collections.singletonList(bounds(0.01));
        for (D side : sides()) {
            S other = facing(lower, side);
            if (grazes(other, bottom, exit) || grazes(other, bottom, body)) continue;
            placeDoor(bottom, other);
            McFriend.LOGGER.info(who.label() + "Ходок: створка двери в {} на дороге ({} {}) — повернул дверь",
                bottom, move.kind(), PositionText.format(move.to()));
            return;
        }
    }

    @Override final boolean air(P at) { return isAir(at) && isAir(above(at)); }
    @Override final boolean flooded(P at) { return fluid(at) || fluid(above(at)); }
    @Override final void reroute() { who.carryOn("сухая шахта: двери не на что встать"); }
    @Override final void approach(P at) { who.approachPlacement(x(at) + 0.5, z(at) + 0.5, 0.5); }

    @Override final boolean addWall(P at) {
        List<P> walls = shaftWalls(at);
        if (walls.isEmpty()) return false;
        P wall = walls.get(0);
        S ground = dirt();
        set(wall, ground);
        who.swingTool();
        sound(wall, ground, 0.8F);
        lookAt(wall);
        return true;
    }

    @Override final void removeDoor(P at) {
        remove(at);
        P top = above(at);
        if (doorBlock(state(top))) remove(top);
    }

    abstract int capacity();
    abstract void rememberBubble(P p);
    abstract void sink();
    abstract void velocity(double x, double y, double z);
    abstract P cell();
    abstract P end(Move m);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract P above(P p);
    abstract P below(P p);
    abstract P copy(P p);
    abstract boolean fluid(P p);
    abstract boolean isAir(P p);
    abstract boolean emptyShape(P p);
    abstract boolean replaceable(P p);
    abstract boolean sturdy(P p);
    abstract double width();
    abstract B bounds(double d);
    abstract B box(double x, double y, double z, double u, double v, double w);
    abstract Iterable<B> shapes(S s, P p);
    abstract B lift(B b);
    abstract boolean intersects(B a, B b);
    abstract Iterable<D> sides();
    abstract S state(P p);
    abstract boolean oak(S s);
    abstract boolean doorBlock(S s);
    abstract boolean upper(S s);
    abstract S facing(S s, D d);
    abstract S lowerDoor(D d);
    abstract S upperHalf(S s);
    abstract void set(P p, S s);
    abstract void remove(P p);
    abstract S dirt();
    abstract List<P> shaftWalls(P p);
    abstract void sound(P p, S s, float pitch);
    abstract void lookAt(P p);
}
