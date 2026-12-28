package net.donila.friend.item;

import net.donila.friend.platform.PositionText;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;

import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;

abstract class RouteWand<P, U, T> {
    private final Map<UUID, P> starts = new HashMap<>();
    private final Map<UUID, Plan> plans = new HashMap<>();

    private final class Plan {
        final P from;
        final P to;
        final T tool;
        final double mining;

        Plan(U player, P from, P to) {
            this.from = from;
            this.to = to;
            this.tool = tool(player);
            this.mining = mining(player);
        }
    }

    abstract UUID id(U player);
    abstract T tool(U player);
    abstract double mining(U player);
    abstract double distance(P from, P to);
    abstract String label(P position);
    abstract String toolName(U player);
    abstract void reply(U player, String text);
    abstract void clear(U player);
    abstract Moves.Body body(U player, boolean run);
    abstract Route find(U player, P from, P to, Moves.Body body);
    abstract void draw(U player, P from, P to, Route route, float millis);
    abstract void describe(U player, P start, P goal, Route route, Moves.Body body, double ms);

    final P[] pair(U player, P[] pair) {
        Plan plan = plans.get(id(player));
        if (plan == null) return null;
        pair[0] = plan.from;
        pair[1] = plan.to;
        return pair;
    }

    final void watch(Iterable<? extends U> players) {
        for (U player : players) {
            Plan plan = plans.get(id(player));
            if (plan == null) continue;
            if (tool(player) == plan.tool && Math.abs(mining(player) - plan.mining) < 1.0E-6) continue;
            plan(player, plan.from, plan.to, true);
        }
    }

    final void select(U player, P spot) {
        UUID owner = id(player);
        P start = starts.remove(owner);
        if (start == null) {
            starts.put(owner, spot);
            reply(player, "[ходок] Начало: " + label(spot) + ". Ткни с шифтом ещё раз — конец");
            clear(player);
            return;
        }
        plan(player, start, spot, false);
    }

    private void plan(U player, P from, P to, boolean changed) {
        long began = System.nanoTime();
        double far = distance(from, to);
        boolean run = WalkerEntity.runsFrom(far);
        Moves.Body body = body(player, run);
        long search = System.nanoTime();
        Route route = find(player, from, to, body);
        if (!run && !WalkerEntity.walkFits(route, far, body)) {
            run = true;
            body = body(player, true);
            route = find(player, from, to, body);
        }
        long end = System.nanoTime();
        double ms = (end - began) / 1000000.0;
        if (!changed) describe(player, from, to, route, body, ms);
        plans.put(id(player), new Plan(player, from, to));
        draw(player, from, to, route, (float)((end - search) / 1000000.0));
        String mode = run ? "бегом" : "шагом";
        if (changed) {
            String name = toolName(player);
            reply(player, String.format("[%s · %s] %d ходов, цена %.0f тиков", name, mode, route.size(), route.cost()));
            McFriend.LOGGER.info("Указка: переложила маршрут под «{}» {} — {} ходов, цена {}, {} мс",
                new Object[]{name, run ? "БЕГОМ" : "ШАГОМ", route.size(), String.format("%.1f", route.cost()), String.format("%.1f", ms)});
        } else {
            reply(player, "[ходок] " + (route.reached()
                ? String.format("Маршрут %s: %d ходов, цена %.1f", mode, route.size(), route.cost())
                : "До конца дороги нет. Дотянулся на " + route.size() + " ходов"));
        }
    }

    static Moves.Body body(List<WalkerEntity> walkers, boolean run, Moves.Digging digs) {
        return (walkers.isEmpty() ? WalkerEntity.defaultBody(run) : walkers.get(0).body(run)).jumping().honestly().digging(digs);
    }

    static List<Integer> kinds(Route route) {
        List<Integer> kinds = new ArrayList<>(route.size());
        for (Move move : route.moves()) kinds.add(move.kind().ordinal());
        return kinds;
    }

    static void report(String start, String goal, Route route, Moves.Body body, double ms, String tool,
                       java.util.function.Consumer<Move> jump) {
        McFriend.LOGGER.info("=== МАРШРУТ {} -> {} ===", start, goal);
        Moves.Digging digs = body.digging();
        McFriend.LOGGER
            .info(
                "тело: шаг блока {} тиков, переступает {}, рост {}, прыжок={}, копает {}",
                new Object[]{
                    String.format("%.2f", body.walkCost()),
                    String.format("%.2f", body.stepHeight()),
                    String.format("%.2f", body.height()),
                    body.canJump(),
                    !digs.allowed() ? "НЕТ" : tool
                }
            );
        if (route.isEmpty()) {
            McFriend.LOGGER.info("ходов нет вообще. {} | просмотрено {} | за {} мс", new Object[]{route.why(), route.visited(), String.format("%.1f", ms)});
        } else {
            int shown = Math.min(route.size(), 80);

            for (int i = 0; i < shown; i++) {
                Move move = route.moves().get(i);
                McFriend.LOGGER
                    .info(
                        "{}. {} -> {}  {}  {} тиков",
                        new Object[]{i + 1, PositionText.format(move.from()), PositionText.format(move.to()), name(move.kind()), String.format("%.2f", move.cost())}
                    );
                if (move.kind() == Move.Kind.JUMP) {
                    jump.accept(move);
                }
            }

            if (route.size() > shown) {
                McFriend.LOGGER.info("... и ещё {} ходов", route.size() - shown);
            }

            McFriend.LOGGER
                .info(
                    "итого: {} ходов, цена {} тиков, посчитал за {} мс",
                    new Object[]{route.size(), String.format("%.1f", route.cost()), String.format("%.1f", ms)}
                );
            McFriend.LOGGER
                .info("ПОЧЕМУ ЗАКОНЧИЛ: {} | просмотрено клеток {} | за радиусом {}", new Object[]{route.why(), route.visited(), route.clipped()});
        }
    }

    private static String name(Move.Kind kind) {
        switch (kind) {
            case WALK: return "шаг     ";
            case DIAGONAL: return "наискось";
            case ASCEND: return "подъём  ";
            case DESCEND: return "спуск   ";
            case JUMP: return "ПРЫЖОК  ";
            case DROP: return "СХОД    ";
            case DIG: return "ПРОКОПАТЬ";
            case DOOR: return "ДВЕРЬ";
            case LADDER: return "ЛЕСТНИЦА";
            case SWIM: return "ЛИФТ    ";
            case BRIDGE: return "МОСТ    ";
            case PILLAR: return "СТОЛБ   ";
            case STEP_OUT: return "ИЗ ВОДЫ ";
            case DRY_SHAFT: return "СУХАЯ ШАХТА";
            default: throw new IllegalStateException(kind.name());
        }
    }

}
