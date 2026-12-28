package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.function.IntToDoubleFunction;
import net.donila.friend.McFriend;
import net.donila.friend.move.Move;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;

/** Preserve an in-flight step when changing target, and avoid replaying failed moves. */
final class RouteRecovery {
    enum Aim { REJECT, KEEP_EXIT, RETARGET, REPLAN }

    static Aim aim(boolean distantExit, boolean thinking, boolean pending, boolean complete) {
        if (distantExit) return Aim.KEEP_EXIT;
        if (!pending) return thinking ? Aim.RETARGET : Aim.REJECT;
        return complete ? Aim.REPLAN : Aim.RETARGET;
    }

    static boolean canAim(WalkerEntity who) {
        return who.goal != null && who.getsOut2 <= 0 && !who.fleeing && !who.upTrip;
    }

    static boolean reaim(WalkerEntity who, boolean distantExit, long now, Runnable assign) {
        Aim aim = aim(distantExit, who.thinking != null, who.step < who.route.size() && !who.route.isEmpty(),
            who.route.reached() || who.route.exhausted());
        if (aim == Aim.REJECT) return false;
        assign.run();
        if (aim == Aim.KEEP_EXIT) return true;
        who.closest = Double.MAX_VALUE;
        who.fruitless = 0;
        who.nearestTick = now;
        if (aim == Aim.RETARGET) return true;
        who.exitUp = null;
        who.exitNo = false;
        who.next = Route.NONE;
        Route route = who.route;
        int along = Math.min(who.step + 1, route.size());
        who.route = new Route(Collections.unmodifiableList(new ArrayList<>(route.moves().subList(0, along))),
            false, route.visited(), false, route.clipped());
        McFriend.LOGGER.info(who.label() + "Ходок: перецелился на ходу — {}, доделываю ход {} из {}, новую дорогу считаю от {}",
            who.goal, who.step + 1, who.route.size(), who.route.target(who.route.size() - 1));
        who.begin(who.runsNow(), "перецелился", false, true);
        return true;
    }

    static int nearest(int step, int size, IntToDoubleFunction distanceSquared) {
        int best = -1;
        double closest = Double.MAX_VALUE;
        for (int i = step; i < size; i++) {
            double distance = distanceSquared.applyAsDouble(i);
            if (distance < closest) {
                best = i;
                closest = distance;
            }
        }
        return closest <= 64 ? best : -1;
    }

    static boolean rejoin(WalkerEntity who, IntToDoubleFunction distanceSquared) {
        if (who.thinking != null || who.route.isEmpty()) return false;
        int best = nearest(who.step, who.route.size(), distanceSquared);
        if (best < 0) return false;
        Set<Router.Leap> ban = who.banned();
        if (!ban.isEmpty()) {
            for (int i = best + 1; i < who.route.size(); i++) {
                Move move = who.route.move(i);
                if (ban.contains(new Router.Leap(move.from(), move.to()))) return false;
            }
        }
        double closest = Math.sqrt(distanceSquared.applyAsDouble(best));
        if (closest < 0.5) {
            int resume = best + 1;
            if (resume < who.route.size() && who.missed != null) {
                Move next = who.route.move(resume);
                if (next.from().equals(who.missed.from()) && next.to().equals(who.missed.to())) {
                    McFriend.LOGGER.info(who.label() + "Ходок: этот ход уже не вышел — не повторяю, считаю заново");
                    return false;
                }
            }
            who.step = resume;
            who.stuck = 0;
            McFriend.LOGGER.info(who.label() + "Ходок: сорвался, но стою на своём маршруте — иду с хода {}", resume);
            if (resume >= who.route.size()) who.arrived();
            return true;
        }
        McFriend.LOGGER.info(who.label() + "Ходок: сорвался — возвращаюсь на маршрут, до хода {} из {} ({} бл)",
            best, who.route.size(), String.format("%.1f", closest));
        who.rejoinAt = best;
        who.resumeFromHere(best);
        return true;
    }
}
