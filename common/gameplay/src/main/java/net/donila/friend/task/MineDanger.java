package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Moves;

/** Assess threats in a private mine. Test an escape by air and by foot separately,
 * then close a passage only if the simulated wall blocks every approach. */
abstract class MineDanger<W, P, M, V, C extends P> {
    private static final int[][] HORIZONTAL = {{0,0,-1}, {1,0,0}, {0,0,1}, {-1,0,0}};
    private static final int[][] DIRECTIONS = {{0,-1,0}, {0,1,0}, {0,0,-1}, {0,0,1}, {-1,0,0}, {1,0,0}};

    static final int FAR = 20;
    static final int CELL2 = 15000;
    static final int STEP = 40;
    static final int STEP_LAGGED = 80;
    static final int BELIEVES_WALL = 200;
    static final int FAR_LAGGED = 40;
    static final int CELL_LAGGED = 20000;
    static final int WALL_NOT_MORE = 4;
    static final int WALL_OFF_FROM = 2;
    static final int WALL_TO = 8;
    static final int EARLY_ANGRY = 3;
    static final double MOVE_OFF_FROM = 40.0;
    static final int RECOUNT = 10;
    static final long IN_BOX = 600L;
    static final int RETREAT2 = 8;
    static final int OFF_FROM_ARROW = 3;
    static final int OFF_FROM_ARROW_STEP = 8;
    static final double ORE_NOT_NEAREST = 10.0;
    static final double CAVE_NOT_NEAREST = 12.0;
    static final int DROVE_AWAY_HOME = 3;
    static final long DROVE_AWAY_TIME_N_IN = 600L;
    private final Map<UUID, long[]> TOOK_OUT = new HashMap<>();
    private final Map<UUID, Integer> BEHIND_WALL_TO = new HashMap<>();
    private final List<HostileMove> MOVE = new ArrayList<>();
    static final int MANY = 2;
    static final double MANY_NEAREST = 16.0;
    static final int ON_FOOT_STEP = 40;
    static final int ON_FOOT_DOWN = 8;
    static final int ON_FOOT_CELL = 6000;
    static final int ON_FOOT_FAR = 24;
    static final int ON_FOOT_TIME_N_IN = 20;
    private final Map<UUID, long[]> ON_FOOT = new HashMap<>();
    static final int NOT_RETREAT = 200;
    static final int NOT_STEPPED_TO_TIME_N = 3;
    private final MineRetreat<P> RETREAT = new MineRetreat<>();

    abstract W world(BoryaEntity who);
    abstract MineState<P> state(BoryaEntity who);
    abstract int storey(OwnMine mine, P pos);
    abstract P platform(OwnMine mine, int index);
    abstract void record(OwnMine mine, P pos, List<P> wall, long tick);
    abstract long time(W level);
    abstract boolean underground(W level, P point);
    abstract int surface(W level, P p);
    abstract Iterable<M> mobs(BoryaEntity who);
    abstract M attacker(BoryaEntity who);
    abstract boolean known(BoryaEntity who, M m);
    abstract boolean manageable(BoryaEntity who, M m);
    abstract boolean alive(M m);
    abstract UUID id(M m);
    abstract boolean sees(M m, BoryaEntity who);
    abstract boolean shooter(M m);
    abstract boolean spider(M m);
    abstract String name(M m);
    abstract double distance(M m, BoryaEntity who);
    abstract V location(M m);
    abstract P at(M m);
    abstract Target bounds(M m);
    abstract P here(BoryaEntity who);
    abstract String label(P p);
    abstract boolean near(P p, P other, double radius);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract long pack(P pos);
    abstract long pack(int x, int y, int z);
    abstract P unpack(long key);
    abstract int unpackX(long key);
    abstract int unpackY(long key);
    abstract int unpackZ(long key);
    abstract P offset(P p, int dx, int dy, int dz);
    abstract C cursor();
    abstract C setY(C cursor, int y);
    abstract C set(C cursor, int x, int y, int z);
    abstract boolean opens(W level, P p);
    abstract boolean occupied(W level, P p);
    abstract boolean build(BoryaEntity who, W level, P p);
    abstract int inHand(BoryaEntity who);
    abstract Passage passageTo(W level, BoryaEntity who, P p, List<HostileMove> moves, List<V> mobs);
    abstract HostileMove route(W level, P from, P to);
    abstract boolean contains(HostileMove move, P pos);
    abstract int steps(HostileMove move, P pos);
    abstract void protect(HostileMove move, W level, int stone, Set<P> wall);

    private P above(P p) { return offset(p, 0, 1, 0); }

    protected static final class Target {
        final int minX, minY, minZ, maxX, maxY, maxZ, cx, cy, cz;
        Target(double x0, double y0, double z0, double x1, double y1, double z1) {
            minX = (int)Math.floor(x0 + 0.1);
            minY = (int)Math.floor(y0 + 0.1);
            minZ = (int)Math.floor(z0 + 0.1);
            maxX = (int)Math.floor(x1 - 0.1);
            maxY = (int)Math.floor(y1 - 0.1);
            maxZ = (int)Math.floor(z1 - 0.1);
            cx = (int)Math.floor((x0 + x1) / 2.0);
            cy = (int)Math.floor(y0);
            cz = (int)Math.floor((z0 + z1) / 2.0);
        }
    }

    private Target goal(P where) {
        return new Target(x(where) + 0.2, y(where) + 0.2, z(where) + 0.2,
            x(where) + 0.8, y(where) + 0.8, z(where) + 0.8);
    }

    final boolean own(BoryaEntity who) {
        W world3 = world(who);
        if (world3 == null) {
            return false;
        } else {
            OwnMine sh = who.ownMine();
            OwnMine.Expedition p = sh.trip();
            if (p != null && (p.step2 == OwnMine.Step.DOWN || p.step2 == OwnMine.Step.UP) && sh.exists() && Foe.player(who, 32.0) == null) {
                P ya = here(who);
                return underground(world3, ya)
                    || y(ya) <= sh.entrance().getY() - 3
                        && (inOwnMove(sh, who) || surface(world3, ya) > y(ya) + 2);
            } else {
                return false;
            }
        }
    }

    final M angryBy(BoryaEntity who, P where, double r) {
        if (!own(who)) {
            return null;
        }

        for (M m : mobs(who)) {
            if (alive(m)
                && known(who, m)
                && !manageable(who, m)
                && near(at(m), where, r)
                && willReach(who, world(who), m)) {
                return m;
            }
        }

        return null;
    }

    final boolean inOwnMove(OwnMine sh, BoryaEntity who) {
        return sh.place3(ErrandWorld.block(who)) || sh.whereI(who) >= 0 || sh.storeyWhere(who) >= 0;
    }

    private boolean willFitThrough(W world3, C toward) {
        if (!opens(world3, toward)) {
            return false;
        }

        int y = y(toward);
        boolean above = opens(world3, setY(toward, y + 1));
        boolean under = above || opens(world3, setY(toward, y - 1));
        setY(toward, y);
        return under;
    }

    private Search search(W world3, BoryaEntity who, Target goals2, Set<Long> closes2, int far2, int notMore, int step2NOTMore) {
        P offFrom = here(who);
        Set<Long> goals = new HashSet<>();
        for (int x = goals2.minX; x <= goals2.maxX; x++) {
            for (int y = goals2.minY; y <= goals2.maxY; y++) {
                for (int z = goals2.minZ; z <= goals2.maxZ; z++) goals.add(pack(x, y, z));
            }
        }
        int CX = goals2.cx;
        int CY = goals2.cy;
        int tsZ = goals2.cz;
        PriorityQueue<Node> queue = new PriorityQueue<>();
        Map<Long, Long> fromWhere = new HashMap<>();
        Map<Long, Integer> step = new HashMap<>();
        int number = 0;

        for (P startN : java.util.Arrays.asList(offFrom, above(offFrom))) {
            long toward = pack(startN);
            if (!closes2.contains(toward)) {
                step.put(toward, 0);
                queue.add(new Node(Math.abs(x(startN) - CX) + Math.abs(y(startN) - CY) + Math.abs(z(startN) - tsZ), 0, toward, number++));
            }
        }

        C thereTo = cursor();
        int cell2 = 0;

        while (!queue.isEmpty()) {
            Node by = queue.poll();
            if (step.getOrDefault(by.where, Integer.MAX_VALUE) >= by.step2) {
                if (goals.contains(by.where)) {
                    List<P> path = new ArrayList<>();

                    for (Long toward = by.where; toward != null; toward = fromWhere.get(toward)) {
                        path.add(unpack(toward));
                    }

                    Collections.reverse(path);
                    return new Search(Result.YES, path);
                }

                if (cell2++ > notMore) {
                    return new Search(Result.NOT_KNOW, null);
                }

                int x = unpackX(by.where);
                int y = unpackY(by.where);
                int z = unpackZ(by.where);

                for (int[] d : DIRECTIONS) {
                    int nx = x + d[0];
                    int ny = y + d[1];
                    int nz = z + d[2];
                    if (Math.abs(nx - x(offFrom)) <= far2 && Math.abs(ny - y(offFrom)) <= far2 && Math.abs(nz - z(offFrom)) <= far2) {
                        long toward = pack(nx, ny, nz);
                        if (by.step2 + 1 <= step2NOTMore && !closes2.contains(toward) && step.getOrDefault(toward, Integer.MAX_VALUE) > by.step2 + 1) {
                            set(thereTo, nx, ny, nz);
                            if (goals.contains(toward) || willFitThrough(world3, thereTo)) {
                                step.put(toward, by.step2 + 1);
                                fromWhere.put(toward, by.where);
                                queue.add(
                                    new Node(by.step2 + 1 + Math.abs(nx - CX) + Math.abs(ny - CY) + Math.abs(nz - tsZ), by.step2 + 1, toward, number++)
                                );
                            }
                        }
                    }
                }
            }
        }

        return new Search(Result.NO, null);
    }

    final boolean behindWall(BoryaEntity who, M m) {
        if (m != null && alive(m) && own(who)) {
            Integer believes = BEHIND_WALL_TO.get(id(m));
            if (believes != null) {
                if (ErrandWorld.age(who) < believes && believes - ErrandWorld.age(who) <= 200) {
                    return true;
                }

                BEHIND_WALL_TO.remove(id(m));
            }

            long[] was = TOOK_OUT.get(id(m));
            if (was != null && ErrandWorld.age(who) >= was[0] && ErrandWorld.age(who) - was[0] < 10L) {
                return was[1] == 0L;
            }

            if (TOOK_OUT.size() > 64) {
                TOOK_OUT.clear();
            }

            Result result = search(world(who), who, bounds(m), Collections.emptySet(), 20, 15000, 40).result;
            TOOK_OUT.put(id(m), new long[]{ErrandWorld.age(who), result == Result.NO ? 0L : 1L});
            return result == Result.NO;
        } else {
            return false;
        }
    }

    private int block(BoryaEntity who) {
        int count = inHand(who);
        for (int i = 0; i < HouseholdAccess.size(who); i++) {
            if (Moves.canLayWith(HouseholdAccess.stack(who, i))) count += HouseholdAccess.stack(who, i).getCount();
        }
        return count;
    }

    private List<P> section(W world3, P cell, int axis) {
        List<P> wall = new ArrayList<>();
        Set<Long> was = new HashSet<>();
        wall.add(offset(cell, 0, 0, 0));
        was.add(pack(cell));

        for (int i = 0; i < wall.size(); i++) {
            for (int[] d : DIRECTIONS) {
                if (d[axis] == 0) {
                    P nearby = offset(wall.get(i), d[0], d[1], d[2]);
                    if (was.add(pack(nearby)) && opens(world3, nearby)) {
                        wall.add(nearby);
                        if (wall.size() > 4) {
                            return null;
                        }
                    }
                }
            }
        }

        return wall;
    }

    private List<P> wall(W world3, BoryaEntity who, Target goals2, int far2, int notMore, int step2) {
        Search path = search(world3, who, goals2, Collections.emptySet(), far2, notMore, step2);
        if (path.result == Result.NO) {
            return Collections.emptyList();
        }

        if (path.result != Result.YES) {
            return null;
        }

        int exists = block(who);
        P ya = here(who);
        List<P> best = null;

        for (int i = 2; i <= Math.min(path.path.size() - 2, 8); i++) {
            P toward = path.path.get(i);
            P item = path.path.get(i - 1);
            int axis = x(toward) != x(item) ? 0 : (y(toward) != y(item) ? 1 : 2);
            List<P> wall = section(world3, toward, axis);
            if (wall != null && wall.size() <= exists && (best == null || wall.size() < best.size())) {
                Set<Long> closes2 = new HashSet<>();
                boolean occupied = false;

                for (P with : wall) {
                    closes2.add(pack(with));
                    occupied |= with.equals(ya) || with.equals(above(ya)) || occupied(world3, with);
                }

                if (!occupied && search(world3, who, goals2, closes2, far2, notMore, step2).result == Result.NO) {
                    best = wall;
                    if (wall.size() <= 2) {
                        break;
                    }
                }
            }
        }

        if (best == null) {
            return null;
        }

        best.sort((a, b) -> Integer.compare(y(a), y(b)));

        List<P> setDown = new ArrayList<>();

        for (P with : best) {
            if (!build(who, world3, with)) {
                break;
            }

            state(who).wall(with);
            setDown.add(with);
        }

        TOOK_OUT.clear();
        return setDown.size() == best.size() ? setDown : null;
    }

    final boolean moveExists() {
        return !MOVE.isEmpty();
    }

    final Passage passage(BoryaEntity who, W world3) {
        P ya = here(who);
        List<V> angry2 = new ArrayList<>();

        for (M m : mobs(who)) {
            if (alive(m) && known(who, m) && !manageable(who, m) && near(at(m), ya, 40.0)) {
                angry2.add(location(m));
            }
        }

        return passageTo(world3, who, ya, MOVE, angry2);
    }

    final void moveAngry(BoryaEntity who, W world3, int stone2) {
        OwnMine sh = who.ownMine();
        P ya = here(who);
        List<P> place2 = new ArrayList<>();

        for (M m : mobs(who)) {
            if (alive(m) && known(who, m) && !manageable(who, m) && near(at(m), ya, 40.0)) {
                place2.add(at(m));
            }
        }

        for (P o : state(who).danger()) {
            if (near(o, ya, 40.0)) {
                place2.add(o);
            }
        }

        Set<P> wall2 = new HashSet<>();
        List<HostileMove> move22 = new ArrayList<>();
        int cell2 = 0;
        int common = 0;

        label69:
        for (P place3 : place2) {
            for (HostileMove wasThere : move22) {
                if (contains(wasThere, place3) || contains(wasThere, above(place3))) {
                    continue label69;
                }
            }

            HostileMove move2 = route(world3, place3, ya);
            if (!move2.empty()) {
                move22.add(move2);
                if (move2.common()) {
                    common++;
                } else {
                    cell2 += move2.cell2();
                    protect(move2, world3, stone2, wall2);
                }
            }
        }

        boolean changed = wall2.size() != sh.notDig().size();
        state(who).ban(wall2);
        MOVE.clear();

        for (HostileMove move2 : move22) {
            if (!move2.common()) {
                MOVE.add(move2);
            }
        }

        if (changed) {
            McFriend.LOGGER
                .info(
                    "Боря: своя шахта — ход злых: мест {}, ходов {} (в одном ходе со мной {}), клеток {}; камень у хода не ломаю: {} бл, держу {} бл; я в {}",
                    new Object[]{place2.size(), move22.size(), common, cell2, wall2.size(), stone2, label(ya)}
                );
        }
    }

    private String far(BoryaEntity who, M m) {
        return String.format(Locale.ROOT, "%.1f", Math.sqrt(distance(m, who)));
    }

    final boolean filledIn(BoryaEntity who, W world3, M m) {
        if (m != null && alive(m) && own(who)) {
            OwnMine sh = who.ownMine();
            Enemies enemy = who.enemy();
            if (enemy.aim(who) != null || enemy.arrow2(who) != null || !(distance(m, who) > 256.0) && !behindWall(who, m)) {
                List<P> wall = wall(world3, who, bounds(m), 20, 15000, 40);
                if (wall == null) {
                    return false;
                } else if (wall.isEmpty()) {
                    McFriend.LOGGER
                        .info(
                            "Боря: своя шахта — {} в {} бл до меня не достанет (прохода нет): не бегу; я в {}",
                            new Object[]{name(m), far(who, m), label(here(who))}
                        );
                    return true;
                } else {
                    P where = at(m);
                    state(who).dangerous(where);
                    record(sh, where, wall, time(world3));
                    BEHIND_WALL_TO.put(id(m), ErrandWorld.age(who) + 200);
                    McFriend.LOGGER
                        .info(
                            "Боря: своя шахта — {} в {} бл, отбиться не могу: закладываю ход, блоков {}, в {}; злой в {}, я в {}",
                            new Object[]{
                                name(m), far(who, m), wall.size(), label(wall.get(0)), label(where), label(here(who))
                            }
                        );
                    who.eyes().antic(5, 1.0F);
                    return true;
                }
            } else {
                lagged(who, world3, m);
                return true;
            }
        } else {
            return false;
        }
    }

    final P whereToRun(BoryaEntity who, W world3, M m) {
        return whereToRun(who, world3, m, false);
    }

    final P whereToRun(BoryaEntity who, W world3, M m, boolean nearby) {
        UUID id = ErrandWorld.id(who);
        if (m == null || !own(who) || RETREAT.paused(id, ErrandWorld.age(who))) return null;
        OwnMine sh = who.ownMine();
        P ya = here(who);
        boolean shoots = shooter(m) && alive(m) && sees(m, who);
        boolean arrows = nearby || shoots;
        boolean outside = !inOwnMove(sh, who);
        P window = outside ? state(who).window() : null;
        int current = outside ? -1 : sh.whereI(who);
        int storey = outside ? (window == null ? -1 : storey(sh, window)) : current < 0 ? sh.storeyWhere(who) : -1;
        P platform = storey >= 0 && sh.storey(storey).began() ? platform(sh, storey) : null;
        int nearest = outside || current < 0 && platform == null ? sh.nearest2(who) : -1;
        List<P> places = MineRetreat.candidates(state(who).step, outside, window, platform, current, nearest, arrows);
        HostileMove move = route(world3, at(m), ya);
        P goal = MineRetreat.safest(places, arrows, place -> {
            if (near(place, ya, 2.5)) return null;
            Search path = search(world3, who, goal(place), Collections.emptySet(), 20, 15000, 40);
            return path.result == Result.YES ? path.path : null;
        }, pos -> steps(move, pos));
        if (goal != null) {
            RETREAT.started(id, ya);
            McFriend.LOGGER.info("Боря: своя шахта — {} в {} бл, отступаю в свой ход, к {}", name(m), far(who, m), label(goal));
        } else if (shoots) {
            McFriend.LOGGER.info("Боря: своя шахта — {} стреляет, своего хода рядом нет, закрываюсь тут", name(m));
        }
        return goal;
    }

    final boolean homeOffFromEntrance(BoryaEntity who, W world3, M m, P whereTo) {
        OwnMine sh = who.ownMine();
        if (sh.exists() && near(whereTo, state(who).entrance, 2.5)) {
            OwnMine.Expedition p = sh.trip();
            if (p != null && p.step2 == OwnMine.Step.DOWN) {
                P where = at(m);
                state(who).dangerous(where);
                record(sh, where, Collections.emptyList(), time(world3));
            }

            McFriend.LOGGER
                .info(
                    "Боря: своя шахта — {} в {} бл, отступать по своей лестнице — до самого входа ({}): бегу домой, как на земле; я в {}",
                    new Object[]{name(m), far(who, m), label(whereTo), label(here(who))}
                );
            return true;
        } else {
            return false;
        }
    }

    final M manyAngry(BoryaEntity who, W world3) {
        if (!own(who)) {
            return null;
        }

        List<M> nearby = new ArrayList<>();

        for (M m : mobs(who)) {
            if (inTally(who, world3, m)) {
                nearby.add(m);
            }
        }

        if (nearby.size() < 2) {
            return null;
        }

        nearby.sort(Comparator.comparingDouble(mX -> distance(mX, who)));
        return nearby.get(0);
    }

    private boolean inTally(BoryaEntity who, W world3, M m) {
        return alive(m)
            && known(who, m)
            && !manageable(who, m)
            && distance(m, who) <= 256.0
            && underground(world3, at(m))
            && willReach(who, world3, m);
    }

    final int angryNearby(BoryaEntity who) {
        W world3 = world(who);
        if (world3 != null) {
            int var5 = 0;

            for (M m : mobs(who)) {
                if (inTally(who, world3, m)) {
                    var5++;
                }
            }

            return var5;
        } else {
            return 0;
        }
    }

    final boolean willReach(BoryaEntity who, W world3, M m) {
        if (AngryInMine.ALONG_AIR) {
            return !behindWall(who, m);
        }

        if (shooter(m) && sees(m, who)) {
            return true;
        }

        if (spider(m) && sees(m, who)) {
            return true;
        }

        long[] was = ON_FOOT.get(id(m));
        if (was != null && ErrandWorld.age(who) >= was[0] && ErrandWorld.age(who) - was[0] < 20L) {
            return was[1] != 0L;
        }

        if (ON_FOOT.size() > 64) {
            ON_FOOT.clear();
        }

        boolean yes = onFoot(world3, at(m), here(who));
        ON_FOOT.put(id(m), new long[]{ErrandWorld.age(who), yes ? 1L : 0L});
        return yes;
    }

    private boolean stands2(W world3, C toward) {
        int y = y(toward);
        boolean yes = opens(world3, toward) && opens(world3, setY(toward, y + 1)) && !opens(world3, setY(toward, y - 1));
        setY(toward, y);
        return yes;
    }

    private boolean onFoot(W world3, P offFrom, P goals2) {
        C toward = cursor();
        long startN = Long.MIN_VALUE;

        for (int dy = 0; dy <= 3 && startN == Long.MIN_VALUE; dy++) {
            if (stands2(world3, set(toward, x(offFrom), y(offFrom) - dy, z(offFrom)))) {
                startN = pack(toward);
            }
        }

        if (startN == Long.MIN_VALUE) {
            return false;
        }

        Long2IntOpenHashMap step = new Long2IntOpenHashMap();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        step.defaultReturnValue(-1);
        step.put(startN, 0);
        queue.enqueue(startN);

        while (!queue.isEmpty() && step.size() < 6000) {
            long there = queue.dequeueLong();
            int step2 = step.get(there);
            int x = unpackX(there);
            int y = unpackY(there);
            int z = unpackZ(there);
            if (Math.abs(x - x(goals2)) + Math.abs(z - z(goals2)) <= 1 && Math.abs(y - y(goals2)) <= 1) {
                return true;
            }

            if (step2 < 40) {
                boolean up = opens(world3, set(toward, x, y + 2, z));

                for (int[] d : HORIZONTAL) {
                    int nx = x + d[0];
                    int nz = z + d[2];
                    if (Math.abs(nx - x(offFrom)) <= 24 && Math.abs(nz - z(offFrom)) <= 24) {
                        if (up && stands2(world3, set(toward, nx, y + 1, nz))) {
                            long thereTo = pack(toward);
                            if (!step.containsKey(thereTo)) {
                                step.put(thereTo, step2 + 1);
                                queue.enqueue(thereTo);
                            }
                        } else if (opens(world3, set(toward, nx, y, nz)) && opens(world3, set(toward, nx, y + 1, nz))) {
                            for (int down = 0; down <= 8; down++) {
                                if (!opens(world3, set(toward, nx, y - down - 1, nz))) {
                                    long thereTo = pack(nx, y - down, nz);
                                    if (!step.containsKey(thereTo)) {
                                        step.put(thereTo, step2 + 1);
                                        queue.enqueue(thereTo);
                                    }
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }

        return false;
    }

    final void notRanTo(BoryaEntity who, P whereTo) {
        UUID id = ErrandWorld.id(who);
        P from = RETREAT.origin(id);
        if (from == null || whereTo == null) return;
        P here = here(who);
        if (RETREAT.failed(id, ErrandWorld.age(who), near(here, from, 1.5), near(here, whereTo, 2.5))) {
            McFriend.LOGGER.info("Боря: своя шахта — отступить к {} не вышло, коробка тут", label(whereTo));
        }
    }

    final boolean onPrepRun(BoryaEntity who, W world3, M mob) {
        if (!own(who)) {
            return false;
        }

        OwnMine sh = who.ownMine();
        Enemies enemy = who.enemy();
        M chases = attacker(who);
        M offFrom = chases != null ? chases : mob;
        if (ErrandWorld.age(who) % 5 == 0 && offFrom != null && alive(offFrom) && filledIn(who, world3, offFrom)) {
            sh.calmWith(-1L);
            return true;
        }

        boolean nearby = mob != null && alive(mob) && distance(mob, who) <= 100.0 && !behindWall(who, mob);
        if (chases == null && !nearby && (!who.wounded() || enemy.nearest2(who, 16.0) == null)) {
            long now2 = time(world3);
            if (sh.calmWith() < 0L) {
                sh.calmWith(now2);
            }

            if (now2 - sh.calmWith() < 40L) {
                return false;
            }

            sh.calmWith(-1L);
            lagged(who, world3, mob);
            return true;
        } else {
            sh.calmWith(-1L);
            return false;
        }
    }

    private void lagged(BoryaEntity who, W world3, M m) {
        OwnMine sh = who.ownMine();
        if (m == null) {
            McFriend.LOGGER.info("Боря: своя шахта — за мной никто не гонится: останавливаюсь; я в {}", label(here(who)));
        } else {
            P where = at(m);
            List<P> wall = alive(m) ? wall(world3, who, bounds(m), 40, 20000, 80) : null;
            if (wall != null && !wall.isEmpty()) {
                BEHIND_WALL_TO.put(id(m), ErrandWorld.age(who) + 200);
            }

            state(who).dangerous(where);
            record(sh, where, wall, time(world3));
            McFriend.LOGGER
                .info(
                    "Боря: своя шахта — {} отстал (до него {} бл): останавливаюсь, туда больше не пойду; {}; злой в {}, я в {}",
                    new Object[]{
                        name(m),
                        far(who, m),
                        wall == null
                            ? "ход за собой заложить не вышло"
                            : (wall.isEmpty() ? "прохода ко мне и так нет" : "ход за собой заложил, блоков " + wall.size()),
                        label(where),
                        label(here(who))
                    }
                );
        }
    }

    final boolean fromBoxUp(BoryaEntity who, W world3, boolean quiet) {
        if (!own(who)) {
            return false;
        }

        OwnMine sh = who.ownMine();
        long now2 = time(world3);
        if (sh.boxWith() < 0L || now2 - sh.boxSaw() > 40L) {
            sh.boxWith(now2);
        }

        sh.boxSaw(now2);
        if (!quiet && now2 - sh.boxWith() >= 600L) {
            OwnMine.Expedition p = sh.trip();
            sh.boxWith(-1L);
            state(who).dangerous(here(who));
            if (p.throwName.isEmpty()) {
                p.throwName = "злые";
            }

            p.step2 = OwnMine.Step.UP;
            sh.upSelf(true);
            McFriend.LOGGER
                .info(
                    "Боря: своя шахта — {} с в коробке, злые не уходят: выкапываюсь наверх и домой; руды {} из {} ({}/{}/{}), я в {}",
                    new Object[]{30L, p.all2(), p.norm, p.mines[0], p.mines[1], p.mines[2], label(here(who))}
                );
            return true;
        } else {
            return false;
        }
    }

    private enum Result {
        YES,
        NO,
        NOT_KNOW;
    }

    private final class Search {
        final Result result;
        final List<P> path;
        Search(Result result, List<P> path) { this.result = result; this.path = path; }
    }

    private static final class Node implements Comparable<Node> {
        final int rate, step2, number;
        final long where;
        Node(int rate, int step, long where, int number) {
            this.rate = rate;
            this.step2 = step;
            this.where = where;
            this.number = number;
        }
        public int compareTo(Node other) {
            return this.rate != other.rate ? Integer.compare(this.rate, other.rate) : Integer.compare(this.number, other.number);
        }
    }
}
