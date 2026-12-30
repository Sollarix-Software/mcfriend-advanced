package net.donila.friend.okno;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.donila.friend.entity.Companions;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.okno.BoryaWindowServer.Viewer;

/** One figure and entity scan per companion per tick. The terrain cache belongs to the viewer. */
final class WindowSync {
    private WindowSync() {}

    /** The old container only permits companions in the current dimension. */
    static <W> BoryaEntity select(Viewer viewer, W world, Iterable<W> worlds, boolean remote,
                                  Predicate<W> overworld, Function<W, Iterable<?>> loaded,
                                  ToDoubleFunction<BoryaEntity> distance) {
        if (remote) {
            BoryaEntity owned = Companions.ownedBy(viewer.player);
            if (owned != null) return viewer.mayWatch(owned) ? owned : null;
        }
        BoryaEntity nearest = null;
        double best = Double.POSITIVE_INFINITY;
        for (Object entity : loaded.apply(world)) {
            BoryaEntity companion = (BoryaEntity)entity;
            if (!companion.isAlive() || !viewer.mayWatch(companion)) continue;
            double d = distance.applyAsDouble(companion);
            if (d < best) {
                best = d;
                nearest = companion;
            }
        }
        if (nearest != null || !remote || overworld.test(world)) return nearest;
        for (W other : worlds) {
            if (!overworld.test(other)) continue;
            for (Object entity : loaded.apply(other)) {
                BoryaEntity companion = (BoryaEntity)entity;
                if (companion.isAlive() && viewer.mayWatch(companion)) return companion;
            }
        }
        return null;
    }

    static void open(Viewer viewer) {
        BoryaEntity who = BoryaWindowServer.select(viewer);
        if (who == null || !viewer.mayWatch(who)) {
            viewer.notFound();
            return;
        }
        if (BoryaBag.may(viewer.player) && BoryaBag.canEdit(viewer.player, who)) {
            BoryaBag.opens2(viewer.player, who);
            return;
        }
        viewer.open(who);
        viewer.send(BoryaWindowState.from(who));
        viewer.history(who);
        viewer.send(BoryaWindowFigure.from(who));
        BoryaWindow window = viewer.window();
        if (window != null) {
            WorldAroundBorya.Sent sent = viewer.sent(window);
            terrain(viewer, who, sent);
            viewer.send(BoryaWindowBeings.from(who, sent));
        }
    }

    private static void terrain(Viewer viewer, BoryaEntity who, WorldAroundBorya.Sent sent) {
        BoryaWindowWorld delta = WorldAroundBorya.what(sent, who);
        if (delta != null) viewer.send(delta);
    }

    static <P> void tick(int time, Iterable<P> players, Function<P, Viewer> query, int interval, Runnable inventories) {
        boolean frames = time % interval == 0;
        boolean terrain = time % 5 == 0;
        boolean stats = time % 10 == 0;
        if (!frames && !terrain && !stats) return;
        if (stats) inventories.run();
        Map<BoryaEntity, BoryaWindowFigure> figures = new IdentityHashMap<>();
        Map<BoryaEntity, BoryaWindowBeings.Scene> beings = new IdentityHashMap<>();
        Map<BoryaEntity, BoryaWindowState> states = new IdentityHashMap<>();
        for (P player : players) {
            Viewer viewer = query.apply(player);
            BoryaWindow window = viewer.window();
            if (window == null || !viewer.valid(window)) continue;
            BoryaEntity who = window.whose();
            if (who == null || !viewer.mayWatch(who)) continue;
            WorldAroundBorya.Sent sent = viewer.sent(window);
            if (terrain) terrain(viewer, who, sent);
            if (frames) {
                viewer.send(figures.computeIfAbsent(who, BoryaWindowFigure::from));
                viewer.send(beings.computeIfAbsent(who, BoryaWindowBeings::nearby).visibleTo(sent));
            }
            if (stats) viewer.send(states.computeIfAbsent(who, BoryaWindowState::from));
        }
    }
}
