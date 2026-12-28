package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.donila.friend.McFriend;
import net.donila.friend.debug.TickMeter;
import net.donila.friend.entity.WalkerEntity.Mode;
import net.donila.friend.move.Danger;
import net.donila.friend.move.Move;
import net.donila.friend.move.Route;
import net.donila.friend.move.Surface;
import net.donila.friend.move.Thinker;

/** Orders and route planning. The asynchronous exit search runs its callback on
 * the server thread and may only affect the goal for which it was requested. */
abstract class WalkerPath<P, U> {
    private final WalkerEntity who;
    private P previousFallback;
    private P startedAt;

    WalkerPath(WalkerEntity who) {
        this.who = who;
    }

    private void resetDistance() {
        who.closest = Double.MAX_VALUE;
        who.fruitless = 0;
    }

    final boolean sendTo(P destination, U player) {
        if (!who.clientWorld()) {
            if (!who.exactly) destination = footing(destination);
            if (player == null) destination = coolerTarget(destination);
        }
        assign(destination);
        who.exitUp = null;
        who.exitNo = false;
        who.upTrip = who.upOrder;
        who.upTowardGoal = who.towardGoalsOrder;
        resetDistance();
        who.nearestTick = who.motionTime();
        who.usuallyEmpty = false;
        who.sinceSearch = WalkingState.SEARCH_COOLDOWN;
        who.orderedBy = player == null ? null : playerId(player);
        return who.replan();
    }

    final boolean choiceUp() {
        P feet = cell();
        who.upOrder = true;
        try {
            boolean edge = !underground(feet) && inWellAt(feet);
            P top = surface(feet, edge);
            return edge ? sendToExact(top) : order(top, null);
        } finally {
            who.upOrder = false;
        }
    }

    final boolean choiceUp(P edge) {
        who.upOrder = true;
        who.towardGoalsOrder = true;
        try {
            return order(edge, null);
        } finally {
            who.upOrder = false;
            who.towardGoalsOrder = false;
        }
    }

    final boolean sendToExact(P destination) {
        who.exactly = true;
        try {
            return order(destination, null);
        } finally {
            who.exactly = false;
        }
    }

    final boolean reaim(P destination, boolean exactly) {
        if (who.clientWorld() || !RouteRecovery.canAim(who)) return false;
        P target = coolerTarget(exactly ? destination : footing(destination));
        P feet = cell();
        boolean distantExit = who.exitUp != null && distant(feet, target) && underground(feet);
        return RouteRecovery.reaim(who, distantExit, who.motionTime(), () -> assign(target));
    }

    final P standingCell() {
        if (!who.startNOffFromFeet) return standing();
        who.startNOffFromFeet = false;
        return cell();
    }

    final P origin(boolean moving) {
        return moving ? target(who.route, who.route.size() - 1) : standingCell();
    }

    final void begin(boolean run, String why, boolean trial, boolean keep) {
        begin(run, why, trial, keep, origin(keep && who.route != null && !who.route.isEmpty()));
    }

    final void begin(boolean run, String why, boolean trial, boolean keep, P from) {
        P goal = destination();
        P target = standInTarget(goal);
        if (target != goal && !target.equals(previousFallback)) {
            previousFallback = target;
            McFriend.LOGGER.info(who.label() + "Ходок: в клетке цели {} не встать — иду к ближайшей рядом, {}", text(goal), text(target));
        }
        if (!keep && target != goal && from.equals(target)) {
            McFriend.LOGGER.info(who.label() + "Ходок: в клетке цели {} не встать, стою у края в {} — дошёл", text(goal), text(target));
            who.stop();
            return;
        }
        if (prepareExit(from)) begin(run, why, trial, keep, from, who.exitUp != null ? exit() : target);
    }

    private boolean prepareExit(P from) {
        if (!server() || who.goal == null) return true;
        if (who.exitUp != null && !underground(from)) {
            McFriend.LOGGER.info(who.label() + "Ходок: уже наверху ({}) — к цели {}", text(from), text(destination()));
            who.exitUp = null;
            resetDistance();
        }
        if (who.exitUp != null || who.exitNo || who.upTowardGoal) return true;
        P goal = destination();
        if ((!distant(from, goal) && !who.upTrip) || !underground(from)) return true;
        if (withoutPick(from)) {
            if (WalkerEntity.AFTER_TRANSFER_GO && who.goal == null) assign(goal);
            who.upThen = true;
            return false;
        }
        if (who.exitSearch) return false;
        Surface.Exit close = near(from);
        if (close != null) {
            rememberExit(close, from);
            return true;
        }
        who.exitSearch = true;
        P expected = destination();
        McFriend.LOGGER.info(who.label() + "Ходок: под землёй, цель далеко — ищу выход наверх по карте мира");
        far(from, found -> {
            who.exitSearch = false;
            if (who.goal == null || !who.goal.equals(expected)) return;
            if (found == null) {
                McFriend.LOGGER.info(who.label() + "Ходок: выхода наверх нет и по карте — иду к цели как есть");
                who.exitNo = true;
            } else {
                rememberExit(found, cell());
            }
            who.replan();
        });
        return false;
    }

    private void rememberExit(Surface.Exit found, P from) {
        who.exitUp = found.feet();
        resetDistance();
        McFriend.LOGGER.info(who.label() + "Ходок: под землёй ({}), цель {} далеко — сперва наружу: {}, {}",
            text(from), text(destination()), found.how(), text(exit()));
    }

    final void begin(boolean run, String why, boolean trial, boolean keep, P from, P where) {
        if (who.running != run) {
            who.running = run;
            who.applyDefaultSpeed();
        }
        if (who.thinking != null) who.thinking.drop();
        boolean first = !trial && !keep && who.mode == Mode.FULL && where != null && shortStart(from, where);
        boolean aiming = (who.mode == Mode.DIRECTION || first) && !trial;
        double cap = aiming ? (keep ? 2000.0 : 300.0) : 0.0;
        if (first) {
            McFriend.LOGGER.info(who.label() + "Ходок: цель далеко ({} бл), не у дома — первый кусок коротко, остальное на бегу",
                String.format("%.0f", Math.sqrt(square(from, where))));
        }
        long snapped = System.nanoTime();
        Set<P> gone = new HashSet<>();
        Set<P> put = new HashSet<>();
        Set<P> dry = new HashSet<>();
        if (keep) unfinished(gone, put, dry);
        who.thinking = search(from, where, cap, aiming, stickyCells(), gone, put, dry);
        who.answerNotEarly = who.walkAge() + who.delaySearching;
        TickMeter.searched((System.nanoTime() - snapped) / 1000000.0);
        who.thinkingRun = run;
        who.thinkingWhy = first ? why + ", первый кусок коротко" : why;
        who.thinkingTrial = trial;
        who.thinkingKeep = keep;
        startedAt = from;
        who.thinkingGoal = who.goal;
        if (keep) return;
        who.route = Route.NONE;
        who.next = Route.NONE;
        who.waitStockWith = -1;
        who.step = 0;
        who.stuck = 0;
        who.sinceSearch = 0;
        who.shiftNRoadReset();
        who.traced = 0;
    }

    private Set<P> stickyCells() {
        if (who.route.isEmpty() || who.step >= who.route.size()) return java.util.Collections.emptySet();
        Set<P> cells = new HashSet<>();
        for (int i = who.step; i < who.route.size(); i++) cells.add(target(who.route, i));
        return cells;
    }

    private void unfinished(Set<P> gone, Set<P> put, Set<P> dry) {
        if (who.route == null || who.route.isEmpty()) return;
        List<P> breaks = new ArrayList<>();
        boolean lays = who.body().laying().state() != null;
        for (int i = Math.max(0, who.step); i < who.route.size(); i++) {
            Move move = who.route.move(i);
            if (move.kind() == Move.Kind.DRY_SHAFT) {
                gone.addAll(breaksOf(move));
                put.addAll(shaftWalls(move));
                P at = origin(move);
                dry.add(copy(at));
                dry.add(copy(above(at)));
                continue;
            }
            breaks.clear();
            broken(move, breaks);
            gone.addAll(breaks);
            P block = placed(move);
            if (block != null && lays) put.add(copy(block));
        }
    }

    final int withCellUnderFeet(Route road) {
        P feet = cell();
        if (feet.equals(startedAt)) return 0;
        int fromHere = 0;
        for (int i = 0; i < Math.min(road.size(), 8); i++) {
            Move move = road.move(i);
            if (move.kind() != Move.Kind.WALK && move.kind() != Move.Kind.DIAGONAL || !move.breaks().isEmpty()) break;
            P cell = target(road, i);
            if (y(cell) == y(feet) && Math.abs(x(cell) - x(feet)) + Math.abs(z(cell) - z(feet)) <= 1) fromHere = i;
        }
        if (fromHere > 0) McFriend.LOGGER.info(who.label() + "Ходок: сдвинуло, пока думал — иду с хода {} из {}, а не с начала", fromHere, road.size());
        return fromHere;
    }

    final double away() {
        P to = who.exitUp != null ? exit() : destination();
        return to == null ? 0.0 : Math.sqrt(square(cell(), to));
    }

    final void detour(int entrance, int exit, long now) {
        int cut = who.step;
        if (WalkerEntity.WAY_ANGRY >= 6) {
            cut = Math.max(who.step, Math.min(entrance - 1, who.step + 3));
            Danger danger = who.angryNearby();
            while (cut > who.step && danger.far(who.route.target(cut)) < 14.0) cut--;
        }
        P from = target(who.route, cut);
        P to = exit < 0 ? null : target(who.route, exit);
        who.detourTail = exit < 0 ? List.of() : List.copyOf(who.route.moves().subList(exit + 1, who.route.size()));
        who.detourSteppedToWould = exit >= 0 && who.route.reached();
        who.detourToOwn = exit >= 0;
        who.detourGo = true;
        who.detourIn = now;
        who.shiftNOnPrepMove = true;
        who.detour2++;
        McFriend.LOGGER.info(who.label() + "Ходок: злой у дороги (ход {} из {}) — объезд на ходу от {} {}",
            entrance + 1, who.route.size(), text(from), to == null ? "до цели: за злым своей дороги нет" : "до своей дороги в " + text(to));
        who.next = Route.NONE;
        who.route = new Route(List.copyOf(who.route.moves().subList(0, cut + 1)), false, who.route.visited(), false, who.route.clipped());
        resetDistance();
        who.nearestTick = now;
        if (to == null) begin(who.running, "объезд до цели", false, true);
        else begin(who.running, "объезд", false, true, from, to);
    }

    abstract P cell();
    abstract P destination();
    abstract void assign(P p);
    abstract P exit();
    abstract P footing(P p);
    abstract P coolerTarget(P p);
    abstract UUID playerId(U p);
    abstract boolean order(P p, U u);
    abstract boolean underground(P p);
    abstract boolean inWellAt(P p);
    abstract P surface(P p, boolean edge);
    abstract boolean distant(P a, P b);
    abstract P standing();
    abstract P target(Route road, int index);
    abstract P standInTarget(P p);
    abstract String text(P p);
    abstract boolean server();
    abstract boolean withoutPick(P p);
    abstract Surface.Exit near(P p);
    abstract void far(P p, java.util.function.Consumer<Surface.Exit> accept);
    abstract boolean shortStart(P a, P b);
    abstract double square(P a, P b);
    abstract Thinker search(P from, P where, double cap, boolean aiming, Set<P> sticky, Set<P> gone, Set<P> put, Set<P> dry);
    abstract List<P> breaksOf(Move move);
    abstract List<P> shaftWalls(Move move);
    abstract P origin(Move move);
    abstract P above(P p);
    abstract void broken(Move move, List<P> out);
    abstract P placed(Move move);
    abstract P copy(P p);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
}
