package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.debug.FromWhere;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;

/** Threat response, shelter transitions and cleanup across all game versions. */
public abstract class Retreat<M, P, V, U, W> implements Task {
    static final int RANK = 55;
    static final double DANGEROUS_NEAREST = 16.0;
    static final double BACKS_AWAY = 20.0;
    static final double BACKS_AWAY_TO = 22.0;
    static final double RUN = 10.0;
    static final double TOWARD_YOU_DAT = 32.0;
    static final double HOME = 100.0;
    static final double HOME_SELF = 30.0;
    public static double homeSelfConduct = 30.0;
    public static double homeSelf = 100.0;
    static final int YOU_RUN = 20;
    static final double YOU_RUN_STEP = 2.4;
    static final int ON_PREP_MOAN = 25;
    static final int HOME_LOOK = 50;
    static final double MOAN_CORNER = 70.0;
    static final int HOME_FAR = 12;
    static final double SHOUTED_NEAREST = 7.0;
    static final int THERE_WAIT = 40;
    static final int THERE_RECENTLY = 100;
    static final double FROM_DIG_NEAREST = 8.0;
    static final int LEFT_PLACE_GO = 100;
    static final int BY_KNOW_ANGRY = 10;
    static final double LEAVE_OFF_FROM_BURROW = 10.0;
    static final double NEARBY_WITH_BY_YOU = 8.0;
    static final int LOOK = 30;
    static final int SURPRISE = 12;
    static final int LOOKED_AROUND = 30;
    static final int WATCHED_UNTIL = 6;
    static final double RUN_AT_ONCE_NOW = 8.0;
    static final double CLOSE = 3.0;
    static final int BACKS_AWAY_TICK = 200;
    static final int QUIET = 200;
    static final double BEHIND_BACK_N = 2.0;
    static final int BEHIND_BACK_N_HEIGHT = 1;
    static final double STEPPED_TO = 1.6;
    static final double LAGGED = 3.0;
    static final int CALM = 40;
    static final int CALM_KILLED = 20;
    static final int BEHIND_BACK_N_SAY = 100;
    static final int AWAY = 14;
    static final double[] AWAY_FAN = new double[]{0.0, 0.5, -0.5, 1.0, -1.0, 1.5, -1.5, 2.0, -2.0};
    static final int AWAY_HEIGHT = 8;
    static final int AWAY_THINKS = 10;
    static final int AWAY_THINKS_TO = 80;
    static final double PILLAR_BREAKAWAY = 8.0;
    static final int HOME_NOT_TRUSTS = 1200;
    static final int HOME_TICK = 600;
    static final int DOOR_TICK = 200;
    static final double BY_DOOR = 1.6;
    static final double BY_DOOR_ALMOST = 2.2;
    static final int FLOOD = 10;
    static final int DOOR = 4;
    static final double YOU_BY_DOOR = 2.0;
    static final double ROOM_FAR = 16.0;
    static final int ROOM = 6;
    static final double NOT_PAST = 2.0;
    static final double OVERTOOK = 2.0;
    static final double CREEPER_NEAREST = 8.0;
    static final Set<Step> LISTEN_ON_PREP_RUN = EnumSet.of(Step.TOWARD_YOU_DAT, Step.BEHIND_BACK_N, Step.HOME2, Step.BURROW, Step.AWAY);
    static final double OFF_FROM_CREEPER = 8.0;
    static final int OFF_FROM_CREEPER_TICK = 120;
    static final double SHIELD_OFF_FROM_CREEPER = 6.0;
    static final int SHELTERED_SEARCH = 10;
    static final double ALONG_STEPPED_TO = 4.0;
    static final double LEAVE = 24.0;
    static final int QUIET_EXIT = 100;
    static final int SEND_NOT_OFTEN = 20;
    static final int NOT_PASSED = 3;
    static final int TOWARD_YOU_DAT_CANNOT = 600;
    static final int BEAT_BY_YOU_DAT = 40;
    static final double BY_YOU_DAT = 4.0;
    Step step2 = Step.NO;
    static final Set<Step> HID = EnumSet.of(
        Step.BACKS_AWAY,
        Step.TOWARD_YOU_DAT,
        Step.BEHIND_BACK_N,
        Step.HOME2,
        Step.HOME,
        Step.DOOR,
        Step.IN_ROOM,
        Step.BURROW,
        Step.PILLAR,
        Step.ON_PREP_PILLAR,
        Step.BOX,
        Step.IN_BOX,
        Step.IN_BURROW,
        Step.AWAY,
        Step.OFF_FROM_CREEPER,
        Step.SHELTERED,
        Step.OFF_FROM_SUMMONER
    );
    M mob;
    int tick2;
    int trip = -1;
    P whereTo;
    Burrow burrow;
    boolean burrowUnderGround;
    boolean lying2;
    boolean willSay;
    int arrived = -1;
    String fromWhereStep;
    P acrossPrep;
    boolean withoutGoAround;
    long lookedAroundIn = -1L;
    long lookedAroundIn2;
    M look;
    U behindWhom;
    Set<P> home = Set.of();
    boolean closesDoor;
    ArrayDeque<P[]> room2;
    Foe.Search roomSearching;
    P door;
    P byDoor;
    boolean closes;
    final Set<P> notLeftPlace = new HashSet<>();
    long floodIn;
    boolean hole2;
    P waitBy;
    long calmWith = -1L;
    long awayIn;
    int awayShift;
    long homeNotTrustsTo = Long.MIN_VALUE;
    P[] towardRoom;
    Set<P> hitHome;
    int towardRoomTick;
    long hitHomeIn;
    long towardYouDatCannotTo = Long.MIN_VALUE;
    long sentOffIn = -4611686018427387904L;
    int notSteppedTo;
    boolean driven;
    long burrowAgainIn = -4611686018427387904L;
    boolean backsAwayBehindByYou;
    int pushed;
    long pushedIn = -4611686018427387904L;
    long moanWas = Long.MIN_VALUE;
    List<P> opening;
    V homeWhereTo;
    long homeTo;
    V youWas;
    long youWasIn;
    long youRunWith = -1L;
    boolean selfHome;
    boolean roomChoice;
    boolean towardBurrowWent;
    boolean towardBurrowAlongSteppedTo;
    boolean shoutedThere;
    boolean shoutedHeThere;
    long nearestWith = -1L;
    long shoutedThereIn = -4611686018427387904L;
    boolean atYouDat;
    boolean sayBurrowed;
    boolean burrowedWillSay;
    long wentIn = -4611686018427387904L;
    Pillar pillar2;
    Bunker box;
    static final double BOX_NOT_NEAREST = 1.5;
    static final double BY_BOX = 16.0;
    boolean sayNoticed;
    static final int SAY_NOT_LATER = 15;
    static final int LOOKED_AROUND_EVERY = 50;
    static final int LOOKED_AROUND_ON_PREP = 10;
    static final double GO_AROUND = 2.0;
    static final double GO_AROUND_FROM_THE_SIDE = 3.0;
    static final double RAN_TO = 6.0;
    static final double PRESSED_TO = 1.0;
    static final double PLACE_DROVE_OFF = 1.0;
    static final double PLACE_STEPPED_TO = 0.5;
    static final double ARROW_TO_YOU_DAT = 8.0;

    Foe.Search searching;
    static final double BY_PILLAR = 4.0;
    float sidesInBurrow;
    int sidesInBurrowTo;
    int inBurrowWas = -1000;
    static final int BURROW_AGAIN = 100;
    static final int UNREACHED_IN_BURROW = 900;
    static final double ANGRY_ON_PREP_APPROACH = 8.0;
    static final double DRIVEN_NEAREST = 4.0;
    static final double SUMMONER_TOOK_OUT = 22.0;
    static final double SUMMONER_FAR = 26.0;
    static final double SUMMONER_NOT_FAR = 42.0;
    static final double SUMMONER_FORGETS = 48.0;
    double offFromSummonerFar = 26.0;
    int offFromSummonerHit;
    static final double FROM_THE_SIDE = 2.0;
    static final double STANDS_NEARBY = 3.0;
    static final double YOU_GO = 0.04;
    V conductWas;
    long conductWasIn;
    V conductWent;
    static final double NOT_THERE_TO = 16.0;
    static final double CONDUCT_RUN = 6.0;
    double toHomeAtFirst = -1.0;
    boolean notThereToWillSay;
    HomeMemory.Home homeConduct;
    long conductWith;
    boolean askedAgain;
    boolean atOnceNowGo;
    static final int ALONG_ROAD_NOT_EARLY = 600;
    static final double BY_HOME = 24.0;
    static final int BRAWL = 100;


    private static Foe active(BoryaEntity who) {
        Task active = who.tasks().current();
        return active instanceof Foe ? (Foe) active : null;
    }

    private static boolean activeStep(BoryaEntity who, Step step) {
        Foe current = active(who);
        return current != null && current.step2 == step;
    }

    public static boolean lying(BoryaEntity who) {
        Foe current = active(who);
        return current != null && current.lying2;
    }

    public static boolean sidHome(BoryaEntity who) { return activeStep(who, Step.HOME); }
    public static boolean runTowardYou(BoryaEntity who) { return activeStep(who, Step.TOWARD_YOU_DAT); }
    static boolean behindBackN(BoryaEntity who) { return activeStep(who, Step.BEHIND_BACK_N); }

    static boolean driven(BoryaEntity who) {
        Foe current = active(who);
        return current != null && current.driven;
    }

    public static boolean inBurrow(BoryaEntity who) {
        return activeStep(who, Step.IN_BURROW) || activeStep(who, Step.IN_BOX);
    }

    public static boolean lookOnPrepAngry(BoryaEntity who) {
        return activeStep(who, Step.LOOK) || activeStep(who, Step.LOOKED_AROUND);
    }

    public static boolean hitNotKnocksOff(BoryaEntity who) {
        Task current = who.tasks().current();
        if (current instanceof Fight && ((Fight)current).toDeaths()) return true;
        if (!(current instanceof Foe)) return false;
        Foe task = (Foe)current;
        return task.driven || task.step2 == Step.TOWARD_YOU_DAT || task.go2(who)
            && (task.step2 == Step.HOME2 || task.step2 == Step.AWAY || task.step2 == Step.OFF_FROM_CREEPER);
    }

    static boolean mayFightAfterLook(BoryaEntity who, boolean immediate, java.util.function.BooleanSupplier noticed) {
        if (immediate) return true;
        Foe task = active(who);
        if (task == null) return noticed.getAsBoolean();
        return task.step2 != Step.LOOK && task.step2 != Step.LOOKED_AROUND || task.watchedUntil(who, 1);
    }
    static int calm(BoryaEntity who) {
        return who.enemy().killedLast() ? 20 : 40;
    }
    static boolean quietNearby(BoryaEntity who) {
        Enemies enemy = who.enemy();
        return enemy.aim(who) == null && enemy.nearest2(who, 16.0) == null && enemy.quiet() >= 100L;
    }
    static boolean angryByBox(BoryaEntity who) {
        return who.enemy().reaches(who, 16.0);
    }
    static boolean homeWhole(HomeMemory.Home home) {
        return home != null && (home.chance() > 0.0 || home.spendsNight());
    }
    static double toHome(BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        return home == null ? Double.MAX_VALUE : Math.hypot(who.getX() - home.x(), who.getZ() - home.z());
    }
    public static boolean nearbyDangerous(BoryaEntity who) {
        Enemies enemy = who.enemy();
        return who.tasks().current() instanceof Foe || enemy.aim(who) != null || enemy.nearest2(who, 16.0) != null;
    }

    public boolean conduct2() {
        return this.step2 == Step.CONDUCT;
    }

    public String name() {
        return "враг атакует";
    }

    public int rank() {
        return 55;
    }

    public String doing() {
        return this.step2.label;
    }

    public boolean claims(BoryaEntity who) {
        if (server(who) == null || !who.isAlive() || who.perished() || who.isSleeping()) {
            return false;
        } else if (!who.burrowOpens().isEmpty() && !who.faintSaved()) {
            return true;
        } else if (who.conduct() != BoryaEntity.SeeOff.NO) {
            return true;
        } else if (this.pillar2 != null && this.pillar2.onPrepPillar2(who)) {
            return true;
        } else if (this.box != null && this.box.onPrepPlace(who)) {
            return true;
        } else {
            EnemyMemory<M, V> enemy = memory(who);
            if (who.inPathHome()) {
                return enemy.hisses(who, 8.0) != null || summonerThreat(who) != null || who.wounded() && enemy.nearest2(who, 16.0) != null;
            } else if (enemy.hisses(who, 8.0) == null && summonerThreat(who) == null && attacker(who) == null && (!who.wounded() || enemy.nearest2(who, 16.0) == null)) {
                return Follow.onPrepMove(who)
                    ? false
                    : enemy.newName(who) != null
                        || enemy.heard(who) != null && !Underground.listenSelf(who) && !HimselfIntoMine.listenSelf(who)
                        || backAwayFrom(who) != null;
            } else {
                return true;
            }
        }
    }

    public void begin(BoryaEntity who) {
        this.reset();
        if (time(who) - this.wentIn > 200L) {
            this.burrowedWillSay = false;
        }

        if (this.box != null) {
            if (this.box.onPrepPlace(who)) {
                this.mob = memory(who).aim(who);
                this.sayBurrowed = true;
                this.onPrepStep(Step.BOX);
                return;
            }

            McFriend.LOGGER.info("Боря: сбили с места — коробку бросаю");
            this.box = null;
        }

        if (!who.burrowOpens().isEmpty()) {
            McFriend.LOGGER.info("Боря: перезашли — сижу в норе дальше");
            this.lieDown(who);
            this.onPrepStep(who.burrowStands() ? Step.IN_BOX : Step.IN_BURROW);
        } else {
            if (this.pillar2 != null) {
                if (this.pillar2.onPrepPillar2(who)) {
                    this.mob = memory(who).aim(who);
                    this.onPrepStep(this.pillar2.ready() ? Step.ON_PREP_PILLAR : Step.PILLAR);
                    return;
                }

                McFriend.LOGGER.info("Боря: сбили со столба — бросаю его");
                this.pillar2 = null;
            }

            if (this.hitHome == null || !this.afterHitHome(who)) {
                if (who.conduct() == BoryaEntity.SeeOff.ASKED) {
                    this.onPrepStep(Step.ASKED);
                    if (this.askedAgain) {
                        this.askedAgain = false;
                        McFriend.LOGGER.info("Боря: опасность кончилась — прошу снова");
                        Remark.say2(who, who.home().home() != null ? Lines.FIGHT_CONDUCT_AGAIN : Lines.FIGHT_WITH_BY_YOU_AGAIN, this);
                    }
                } else if (who.conduct() == BoryaEntity.SeeOff.CONDUCT) {
                    this.conduct2(who);
                } else {
                    respond(who, true);
                }
            }
        }
    }

    final boolean runIf(BoryaEntity who) {
        return respond(who, false);
    }

    /** At first sight we can pause to look. During flight only urgent threats change the route. */
    private boolean respond(BoryaEntity who, boolean initial) {
        EnemyMemory<M, V> enemy = memory(who);
        M creeper = enemy.hisses(who, 8.0);
        if (creeper != null) {
            if (!initial) who.sneaks(false);
            offFromCreeper(who, creeper);
            return true;
        }
        M summoner = summonerThreat(who);
        if (summoner != null) {
            if (!initial) who.sneaks(false);
            enemy.noticed(summoner);
            offFromSummoner(who, summoner);
            return true;
        }
        M aim = attacker(who);
        if (aim != null) {
            if (initial && !enemy.noticed2(aim) && !immediate(who, aim)) {
                if (enemy.saw2(aim)) noticed(who, aim);
                else lookedAround2(who, aim);
            } else {
                if (!initial) who.sneaks(false);
                enemy.noticed(aim);
                flee(who, aim, false);
            }
            return true;
        }
        M nearby = who.wounded() ? enemy.nearest2(who, 16.0) : null;
        if (nearby != null) {
            if (!initial) who.sneaks(false);
            enemy.noticed(nearby);
            flee(who, nearby, true);
            return true;
        }
        if (!initial) return false;
        M seen = enemy.newName(who);
        if (seen != null) {
            noticed(who, seen);
            return true;
        }
        M heard = enemy.heard(who);
        if (heard != null) {
            lookedAround2(who, heard);
            return true;
        }
        M close = backAwayFrom(who);
        if (close == null) return false;
        backsAway2(who, close);
        return true;
    }

    public void tick(BoryaEntity who) {
        if (this.step2 != Step.NO && server(who) != null) {
            W world3 = server(who);
            this.wentIn = time(who);
            if (!this.thunder(who, world3)) {
                this.tick2++;
                if (HID.contains(this.step2)) {
                    who.eyes().fight(16);
                }

                if (!this.shieldOffFromCreeper(who)) {
                    if (LISTEN_ON_PREP_RUN.contains(this.step2)) {
                        M creeper = memory(who).hisses(who, 8.0);
                        if (creeper != null) {
                            who.sneaks(false);
                            this.offFromCreeper(who, creeper);
                            return;
                        }
                    }

                    who.runOffFromAngry(this.run2(who));
                    this.lookedAroundOnPrepRun(who);
                    who.closesBehindSelf(this.step2 == Step.HOME2 || this.step2 == Step.IN_ROOM);
                    switch (this.step2) {
                        case LOOK:
                            this.look(who);
                            break;
                        case LOOKED_AROUND:
                            this.lookedAround(who);
                            break;
                        case BACKS_AWAY:
                            this.backsAway(who);
                            break;
                        case TOWARD_YOU_DAT:
                        case BEHIND_BACK_N:
                            this.byYouDat(who);
                            break;
                        case HOME2:
                            this.runHome(who);
                            break;
                        case HOME:
                            this.home2(who);
                            break;
                        case DOOR:
                            this.towardDoor(who);
                            break;
                        case IN_ROOM:
                            this.inRoom(who);
                            break;
                        case BURROW:
                            this.hid(who, world3);
                            break;
                        case PILLAR:
                            this.buildingPillar(who, world3);
                            break;
                        case ON_PREP_PILLAR:
                            this.onPrepPillar2(who, world3);
                            break;
                        case CLIMBED_DOWN:
                            this.climbedDown(who, world3);
                            break;
                        case BOX:
                            this.buildingBox(who, world3);
                            break;
                        case IN_BOX:
                        case IN_BURROW:
                            this.inBurrow(who, world3);
                            break;
                        case EXIT:
                            this.exit(who, world3);
                            break;
                        case AWAY:
                            this.byRun(who);
                            break;
                        case OFF_FROM_CREEPER:
                            this.offFromCreeper(who);
                            break;
                        case SHELTERED:
                            this.inSheltered(who);
                            break;
                        case DIGGING_OUT:
                            this.diggingOut(who, world3);
                            break;
                        case LEFT_PLACE_TOWARD_YOU_DAT:
                            this.leftPlaceTowardYou(who);
                            break;
                        case ASKED:
                            this.asked3(who, world3);
                            break;
                        case CONDUCT:
                            this.conduct(who, world3);
                            break;
                        case OFF_FROM_SUMMONER:
                            this.leavingOffFromSummoner(who);
                    }
                }
            }
        }
    }

    public void end(BoryaEntity who) {
        Task who2 = who.tasks().pushesOut();
        who.lowerItShield();
        who.closesBehindSelf(false);
        who.runOffFromAngry(false);
        releaseDoor(who);
        who.swimming(false);
        who.building3(false);
        who.buildingIfNo(false);
        this.acrossPrep = null;
        if (hurtByMob(who)) {
            boolean run2 = this.step2 == Step.IN_ROOM && this.stillRunInRoom(who);
            if (run2 || this.step2 == Step.HOME || this.step2 == Step.DOOR || this.step2 == Step.IN_ROOM) {
                this.towardRoom = run2 ? doorPair() : null;
                this.hitHome = this.home;
                this.towardRoomTick = this.tick2;
                this.hitHomeIn = time(who);
            }
        }

        if (this.go2(who)) {
            who.stop();
        }

        this.freely(who);
        if (who.ordered()) {
            who.conduct(BoryaEntity.SeeOff.NO);
        }

        if (!(who2 instanceof Faint) && !who.burrowOpens().isEmpty() && server(who) != null) {
            clearBurrow(who, server(who));
            who.burrowOpens(List.of());
        }

        if (this.lying2) {
            this.lying2 = false;
            if (!(who2 instanceof Faint) && !(who2 instanceof Fallen)) {
                stand(who);
            }
        }

        this.reset();
    }

    public boolean done(BoryaEntity who) {
        return this.step2 == Step.NO;
    }

    final void reset() {
        this.onPrepStep(Step.NO);
        this.mob = null;
        this.tick2 = 0;
        this.trip = -1;
        this.whereTo = null;
        this.burrow = null;
        this.willSay = false;
        this.arrived = -1;
        this.look = null;
        this.behindWhom = null;
        this.home = Set.of();
        this.calmWith = -1L;
        this.notSteppedTo = 0;
        this.closesDoor = false;
        this.door = null;
        this.byDoor = null;
        this.closes = false;
        this.notLeftPlace.clear();
        this.floodIn = 0L;
        this.searching = null;
        this.room2 = null;
        this.roomSearching = null;
        this.hole2 = false;
        this.waitBy = null;
        this.opening = null;
        this.homeWhereTo = null;
        this.youWas = null;
        this.youRunWith = -1L;
        this.selfHome = false;
        this.roomChoice = false;
        this.sayBurrowed = false;
        this.awayShift = 0;
        this.driven = false;
        this.burrowAgainIn = -4611686018427387904L;
        this.pushed = 0;
        this.pushedIn = -4611686018427387904L;
        this.backsAwayBehindByYou = false;
        this.fromBurrowForgets();
    }

    final void freely(BoryaEntity who) {
        who.runsAway(false);
        who.withoutShovel(false);
        who.sneaks(false);
        who.crouch(false);
        who.hurry(false);
        who.caughtUp(false);
        who.eyes().release2();
    }

    final void ended(BoryaEntity who) {
        if (this.go2(who)) {
            who.stop();
        }

        this.freely(who);
        this.onPrepStep(Step.NO);
        this.burrowedWillSay = false;
        this.driven = false;
    }

    final boolean go2(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    final boolean run2(BoryaEntity who) {
        return (
                this.step2 == Step.TOWARD_YOU_DAT
                    || this.step2 == Step.HOME2
                    || this.step2 == Step.BURROW
                    || this.step2 == Step.AWAY
                    || this.step2 == Step.OFF_FROM_CREEPER
                    || this.step2 == Step.IN_ROOM
                    || this.step2 == Step.OFF_FROM_SUMMONER
            )
            && who.runsAwayNow()
            && this.go2(who);
    }

    final void onPrepStep(Step step2) {
        this.step2 = step2;
        this.fromWhereStep = FromWhere.where();
    }

    public String fromWhere() {
        return this.fromWhereStep;
    }

    final void fromBurrowForgets() {
        this.towardBurrowWent = false;
        this.towardBurrowAlongSteppedTo = false;
        this.shoutedThere = false;
        this.shoutedHeThere = false;
        this.nearestWith = -1L;
    }

    final boolean maySend(BoryaEntity who) {
        return time(who) - this.sentOffIn >= 20L;
    }

    final boolean sentOff2(BoryaEntity who, P goals2) {
        this.whereTo = goals2;
        this.sentOffIn = time(who);
        boolean swimming = this.step2 == Step.CONDUCT && !Tiredness.tired(who);
        who.swimming(swimming);
        if (swimming) {
            who.swimmingTo(time(who) + 40L);
        }

        who.building3(false);
        who.buildingIfNo(this.step2 == Step.TOWARD_YOU_DAT || this.step2 == Step.BEHIND_BACK_N);
        if (send(who, goals2)) {
            this.trip = who.trip();
            return true;
        } else {
            this.trip = -1;
            this.notSteppedTo++;
            return false;
        }
    }

    enum Step {
        LOOK("заметил злого"),
        LOOKED_AROUND("оглянулся на звук"),
        BACKS_AWAY("пятится от злого"),
        TOWARD_YOU_DAT("бежит к тебе"),
        BEHIND_BACK_N("у тебя за спиной"),
        HOME2("бежит домой"),
        HOME("прячется дома"),
        DOOR("закрывает дверь"),
        IN_ROOM("прячется в другой комнате"),
        BURROW("прячется в нору"),
        PILLAR("лезет на столб"),
        ON_PREP_PILLAR("сидит на столбе"),
        CLIMBED_DOWN("слезает со столба"),
        BOX("окапывается"),
        IN_BOX("сидит в коробке"),
        IN_BURROW("сидит в норе"),
        EXIT("выходит из норы"),
        AWAY("убегает"),
        OFF_FROM_CREEPER("убегает от крипера"),
        SHELTERED("прячется от стрел"),
        DIGGING_OUT("выкапывается к тебе"),
        LEFT_PLACE_TOWARD_YOU_DAT("вылез, идёт к тебе"),
        ASKED("просит проводить до дома"),
        CONDUCT("идёт домой с тобой"),
        OFF_FROM_SUMMONER("отходит от вызывателя"),
        NO("");

        final String label;

        Step(String label) {
            this.label = label;
        }
    }

    abstract W server(BoryaEntity who);
    abstract long time(BoryaEntity who);
    abstract EnemyMemory<M, V> memory(BoryaEntity who);
    abstract M summonerThreat(BoryaEntity who);
    abstract M attacker(BoryaEntity who);
    abstract M backAwayFrom(BoryaEntity who);
    abstract boolean immediate(BoryaEntity who, M mob);
    abstract void flee(BoryaEntity who, M mob, boolean wounded);
    abstract void lieDown(BoryaEntity who);
    abstract boolean afterHitHome(BoryaEntity who);
    abstract void conduct2(BoryaEntity who);
    abstract void offFromSummoner(BoryaEntity who, M m);
    abstract void noticed(BoryaEntity who, M m);
    abstract void lookedAround2(BoryaEntity who, M m);
    abstract void backsAway2(BoryaEntity who, M m);
    abstract void releaseDoor(BoryaEntity who);
    abstract boolean hurtByMob(BoryaEntity who);
    abstract P[] doorPair();
    abstract void stand(BoryaEntity who);
    abstract boolean send(BoryaEntity who, P goal);
    abstract void clearBurrow(BoryaEntity who, W world);
    abstract boolean thunder(BoryaEntity who, W world);
    abstract boolean shieldOffFromCreeper(BoryaEntity who);
    abstract void offFromCreeper(BoryaEntity who, M creeper);
    abstract void lookedAroundOnPrepRun(BoryaEntity who);
    abstract void look(BoryaEntity who);
    abstract void lookedAround(BoryaEntity who);
    abstract void backsAway(BoryaEntity who);
    abstract void byYouDat(BoryaEntity who);
    abstract void runHome(BoryaEntity who);
    abstract void home2(BoryaEntity who);
    abstract void towardDoor(BoryaEntity who);
    abstract void inRoom(BoryaEntity who);
    abstract void hid(BoryaEntity who, W world);
    abstract void buildingPillar(BoryaEntity who, W world);
    abstract void onPrepPillar2(BoryaEntity who, W world);
    abstract void climbedDown(BoryaEntity who, W world);
    abstract void buildingBox(BoryaEntity who, W world);
    abstract void inBurrow(BoryaEntity who, W world);
    abstract void exit(BoryaEntity who, W world);
    abstract void byRun(BoryaEntity who);
    abstract void offFromCreeper(BoryaEntity who);
    abstract void inSheltered(BoryaEntity who);
    abstract void diggingOut(BoryaEntity who, W world);
    abstract void leftPlaceTowardYou(BoryaEntity who);
    abstract void asked3(BoryaEntity who, W world);
    abstract void conduct(BoryaEntity who, W world);
    abstract void leavingOffFromSummoner(BoryaEntity who);
    abstract boolean stillRunInRoom(BoryaEntity who);
}
