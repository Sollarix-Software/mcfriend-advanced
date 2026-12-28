package net.donila.friend.move;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;

/** Find the cheapest safe cell or the safest reachable fallback within the budget. */
abstract class EscapeSearch<W, P> {
    static final int NODES = 800;
    static final int RADIUS = 10;

    abstract P above(P p);
    abstract P frozen(P p);
    abstract Iterable<P> area(P p);
    abstract boolean burning(W world, P p);
    abstract boolean wounded(W world, P p);
    abstract boolean flowsOrBurns(W world, P p);
    abstract W carve(W world, Set<P> carved);
    abstract void steps(W world, P p, Moves.Body body, List<Move> moves);
    abstract int safety(Hazard hazard, P p);
    abstract P destination(Move move);
    abstract boolean within(P start, P end, int radius);

    static double damageCost(int safety, double walkCost) {
        return safety == 0 ? 100.0 * walkCost : safety == 1 ? 5.0 * walkCost : 0.0;
    }

    private W clearStart(W level, P start) {
        Set<P> carved = new HashSet<>();
        boolean hot = false;
        for (P cell : java.util.Arrays.asList(start, above(start))) {
            boolean burns = burning(level, cell);
            hot |= burns;
            if (burns || wounded(level, cell)) carved.add(frozen(cell));
        }
        if (hot) {
            for (P cell : area(start)) {
                if (flowsOrBurns(level, cell)) carved.add(frozen(cell));
            }
        }
        return carved.isEmpty() ? level : carve(level, carved);
    }

    final Route search(W world, P start, Moves.Body body, Hazard heat, int enough,
                       int radius, int budget, Set<Router.Leap> cannot) {
        Moves.Body light = new Moves.Body(body.walkCost(), body.stepHeight(), body.height(), false,
            body.width(), body.honest(), body.airKeep(), Moves.Digging.NO, Moves.Laying.NO, false);
        W level = clearStart(world, start);
        PriorityQueue<Node<P>> open = new PriorityQueue<>(Comparator.comparingDouble(node -> node.cost));
        HashMap<P, Double> best = new HashMap<>();
        List<Move> moves = new ArrayList<>(16);
        Node<P> first = new Node<>(start, 0.0, null, null);
        open.add(first);
        best.put(start, 0.0);
        Node<P> fallback = null;
        int safest = safety(heat, start);
        int visited = 0;
        while (!open.isEmpty() && visited < budget) {
            Node<P> node = open.poll();
            if (node.cost > best.get(node.pos)) continue;
            visited++;
            int here = safety(heat, node.pos);
            if (node != first && here >= enough) return route(node, visited);
            if (node != first && here > safest) {
                fallback = node;
                safest = here;
            }
            moves.clear();
            steps(level, node.pos, light, moves);
            for (Move move : moves) {
                if (move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP
                    || !cannot.isEmpty() && cannot.contains(new Router.Leap(move.from(), move.to()))) continue;
                P end = destination(move);
                if (!within(start, end, radius)) continue;
                double cost = node.cost + move.cost() + heat.toll(move.to(), light.walkCost());
                Double known = best.get(end);
                if (known != null && known <= cost) continue;
                best.put(end, cost);
                open.add(new Node<>(end, cost, node, move));
            }
        }
        return fallback == null ? Route.NONE : route(fallback, visited);
    }

    private static Route route(Node<?> end, int visited) {
        List<Move> moves = new ArrayList<>();
        for (Node<?> node = end; node.move != null; node = node.parent) moves.add(node.move);
        Collections.reverse(moves);
        return new Route(moves, true, visited, false, 0);
    }

    private static final class Node<P> {
        final P pos;
        final double cost;
        final Node<P> parent;
        final Move move;
        Node(P pos, double cost, Node<P> parent, Move move) {
            this.pos = pos;
            this.cost = cost;
            this.parent = parent;
            this.move = move;
        }
    }
}
