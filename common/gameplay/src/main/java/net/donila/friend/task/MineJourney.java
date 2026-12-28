package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Expedition lifecycle and emergency ascent. Keep the chosen step across jumps and task interruptions. */
abstract class MineJourney<W, P, D, V, M> extends ExpeditionRun<W> {
    enum Tier { READY, WORK, CANNOT }

    abstract W server(BoryaEntity who);
    abstract void clearCracks(W level, BoryaEntity who, P pos);
    abstract void afterDanger(BoryaEntity who, W world, OwnMine sh, OwnMine.Expedition p, OwnMine.DroveOff with);
    abstract boolean offFromAngry(BoryaEntity who, W world, OwnMine sh, OwnMine.Expedition p);
    abstract boolean listen(BoryaEntity who, W world);
    abstract Tier ready(BoryaEntity who, W level, OwnMine mine, OwnMine.Expedition p, P from, P to, boolean stock);
    abstract P feet(BoryaEntity who);
    abstract P freeze(P pos);
    abstract int height(P pos);
    abstract boolean close(P pos, P from);
    abstract boolean stable(BoryaEntity who);
    abstract D facing(BoryaEntity who);
    abstract D compass(int x, int z);
    abstract D right(D side);
    abstract P aboveStep(P from, D side);
    abstract boolean send(BoryaEntity who, P dest);
    abstract void sendExact(BoryaEntity who, P dest);

    String badWhySo = "";
    P badWhere;
    int trip = -1;
    P go2;
    int sentOffIn;
    int notSteppedTo;
    Route searching;
    final Deque<P> plan = new ArrayDeque<>();
    P candidate;
    Mines mines2;
    Pickaxe.Vein minesOreVein;
    P beat2;
    int inspectsOnPrep = -2;
    boolean getsOut2;
    Passage passageSearching;
    final Deque<P> passage = new ArrayDeque<>();
    int passageNotEarly;
    int passageFailures;
    int passageNo;
    boolean withoutPassage;
    int onPrepFloorN = -1;
    Outing outing;
    P windowLook;
    boolean springy;
    final boolean[] storeyPassed = new boolean[3];
    P inspectsThere;
    P interruptedWhere;
    int interruptedStorey = -1;
    boolean interruptedInCave;
    P offFromAngryWhereTo;
    int offFromAngryWith;
    M offFromAngryOffFrom;
    boolean offFromAngryBack;
    V taskWhere;
    int stuck;
    int leave2;
    P towardStep;
    boolean alongLadder;
    int breakdowns;
    int steppedToTo = -1;
    int higherAll = Integer.MAX_VALUE;
    int withoutLifts;
    P notRepairs;
    P repairs2;
    int floorWith = -1;
    int stone2 = 2;
    private D straightSide;
    private int straightFailures;
    private static final int STRAIGHT_FAILURES = 8;
    // Ступень прямой лестницы держим, пока не встанем на неё или она не станет невозможной:
    // пересчёт от blockPosition() в прыжке давал новую цель каждые полсекунды.
    private P straightStep;
    private P straightFrom;
    private final AscentWatch ascent = new AscentWatch();

    @Override
    public String name() {
        return "в своей шахте";
    }

    @Override
    public int rank() {
        return 2;
    }

    @Override
    public String doing() {
        return this.what;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (ErrandWorld.server(who) && !who.isSleeping() && !who.inFaint()) {
            OwnMine.Expedition p = who.ownMine().trip();
            if (p == null || Tiredness.rested(who)) {
                return false;
            } else {
                return p.step2 != OwnMine.Step.AT_MET ? true : MinePort.now(who) >= p.notEarly && MinePort.recipientDistance(who, p.whose) <= 60.0;
            }
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ended = false;
        this.what = "";
        this.trip = -1;
        this.go2 = null;
        this.notSteppedTo = 0;
        this.searching = null;
        this.plan.clear();
        if (this.offFromAngryWhereTo != null && (ErrandWorld.age(who) - this.offFromAngryWith > 200 || ErrandWorld.age(who) < this.offFromAngryWith)) {
            this.offFromAngryWhereTo = null;
            this.offFromAngryOffFrom = null;
        }

        if (this.offFromAngryBack && (ErrandWorld.age(who) - this.offFromAngryWith > 1200 || ErrandWorld.age(who) < this.offFromAngryWith)) {
            this.offFromAngryBack = false;
        }

        this.passageSearching = null;
        this.passage.clear();
        this.passageNotEarly = 0;
        this.passageFailures = 0;
        this.stone2 = 2;
        if (who.ownMine().trip() == null || who.ownMine().trip().step2 != OwnMine.Step.UP) {
            this.withoutPassage = false;
            this.passageNo = 0;
            this.straightSide = null;
            this.straightFailures = 0;
        }

        this.straightStep = null;
        this.straightFrom = null;
        ascent.resume(who.ownMine().trip() != null && who.ownMine().trip().step2 == OwnMine.Step.UP);

        this.candidate = null;
        this.mines2 = null;
        this.minesOreVein = null;
        this.beat2 = null;
        this.inspectsOnPrep = -2;
        this.getsOut2 = false;
        this.towardStep = null;
        this.onPrepFloorN = -1;
        this.springy = false;
        this.inspectsThere = null;
        this.windowLook = null;
        this.leave2 = 0;
        this.taskWhere = null;
        this.stuck = 0;
        this.alongLadder = false;
        this.breakdowns = 0;
        this.steppedToTo = -1;
        this.notRepairs = null;
        this.repairs2 = null;
        this.towardYouDat.reset();
        if (this.outing != null) {
            this.outing.back = true;
        }

        Arrays.fill(this.storeyPassed, false);
        OwnMine.Expedition p = who.ownMine().trip();
        if (p == null || p.began != this.carryTrip) {
            this.carryWith = -1L;
        }

        if (p != null) {
            McFriend.LOGGER
                .info(
                    "Боря: своя шахта — берусь за поход: шаг {}, руды {} из {} ({}/{}/{}), ступеней {}",
                    new Object[]{p.step2, p.all2(), p.norm, p.mines[0], p.mines[1], p.mines[2], who.ownMine().step().size()}
                );
        }
    }

    @Override
    public void end(BoryaEntity who) {
        this.interruptedWhere = freeze(feet(who));
        this.interruptedStorey = this.onPrepFloorN >= 0 ? this.onPrepFloorN : who.ownMine().storeyWhere(who);
        this.interruptedInCave = this.outing != null;
        if (this.mines2 != null) {
            this.mines2.end(who);
            this.mines2 = null;
            this.minesOreVein = null;
        }

        this.floorWith = -1;
        who.pickaxe().selfOffFrom = null;
        this.stands2(who);
        who.onFoot(false);
        if (beat2 != null && ErrandWorld.server(who)) clearCracks(server(who), who, beat2);

        this.beat2 = null;
        this.searching = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended || who.ownMine().trip() == null;
    }

    @Override
    public void tick(BoryaEntity who) {
        W world3 = server(who);
        if (world3 == null) return;
        OwnMine sh = who.ownMine();
        OwnMine.Expedition p = sh.trip();
        if (p == null) {
            this.ended = true;
            return;
        }
        OwnMine.DroveOff droveAway2 = sh.takeDroveAway();
        if (droveAway2 != null && (p.step2 == OwnMine.Step.DOWN || p.step2 == OwnMine.Step.UP)) {
            this.afterDanger(who, world3, sh, p, droveAway2);
        }
        if (sh.upSelf() && p.step2 == OwnMine.Step.UP && !this.getsOut2) {
            this.outing = null;
            this.getsOut2 = true;
            this.sentOffIn = ErrandWorld.age(who) - 20;
        }
        sh.window(this.outing == null ? null : this.outing.window);
        if (p.step2 != OwnMine.Step.UP) {
            this.higherAll = Integer.MAX_VALUE;
            this.withoutLifts = 0;
        }
        if (p.step2 != OwnMine.Step.DOWN) {
            this.offFromAngryWhereTo = null;
        } else if (this.offFromAngry(who, world3, sh, p)) {
            return;
        }
        if (this.listen(who, world3)) {
            return;
        }
        advance(who, world3, sh, p, mines2 != null);
    }

    final boolean go2(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip && who.goalsMove() != null;
    }

    @Override void stands2(BoryaEntity who) {
        if (this.go2(who)) {
            who.stop();
        }

        this.trip = -1;
        this.go2 = null;
    }

    final void go(BoryaEntity who, P whereTo, boolean onFoot) {
        boolean thereTo = whereTo.equals(this.go2);
        if (!thereTo) {
            this.notSteppedTo = 0;
        }

        if (!thereTo || !this.go2(who) || ErrandWorld.age(who) - this.sentOffIn > 300) {
            if (!thereTo || ErrandWorld.age(who) - this.sentOffIn >= 20) {
                if (thereTo) {
                    this.notSteppedTo++;
                }

                who.onFoot(onFoot && this.notSteppedTo < 3);
                if (send(who, whereTo)) {
                    if (!thereTo) {
                        OwnMine sh = who.ownMine();
                        McFriend.LOGGER
                            .info(
                                "Боря: своя шахта — иду ({}) к {}, я в {}, на ступени {} из {}, низ {}",
                                new Object[]{
                                    this.what,
                                    whereTo,
                                    feet(who),
                                    sh.whereI(who),
                                    sh.step().size(),
                                    sh.exists() ? sh.lower() : "—"
                                }
                            );
                    }

                    this.trip = who.trip();
                    this.go2 = freeze(whereTo);
                    this.sentOffIn = ErrandWorld.age(who);
                }
            }
        }
    }

    final void emergencyExit(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p, P there, boolean climbs) {
        if (!this.straightStairs(who, world3, sh, p) && !climbs && ErrandWorld.age(who) - this.sentOffIn >= 20) {
            who.onFoot(false);
            if (who.choiceUp()) {
                this.trip = who.trip();
                this.sentOffIn = ErrandWorld.age(who);
            }
        }

        if (!climbs && !p.reportedBlockedExit) {
            p.reportedBlockedExit = true;
            who.bubble().say2("Пока не вижу безопасного выхода. Добыча при мне.");
        }
        waitsPickaxe(who, p, there);
    }

    private void waitsPickaxe(BoryaEntity who, OwnMine.Expedition p, P there) {
        boolean hasTool = who.existsPickaxe();
        AscentWatch.Tool signal = ascent.tool(p.began, ErrandWorld.age(who), hasTool, go2(who));
        if (signal == AscentWatch.Tool.RESUMED) {
            McFriend.LOGGER.info("Боря: своя шахта — кирка есть, выбираюсь дальше; я в {}", there);
        }
        if (signal != AscentWatch.Tool.ASK && signal != AscentWatch.Tool.WAIT) return;
        this.what = "ждёт кирку: без неё наверх не выбраться";
        if (signal == AscentWatch.Tool.ASK && Remark.say2(who, Lines.MINE_GIVE_PICKAXE, null,
                Collections.emptySet(), Collections.emptySet(), Collections.singletonMap("кирка", Pickaxe.whichCan()))) {
            ascent.asked();
            McFriend.LOGGER.info("Боря: своя шахта — без кирки наверх не выбраться: прошу у тебя ({})", Pickaxe.whichCan());
        }
    }

    private boolean straightStairs(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p) {
        if (!who.existsPickaxe() || this.straightFailures >= STRAIGHT_FAILURES) {
            return false;
        }

        P there = feet(who);
        // В прыжке и в падении blockPosition() не клетка, с которой строится ступень: считаем только с земли.
        boolean onGround = stable(who);
        AscentWatch.Progress progress = ascent.track(ErrandWorld.age(who), height(there), onGround);
        if (progress != AscentWatch.Progress.CONTINUE) {
            straightStep = null;
            straightFrom = null;
            if (progress != AscentWatch.Progress.RESET) {
                stands2(who);
                McFriend.LOGGER.info("Боря: своя шахта — 30 с без подъёма на прямой лестнице, я в {}", there);
                if (progress == AscentWatch.Progress.ABANDON) {
                    straightFailures = STRAIGHT_FAILURES;
                    return false;
                }
                if (straightSide != null) straightSide = right(straightSide);
            }
        }

        if (this.straightStep != null && onGround) {
            if (there.equals(this.straightStep) || who.whereStands().equals(this.straightStep)) {
                this.straightStep = null;
                this.straightFrom = null;
            } else if (!close(there, this.straightFrom)) {
                McFriend.LOGGER
                    .info(
                        "Боря: своя шахта — прямая лестница: сошёл со ступени {}, не встав на {}: считаю ступень заново; я в {}",
                        new Object[]{this.straightFrom, this.straightStep, there}
                    );
                this.straightStep = null;
                this.straightFrom = null;
            }
        }

        if (this.straightStep != null) {
            Tier resultCode = this.ready(who, world3, sh, p, this.straightFrom, this.straightStep, true);
            if (resultCode != Tier.CANNOT) {
                return this.straightGoes(who, this.straightStep, resultCode);
            }

            McFriend.LOGGER
                .info(
                    "Боря: своя шахта — прямая лестница: ступень {} не сделать, {} в {}: ищу другую",
                    new Object[]{this.straightStep, badWhySo, badWhere}
                );
            this.straightStep = null;
            this.straightFrom = null;
        }

        if (!onGround) {
            // Ступени нет, а он в воздухе: ждём приземления, иначе ступень считается на блок выше.
            return true;
        }

        if (this.straightSide == null) {
            HomeMemory.Home home = who.home().home();
            if (home != null) {
                double dx = home.x() - who.getX();
                double dz = home.z() - who.getZ();
                this.straightSide = Math.abs(dx) >= Math.abs(dz)
                    ? compass(dx >= 0 ? 1 : -1, 0) : compass(0, dz >= 0 ? 1 : -1);
            } else {
                this.straightSide = facing(who);
            }
        }

        for (int attempt = 0; attempt < 4; attempt++) {
            D d3 = AscentWatch.direction(straightSide, attempt, this::right);
            P TRACK = aboveStep(there, d3);
            Tier resultCode = this.ready(who, world3, sh, p, there, TRACK, true);
            if (resultCode != Tier.CANNOT) {
                this.straightSide = d3;
                this.straightStep = freeze(TRACK);
                this.straightFrom = freeze(there);
                return this.straightGoes(who, TRACK, resultCode);
            }
        }

        this.straightFailures++;
        return false;
    }

    private boolean straightGoes(BoryaEntity who, P TRACK, Tier resultCode) {
        this.straightFailures = 0;
        if (resultCode == Tier.WORK) {
            this.what = "копает прямую лестницу наверх";
            return true;
        }

        this.what = "поднимается по лестнице наверх";
        // Ходок мог сказать «дошёл», а на ступень не встал: шлём снова, но не каждый тик.
        boolean goesThere = who.trip() == this.trip && TRACK.equals(who.goalsMove());
        boolean justStopped = who.goalsMove() == null && ErrandWorld.age(who) - this.sentOffIn < 10;
        if (!goesThere && !justStopped) {
            who.onFoot(true);
            who.building3(true);
            who.swimming(true);
            sendExact(who, TRACK);
            this.trip = who.trip();
            this.sentOffIn = ErrandWorld.age(who);
        }

        return true;
    }

    abstract boolean mines(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p);
    abstract void outing(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p);
    abstract boolean storey(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p, int belt, int onPrepStep);
    abstract boolean inCave(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p);
    abstract boolean towardLadder(BoryaEntity who, W world3, OwnMine sh);
    abstract boolean repairs(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p, int offFrom, int toward);
    abstract void digTier(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p);
    abstract boolean repairsFloor(BoryaEntity who, W world3, OwnMine sh);
    abstract boolean passage2(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p);

    abstract P step(OwnMine mine, int index);
    abstract P platform(OwnMine mine, int belt);
    abstract boolean onRoute(OwnMine mine, P pos);
    abstract boolean atEntrance(BoryaEntity who, W world, OwnMine sh);
    abstract boolean sky(W world, P pos);
    abstract int ground(W world, P pos);
    abstract P rim(W world, P pos);
    abstract P intactStep(BoryaEntity who, W world, OwnMine mine);
    abstract boolean climb(BoryaEntity who, P edge);

    private P towardEdgeFromWhere;
    private int towardEdgeStands;
    private boolean pitWillSay;

    @Override void down(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p) {
        if (!sh.exists()) {
            p.step2 = OwnMine.Step.PLACE;
        } else if (this.mines(who, world3, sh, p)) {
            this.alongLadder = false;
        } else if (this.outing != null) {
            this.alongLadder = false;
            this.outing(who, world3, sh, p);
        } else {
            int ya = sh.whereI(who);
            int storey = this.onPrepFloorN >= 0 ? this.onPrepFloorN : (ya < 0 ? sh.storeyWhere(who) : -1);
            if (storey >= 0 && this.storey(who, world3, sh, p, storey, ya)) {
                this.alongLadder = false;
            } else if (ya < 0) {
                this.brokeLoose(who);
                if (this.towardLadder(who, world3, sh)) {
                    this.home2(who, world3, sh, p, "до шахты не дойти");
                }
            } else {
                this.getsOut2 = false;
                this.towardStep = null;
                if (ya != this.inspectsOnPrep) {
                    this.inspectsOnPrep = ya;
                    if (this.inCave(who, world3, sh, p)) {
                        return;
                    }
                }

                P tier = step(sh, ya);
                int belt = OwnMine.belt(height(tier));
                p.againCarryDown(belt);
                boolean end = ya == sh.step().size() - 1 && (height(tier) <= OwnMine.BOTTOM || this.springy);
                if (p.must(belt) && (OwnMine.heightFloorN(belt, height(tier)) || end)) {
                    OwnMine.Storey eh = sh.storey(belt);
                    boolean newName = !eh.began()
                        ? height(tier) == OwnMine.FLOOR_N[belt] || end
                        : !eh.platform().equals(tier)
                            && eh.next() == null
                            && (belt == 2 ? height(tier) > eh.platform().getY() : height(tier) < eh.platform().getY());
                    if (newName) {
                        int along = ya > 0 ? Route.sides(sh.step().get(ya - 1), sh.step().get(ya)) : 0;
                        sh.beganStorey(belt, sh.step().get(ya), Math.max(0, along));
                        this.storeyPassed[belt] = false;
                        McFriend.LOGGER
                            .info(
                                "Боря: своя шахта — начинаю этаж пояса {} на высоте {} от площадки {}",
                                new Object[]{belt + 1, height(tier), tier}
                            );
                    }

                    if (eh.began() && eh.platform().equals(tier) && !this.storeyPassed[belt]) {
                        if (eh.next() != null) {
                            this.onPrepFloorN = belt;
                            this.empty = 0;
                            return;
                        }

                        this.storeyPassed[belt] = true;
                    }
                }

                int lower = sh.step().size() - 1;
                if (ya < lower) {
                    if (ya > this.steppedToTo) {
                        this.steppedToTo = ya;
                        this.breakdowns = 0;
                        this.task2(who);
                    }

                    if (!this.repairs(who, world3, sh, p, ya, ya + 1)) {
                        this.what = "спускается";
                        this.alongLadder = true;
                        this.go(who, step(sh, Math.min(lower, ya + 6)), this.breakdowns < 2);
                        if (this.notSteppedTo >= 6 || this.breakdowns >= 6) {
                            this.home2(who, world3, sh, p, "лестницу завалило");
                        }
                    }
                } else if (sh.lower().getY() > OwnMine.BOTTOM && !this.springy) {
                    this.digTier(who, world3, sh, p);
                } else {
                    int last = OwnMine.belt(sh.lower().getY());
                    OwnMine.Storey lower2 = sh.storey(last);
                    if (p.must(last) && lower2.began() && lower2.next() == null) {
                        int higher = lower2.platform().getY() + 5;
                        int toward = -1;

                        for (int i = sh.step().size() - 1; i >= 0 && OwnMine.belt(higher) == last && higher <= sh.lower().getY() + 20; i--) {
                            if (sh.step().get(i).getY() == higher) {
                                toward = i;
                                break;
                            }
                        }

                        if (toward >= 0) {
                            this.what = "поднимается на этаж выше";
                            this.go(who, step(sh, toward), true);
                            return;
                        }
                    }

                    this.home2(who, world3, sh, p, this.springy ? "лестница упёрлась" : "дно");
                }
            }
        }
    }

    @Override void up(BoryaEntity who, W world3, OwnMine sh, OwnMine.Expedition p) {
        int storey;
        if (this.outing != null) {
            this.outing.back = true;
            this.outing(who, world3, sh, p);
            return;
        }
        this.what = "поднимается из шахты";
        if (!sh.exists()) {
            p.step2 = OwnMine.Step.FROM_GIVE;
            return;
        }
        int ya = sh.whereI(who);
        if (ya == 0 || atEntrance(who, world3, sh)) {
            p.step2 = OwnMine.Step.FROM_GIVE;
            this.getsOut2 = false;
            McFriend.LOGGER.info("Боря: своя шахта — вышел наверх в {}", feet(who));
            return;
        }
        if (!this.getsOut2 && this.mines2 == null && this.repairsFloor(who, world3, sh)) {
            return;
        }
        if (this.getsOut2) {
            P there = feet(who);
            boolean sky = sky(world3, there);
            int ground = sky ? ground(world3, there) : 0;
            boolean onPrepGround = sky && (HimselfIntoMine.UP_ALONG_OLD || (double)ground - who.getY() <= 0.5);
            if (!onPrepGround && this.passage2(who, world3, sh, p)) {
                return;
            }
            boolean climbs = this.go2(who);
            if (sky) {
                P edge;
                int toGround = ground - height(there);
                if (!onPrepGround && climbs) {
                    if (!this.pitWillSay) {
                        this.pitWillSay = true;
                        McFriend.LOGGER.info("Боря: своя шахта — над головой небо, а лаз не докопан (до земли {} бл): лезу дальше; я в {}", toGround, there);
                    }
                    return;
                }
                edge = onPrepGround || this.towardEdgeStands >= 5 ? null : rim(world3, there);
                if (edge == null) {
                    p.step2 = OwnMine.Step.FROM_GIVE;
                    this.getsOut2 = false;
                    this.towardEdgeFromWhere = null;
                    this.towardEdgeStands = 0;
                    this.pitWillSay = false;
                    McFriend.LOGGER.info("Боря: своя шахта — выбрался наверх не по лестнице, в {}; до земли тут {} бл, ходок {}{}", new Object[]{there, Math.max(0, toGround), climbs ? "ещё лез" : "встал", onPrepGround ? "" : ", края рядом нет или не взять"});
                    return;
                }
                if (ErrandWorld.age(who) - this.sentOffIn >= 20) {
                    who.onFoot(false);
                    this.towardEdgeStands = there.equals(this.towardEdgeFromWhere) ? this.towardEdgeStands + 1 : 0;
                    this.towardEdgeFromWhere = there;
                    if (climb(who, edge)) {
                        this.trip = who.trip();
                        this.sentOffIn = ErrandWorld.age(who);
                        McFriend.LOGGER.info("Боря: своя шахта — лаз не докопан: над головой небо, а до земли {} бл — долезаю до края {}; я в {}, раз с этого места {}", new Object[]{toGround, edge, there, this.towardEdgeStands + 1});
                    }
                }
                return;
            }
            this.towardEdgeFromWhere = null;
            this.towardEdgeStands = 0;
            this.pitWillSay = false;
            emergencyExit(who, world3, sh, p, there, climbs);
            return;
        }
        storey = ya < 0 ? sh.storeyWhere(who) : -1;
        if (storey >= 0 && sh.storey(storey).began()) {
            this.alongLadder = false;
            this.go(who, platform(sh, storey), true);
        } else if (ya < 0) {
            this.brokeLoose(who);
            if (this.towardStep == null || !onRoute(sh, this.towardStep)) {
                this.towardStep = intactStep(who, world3, sh);
            }
            this.go(who, this.towardStep, false);
        } else {
            this.towardStep = null;
            if (this.steppedToTo < 0 || ya < this.steppedToTo) {
                this.steppedToTo = ya;
                this.breakdowns = 0;
            }
            if (ya < this.higherAll) {
                this.higherAll = ya;
                this.withoutLifts = 0;
            }
            if (!HimselfIntoMine.WITHOUT_GUARDS_LIFTS && ++this.withoutLifts > 600) {
                McFriend.LOGGER.info("Боря: своя шахта — {} с иду по своей лестнице, а выше ступени {} не поднялся: выбираюсь сам; я в {}", new Object[]{30, this.higherAll, feet(who)});
                McFriend.LOGGER.info("Боря: своя шахта — что вокруг (сторож подъёма): {}", HimselfIntoMine.around(MinePort.server(who), who, sh));
                this.withoutLifts = 0;
                this.getsOut2 = true;
                this.towardStep = null;
                this.notSteppedTo = 0;
                this.breakdowns = 0;
                this.alongLadder = false;
                this.stands2(who);
                return;
            }
            if (this.repairs(who, world3, sh, p, ya, ya - 1)) {
                return;
            }
            this.alongLadder = true;
            this.go(who, step(sh, Math.max(0, ya - 6)), this.breakdowns < 2);
        }
        if (this.notSteppedTo >= (ya < 0 && storey < 0 ? 3 : 6) || this.breakdowns >= 6) {
            McFriend.LOGGER.info("Боря: своя шахта — по лестнице наверх не пройти, выбираюсь сам; я в {}", feet(who));
            McFriend.LOGGER.info("Боря: своя шахта — что вокруг (не пройти): {}", HimselfIntoMine.around(MinePort.server(who), who, sh));
            who.bubble().say2("По лестнице не пройти. Ищу другой выход.");
            this.getsOut2 = true;
            this.towardStep = null;
            this.notSteppedTo = 0;
            this.breakdowns = 0;
            this.alongLadder = false;
            this.stands2(who);
        }
    }

    final void brokeLoose(BoryaEntity who) {
        if (this.alongLadder) {
            this.alongLadder = false;
            this.breakdowns++;
            McFriend.LOGGER.info("Боря: своя шахта — сошёл с лестницы, не дойдя ({} раз подряд); я в {}", this.breakdowns, feet(who));
        }
    }

    final void movedOver(BoryaEntity who, P where, String whySo) {
        McFriend.LOGGER.info("Боря: своя шахта — ступень не выкопать, {} в {}: ищу трассу заново", whySo, where);
        this.plan.clear();
    }

    final void passageAnew(BoryaEntity who, P where, String whySo) {
        this.passage.clear();
        this.passageSearching = null;
        this.stands2(who);
        this.passageFailures++;
        McFriend.LOGGER
            .info(
                "Боря: своя шахта — лаз наверх заново ({} раз подряд): {} в {}; я в {}",
                new Object[]{this.passageFailures, whySo, where == null ? "—" : where, feet(who)}
            );
        if (this.passageFailures >= 4) {
            this.passageFailures = 0;
            this.passageNotEarly = ErrandWorld.age(who) + 200;
        }
    }
}
