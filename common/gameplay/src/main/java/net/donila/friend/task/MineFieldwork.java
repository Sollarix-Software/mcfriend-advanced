package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.MineProgress;

/** Entrance and return-path search, responses to threats and individual mining actions. */
abstract class MineFieldwork<W, P, D, V, M, S, I, T, U> extends MineTunnels<W, P, D, V, M, S> {
    private final Set<Long> badPlace = new HashSet<>();
    private final List<P> notWillReach = new ArrayList<>();
    private long placeTrip = -1L;
    private Set<Long> back;
    private ArrayDeque<P> backQueue;
    private long backTrip = -1L;
    private boolean backReady;
    private int backTick;
    private double made;
    private int swing;
    private int stone;
    private int offFromAngryNotEarly;
    private final Map<UUID, Long> listen2 = new HashMap<>();
    private long turnedIn = -4611686018427387904L;
    private int listenTo = -1073741824;
    private V lookWhereTo;
    private int lookTo2;
    private static final String[] NOT_ENTRANCE = new String[]{
        "годится",
        "не земля",
        "песок или гравий",
        "под листвой",
        "не встать",
        "твои блоки рядом",
        "вода или лава рядом",
        "уже смотрел",
        "рядом с местом, куда не дошёл",
        "мир не загружен",
        "оттуда пешком назад не дойти"
    };
    private static final int[] BACK_STEP = new int[]{0, -1, 1, 2, 3};

    static boolean listenSelf(BoryaEntity who) {
        return who.tasks().current() instanceof HimselfIntoMine || AngryInMine.own(who);
    }

    public static boolean existsFood(BoryaEntity who) {
        return HimselfIntoMine.SURVEY.existsFood(who);
    }

    abstract boolean natural(S state);
    abstract boolean leaves(S state);
    abstract boolean openSky(W world, P p);
    abstract boolean built(W world, P p, int radius);
    abstract Iterable<P> between(P min, P max);
    abstract boolean dry(W world, P p);
    abstract boolean climbing(BoryaEntity who);
    abstract boolean nearEntrance(P p, OwnMine sh, double radius);
    abstract boolean oreMatches(W world, P p, Pickaxe.Vein vein);
    abstract boolean exposed(W world, P p);
    abstract boolean fallsThrough(S state);
    abstract P startOf(Pickaxe tool);

    @Override final boolean stable(BoryaEntity who) {
        return grounded(who) || ErrandWorld.wet(who) || climbing(who);
    }

    @Override final boolean openOre(W world, P p, Pickaxe.Vein vein) {
        return oreMatches(world, p, vein) && exposed(world, p);
    }

    @Override final boolean nearby(Pickaxe tool) {
        P start = startOf(tool);
        return veinNear(blocks(tool.oreVein), p -> distance(p, start));
    }

    @Override final boolean unstable(W world, S above, P top) {
        return loose(above) && fallsThrough(state(world, top));
    }

    @Override final boolean atEntrance(BoryaEntity who, W world, OwnMine mine) {
        return outside(who, world) && nearEntrance(feet(who), mine, 6.0);
    }

    @Override final boolean sameColumn(P a, P b) {
        return x(a) == x(b) && z(a) == z(b);
    }

    @Override final boolean canStand(W world, P feet) {
        P under = below(feet);
        P head = above(feet, 1);
        return !clear(world, under) && dry(world, under) && clear(world, feet) && dry(world, feet)
            && clear(world, head) && dry(world, head);
    }

    static int entranceGround(boolean natural, boolean supporting, boolean leaves, boolean strict, boolean falling) {
        if (!natural || !supporting || leaves) return 1;
        if (strict && falling) return 2;
        return 0;
    }

    abstract P pos(int x, int y, int z);
    abstract int x(P p);
    abstract int z(P p);
    abstract long key(P p);
    abstract boolean loaded(W world, P p);
    abstract boolean canCheck(W world, P p);
    abstract boolean wet(W world, P p);
    abstract boolean clear(W world, P p);
    abstract Iterable<D> horizontal();
    abstract P neighbor(P from, D side, int dy);
    final int entrance(W world, BoryaEntity who, P feet, boolean strict) {
        P floor = below(feet);
        S ground = state(world, floor);
        int reason = entranceGround(natural(ground), solid(world, floor, ground), leaves(ground), strict, loose(ground));
        if (reason != 0) return reason;
        if (strict && !openSky(world, feet)) return 3;
        if (!whole(who, world, feet)) return 4;
        if (built(world, feet, 3)) return 5;
        P min = pos(x(feet) - 4, height(feet) - 3, z(feet) - 4);
        P max = pos(x(feet) + 4, height(feet) + 1, z(feet) + 4);
        for (P nearby : between(min, max)) if (!dry(world, nearby)) return 6;
        return 0;
    }
    abstract void foundOn(OwnMine mine, P p);
    abstract boolean aliveIn(W world, M mob);
    abstract double mobDistanceSquared(BoryaEntity who, M mob);
    abstract boolean behindWall(BoryaEntity who, M mob);

    private boolean threatening(BoryaEntity who, W world, M mob) {
        return aliveIn(world, mob) && mobDistanceSquared(who, mob) <= 576.0 && !behindWall(who, mob);
    }
    abstract M many(BoryaEntity who, W world);
    abstract boolean seal(BoryaEntity who, W world, M mob);
    abstract P escape(BoryaEntity who, W world, M mob);
    abstract P threatPosition(M mob);
    abstract void markThreat(OwnMine mine, P pos);
    private void danger(OwnMine mine, M mob, long now) {
        P pos = threatPosition(mob);
        markThreat(mine, pos);
        rememberThreat(mine, pos, now);
    }
    abstract void rememberThreat(OwnMine mine, P pos, long now);
    abstract double range(BoryaEntity who, M mob);
    abstract M sound(BoryaEntity who);
    abstract void noticed(BoryaEntity who, M mob);
    private M heard(BoryaEntity who) {
        M mob = sound(who);
        if (mob != null) noticed(who, mob);
        return mob;
    }
    abstract UUID id(M mob);
    abstract V eyes(M mob);
    private boolean mayTurn(BoryaEntity who) {
        return grounded(who) && !ErrandWorld.wet(who) && !climbing(who);
    }
    abstract void release(BoryaEntity who, V look);
    abstract void flinch(BoryaEntity who, V look, int ticks);
    abstract void lookAround(BoryaEntity who, V look, int ticks);
    private void turn(BoryaEntity who, V look, boolean nearest) {
        if (nearest) flinch(who, look, 30);
        else lookAround(who, look, 30);
    }
    abstract V glance(BoryaEntity who, V look);
    abstract boolean protectPick(BoryaEntity who, S state);
    abstract void equip(BoryaEntity who, S state);
    private void select(BoryaEntity who, S state, boolean ore) {
        Pickaxe tool = who.pickaxe();
        if (ore) tool.otherPickaxe = protectPick(who, state);
        try {
            equip(who, state);
        } finally {
            if (ore) tool.otherPickaxe = false;
        }
    }
    abstract T held(BoryaEntity who);
    abstract boolean suitable(T tool, S state);
    abstract boolean wears(T tool);
    abstract void wear(BoryaEntity who, T tool);
    abstract Map<I, Integer> inventory(BoryaEntity who);
    abstract boolean harvest(W world, BoryaEntity who, P pos, S state, boolean drops);
    abstract double random(BoryaEntity who);
    abstract void bonus(W world, BoryaEntity who, P pos, S state);
    abstract void collect(BoryaEntity who, P pos);
    abstract void gained(BoryaEntity who, I item, int count);
    abstract Underground.Ore kind(S state);
    abstract float hardness(W world, P pos, S state);
    abstract boolean building(S state);
    abstract double strike(BoryaEntity who, W world, P pos, S state, boolean swing);
    abstract void cracks(BoryaEntity who, W world, P pos, int stage);

    @Override boolean offFromAngry(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p) {
        M offFrom;
        if (HimselfIntoMine.WITHOUT_MANY_ANGRY) {
            return false;
        }
        if (this.offFromAngryBack) {
            offFrom = this.offFromAngryOffFrom;
            if (this.outing == null || onRoute(sh, feet(who)) || offFrom == null || !threatening(who, world3, offFrom) || ErrandWorld.age(who) - this.offFromAngryWith > 1200) {
                this.offFromAngryBack = false;
            } else {
                int wallsWas = sh.wall2().size();
                if (ErrandWorld.age(who) % 5 == 0 && seal(who, world3, offFrom)) {
                    McFriend.LOGGER.info("Боря: своя шахта — уходил от злых из пещеры{}; я в {}", (sh.wall2().size() > wallsWas ? " и проход за собой заложил" : ": до меня они уже не дойдут"), feet(who));
                    this.offFromAngryBack = false;
                    this.stands2(who);
                    return true;
                }
                this.outing.back = true;
                this.task2(who);
                return false;
            }
        }
        if (this.offFromAngryWhereTo != null) {
            offFrom = this.offFromAngryOffFrom;
            if (offFrom == null || !threatening(who, world3, offFrom)) {
                this.offFromAngryOffFrom = offFrom = many(who, world3);
            }
            if (offFrom == null) {
                McFriend.LOGGER.info("Боря: своя шахта — отходил от злых, а они ушли или до меня не дойдут: дальше своим ходом; я в {}", feet(who));
                this.offFromAngryWhereTo = null;
                return false;
            }
            this.task2(who);
            boolean steppedTo2 = close(feet(who), offFromAngryWhereTo) && !this.go2(who);
            int wallsWas = sh.wall2().size();
            if ((steppedTo2 || ErrandWorld.age(who) % 5 == 0) && seal(who, world3, offFrom)) {
                McFriend.LOGGER.info("Боря: своя шахта — отошёл от злых{}; я в {}", (sh.wall2().size() > wallsWas ? " и ход заложил" : ": до меня они уже не дойдут"), feet(who));
                this.stands2(who);
                this.offFromAngryWhereTo = null;
                return true;
            }
            if (steppedTo2 && ErrandWorld.age(who) - this.offFromAngryWith <= 200) {
                int k = sh.whereI(who);
                if (k < 0) {
                    k = sh.nearest2(who);
                }
                if (k > 0) {
                    this.offFromAngryWhereTo = step(sh, k - 1);
                    steppedTo2 = false;
                }
            }
            if (steppedTo2 || ErrandWorld.age(who) - this.offFromAngryWith > 200) {
                this.notFilledIn(who, world3, sh, offFrom, steppedTo2 ? "поднялся до входа, а заложить ход не вышло" : "отхожу дольше десяти секунд, а заложить ход не вышло");
                return false;
            }
            this.what = "отходит от злых";
            this.go(who, this.offFromAngryWhereTo, true);
            return true;
        }
        if (ErrandWorld.age(who) % 10 != 0 || ErrandWorld.age(who) < this.offFromAngryNotEarly) {
            return false;
        }
        offFrom = many(who, world3);
        if (offFrom == null) {
            return false;
        }
        int howMany = AngryInMine.angryNearby(who);
        McFriend.LOGGER.info("Боря: своя шахта — злых рядом {}, ближний {} в {} бл, на меня ещё никто не идёт: в пещеру не выхожу; я в {}, на ступени {} из {}", new Object[]{howMany, describe(offFrom), String.format(Locale.ROOT, "%.1f", range(who, offFrom)), feet(who), sh.whereI(who), sh.step().size()});
        this.endedMines(who, world3, p, "рядом злые");
        this.task2(who);
        if (seal(who, world3, offFrom)) {
            this.stands2(who);
            return true;
        }
        P whereTo = escape(who, world3, offFrom);
        if (whereTo == null && this.outing != null && !onRoute(sh, feet(who))) {
            this.outing.back = true;
            this.offFromAngryBack = true;
            this.offFromAngryOffFrom = offFrom;
            this.offFromAngryWith = ErrandWorld.age(who);
            McFriend.LOGGER.info("Боря: своя шахта — злых рядом {}, я в пещере, свой ход далеко: дальше не иду, по своим точкам назад к окну {}; я в {}", new Object[]{howMany, this.outing.window, feet(who)});
            return false;
        }
        if (whereTo == null) {
            this.notFilledIn(who, world3, sh, offFrom, "тут не заложить, и своего хода рядом нет");
            return false;
        }
        this.offFromAngryWhereTo = whereTo;
        this.offFromAngryOffFrom = offFrom;
        this.offFromAngryWith = ErrandWorld.age(who);
        this.stands2(who);
        this.what = "отходит от злых";
        this.go(who, whereTo, true);
        return true;
    }

    private void notFilledIn(BoryaEntity who, W world3, OwnMine sh, M offFrom, String whySo) {
        danger(sh, offFrom, MinePort.now(who));
        this.offFromAngryWhereTo = null;
        this.offFromAngryNotEarly = ErrandWorld.age(who) + 200;
        McFriend.LOGGER.info("Боря: своя шахта — злых рядом несколько, {}: место запомнил, туда не пойду; злой в {}, я в {}", new Object[]{whySo, describe(offFrom), feet(who)});
    }

    @Override boolean listen(BoryaEntity who, W world3) {
        if (this.lookWhereTo != null && ErrandWorld.age(who) >= this.lookTo2) {
            release(who, this.lookWhereTo);
            this.lookWhereTo = null;
        }
        if (ErrandWorld.age(who) < this.listenTo) {
            this.what = "обернулся на звук";
            return true;
        }
        if (Underground.listenSelf(who)) {
            return false;
        }
        M m = heard(who);
        if (m == null) {
            return false;
        }
        long now2 = MinePort.now(who);
        this.listen2.values().removeIf(whenName -> now2 - whenName > 600L);
        boolean know = this.listen2.containsKey(id(m));
        V where = eyes(m);
        double far = range(who, m);
        boolean nearest = far < 8.0;
        String who2 = describe(m);
        if (!know && now2 - this.turnedIn >= 400L && mayTurn(who)) {
            this.listen2.put(id(m), now2);
            this.turnedIn = now2;
            this.listenTo = ErrandWorld.age(who) + 30;
            who.standsOnPrepSound2(30);
            who.eyes().antic(nearest ? 5 : 15, 1.0f);
            turn(who, where, nearest);
            this.what = "обернулся на звук";
            McFriend.LOGGER.info("Боря: своя шахта — услышал злого — {} в {} бл: встал, оборачиваюсь{}", new Object[]{who2, String.format(Locale.ROOT, "%.1f", far), nearest ? " рывком" : ""});
            return true;
        }
        if (know) {
            this.listen2.put(id(m), now2);
        }
        if (nearest) {
            who.eyes().antic(5, 1.0f);
        }
        this.lookWhereTo = glance(who, where);
        this.lookTo2 = ErrandWorld.age(who) + 20;
        McFriend.LOGGER.info("Боря: своя шахта — услышал злого — {} в {} бл: гляжу на ходу", who2, String.format(Locale.ROOT, "%.1f", far));
        return false;
    }

    @Override void place3(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p) {
        if (sh.exists()) {
            p.step2 = OwnMine.Step.DOWN;
            return;
        }
        if (this.placeTrip != p.began) {
            this.placeTrip = p.began;
            this.badPlace.clear();
            this.notWillReach.clear();
        }
        if (!this.backCounted(who, world3, p)) {
            this.what = "ищет место для шахты";
            this.stands2(who);
            return;
        }
        if (this.candidate == null) {
            this.candidate = this.foundPlace(who, world3);
            if (this.candidate == null) {
                McFriend.LOGGER.info("Боря: своя шахта — места для входа нет (смотрел {} мест, не дошёл до {})", this.badPlace.size(), this.notWillReach.size());
                this.back = null;
                this.home2(who, world3, sh, p, "нет места");
                return;
            }
            this.notSteppedTo = 0;
            HomeMemory.Home home = who.home().home();
            McFriend.LOGGER.info("Боря: своя шахта — место входа {}, от края дома {}", this.candidate, (home == null ? "дома нет" : String.format(Locale.ROOT, "%.0f бл", BlockStock.offFromEdgeHome(home, (double)x(candidate) + 0.5, (double)z(candidate) + 0.5))));
        }
        this.what = "ищет место для шахты";
        if (distance(who, this.candidate) > 6.25) {
            this.go(who, this.candidate, false);
            if (this.notSteppedTo >= 6) {
                McFriend.LOGGER.info("Боря: своя шахта — до места {} не дойти (я в {}): рядом с ним больше не ищу; таких мест {}", new Object[]{this.candidate, feet(who), this.notWillReach.size() + 1});
                this.badPlace.add(key(candidate));
                this.notWillReach.add(this.candidate);
                this.candidate = null;
                this.go2 = null;
                this.notSteppedTo = 0;
                if (this.notWillReach.size() >= 4) {
                    McFriend.LOGGER.info("Боря: своя шахта — места для входа нет: не дошёл до {} мест", this.notWillReach.size());
                    this.home2(who, world3, sh, p, "нет места");
                }
            }
            return;
        }
        this.stands2(who);
        if (this.searching == null) {
            this.searching = route(world3, who, sh, this.candidate, -1, OwnMine.BOTTOM);
        }
        if (!this.searching.step2(1000)) {
            return;
        }
        List<P> path = routePath(searching);
        int node = this.searching.node();
        boolean toBottom = this.searching.toGoals();
        this.searching = null;
        if (path == null || path.isEmpty() || height(path.get(path.size() - 1)) > OwnMine.FLOOR_N[0]) {
            McFriend.LOGGER.info("Боря: своя шахта — от {} лестницу не проложить (узлов {}): ищу другое место", this.candidate, node);
            this.badPlace.add(key(candidate));
            this.candidate = null;
            if (this.badPlace.size() >= 8) {
                this.home2(who, world3, sh, p, "нет места");
            }
            return;
        }
        foundOn(sh, this.candidate);
        this.back = null;
        this.plan.clear();
        this.plan.addAll(path);
        p.step2 = OwnMine.Step.DOWN;
        McFriend.LOGGER.info("Боря: своя шахта — вход в {}, лестница {}: ступеней {}, поворотов {}, узлов поиска {}", new Object[]{this.candidate, toBottom ? "до дна" : "до высоты " + height(path.get(path.size() - 1)) + " (до дна не пройти)", path.size(), turns(this.candidate, path), node});
        this.candidate = null;
    }

    private P foundPlace(BoryaEntity who, W world3) {
        Set<Long> back = this.back;
        P place3 = this.foundPlace(who, world3, back);
        if (back == null) {
            return place3;
        }
        P withoutRules = this.foundPlace(who, world3, null);
        if (place3 == null) {
            McFriend.LOGGER.info("Боря: своя шахта — мест входа, откуда дойду назад пешком, нет (клеток обхода {}): беру, как раньше, {}", back.size(), (withoutRules == null ? "и так места нет" : withoutRules));
            return withoutRules;
        }
        if (!place3.equals(withoutRules)) {
            McFriend.LOGGER.info("Боря: своя шахта — место входа {} вместо ближнего {}: от ближнего пешком назад не дойти", place3, (withoutRules == null ? "—" : withoutRules));
        }
        return place3;
    }

    private P foundPlace(BoryaEntity who, W world3, Set<Long> back) {
        int[] tally = new int[NOT_ENTRANCE.length];
        P place3 = this.foundPlace(who, world3, true, tally, back);
        if (place3 != null) {
            return place3;
        }
        int[] easier = new int[NOT_ENTRANCE.length];
        place3 = this.foundPlace(who, world3, false, easier, back);
        McFriend.LOGGER.info("Боря: своя шахта — хорошего места для входа нет ({}); {}", whySoNo(tally), (place3 == null ? "и попроще нет (" + whySoNo(easier) + ")" : "беру попроще, на сыпучем или под листвой: " + place3));
        return place3;
    }

    private boolean backCounted(BoryaEntity who, W world3, OwnMine.Expedition p) {
        if (this.backTrip == p.began && this.backReady) {
            return true;
        }
        HomeMemory.Home home = who.home().home();
        P ya = feet(who);
        int cx = home != null ? (int)Math.floor(home.x()) : x(ya);
        int cz = home != null ? (int)Math.floor(home.z()) : z(ya);
        int span = (home != null ? 96 : 24) + 8;
        if (this.backTrip != p.began || this.backQueue == null) {
            this.backTrip = p.began;
            this.backReady = false;
            this.backTick = 0;
            this.back = new HashSet<Long>();
            this.backQueue = new ArrayDeque<>();
            if (whole(who, world3, ya) && this.back.add(key(ya))) {
                this.backQueue.add(ya);
            }
            for (int dx = -4; home != null && dx <= 4; ++dx) {
                for (int dz = -4; dz <= 4; ++dz) {
                    for (int dy = -1; dy <= 1; ++dy) {
                        P toward = pos(cx + dx, home.lower() + dy, cz + dz);
                        if (!(Math.hypot((double)x(toward) + 0.5 - home.x(), (double)z(toward) + 0.5 - home.z()) <= 3.5) || !loaded(world3, toward) || wet(world3, toward) || !whole(who, world3, toward) || !this.back.add(key(toward))) continue;
                        this.backQueue.add(toward);
                    }
                }
            }
        }
        ArrayDeque<P> queue = this.backQueue;
        Set<Long> were = this.back;
        int take = 0;
        ++this.backTick;
        while (!queue.isEmpty() && were.size() < 40000 && take++ < 500) {
            P hereTo = queue.poll();
            for (D sides : horizontal()) {
                for (int dy : BACK_STEP) {
                    P fromThere = neighbor(hereTo, sides, dy);
                    if (Math.abs(x(fromThere) - cx) > span || Math.abs(z(fromThere) - cz) > span || were.contains(key(fromThere)) || !loaded(world3, fromThere) || wet(world3, fromThere) || !whole(who, world3, fromThere)) continue;
                    boolean empty = true;
                    for (int y = 2; y <= dy + 1 && empty; ++y) {
                        P above = above(hereTo, y);
                        empty = clear(world3, above);
                    }
                    if (!empty) continue;
                    were.add(key(fromThere));
                    queue.add(fromThere);
                }
            }
        }
        if (!queue.isEmpty() && were.size() < 40000) {
            return false;
        }
        McFriend.LOGGER.info("Боря: своя шахта — откуда дойду назад пешком: клеток {}{}, сосчитано за {} тиков", new Object[]{were.size(), queue.isEmpty() ? "" : " (больше не считаю)", this.backTick});
        this.backReady = true;
        this.backQueue = null;
        return true;
    }

    private static String whySoNo(int[] tally) {
        StringBuilder with = new StringBuilder();
        for (int i = 1; i < tally.length; ++i) {
            if (tally[i] <= 0) continue;
            with.append(with.length() == 0 ? "" : ", ").append(NOT_ENTRANCE[i]).append(' ').append(tally[i]);
        }
        return with.length() == 0 ? "клеток в кольце нет" : "клеток: " + String.valueOf(with);
    }

    private P foundPlace(BoryaEntity who, W world3, boolean strictly, int[] tally, Set<Long> back) {
        HomeMemory.Home home = who.home().home();
        P ya = feet(who);
        int cx = home != null ? (int)Math.floor(home.x()) : x(ya);
        int cz = home != null ? (int)Math.floor(home.z()) : z(ya);
        int span = home != null ? 96 : 24;
        P best = null;
        double better = Double.MAX_VALUE;
        for (int dx = -span; dx <= span; dx += 2) {
            for (int dz = -span; dz <= span; dz += 2) {
                double edge;
                double far;
                int x = cx + dx;
                int z = cz + dz;
                if (home == null ? (far = Math.hypot(dx, dz)) < 6.0 || far > 24.0 : (edge = BlockStock.offFromEdgeHome(home, (double)x + 0.5, (double)z + 0.5)) < 36.0 || edge > 64.0) continue;
                if (!canCheck(world3, pos(x, height(ya), z))) {
                    tally[9] = tally[9] + 1;
                    continue;
                }
                P p = surface(world3, ya, x - x(ya), z - z(ya));
                double far2 = distance(p, ya);
                if (far2 >= better) continue;
                if (this.badPlace.contains(key(p))) {
                    tally[7] = tally[7] + 1;
                    continue;
                }
                boolean thatOneSameShore = false;
                for (P n2 : this.notWillReach) {
                    if (!(Math.hypot(x(n2) - x, z(n2) - z) < 12.0)) continue;
                    thatOneSameShore = true;
                    break;
                }
                if (thatOneSameShore) {
                    tally[8] = tally[8] + 1;
                    continue;
                }
                int whySo = entrance(world3, who, p, strictly);
                if (whySo != 0) {
                    int n = whySo;
                    tally[n] = tally[n] + 1;
                    continue;
                }
                if (back != null && !back.contains(key(p))) {
                    tally[10] = tally[10] + 1;
                    continue;
                }
                best = freeze(p);
                better = far2;
            }
        }
        return best;
    }

    @Override void beat(BoryaEntity who, W world3, OwnMine.Expedition p, P b, S s) {
        T pickaxe;
        if (!b.equals(this.beat2)) {
            this.newHit(who, world3, b);
            select(who, s, true);
        }
        if (!suitable(pickaxe = held(who), s)) {
            this.beat2 = null;
            return;
        }
        if (this.made == 0.0 && Excess.packed(who) && Excess.tossed(who).isEmpty()) {
            p.throwName = "мешок полон";
            return;
        }
        if (!this.hit(who, world3, b, s)) {
            return;
        }
        Map<I, Integer> was = inventory(who);
        if (!harvest(world3, who, b, s, true)) return;
        int luck = MineProgress.luck();
        if (luck > 0 && random(who) < Mines.LUCK[luck]) {
            bonus(world3, who, b, s);
        }
        collect(who, b);
        if (wears(pickaxe)) {
            wear(who, pickaxe);
        }
        for (Map.Entry<I, Integer> entry : inventory(who).entrySet()) {
            int howMany = entry.getValue() - was.getOrDefault(entry.getKey(), 0);
            if (howMany <= 0) continue;
            gained(who, entry.getKey(), howMany);
        }
        Underground.Ore which = kind(s);
        int n = OwnMine.belt(height(b));
        boolean inTally = p.diggingOut(n, which);
        if (inTally) this.empty = 0;
        MineProgress.addExperience(Mines.weight(which));
        McFriend.LOGGER.info("Боря: своя шахта — выкопал {} в {} (пояс {}: {} из {}{}); всего {} из {}", new Object[]{which.mark, b, n + 1, p.mines[n], p.share2[n], inTally ? "" : ", сверх счёта", p.all2(), p.norm});
    }

    @Override void dig(BoryaEntity who, W world3, P where, S s) {
        if (!where.equals(this.beat2)) {
            this.newHit(who, world3, where);
            select(who, s, false);
        }
        float hardness = hardness(world3, where, s);
        if (!this.hit(who, world3, where, s)) {
            return;
        }
        boolean take2 = building(s) && Burrow.block(who) < 128 && !Excess.packed(who);
        if (!harvest(world3, who, where, s, take2)) return;
        if (this.onPrepFloorN >= 0) this.empty++;
        if (take2) {
            collect(who, where);
        }
        T than = held(who);
        if (hardness > 0.0f && wears(than) && ++this.stone % 4 == 0) {
            wear(who, than);
        }
    }

    private void newHit(BoryaEntity who, W world3, P where) {
        if (this.beat2 != null) {
            cracks(who, world3, this.beat2, -1);
        }
        this.beat2 = freeze(where);
        this.made = 0.0;
        this.swing = 0;
    }

    private boolean hit(BoryaEntity who, W world3, P where, S s) {
        double tick2 = Math.max(1.0, strike(who, world3, where, s, swing++ % 6 == 0));
        this.made += 1.0 / tick2;
        cracks(who, world3, where, Math.min(9, (int)(this.made * 10.0)));
        if (this.made < 1.0) {
            return false;
        }
        cracks(who, world3, where, -1);
        this.beat2 = null;
        this.made = 0.0;
        this.task2(who);
        return true;
    }

    private long droveAwayIn = -4611686018427387904L;
    private int taskIn;
    private int placeIn;

    abstract V position(BoryaEntity who);
    abstract double moved(BoryaEntity who, V from);
    abstract void setStart(Pickaxe tool, P pos);
    abstract void rejectVein(Pickaxe tool, W world, String reason);
    private void avoidVein(BoryaEntity who, W world, Pickaxe tool, P pos) {
        P previous = startOf(tool);
        if (previous == null) rememberStart(tool, pos);
        try {
            rejectVein(tool, world, "опасное место");
        } finally {
            setStart(tool, previous);
        }
    }
    abstract List<P> wall(OwnMine.DroveOff danger);
    abstract int corridor(OwnMine.Storey level, P pos);
    abstract int manhattan(P a, P b);
    abstract boolean nearDanger(P pos, OwnMine.DroveOff danger);

    @Override void afterDanger(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p, OwnMine.DroveOff with) {
        String what;
        boolean homeBehindWall;
        int storey;
        if (MinePort.now(who) - this.droveAwayIn >= 600L) {
            ++p.droveAway2;
        }
        this.droveAwayIn = MinePort.now(who);
        P ya = feet(who);
        boolean wasThereInCave = this.interruptedInCave || this.outing != null;
        this.outing = null;
        P where = this.interruptedWhere != null ? this.interruptedWhere : ya;
        Pickaxe toward = who.pickaxe();
        if (toward.oreVein != null) {
            avoidVein(who, world3, toward, ya);
        }
        int wallOnPrep = -1;
        P wallCell = wall(with).isEmpty() ? null : wall(with).get(0);
        block0: for (int i = 0; i < sh.step().size() && wallOnPrep < 0; ++i) {
            P st = step(sh, i);
            for (P cl : wall(with)) {
                if (!sameColumn(st, cl) || height(cl) < height(st) || height(cl) > height(st) + 2) continue;
                wallOnPrep = i;
                wallCell = cl;
                continue block0;
            }
        }
        int tier = sh.whereI(who);
        storey = tier < 0 ? sh.storeyWhere(who) : -1;
        if (tier < 0) {
            tier = storey >= 0 && sh.storey(storey).began() ? sh.step().indexOf(sh.storey(storey).platform()) : sh.nearest2(who);
        }
        homeBehindWall = wallOnPrep >= 0 && (wallOnPrep < tier || wallOnPrep == tier && height(wallCell) >= height(ya));
        if (!homeBehindWall && wallOnPrep < 0 && wallCell != null && storey >= 0 && sh.storey(storey).began()) {
            OwnMine.Storey eh = sh.storey(storey);
            P p0 = platform(sh, storey);
            homeBehindWall = corridor(eh, wallCell) >= 0 && corridor(eh, wallCell) == corridor(eh, ya) && manhattan(wallCell, p0) < manhattan(ya, p0);
        }
        if (homeBehindWall) {
            int corridor;
            int throwName3;
            this.stone2 = 2;
            AngryInMine.moveAngry(who, MinePort.server(who), this.stone2);
            throwName3 = wallOnPrep >= 1 ? sh.trim(wallOnPrep - 1) : 0;
            if (storey >= 0 && wallOnPrep < 0 && (corridor = corridor(sh.storey(storey), ya)) >= 0) {
                sh.storey(storey).closes2(corridor);
            }
            McFriend.LOGGER.info("Боря: своя шахта — тут опасно (злой был в {}), он между мной и выходом: домой, наверх выберусь сам{}; согнали {} раз за поход; я в {}", new Object[]{with.angry(), throwName3 > 0 ? ", лестницу от стены вниз бросаю (ступеней " + throwName3 + ")" : "", p.droveAway2, ya});
            this.outing = null;
            if (p.step2 == OwnMine.Step.DOWN) {
                this.home2(who, world3, sh, p, "злые");
            }
            this.outing = null;
            this.getsOut2 = true;
            sh.upSelf(true);
            this.sentOffIn = ErrandWorld.age(who) - 20;
            return;
        }
        int lower = -1;
        for (int i = tier + 1; wallOnPrep < 0 && !wasThereInCave && this.interruptedStorey < 0 && i < sh.step().size() && lower < 0; ++i) {
            if (!nearDanger(step(sh, i), with)) continue;
            lower = i;
        }
        if (wallOnPrep >= 0 || lower >= 0) {
            int to = wallOnPrep >= 0 ? Math.max(0, wallOnPrep - 1) : Math.max(0, tier);
            int throwName3 = sh.trim(to);
            this.plan.clear();
            this.searching = null;
            this.springy = false;
            what = "лестницу ниже ступени " + to + " бросаю (ступеней " + throwName3 + "), новую поведу в сторону";
        } else if (wasThereInCave) {
            what = "в ту пещеру больше не загляну";
        } else if (this.interruptedStorey >= 0 && sh.storey(this.interruptedStorey).began()) {
            OwnMine.Storey eh = sh.storey(this.interruptedStorey);
            int corridor = corridor(eh, where);
            if (corridor < 0) {
                OwnMine.WorkingFace z2 = eh.next();
                corridor = z2 == null ? -1 : z2.corridor();
            }
            if (corridor >= 0) {
                eh.closes2(corridor);
            }
            what = corridor < 0 ? "этаж " + (this.interruptedStorey + 1) + " и так кончен" : "коридор этажа " + (this.interruptedStorey + 1) + (corridor == 0 ? " вправо" : " влево") + " от лестницы бросаю, " + (eh.next() == null ? "этаж кончен" : "копаю в другую сторону");
        } else {
            what = "туда больше не пойду";
        }
        McFriend.LOGGER.info("Боря: своя шахта — тут опасно (злой был в {}): {}; согнали {} раз за поход; я в {}", new Object[]{with.angry(), what, p.droveAway2, ya});
        if (p.droveAway2 >= 3 && p.step2 == OwnMine.Step.DOWN) {
            this.home2(who, world3, sh, p, "злые");
        }
    }

    @Override void home2(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p, String whySo) {
        p.returnFrom(sh.exists(), whySo);
        this.stands2(who);
        this.endedMines(who, world3, p, "хватит".equals(whySo) ? null : whySo);
        who.pickaxe().selfOffFrom = null;
        this.searching = null;
        this.plan.clear();
        this.notSteppedTo = 0;
        this.go2 = null;
        this.onPrepFloorN = -1;
        this.alongLadder = false;
        this.breakdowns = 0;
        this.steppedToTo = -1;
        this.notRepairs = null;
        this.repairs2 = null;
        if (this.outing != null) {
            this.outing.back = true;
        }
        if (this.beat2 != null) {
            clearCracks(world3, who, this.beat2);
            this.beat2 = null;
        }
        McFriend.LOGGER.info("Боря: своя шахта — домой ({}): руды {} из {} ({}/{}/{}), прошло {} с, я в {}", new Object[]{whySo, p.all2(), p.norm, p.mines[0], p.mines[1], p.mines[2], (MinePort.now(who) - p.began) / 20L, feet(who)});
    }

    @Override void task2(BoryaEntity who) {
        this.taskIn = ErrandWorld.age(who);
        this.placeIn = ErrandWorld.age(who);
        this.taskWhere = position(who);
        this.stuck = 0;
    }

    @Override void guards(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p) {
        boolean walks;
        if (this.taskWhere == null || this.searching != null) {
            int was = this.stuck;
            this.task2(who);
            this.stuck = this.searching != null ? 0 : was;
            return;
        }
        if (moved(who, taskWhere) > 4.0) {
            this.placeIn = ErrandWorld.age(who);
            this.taskWhere = position(who);
        }
        boolean stands = ErrandWorld.age(who) - this.placeIn >= 400;
        walks = ErrandWorld.age(who) - this.taskIn >= 1800;
        if (!stands && !walks) {
            return;
        }
        ++this.stuck;
        McFriend.LOGGER.info("Боря: своя шахта — застрял ({} раз): {} с без дела ({}), делал «{}», шёл к {}, я в {}, на ступени {} из {}, низ {}, трасса {} ступеней, жила {}, вылазка {}", new Object[]{this.stuck, (ErrandWorld.age(who) - this.taskIn) / 20, stands ? "на одном месте" : "на ходу", this.what, this.go2 == null ? "—" : this.go2, feet(who), sh.whereI(who), sh.step().size(), sh.exists() ? sh.lower() : "—", this.plan.size(), this.mines2 != null, this.outing != null});
        if (this.stuck >= 2) {
            this.home2(who, world3, sh, p, "застрял");
            return;
        }
        this.endedMines(who, world3, p, "застрял");
        this.stands2(who);
        this.go2 = null;
        this.notSteppedTo = 0;
        this.plan.clear();
        this.inspectsOnPrep = -2;
        this.inspectsThere = null;
        this.onPrepFloorN = -1;
        if (this.outing != null) {
            this.outing.back = true;
        }
        this.taskIn = ErrandWorld.age(who);
        this.placeIn = ErrandWorld.age(who);
        this.taskWhere = position(who);
    }

    private V youWas;
    private int floorPlacesIn = -1073741824;

    abstract U player(W world, UUID owner);
    abstract boolean present(U player);
    abstract double playerRange(BoryaEntity who, U player);
    abstract double playerMoved(U player, V previous);
    abstract P playerFeet(U player);
    abstract V playerPosition(U player);
    abstract void answer(BoryaEntity who, U player, boolean arrived);
    abstract Set<P> holes(BoryaEntity who);
    abstract P standing(W world, BoryaEntity who);
    abstract boolean grounded(BoryaEntity who);
    abstract V eye(BoryaEntity who);
    abstract V eyeAt(BoryaEntity who, P pos);
    abstract double reach(P pos, V eye);
    abstract Iterable<P> aroundHole(P pos);

    @Override void guest(BoryaEntity who, W world3, OwnMine.Expedition p) {
        if (ErrandWorld.age(who) % 10 != 0 || !p.throwName.isEmpty()) {
            return;
        }
        U you = p.whose == null ? null : player(world3, p.whose);
        if (you == null || !present(you)) {
            this.leave2 = 0;
            return;
        }
        double far = playerRange(who, you);
        if (!p.guest) {
            if (far <= 10.0 && under(world3, feet(who)) && under(world3, playerFeet(you))) {
                p.guest = true;
                this.youWas = playerPosition(you);
                this.leave2 = 0;
                answer(who, you, true);
                McFriend.LOGGER.info("Боря: своя шахта — ты пришёл ко мне ({} бл): рад, копаю дальше; уйдёшь — пойду с тобой", ((int)far));
            }
            return;
        }
        if (far <= 24.0 || this.youWas == null) {
            this.youWas = playerPosition(you);
            this.leave2 = 0;
            return;
        }
        if (playerMoved(you, youWas) < 12.0) {
            this.leave2 = 0;
            return;
        }
        this.leave2 += 10;
        if (this.leave2 >= 100) {
            p.throwName = "ты уходишь";
            p.behindMe = true;
            answer(who, you, false);
            McFriend.LOGGER.info("Боря: своя шахта — ты уходишь ({} бл от меня): иду с тобой, отдам, что накопал ({} из {})", new Object[]{(int)far, p.all2(), p.norm});
        }
    }

    @Override boolean repairsFloor(BoryaEntity who, W world3, OwnMine sh) {
        P place3;
        Set<P> holes = holes(who);
        if (holes.isEmpty()) {
            this.floorWith = -1;
            return false;
        }
        holes.removeIf(p -> solid(world3, p, state(world3, p)));
        if (holes.isEmpty()) {
            this.floorWith = -1;
            return false;
        }
        if (this.floorWith < 0) {
            this.floorWith = ErrandWorld.age(who);
            McFriend.LOGGER.info("Боря: своя шахта — чиню пол своего хода: выбито {} бл, я в {}", holes.size(), feet(who));
        }
        if (ErrandWorld.age(who) - this.floorWith > 1200) {
            McFriend.LOGGER.info("Боря: своя шахта — пол своего хода за {} с не починил, оставляю: {} бл, я в {}", new Object[]{60, holes.size(), feet(who)});
            holes.clear();
            this.floorWith = -1;
            this.stands2(who);
            return false;
        }
        this.what = "чинит свой ход";
        this.task2(who);
        P ya = standing(world3, who);
        if (grounded(who) && onRoute(sh, ya) && !holes.contains(below(ya))) {
            V eye2 = eye(who);
            for (P p2 : holes) {
                if (reach(p2, eye2) > 20.25 || intersects(who, p2)) continue;
                this.stands2(who);
                if (ErrandWorld.age(who) - this.floorPlacesIn < 8) {
                    return true;
                }
                S there2 = state(world3, p2);
                if (liquid(there2) || !empty(world3, p2, there2)) {
                    McFriend.LOGGER.info("Боря: своя шахта — выбитый пол в {} не поставить: там {}", p2, there2);
                    holes.remove(p2);
                    return true;
                }
                if (!place(who, world3, p2)) {
                    McFriend.LOGGER.info("Боря: своя шахта — выбитый пол в {} нечем заделать, оставляю {} бл", p2, holes.size());
                    holes.clear();
                    this.floorWith = -1;
                    return false;
                }
                this.floorPlacesIn = ErrandWorld.age(who);
                holes.remove(p2);
                McFriend.LOGGER.info("Боря: своя шахта — поставил блок на место выбитого пола в {}, осталось {}; я в {}", new Object[]{p2, holes.size(), ya});
                return true;
            }
        }
        if ((place3 = byHole(who, world3, sh, holes)) == null) {
            McFriend.LOGGER.info("Боря: своя шахта — к выбитому полу не подойти, оставляю: {} бл, я в {}", holes.size(), ya);
            holes.clear();
            this.floorWith = -1;
            return false;
        }
        this.go(who, place3, false);
        return true;
    }

    private P byHole(BoryaEntity who, W world3, OwnMine sh, Set<P> holes) {
        P best = null;
        double better = Double.MAX_VALUE;
        double hand = 16.0;
        P ya = feet(who);

        for (P p : holes) {
            for (P toward : aroundHole(p)) {
                if (onRoute(sh, toward) && !holes.contains(below(toward)) && !toward.equals(p)) {
                    double d3 = distance(toward, ya);
                    if (d3 < better && reach(p, eyeAt(who, toward)) <= hand && whole(who, world3, toward)) {
                        better = d3;
                        best = freeze(toward);
                    }
                }
            }
        }

        return best;
    }

    private final MineLighting torches = new MineLighting();
    abstract boolean air(W world, P p);
    abstract int blockLight(W world, P p);
    abstract int skyLight(W world, P p);
    abstract boolean planned(OwnMine mine, P p);
    abstract boolean owned(OwnMine mine, P p);
    abstract boolean reserved(OwnMine mine, P p);
    abstract boolean floorBlock(OwnMine mine, P p);

    private boolean protectedWall(OwnMine mine, P p) {
        return owned(mine, p) || floorBlock(mine, p) || reserved(mine, p);
    }
    abstract boolean loose(S state);
    abstract S torch(D side);
    abstract boolean supported(W world, P pos, S torch);
    abstract boolean putTorch(W world, P pos, S torch);
    abstract void lit(BoryaEntity who, W world, P pos, S torch);

    private boolean willDig(OwnMine mine, P pos) {
        if (planned(mine, pos)) return true;
        for (P step : plan) {
            int dy = height(pos) - height(step);
            if (dy >= -1 && dy <= 2 && sameColumn(step, pos)) return true;
        }
        return false;
    }

    @Override void illuminate(BoryaEntity who, W world, OwnMine mine) {
        int now = ErrandWorld.age(who);
        if (!torches.ready(now)) return;
        P at = feet(who);
        if (!under(world, at) || !air(world, at) || blockLight(world, at) > 1 || skyLight(world, at) >= 14
            || !clear(world, above(at, 1))) return;

        if (onRoute(mine, at)) {
            if (at.equals(lower(mine)) && height(at) > OwnMine.BOTTOM && !springy) return;
            for (int dy = 1; dy >= 0; dy--) {
                P cell = above(at, dy);
                if (!air(world, cell)) continue;
                for (D side : horizontal()) {
                    P wall = neighbor(cell, side, 0);
                    if (protectedWall(mine, wall) || willDig(mine, wall)) continue;
                    S support = state(world, wall);
                    if (loose(support) || ore(support)) continue;
                    S light = torch(side);
                    if (supported(world, cell, light)) {
                        light(who, world, cell, light, now);
                        return;
                    }
                }
            }
        }
        P floor = below(at);
        S support = state(world, floor);
        if (solid(world, floor, support) && !ore(support) && !willDig(mine, floor)) {
            light(who, world, at, torch(null), now);
        }
    }

    private void light(BoryaEntity who, W world, P pos, S light, int now) {
        if (torches.place(now, () -> OwnMine.placeTorch(who,
                () -> air(world, pos) && supported(world, pos, light) && putTorch(world, pos, light)))) {
            lit(who, world, pos, light);
            McFriend.LOGGER.info("Боря: своя шахта — поставил факел в {}", pos);
        }
    }
}
