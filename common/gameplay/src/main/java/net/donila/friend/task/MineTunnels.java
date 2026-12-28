package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import net.donila.friend.home.Placed;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

/** Vein selection, safe detours and the hand-off from a tunnel to surface navigation. */
abstract class MineTunnels<W, P, D, V, M, S> extends MineJourney<W, P, D, V, M> {
    private int minesWith;
    private int minesWas;
    private P oreNotTake;
    private int moveIn = -1000;
    boolean passageDig;
    final Set<P> steppedTo2 = new HashSet<>();

    abstract List<P> path(Passage search);
    abstract boolean sameColumn(P a, P b);
    abstract int sides(P a, P b);
    abstract P above(P p, int amount);
    abstract P below(P p);
    abstract P target(OwnMine.WorkingFace face);
    abstract P origin(OwnMine.WorkingFace face);
    abstract S state(W world, P p);
    abstract boolean solid(W world, P p, S state);
    abstract boolean liquid(S state);
    abstract boolean empty(W world, P pos, S state);
    abstract boolean ore(S state);
    abstract boolean harmful(S state);
    private P heatFor;
    private boolean heatThere;
    abstract int routeHeat(W world, P feet, P head);

    private boolean heat2(W world, P feet) {
        if (!feet.equals(heatFor)) {
            heatFor = freeze(feet);
            heatThere = routeHeat(world, feet, above(feet, 1)) <= 3;
        }
        return heatThere;
    }
    abstract boolean breaks(W world, BoryaEntity who, OwnMine sh, Placed placed, P pos, S state, boolean ownFloor);
    abstract void beat(BoryaEntity who, W world, OwnMine.Expedition p, P pos, S state);
    abstract void dig(BoryaEntity who, W world, P pos, S state);
    abstract boolean place(BoryaEntity who, W world, P pos);
    abstract boolean falling(W world, P pos);
    abstract boolean unstable(W world, S above, P top);
    abstract boolean intersects(BoryaEntity who, P pos);
    abstract void center(BoryaEntity who, P pos);

    private int bridge;
    private boolean slippedUnder;
    private P edgeWillSay;
    abstract void rememberStart(Pickaxe tool, P pos);
    abstract P findOre(BoryaEntity who, W world);
    abstract P nextOre(BoryaEntity who, W world);
    abstract boolean nearby(Pickaxe tool);
    abstract void reject(BoryaEntity who, W world, P pos);
    abstract M hostile(BoryaEntity who, P pos, double radius);
    abstract String describe(M mob);
    abstract boolean dangerous(OwnMine mine, P pos, double radius);
    abstract Iterable<P> blocks(Pickaxe.Vein vein);
    abstract boolean openOre(W world, P pos, Pickaxe.Vein vein);
    abstract String reason(W world, BoryaEntity who, P pos);

    private void logOpenOre(BoryaEntity who, W world, Pickaxe.Vein vein) {
        int logged = 0;
        for (P pos : blocks(vein)) {
            if (logged >= 12) break;
            if (!openOre(world, pos, vein)) continue;
            logged++;
            McFriend.LOGGER.info("Боря: своя шахта — остался открытый блок: {} в {}; я в {}: {}",
                vein.which.mark, pos, feet(who), reason(world, who, pos));
        }
    }

    abstract P surface(W world, P from, int dx, int dz);
    abstract int lowerTerrain(W world, P pos);
    abstract boolean canStand(W world, P pos);
    abstract boolean whole(BoryaEntity who, W world, P pos);
    abstract double distance(BoryaEntity who, P pos);
    abstract double distance(P first, P second);

    static boolean possibleExit(int rise, int lower) {
        return rise >= -3 && rise <= 6 && lower <= 0 && lower >= -1;
    }

    static boolean canContinueStairs(int sides, int drop) {
        return sides >= 0 && drop >= 0 && drop <= 1;
    }

    @Override P rim(W world, P pos) {
        P best = null;
        double nearest = Double.MAX_VALUE;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx == 0 && dz == 0) continue;
                P cell = surface(world, pos, dx, dz);
                int rise = height(cell) - height(pos);
                if (!possibleExit(rise, lowerTerrain(world, cell)) || !canStand(world, cell)) continue;
                double far = distance(cell, pos);
                if (far < nearest) {
                    nearest = far;
                    best = cell;
                }
            }
        }
        return best;
    }

    @Override P intactStep(BoryaEntity who, W world, OwnMine mine) {
        P best = null;
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i < mine.step().size(); i++) {
            P pos = step(mine, i);
            double far = distance(who, pos);
            if (far < nearest && whole(who, world, pos)) {
                nearest = far;
                best = pos;
            }
        }
        return best != null ? best : step(mine, mine.nearest2(who));
    }

    @Override boolean mines(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p) {
        if (HimselfIntoMine.withoutMinesOnPrepWall) {
            return false;
        }

        Pickaxe toward = who.pickaxe();
        if (this.mines2 == null && this.repairsFloor(who, world3, sh)) {
            return true;
        }

        if (this.mines2 == null) {
            P ya = feet(who);
            if (onRoute(sh, ya) || this.outing != null && this.steppedTo2.contains(ya)) {
                rememberStart(toward, ya);
            }

            if (toward.selfOffFrom == null) {
                return false;
            }

            if (toward.oreVein != null) {
                if (!p.accepts(toward.oreVein.which)) {
                    toward.releaseVein();
                } else if (!toward.dugTo2(MinePort.server(who), who)) {
                    toward.throwName2(MinePort.server(who), "докапывать нельзя");
                } else if (nextOre(who, world3) == null) {
                    toward.noAvailableOre(MinePort.server(who));
                } else if (!nearby(toward)) {
                    toward.dugTo(MinePort.server(who));
                }
            }

            P began = toward.oreVein != null ? null : findOre(who, world3);
            if (!HimselfIntoMine.WITHOUT_MANY_ANGRY && (toward.oreVein != null || began != null) && AngryInMine.manyAngry(who, MinePort.server(who)) != null) {
                P nearest2 = began != null ? began : nextOre(who, world3);
                if (nearest2 == null || !nearest2.equals(this.oreNotTake)) {
                    this.oreNotTake = nearest2 == null ? null : freeze(nearest2);
                    McFriend.LOGGER
                        .info(
                            "Боря: своя шахта — руда в {}, а злых рядом {}: не беру",
                            nearest2 == null ? "—" : nearest2,
                            AngryInMine.angryNearby(who)
                        );
                }

                if (toward.oreVein != null) {
                    toward.throwName2(MinePort.server(who), "рядом злые");
                } else if (nearest2 != null) {
                    reject(who, world3, nearest2);
                }

                return false;
            }

            boolean angry2Exists = (toward.oreVein != null || began != null) && AngryInMine.angryBy(who, ErrandWorld.block(who), 32.0) != null;
            if ((!sh.danger().isEmpty() || angry2Exists) && (toward.oreVein != null || began != null)) {
                P nearest2 = began != null ? began : nextOre(who, world3);
                M angry = nearest2 != null && angry2Exists ? hostile(who, nearest2, 10.0) : null;
                if (nearest2 != null && (angry != null || dangerous(sh, nearest2, 10.0))) {
                    McFriend.LOGGER
                        .info(
                            "Боря: своя шахта — руда в {} у {}: не беру",
                            nearest2,
                            angry != null
                                ? "злого (" + describe(angry) + ")"
                                : "опасного места"
                        );
                    if (toward.oreVein != null) {
                        toward.throwName2(MinePort.server(who), angry != null ? "рядом злой" : "у опасного места");
                    } else {
                        reject(who, world3, nearest2);
                    }

                    return false;
                }
            }

            if (toward.oreVein == null && began == null) {
                return false;
            }

            this.stands2(who);
            this.mines2 = new Mines();
            this.mines2.begin(who);
            this.minesOreVein = toward.oreVein;
            this.minesWith = ErrandWorld.age(who);
            this.minesWas = toward.oreVein == null ? 0 : toward.oreVein.mines;
            if (this.minesOreVein != null) {
                P where = began != null ? began : nextOre(who, world3);
                McFriend.LOGGER
                    .info(
                        "Боря: своя шахта — вижу руду: {} в {}, жила {} бл; я в {}, смотрю от {}{}",
                        new Object[]{
                            this.minesOreVein.which.mark,
                            where == null ? "—" : where,
                            this.minesOreVein.block2.size(),
                            ya,
                            toward.selfOffFrom,
                            began == null ? " (докапываю прежнюю, осталось " + toward.remained(MinePort.server(who)) + ")" : ""
                        }
                    );
            }
        }

        workVein(who, world3, p, mines2, ErrandWorld.age(who) - minesWith);
        return true;
    }

    @Override void endedMines(BoryaEntity who, W world3, OwnMine.Expedition p, String whySo) {
        if (this.mines2 == null) {
            return;
        }
        Pickaxe toward = who.pickaxe();
        Pickaxe.Vein oreVein = this.minesOreVein;
        if (whySo != null && toward.oreVein != null) {
            toward.throwName2(MinePort.server(who), whySo);
        }
        this.mines2.end(who);
        this.mines2 = null;
        this.minesOreVein = null;
        if (oreVein != null) {
            int[] tally = Pickaxe.remainedOpens(MinePort.server(who), who, oreVein);
            McFriend.LOGGER.info("Боря: своя шахта — с жилой всё ({}): взял {} из {} бл, осталось {}, открытых {} (у лавы или воды {}){}; в счёте похода {} из {}", new Object[]{oreVein.which.mark, oreVein.mines - this.minesWas, oreVein.block2.size(), tally[0], tally[1], tally[2], whySo == null ? "" : " (" + whySo + ")", p.all2(), p.norm});
            if (tally[1] > 0) logOpenOre(who, world3, oreVein);
        }
        this.go2 = null;
        this.notSteppedTo = 0;
        this.inspectsOnPrep = -2;
        this.inspectsThere = null;
    }

    @Override boolean passage2(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p) {
        Tier tier;
        if (this.withoutPassage) {
            return false;
        }
        P there = feet(who);
        if (ErrandWorld.age(who) - this.moveIn >= 40) {
            this.moveIn = ErrandWorld.age(who);
            AngryInMine.moveAngry(who, MinePort.server(who), this.stone2);
        }
        if (this.passage.isEmpty() && this.passageSearching == null) {
            if (!AngryInMine.moveExists()) {
                this.stone2 = 2;
                this.passageFailures = 0;
                return false;
            }
            this.stands2(who);
            if (ErrandWorld.age(who) < this.passageNotEarly) {
                this.what = "ждёт в укрытии";
                return true;
            }
            this.moveIn = ErrandWorld.age(who);
            AngryInMine.moveAngry(who, MinePort.server(who), this.stone2);
            if (!AngryInMine.moveExists()) {
                return false;
            }
            this.passageSearching = AngryInMine.passage(who, MinePort.server(who));
        }
        if (this.passageSearching != null) {
            this.what = "думает, куда копать";
            if (!this.passageSearching.step2(1000)) {
                return true;
            }
            List<P> path = path(this.passageSearching);
            int node = this.passageSearching.node();
            boolean toGround = this.passageSearching.toGround();
            this.passageSearching = null;
            if (path == null || path.isEmpty()) {
                if (this.stone2 > 1) {
                    this.stone2 = 1;
                    McFriend.LOGGER.info("Боря: своя шахта — лаза наверх с двумя блоками камня до хода злых нет (узлов {}): тесно, держу один блок; я в {}", node, there);
                    return true;
                }
                this.stone2 = 2;
                if (++this.passageNo >= 3) {
                    this.withoutPassage = true;
                    sh.ban(Collections.emptySet());
                    McFriend.LOGGER.info("Боря: своя шахта — лаза наверх в обход хода злых нет третий раз подряд (узлов {}): выбираюсь напрямик, как умеет ходок; я в {}", node, there);
                    return false;
                }
                this.passageNotEarly = ErrandWorld.age(who) + 200;
                McFriend.LOGGER.info("Боря: своя шахта — лаза наверх в обход хода злых нет (узлов {}, раз {}): камня рядом нет, жду в укрытии, через 10 с попробую снова; я в {}", new Object[]{node, this.passageNo, there});
                return true;
            }
            this.passageNo = 0;
            int underOneself = 0;
            for (P toward : path) {
                if (!sameColumn(toward, there) || height(toward) >= height(there)) continue;
                ++underOneself;
            }
            this.passage.addAll(path);
            P end = path.get(path.size() - 1);
            McFriend.LOGGER.info("Боря: своя шахта — лаз наверх в обход хода злых: клеток {}, под себя {}, {} {}, узлов поиска {}, камня до хода держу {} бл; я в {}", new Object[]{path.size(), underOneself, toGround ? "выйдет на землю в" : "пока до", end, node, this.stone2, there});
        }
        P TRACK = this.passage.peekFirst();
        while (TRACK != null && there.equals(TRACK)) {
            this.passage.pollFirst();
            this.passageFailures = 0;
            TRACK = this.passage.peekFirst();
        }
        if (TRACK == null) {
            return true;
        }
        this.what = "копает лаз наверх";
        if (sameColumn(TRACK, there) && height(TRACK) == height(there) - 1) {
            digUnder(who, world3, sh, p, TRACK);
            return true;
        }
        if (sides(there, TRACK) < 0 || Math.abs(height(TRACK) - height(there)) > 1) {
            this.passageAnew(who, there, "сошёл с лаза");
            return true;
        }
        if (this.go2(who)) {
            return true;
        }
        boolean stock = false;
        Iterator<P> far2 = this.passage.iterator();
        far2.next();
        if (far2.hasNext()) {
            stock = height(far2.next()) > height(TRACK);
        }
        this.passageDig = true;
        try {
            tier = this.ready(who, world3, sh, p, there, TRACK, stock);
        }
        finally {
            this.passageDig = false;
        }
        switch (tier) {
            case CANNOT: {
                this.passageAnew(who, this.badWhere, this.badWhySo);
                return true;
            }
            case WORK: {
                return true;
            }
        }
        if (TRACK.equals(this.go2) && this.notSteppedTo >= 3) {
            this.passageAnew(who, TRACK, "на готовую ступень не встал");
            return true;
        }
        this.go(who, TRACK, true);
        return true;
    }

    private boolean towardStepEntrance;

    abstract boolean outside(BoryaEntity who, W world);
    abstract boolean under(W world, P pos);
    abstract P cavePoint(BoryaEntity who, W world, OwnMine sh, P pos, boolean start);
    abstract Outing explore(P pos, int tick);
    abstract P window(Outing outing);
    abstract List<P> trail(Outing outing);
    abstract void mark(OwnMine mine, P pos);
    abstract Route route(W world, BoryaEntity who, OwnMine mine, P lower, int direction, int bottom);
    abstract List<P> routePath(Route route);
    abstract void addStep(OwnMine mine, P pos);
    abstract P lower(OwnMine mine);

    @Override boolean inCave(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p) {
        P ya = feet(who);
        if (ya.equals(this.windowLook) || !p.must(OwnMine.belt(height(ya))) || !onRoute(sh, ya) || !under(world3, ya)) {
            return false;
        }

        if (!HimselfIntoMine.WITHOUT_MANY_ANGRY && AngryInMine.manyAngry(who, MinePort.server(who)) != null) {
            return false;
        }

        this.windowLook = freeze(ya);
        P whereTo = cavePoint(who, world3, sh, ya, true);
        if (whereTo == null) {
            return false;
        }

        this.outing = explore(ya, ErrandWorld.age(who));
        trail(this.outing).add(whereTo);
        this.notSteppedTo = 0;
        this.inspectsThere = null;
        McFriend.LOGGER
            .info("Боря: своя шахта — из {} виден проход в пещеру, где я не был: загляну (первая точка {})", ya, whereTo);
        return true;
    }

    @Override void outing(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p) {
        Outing in = this.outing;
        P ya = feet(who);
        if (!in.back) {
            String grip2 = !p.must(OwnMine.belt(height(window(in))))
                ? "доля пояса набрана"
                : (ErrandWorld.age(who) - in.began > 3600 ? "три минуты прошли" : (in.length() > 48.0 ? "далеко от шахты" : null));
            if (grip2 != null) {
                McFriend.LOGGER
                    .info("Боря: своя шахта — из пещеры назад ({}); точек пути {}, руды {} из {}", new Object[]{grip2, trail(in).size(), p.all2(), p.norm});
                in.back = true;
            }
        }

        this.what = in.back ? "возвращается из пещеры" : "осматривает пещеру";
        P goals2 = trail(in).isEmpty() ? window(in) : trail(in).get(trail(in).size() - 1);
        boolean there = Math.abs(height(ya) - height(goals2)) <= 1 && distance(who, goals2) <= 1.6900000000000002;
        if (!there) {
            this.go(who, goals2, true);
            if (this.notSteppedTo >= 3) {
                this.notSteppedTo = 0;
                this.go2 = null;
                if (trail(in).isEmpty()) {
                    McFriend.LOGGER.info("Боря: своя шахта — из пещеры к окну {} не пройти; я в {}", window(in), ya);
                    this.outing = null;
                } else {
                    mark(sh, trail(in).get(trail(in).size() - 1));
                    trail(in).remove(trail(in).size() - 1);
                }
            }
        } else {
            this.notSteppedTo = 0;
            if (trail(in).isEmpty()) {
                McFriend.LOGGER
                    .info("Боря: своя шахта — вернулся из пещеры в свой ход {}; руды {} из {}", new Object[]{window(in), p.all2(), p.norm});
                this.outing = null;
                this.inspectsOnPrep = -2;
                this.inspectsThere = null;
            } else if (in.back) {
                mark(sh, goals2);
                trail(in).remove(trail(in).size() - 1);
            } else {
                mark(sh, goals2);
                this.task2(who);
                P far2 = cavePoint(who, world3, sh, ya, false);
                if (far2 == null) {
                    trail(in).remove(trail(in).size() - 1);
                } else {
                    trail(in).add(far2);
                }
            }
        }
    }

    @Override boolean towardLadder(BoryaEntity who, W world3, OwnMine sh) {
        boolean up = outside(who, world3);
        if (this.getsOut2 && !up) {
            this.what = "выбирается наверх";
            if (!this.go2(who) && ErrandWorld.age(who) - this.sentOffIn >= 20) {
                who.onFoot(false);
                if (who.choiceUp()) {
                    this.trip = who.trip();
                    this.sentOffIn = ErrandWorld.age(who);
                }
            }

            return false;
        } else {
            if (this.getsOut2) {
                this.getsOut2 = false;
                this.notSteppedTo = 0;
                this.towardStep = null;
            }

            if (this.towardStep == null || !onRoute(sh, this.towardStep)) {
                int nearest2 = up ? 0 : sh.nearest2(who);
                this.towardStep = step(sh, nearest2);
                this.towardStepEntrance = nearest2 == 0;
            }

            this.what = this.towardStepEntrance ? "идёт к своей шахте" : "возвращается на лестницу";
            this.go(who, this.towardStep, false);
            if (this.notSteppedTo >= 3) {
                this.towardStep = null;
                if (up) {
                    return true;
                }

                McFriend.LOGGER
                    .info("Боря: своя шахта — до лестницы отсюда не дойти, выбираюсь наверх и пойду к входу; я в {}", feet(who));
                this.getsOut2 = true;
                this.notSteppedTo = 0;
                this.stands2(who);
            }

            return false;
        }
    }

    @Override boolean repairs(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p, int offFrom, int toward) {
        P there = step(sh, offFrom);
        P TRACK = step(sh, toward);
        if (!close(feet(who), there)) {
            return false;
        }

        switch (this.ready(who, world3, sh, p, there, TRACK, false)) {
            case WORK:
                if (!TRACK.equals(this.repairs2)) {
                    this.repairs2 = TRACK;
                    McFriend.LOGGER.info("Боря: своя шахта — ступень {} не пройти: чиню её; я на ступени {}", TRACK, there);
                }

                this.what = "чинит лестницу";
                return true;
            case CANNOT:
                if (!TRACK.equals(this.notRepairs)) {
                    this.notRepairs = TRACK;
                    McFriend.LOGGER
                        .info(
                            "Боря: своя шахта — ступень {} не починить: {} в {}",
                            new Object[]{TRACK, this.badWhySo, this.badWhere}
                        );
                }

                return false;
            default:
                return false;
        }
    }

    @Override void digTier(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p) {
        P lower = lower(sh);
        if (this.plan.isEmpty()) {
            this.stands2(who);
            this.what = "думает, куда копать";
            if (this.searching == null) {
                int size = sh.step().size();
                int sides = size >= 2 ? sides(step(sh, size - 2), lower) : -1;
                this.searching = route(world3, who, sh, lower, sides, OwnMine.BOTTOM);
            }

            if (!this.searching.step2(1000)) {
                return;
            }

            List<P> path = routePath(this.searching);
            int node = this.searching.node();
            this.searching = null;
            if (path == null || path.isEmpty()) {
                McFriend.LOGGER.info("Боря: своя шахта — от {} лестницу дальше не проложить (узлов {}): тут её конец", lower, node);
                this.springy = true;
                this.inspectsOnPrep = -2;
                return;
            }

            this.plan.addAll(path);
            McFriend.LOGGER
                .info(
                    "Боря: своя шахта — трасса от {}: ещё ступеней {}, поворотов {}, узлов поиска {}",
                    new Object[]{lower, path.size(), turns(lower, path), node}
                );
        }

        P TRACK = this.plan.peekFirst();
        if (canContinueStairs(sides(lower, TRACK), height(lower) - height(TRACK))) {
            this.what = "копает лестницу";
            switch (this.ready(who, world3, sh, p, lower, TRACK, false)) {
                case WORK:
                    return;
                case CANNOT:
                    this.movedOver(who, this.badWhere, this.badWhySo);
                    return;
                default:
                    addStep(sh, TRACK);
                    this.plan.pollFirst();
                    this.task2(who);
            }
        } else {
            this.plan.clear();
        }
    }

    final int turns(P offFrom, List<P> path) {
        int turns = 0;
        int was = -1;
        P pastTense = offFrom;

        for (P with : path) {
            int sides = sides(pastTense, with);
            if (was >= 0 && sides != was) {
                turns++;
            }

            was = sides;
            pastTense = with;
        }

        return turns;
    }

    @Override boolean storey(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p, int belt, int onPrepStep) {
        OwnMine.Storey eh = sh.storey(belt);
        if (!eh.began()) {
            this.onPrepFloorN = -1;
            return false;
        }

        this.onPrepFloorN = belt;
        P ya = feet(who);
        if (!ya.equals(this.inspectsThere)) {
            this.inspectsThere = freeze(ya);
            if (this.inCave(who, world3, sh, p)) {
                return true;
            }
        }

        boolean lowerNowhere = belt == OwnMine.belt(height(lower(sh))) && (height(lower(sh)) <= OwnMine.BOTTOM || this.springy);
        if (this.empty >= 100 && !this.storeyPassed[belt] && !lowerNowhere) {
            McFriend.LOGGER
                .info(
                    "Боря: своя шахта — этаж пояса {} не даёт нужной руды ({} блоков камня подряд): иду ниже; руды {} из {} ({}/{}/{})",
                    new Object[]{belt + 1, this.empty, p.all2(), p.norm, p.mines[0], p.mines[1], p.mines[2]}
                );
            this.storeyPassed[belt] = true;
        }

        OwnMine.WorkingFace z2 = p.must(belt) && !this.storeyPassed[belt] ? eh.next() : null;
        if (z2 == null) {
            this.storeyPassed[belt] = true;
            if (onPrepStep >= 0) {
                this.onPrepFloorN = -1;
                this.notSteppedTo = 0;
                this.bridge = 0;
                McFriend.LOGGER
                    .info(
                        "Боря: своя шахта — с этажа {} вернулся на лестницу; руды {} из {} ({}/{}/{})",
                        new Object[]{belt + 1, p.all2(), p.norm, p.mines[0], p.mines[1], p.mines[2]}
                    );
                return false;
            } else {
                this.what = "возвращается на лестницу";
                this.go(who, platform(sh, belt), true);
                return true;
            }
        } else {
            this.what = z2.branch() < 0 ? "копает коридор" : "копает ветку";
            if (ya.equals(origin(z2)) || height(ya) == height(origin(z2)) && distance(who, origin(z2)) <= 0.48999999999999994) {
                Placed your = Placed.of(MinePort.server(who));
                if (this.heat2(world3, target(z2))) {
                    this.springy2(eh, z2, "лава ближе трёх клеток");
                    return true;
                }

                for (int i = 1; i >= 0; i--) {
                    P toward = above(target(z2), i);
                    S s = state(world3, toward);
                    if (liquid(s)) {
                        this.springy2(eh, z2, "вода или лава");
                        return true;
                    }

                    if (!empty(world3, toward, s)) {
                        if (!breaks(world3, who, sh, your, toward, s, false)) {
                            this.springy2(eh, z2, "нельзя ломать");
                            return true;
                        }

                        this.stands2(who);
                        if (ore(s)) {
                            this.beat(who, world3, p, toward, s);
                        } else {
                            this.dig(who, world3, toward, s);
                        }

                        return true;
                    }

                    if (harmful(s)) {
                        this.springy2(eh, z2, "опасное");
                        return true;
                    }
                }

                P floor2 = below(target(z2));
                S underFeet = state(world3, floor2);
                if (liquid(underFeet)) {
                    this.springy2(eh, z2, "под ходом вода или лава");
                    return true;
                }

                if (!solid(world3, floor2, underFeet)) {
                    if (!empty(world3, floor2, underFeet)) {
                        this.springy2(eh, z2, "под ходом не пол");
                        return true;
                    } else if (this.bridge >= 10) {
                        this.springy2(eh, z2, "провал длиннее 10 блоков");
                        this.bridge = 0;
                        return true;
                    } else {
                        this.stands2(who);
                        if (!place(who, world3, floor2)) {
                            this.springy2(eh, z2, "провал, а блоков нет");
                            return true;
                        } else {
                            this.bridge++;
                            this.slippedUnder = true;
                            return true;
                        }
                    }
                } else {
                    if (!this.slippedUnder) {
                        this.bridge = 0;
                    }

                    this.slippedUnder = false;
                    sh.pastTense(belt, z2);
                    this.task2(who);
                    return true;
                }
            } else {
                this.go(who, origin(z2), true);
                if (this.notSteppedTo >= 6) {
                    this.springy2(eh, z2, "к забою не пройти");
                }

                return true;
            }
        }
    }

    private void springy2(OwnMine.Storey eh, OwnMine.WorkingFace z2, String whySo) {
        McFriend.LOGGER.info("Боря: своя шахта — {} упёрся в {}: {}", new Object[]{z2.branch() < 0 ? "коридор" : "ветка", target(z2), whySo});
        eh.springy2(z2);
        this.notSteppedTo = 0;
        this.go2 = null;
    }

    private Tier cannot(P where, String whySo) {
        this.badWhere = where;
        this.badWhySo = whySo;
        return Tier.CANNOT;
    }

    @Override Tier ready(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p, P offFrom, P TRACK, boolean stock) {
        Placed your = Placed.of(MinePort.server(who));
        int higher = height(TRACK) >= height(offFrom) && !stock ? 1 : 2;
        if (this.heat2(world3, TRACK)) {
            return this.cannot(TRACK, "лава ближе трёх клеток");
        }

        List<P> cell2 = new ArrayList<>(4);
        if (height(TRACK) > height(offFrom)) {
            cell2.add(above(offFrom, 2));
        }

        for (int i = higher; i >= 0; i--) {
            cell2.add(above(TRACK, i));
        }

        for (P toward : cell2) {
            S s = state(world3, toward);
            if (liquid(s)) {
                return this.cannot(toward, "вода или лава");
            }

            if (!empty(world3, toward, s)) {
                if (!breaks(world3, who, sh, your, toward, s, this.passageDig)) {
                    return this.cannot(toward, "нельзя ломать");
                }

                this.stands2(who);
                if (ore(s)) {
                    this.beat(who, world3, p, toward, s);
                } else {
                    this.dig(who, world3, toward, s);
                }

                return Tier.WORK;
            }

            if (harmful(s)) {
                return this.cannot(toward, "опасное");
            }
        }

        P top = above(TRACK, higher);
        if (falling(world3, TRACK)) {
            this.stands2(who);
            return Tier.WORK;
        }

        P above = above(top, 1);
        S withTop = state(world3, above);
        if (unstable(world3, withTop, top)
            && breaks(world3, who, sh, your, above, withTop, this.passageDig)) {
            this.stands2(who);
            this.dig(who, world3, above, withTop);
            return Tier.WORK;
        }

        P floor2 = below(TRACK);
        S underFeet = state(world3, floor2);
        if (liquid(underFeet)) {
            return this.cannot(floor2, "под ступенью вода или лава");
        }

        if (!solid(world3, floor2, underFeet)) {
            if (!empty(world3, floor2, underFeet)) {
                return this.cannot(floor2, "под ступенью не пол");
            }

            if (intersects(who, floor2) && !HimselfIntoMine.WITHOUT_GUARDS_LIFTS) {
                if (!feet(who).equals(offFrom) && !who.whereStands().equals(offFrom)) {
                    this.go(who, offFrom, true);
                } else {
                    if (!feet(who).equals(offFrom) && !offFrom.equals(this.edgeWillSay)) {
                        this.edgeWillSay = offFrom;
                        McFriend.LOGGER
                            .info(
                                "Боря: своя шахта — стою на краю своей ступени {}, серединой над {}: встаю на середину",
                                offFrom,
                                feet(who)
                            );
                    }

                    this.stands2(who);
                    center(who, offFrom);
                }

                return Tier.WORK;
            } else {
                this.stands2(who);
                if (HimselfIntoMine.WITHOUT_GUARDS_LIFTS && intersects(who, floor2)) {
                    if (feet(who).equals(offFrom)) {
                        center(who, offFrom);
                    } else {
                        this.go(who, offFrom, true);
                    }

                    return Tier.WORK;
                } else {
                    if (!place(who, world3, floor2)) {
                        McFriend.LOGGER.info("Боря: своя шахта — под ступень {} нечего подложить", TRACK);
                        this.home2(who, world3, sh, p, "нет блоков");
                    }

                    return Tier.WORK;
                }
            }
        } else {
            return Tier.READY;
        }
    }

    private void digUnder(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p, P TRACK) {
        S s = state(world3, TRACK);
        if (liquid(s)) {
            this.passageAnew(who, TRACK, "под ногами вода или лава");
            return;
        }

        if (empty(world3, TRACK, s)) {
            return;
        }

        if (!breaks(world3, who, sh, Placed.of(MinePort.server(who)), TRACK, s, true)) {
            this.passageAnew(who, TRACK, "под ногами нельзя ломать");
            return;
        }

        this.stands2(who);
        if (ore(s)) {
            this.beat(who, world3, p, TRACK, s);
        } else {
            this.dig(who, world3, TRACK, s);
        }
    }
}
