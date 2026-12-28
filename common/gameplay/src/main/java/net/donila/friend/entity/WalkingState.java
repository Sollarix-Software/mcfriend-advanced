package net.donila.friend.entity;

import net.donila.friend.platform.PositionText;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.debug.TickMeter;
import net.donila.friend.mind.Settings;
import net.donila.friend.move.Danger;
import net.donila.friend.move.Escape;
import net.donila.friend.move.Flood;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Hazard;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Thinker;
import net.donila.friend.move.Walking;
import net.donila.friend.entity.WalkerEntity.Mode;
import net.donila.friend.entity.WalkerEntity.Tally;

/** Shared movement decisions and route state. The concrete entity supplies Minecraft operations. */
public abstract class WalkingState extends WalkerBase {
    WalkingState(WalkerEntity.Spawn spawn) {
        super(spawn.type, spawn.world);
    }

    static final double SPEED_FACTOR = 2.158;
    public static final double SPRINT_FACTOR = 1.3;
    public static final double RUN_SPEED = 0.3606;
    public static final double DEFAULT_SPEED = 0.27738461538461534;
    public static final double WALK_SPEED = 0.3163;
    boolean running;
    static final double ARRIVED = 0.45;
    static final int STUCK_TICKS = 40;
    static final double BRAKE_FROM = 0.9;
    static final double MIN_APPROACH = 0.5;
    static final double ASCEND_REACH = 1.4;
    static final double STILL_BELOW = 0.3;
    static final int SEARCH_COOLDOWN = 10;
    static final int MAX_FRUITLESS = 3;
    static final int MAX_FRUITLESS_AIMED = 12;
    boolean exitSearch;
    boolean upTrip;
    boolean upOrder;
    boolean exitNo;
    Route route = Route.NONE;
    int step;
    int stuck;
    boolean closesBehindSelf;
    boolean doorDoes;
    int turning;
    static final int TURN_TICKS = 6;
    double closest;
    int fruitless;
    int sinceSearch;
    float tailTuck;
    static final double SUNK = 0.3;
    static final float TILT_EASE = 0.25f;
    public static boolean tracing;
    int traced;
    double digProgress;
    int sinceSwing;
    int sinceReport;
    public static final double STEP_HEIGHT = 0.6;
    static final int BAG_SLOTS = 27;
    boolean held;
    Mode mode = Mode.FULL;
    boolean towardGoalsOrder;
    boolean upTowardGoal;
    boolean exactly;
    int feetOrderedTick = Integer.MIN_VALUE;
    final Tally tally = new Tally();
    int digDoesIn = -100;
    static final double RUN_FROM = 10.0;
    static final double DETOUR_LIMIT = 2.0;
    long nearestTick;
    boolean usuallyEmpty;
    protected static final long LONG_NOT_NEAREST = 3600L;
    boolean usuallyExhausted;
    boolean startNOffFromFeet;
    boolean upThen;
    int delaySearching;
    int answerNotEarly;
    int rejoinAt = -1;
    Move missed;
    final Map<Router.Leap, LeapFailure> failures = new HashMap<Router.Leap, LeapFailure>();
    static final int FAILS_TO_BAN = 3;
    static final long BAN_TICKS = 1200L;
    static final double REJOIN_REACH = 8.0;
    static final int SHIFT_MOVE = 8;
    Thinker thinking;
    boolean thinkingRun;
    String thinkingWhy = "";
    boolean thinkingTrial;
    boolean thinkingKeep;
    Route next = Route.NONE;
    static final double AIM_MS = 300.0;
    static final int AIM_TICKS = 2;
    static final int REFRESH_LOG_EVERY = 20;
    int quietRefresh;
    static final double AHEAD_MS = 2000.0;
    UUID orderedBy;
    float searchMillis;
    int searchCells;
    int searchesTotal;
    double searchMillisTotal;
    int waitStockWith = -1;
    static final int WAIT_STOCK = 10;
    int rowsTick = -1000;
    static final int SWIM_DEPTH = 2;
    boolean wasAfloat;
    float swimPitch;
    int leavingTick;
    static final int LEAVING = 20;
    static final double STEP_AWAY = 1.3;
    static final double DOOR_FORGETS = 8.0;
    String label = "";
    int getsOut2;
    int gently;
    long nowhereWhen = -1000L;
    int waitsOut = -1;
    static final int AGAIN_WAIT = 40;
    static final int GENTLY = 30;
    static final int GENTLY_STICKY = 100;
    static final int SWING_TICKS = 6;
    static final double REACH = 3.2;
    boolean laying;
    int layRest;
    static final double THIN = 0.3;
    static final double SNOW = 1.3;
    static final double SMALL_GAS = 0.57;
    static final double DUCK_ROOM = 0.05;
    static final double DUCK_SPEED = 0.08;
    boolean standsNow;
    int standsTick;
    static final double SLIPPERY = 0.61;
    static final int GLIDE_LOOK = 8;
    static final double GLIDE_REACH = 5.0;
    static final double SHARP_TURN = 60.0;
    static final double SOFT_TURN = 25.0;
    static final double SHARP_SPEED = 0.03;
    static final double SOFT_SPEED = 0.1;
    static final int HEAT_EVERY = 4;
    static final int HEAT_AHEAD = 6;
    static final int HEAT_REPLAN = 20;
    Heat heat = Heat.NONE;
    int heatAge = 4;
    boolean fleeing;
    UUID resumeOwner;
    long heatReplanAt = -1000000L;
    boolean heatSameSaid;
    static final int HEAT_SAME = 200;
    public static int goAroundFire;
    long nowhereAt = -1000000L;
    Flood flood = Flood.NONE;
    int floodAge = 4;
    static final int SHORE_BLOCK = 40;
    static final int SHORE_CELL = 6000;
    long shoreSearchIn;
    static final double FROM_WATER_OFF_FROM_ANGRY = 8.0;
    static final double ALARM_N = 10.0;
    static final double FROM_RUNS_NEAREST = 10.0;
    static final double CLOSE_6 = 6.0;
    static final int STOCK_MOVE = 3;
    static final double CUT_NOT_NEAREST = 14.0;
    double angryTo = Double.MAX_VALUE;
    int angryToTick = -1000000;
    static final int THREAT_EVERY = 5;
    static final double CIRCLE_EXIT = 20.0;
    static final double CLOSE = 8.0;
    static final int FROM_RUNS_TO = 22;
    static final int FROM_RUNS_BLOCK = 26;
    static final int FROM_RUNS_CELL = 2500;
    static final int DETOUR_NOT_OFTEN = 10;
    static final int DETOUR_BY_GOALS_NOT_OFTEN = 60;
    static final int FROM_RUNS_NOT_OFTEN = 20;
    boolean detourGo;
    boolean detourToOwn;
    List<Move> detourTail = List.of();
    boolean detourSteppedToWould;
    long detourIn = -1000000L;
    long fromRunsIn = -1000000L;
    boolean shiftNOnPrepMove;
    List<Move> own2 = List.of();
    boolean ownSteppedTo;
    boolean waitOwn;
    public int detour2;
    public int fromRuns2;
    static final double JUMP_VELOCITY = 0.42;
    static final double STRAIGHT_ON = 0.7;
    static final double MIN_LEAP = 0.15;
    static final int MAX_AIR = 40;
    static final double ALIGN = 0.15;
    static final double CENTER_PULL = 0.5;
    static final double CENTER_PACE = 0.2;
    static final double FOOTHOLD = 0.1;
    static final double LEAP_MARGIN = 0.9;
    boolean leaping;
    int airTicks;
    boolean leftGround;
    boolean crashed;
    double launchSpeed;
    boolean braking;
    double leapX;
    double leapZ;
    static final int AIR_SHARE = 3;
    static final double DOWN_BEHIND_TICK = 0.19;
    static final double UP_BEHIND_TICK = 0.15;
    static final int ROUTE_AHEAD = 40;
    static final int MOVE_TICK = 10;
    static final int AIR_STOCK = 30;
    static final int AIR_STRIPE = 20;
    static final int WATER_FAR = 64;
    static final int NOT_SWIM_TO = 1000000;
    static final int SPRINGY_TICK = 20;
    static final int SPRINGY_WAIT = 200;
    boolean dive;
    static final double EYE_UNDER_DOOR = 1.9;
    int bubbleWet;
    static final int BUBBLE_WET = 20;
    boolean toFull;
    double surfacedY;
    int surfacedTick;
    long upCloses;

    private WalkerEntity walker() { return (WalkerEntity)this; }

    public static double ticksPerBlock(double attribute) {
        return Walking.ticksPerBlock(attribute);
    }

    public void closesBehindSelf(boolean must) {
        this.closesBehindSelf = must;
    }

    protected boolean quietGo() {
        return false;
    }

    public void applyDefaultSpeed() {
        walker().applySpeed(true);
    }

    void hold(Move move) {
        walker().hold(Walking.hold(this.route, this.step, move, walker()::icy));
    }

    void hold(boolean want) {
        if (this.held == want) {
            return;
        }
        this.held = want;
        walker().applySpeed(false);
    }

    public Mode mode() {
        return this.mode;
    }

    protected final void cancelRouteSearch() {
        if (this.thinking != null) {
            this.thinking.drop();
            this.thinking = null;
        }
    }

    public void stop() {
        WalkCycle.stop(walker());
    }

    public Route getRoute() {
        return this.route;
    }

    public boolean searchRoad() {
        return this.thinking != null;
    }

    public boolean inJump() {
        return this.leaping;
    }

    public int tickAir() {
        return this.airTicks;
    }

    public int moveRoute() {
        return this.step;
    }

    public boolean run() {
        return this.running;
    }

    public boolean feetInRidesBody() {
        return this.feetOrderedTick >= walker().walkAge() - 1;
    }

    public Tally tally() {
        return this.tally;
    }

    public boolean digNow() {
        return !walker().breaking.isEmpty() || walker().walkAge() - this.digDoesIn <= 1;
    }

    public void digDoes() {
        this.digDoesIn = walker().walkAge();
    }

    public boolean putsNow() {
        return this.laying;
    }

    public int getStep() {
        return this.step;
    }

    public static Moves.Body defaultBody() {
        return WalkerEntity.defaultBody(false);
    }

    public Moves.Body body(boolean run) {
        return walker().body(run ? 0.3606 : 0.3163, run);
    }

    protected boolean spreadAtAll() {
        return Settings.get().lay;
    }

    public static boolean runsFrom(double straight) {
        return Walking.runsFrom(straight);
    }

    protected boolean runsNow() {
        return WalkerEntity.runsFrom(walker().away());
    }

    protected boolean tryHarder(String why) {
        return false;
    }

    protected boolean afterLast() {
        return false;
    }

    protected boolean longAgoNotNearest() {
        return walker().motionTime() - this.nearestTick > 3600L;
    }

    protected boolean usuallyEmpty() {
        return this.usuallyEmpty;
    }

    protected boolean usuallyExhausted() {
        return this.usuallyExhausted;
    }

    protected long nearestTick() {
        return this.nearestTick;
    }

    protected boolean mayRunInstead() {
        return true;
    }

    protected final void onPrepStep(String why) {
        if (!this.running || walker().goal == null || this.fleeing || this.leaping || this.laying || !walker().breaking.isEmpty() || !walker().grounded() || this.rejoinAt >= 0) {
            return;
        }
        McFriend.LOGGER.info(this.label() + "Ходок: НА ШАГ — {}", why);
        walker().begin(false, why, false);
    }

    protected boolean mustReach() {
        return false;
    }

    public static boolean walkFits(Route route, double straight, Moves.Body walking) {
        return Walking.walkFits(route, straight, walking);
    }

    boolean replan() {
        return WalkCycle.replan(walker());
    }

    void begin(boolean run, String why, boolean trial) {
        walker().begin(run, why, trial, false);
    }

    protected boolean getsOutOutward() {
        return walker().exitUp != null || this.upTrip;
    }

    void ponder() {
        if (this.thinking == null || !this.thinking.ready() || walker().walkAge() < this.answerNotEarly) {
            return;
        }
        this.take();
    }

    public void delaySearching(int tick2) {
        this.delaySearching = Math.max(0, tick2);
    }

    void resumeFromHere(int best) {
        walker().begin(running, "возврат на маршрут", false, true, walker().walkCell(), route.target(best));
    }

    void blame(Move move, String why) {
        if (move == null) {
            return;
        }
        Router.Leap leap = new Router.Leap(move.from(), move.to());
        long now = walker().motionTime();
        LeapFailure was = this.failures.get(leap);
        int times = was == null ? 1 : was.times() + 1;
        if (times < 3) {
            this.failures.put(leap, new LeapFailure(times, 0L));
            return;
        }
        this.failures.put(leap, new LeapFailure(times, now + 1200L));
        McFriend.LOGGER.info(this.label() + "Ходок: ХОД ЗАПРЕЩЁН на минуту — {} {} -> {} ({}, попыток {})", new Object[]{move.kind(), PositionText.format(move.from()), PositionText.format(move.to()), why, times});
    }

    Set<Router.Leap> banned() {
        if (this.failures.isEmpty()) {
            return Set.of();
        }
        long now = walker().motionTime();
        HashSet<Router.Leap> live = new HashSet<Router.Leap>();
        this.failures.entrySet().removeIf(seen -> {
            LeapFailure tally = (LeapFailure)seen.getValue();
            if (tally.until() > 0L && tally.until() <= now) {
                return true;
            }
            if (tally.until() > now) {
                live.add((Router.Leap)seen.getKey());
            }
            return false;
        });
        return live;
    }

    static Route withoutUnderOneself(Route found) {
        for (int i = 0; i < found.size(); ++i) {
            Move move2 = found.move(i);
            if (move2.kind() != Move.Kind.DIG || move2.to().getX() != move2.from().getX()
                    || move2.to().getZ() != move2.from().getZ() || move2.to().getY() != move2.from().getY() - 1) continue;
            return new Route(List.copyOf(found.moves().subList(0, i)), false, found.visited(), true, found.clipped());
        }
        return found;
    }

    static Route withoutBuilding(Route found) {
        for (int i = 0; i < found.size(); ++i) {
            if (Moves.placed(found.move(i)) == null) continue;
            return new Route(List.copyOf(found.moves().subList(0, i)), false, found.visited(), true, found.clipped());
        }
        return found;
    }

    void take() {
        Route found = this.thinking.answer();
        double spent = this.thinking.spent();
        int chunks = this.thinking.chunks();
        boolean edged = this.thinking.edged();
        boolean trial = this.thinkingTrial;
        boolean keep = this.thinkingKeep;
        this.thinking = null;
        this.searchMillis = (float)spent;
        this.searchCells = found.visited();
        ++this.searchesTotal;
        this.searchMillisTotal += spent;
        McFriend.LOGGER.info(this.label() + "Ходок: {} {} ({}) — кусок {}, {} ходов, до цели {} бл, {} | клеток {}, {} мс В СТОРОНЕ, кусков мира {}{}", new Object[]{this.mode == Mode.DIRECTION ? "[направление]" : "[полный]", this.thinkingRun ? "БЕГОМ" : "ШАГОМ", this.thinkingWhy, found.isEmpty() ? "нет" : "до " + PositionText.format(found.target(found.size() - 1)), found.size(), String.format("%.0f", walker().away()), found.why(), found.visited(), String.format("%.0f", spent), chunks, (keep ? " (в запас)" : "") + (edged ? " · упёрся в край мира" : "")});
        if (this.rejoinAt >= 0) {
            int back = this.rejoinAt;
            this.rejoinAt = -1;
            if (found.isEmpty()) {
                McFriend.LOGGER.info(this.label() + "Ходок: вернуться на маршрут не вышло — считаю заново");
                this.carryOn("возврат на маршрут не нашёлся");
                return;
            }
            this.route = found.splice(this.route, back + 1);
            this.step = 0;
            this.stuck = 0;
            this.traced = 0;
            McFriend.LOGGER.info(this.label() + "Ходок: вернулся на маршрут — {} ходов дорожки, всего {}", found.size(), this.route.size());
            return;
        }
        if (!keep && !this.mustReach()) {
            this.usuallyEmpty = found.isEmpty();
            this.usuallyExhausted = !found.reached() && found.exhausted();
        }
        if (!found.isEmpty() && !found.reached() && this.mustReach()) {
            McFriend.LOGGER.info(this.label() + "Ходок: кусок в {} ходов до цели не доводит — в последней попытке такой не беру", found.size());
            found = Route.NONE;
        }
        if (!found.reached() && found.exhausted() && walker().body().laying().careful()) {
            found = WalkerEntity.withoutBuilding(found);
        }
        if (!found.reached() && found.exhausted()) {
            found = WalkerEntity.withoutUnderOneself(found);
        }
        if (found.reached() && walker().goal != null && walker().thinkingGoal != null && !walker().thinkingGoal.equals(walker().goal) && walker().exitUp == null) {
            McFriend.LOGGER.info(this.label() + "Ходок: досчитал к прежней цели {}, а цель уже {} — дойду и пойду дальше", PositionText.format(walker().thinkingGoal), PositionText.format(walker().goal));
            found = new Route(found.moves(), false, found.visited(), found.exhausted(), found.clipped());
        }
        if (this.waitOwn) {
            this.waitOwn = false;
            if (!found.isEmpty() && walker().goal != null) {
                this.own2 = found.moves();
                this.ownSteppedTo = found.reached();
                McFriend.LOGGER.info(this.label() + "Ходок: дорога к цели досчитана, пока отбегал ({} ходов), — возвращаюсь на неё", found.size());
                if (this.returnName()) {
                    return;
                }
                walker().begin(true, "от злого", false, true);
                return;
            }
        }
        if (keep) {
            if (this.detourGo) {
                this.detourGo = false;
                if (this.detourToOwn && found.reached() && !found.isEmpty()) {
                    ArrayList<Move> inPlace = new ArrayList<Move>(found.moves());
                    inPlace.addAll(this.detourTail);
                    found = new Route(List.copyOf(inPlace), this.detourSteppedToWould, found.visited(), false, found.clipped());
                } else if (this.detourToOwn && found.reached()) {
                    found = new Route(this.detourTail, this.detourSteppedToWould, found.visited(), false, found.clipped());
                } else if (this.detourToOwn) {
                    found = new Route(found.moves(), false, found.visited(), found.exhausted(), found.clipped());
                }
                this.detourTail = List.of();
            }
            this.next = found;
            return;
        }
        this.route = found;
        this.step = walker().withCellUnderFeet(found);
        this.stuck = 0;
        this.traced = 0;
        if (trial && this.mayRunInstead() && !WalkerEntity.walkFits(this.route, walker().away(), walker().body())) {
            walker().begin(true, "пешком не годится", false);
            return;
        }
        if (this.route.isEmpty()) {
            if (this.tryHarder("дороги нет")) {
                walker().begin(this.thinkingRun, "вторая попытка", false);
                return;
            }
            if (this.afterLast()) {
                this.replan();
                return;
            }
            McFriend.LOGGER.info(this.label() + "Ходок: продолжения нет, стою");
            walker().tell("Отсюда туда дороги нет");
            walker().roadNo(walker().goal);
            this.stop();
            return;
        }
        walker().tell(this.mode == Mode.DIRECTION ? "Иду в сторону %s" : "Иду в %s", PositionText.format(walker().goal));
    }

    public int searchesTotal() {
        return this.searchesTotal;
    }

    public double searchMillisTotal() {
        return this.searchMillisTotal;
    }

    public Route plan() {
        return this.route;
    }

    public int planStep() {
        return this.step;
    }

    public boolean pondering() {
        return this.thinking != null;
    }

    void carryOn(String why) {
        int patience;
        this.tally.recount.merge(why, 1, Integer::sum);
        McFriend.LOGGER.info(this.label() + "Ходок: БРОСАЮ МАРШРУТ — {} | пройдено {} из {}, до цели {} бл", new Object[]{why, this.step, this.route.size(), String.format("%.0f", walker().away())});
        McFriend.LOGGER.info(this.label() + "Ходок: рядом — {}", walker().whoNearby());
        double now = walker().away();
        if (this.next.isEmpty() && this.thinking != null) {
            McFriend.LOGGER.info(this.label() + "Ходок: кусок кончился, продолжение ЕЩЁ СЧИТАЕТСЯ — стою");
        }
        patience = this.mode == Mode.DIRECTION ? 12 : 3;
        if (now < this.closest - 0.5) {
            this.closest = now;
            this.fruitless = 0;
            this.nearestTick = walker().motionTime();
        } else if (++this.fruitless > patience) {
            if (this.tryHarder("ближе не подобраться")) {
                this.fruitless = 0;
                walker().begin(false, "вторая попытка", false);
                return;
            }
            if (this.afterLast()) {
                this.fruitless = 0;
                this.replan();
                return;
            }
            McFriend.LOGGER.info(this.label() + "Ходок: ближе {} блоков не подобраться, стою", String.format("%.0f", now));
            this.stop();
            return;
        }
        this.stockOrSearching(true);
    }

    boolean stillSlides() {
        return !walker().grounded() || walker().flatSpeed() > 0.05;
    }

    void stockOrSearching(boolean mayWait2) {
        if (this.next.isEmpty() && this.thinking != null && (this.thinkingKeep || this.waitOwn) && WalkerEntity.WAY_ANGRY >= 3 && this.shiftNOnPrepMove) {
            this.waitStockWith = walker().walkAge();
            return;
        }
        if (!this.next.isEmpty()) {
            Route ready = this.next;
            boolean fits = ready.moves().get(0).from().equals(walker().walkCell());
            if (!fits && mayWait2 && this.stillSlides()) {
                this.waitStockWith = walker().walkAge();
                McFriend.LOGGER.info(this.label() + "Ходок: кусок кончился, запас от {}, стою в {} — ещё скольжу, жду, пока встану", PositionText.format(ready.moves().get(0).from()), PositionText.format(walker().walkCell()));
                return;
            }
            this.next = Route.NONE;
            McFriend.LOGGER.info(this.label() + "Ходок: кусок кончился, запас {} (запас от {}, стою в {})", new Object[]{fits ? "ГОДЕН — иду дальше" : "не годится, считаю заново", PositionText.format(ready.moves().get(0).from()), PositionText.format(walker().walkCell())});
            if (fits) {
                this.route = ready;
                this.step = 0;
                this.stuck = 0;
                this.traced = 0;
                return;
            }
            if (WalkerEntity.WAY_ANGRY >= 5 && this.shiftNOnPrepMove) {
                this.own2 = ready.moves();
                this.ownSteppedTo = ready.reached();
                if (this.returnName()) {
                    return;
                }
            }
        }
        if (!this.replan()) {
            McFriend.LOGGER.info(this.label() + "Ходок: продолжения нет, стою");
            this.stop();
        }
    }

    protected boolean crouch() {
        return false;
    }

    boolean rows() {
        if (!this.route.isEmpty() && this.step < this.route.size() || this.thinking != null || walker().flatSpeed() * walker().flatSpeed() > 9.0E-4) {
            this.rowsTick = walker().walkAge();
        }
        return walker().walkAge() - this.rowsTick <= 20;
    }

    float swimWant(Move move) {
        double dx = move.to().getX() - move.from().getX();
        double dy = move.to().getY() - move.from().getY();
        double dz = move.to().getZ() - move.from().getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (flat < 0.01 && Math.abs(dy) < 0.01) {
            return this.swimPitch;
        }
        return (float)(-Math.toDegrees(Math.atan2(dy, flat)));
    }

    boolean thresholdCloses() {
        if (walker().opened == null || walker().closesFrom == null || this.leaping || this.step <= 0 || this.step > this.route.size() || !this.route.move(this.step - 1).from().equals(walker().closesFrom)) {
            return false;
        }
        if (walker().walkCell().equals(walker().opened)) {
            walker().closesFrom = null;
            return false;
        }
        walker().closesFrom = null;
        this.turning = 6;
        return true;
    }

    public boolean willCloseBehindSelf() {
        return walker().opened != null;
    }

    public boolean closesDoor() {
        return walker().opened != null && (this.leavingTick > 0 || this.turning > 0 && walker().toPress == null);
    }

    public void label(String which2) {
        this.label = which2 == null || which2.isEmpty() ? "" : "[" + which2 + "] ";
    }

    String label() {
        return this.label;
    }

    public boolean getsOut() {
        return this.getsOut2 > 0;
    }

    public boolean stands() {
        return this.standsNow;
    }

    protected boolean withoutConsciousness() {
        return false;
    }

    static boolean descentOnFoot(Move move) {
        return (move.kind() == Move.Kind.DESCEND || move.kind() == Move.Kind.DIG) && move.to().getY() < move.from().getY();
    }

    double glide() {
        if (!walker().grounded() || walker().inWater() || this.route.isEmpty()) {
            return 1.0;
        }
        double friction = walker().floorFriction();
        if (friction <= 0.61) {
            return 1.0;
        }
        double keep = friction * 0.91;
        double[] stop = this.nextStop();
        if (stop == null) {
            return 1.0;
        }
        double allowed = stop[1] + stop[0] * (1.0 - keep) / keep;
        double speed = walker().flatSpeed();
        return speed > allowed ? 0.0 : 1.0;
    }

    double[] nextStop() {
        double lastX = this.getX();
        double lastZ = this.getZ();
        double along = 0.0;
        for (int i = this.step; i < this.route.size() && i < this.step + 8; ++i) {
            Move move = this.route.move(i);
            if (move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP) {
                return null;
            }
            double cx = move.to().getX() + 0.5, cz = move.to().getZ() + 0.5;
            along += Math.sqrt((cx - lastX) * (cx - lastX) + (cz - lastZ) * (cz - lastZ));
            lastX = cx;
            lastZ = cz;
            if (along > 5.0) {
                return null;
            }
            if (i == this.route.size() - 1) {
                return this.next.isEmpty() ? new double[]{along, 0.0} : null;
            }
            double turn = WalkerEntity.turn(move, this.route.move(i + 1));
            if (turn >= 60.0) {
                return new double[]{along, 0.03};
            }
            if (!(turn >= 25.0)) continue;
            return new double[]{along, 0.1};
        }
        return null;
    }

    static double turn(Move one, Move two) {
        double ax = one.to().getX() - one.from().getX();
        double az = one.to().getZ() - one.from().getZ();
        double bx = two.to().getX() - two.from().getX();
        double bz = two.to().getZ() - two.from().getZ();
        double a = Math.sqrt(ax * ax + az * az);
        double b = Math.sqrt(bx * bx + bz * bz);
        if (a < 1.0E-6 || b < 1.0E-6) {
            return 0.0;
        }
        double cos = Math.max(-1.0, Math.min(1.0, (ax * bx + az * bz) / (a * b)));
        return Math.toDegrees(Math.acos(cos));
    }

    void lookAhead() {
        if (this.route.isEmpty() || this.route.reached()) {
            return;
        }
        if (this.thinking != null || !this.next.isEmpty()) {
            return;
        }
        McFriend.LOGGER.info(this.label() + "Ходок: кусок кончается ({} из {}) — считаю продолжение от {}", new Object[]{this.step, this.route.size(), PositionText.format(this.route.target(this.route.size() - 1))});
        walker().begin(this.running, "продолжение", false, true);
    }

    void arrived() {
        if (this.fleeing) {
            McFriend.LOGGER.info(this.label() + "Ходок: отошёл от опасности в {}", PositionText.format(walker().walkCell()));
            walker().calm();
            return;
        }
        if (this.route.reached()) {
            if (walker().exitUp != null && !this.upTrip) {
                McFriend.LOGGER.info(this.label() + "Ходок: выбрался наверх в {} — теперь к цели {}", PositionText.format(walker().exitUp), PositionText.format((walker().goal == null ? walker().walkCell() : walker().goal)));
                walker().exitUp = null;
                this.closest = Double.MAX_VALUE;
                this.fruitless = 0;
                this.replan();
                return;
            }
            McFriend.LOGGER.info(this.label() + "Ходок: дошёл до {}", PositionText.format((walker().goal == null ? walker().walkCell() : walker().goal)));
            this.stop();
            return;
        }
        this.carryOn("маршрут кончился, до цели не дошёл");
    }

    protected boolean swimAlongDoes() {
        return false;
    }

    public boolean fleeing() {
        return this.fleeing;
    }

    protected Danger angryNearby() {
        return Danger.NONE;
    }

    boolean angryNearest() {
        return WalkerEntity.WAY_ANGRY >= 6 && walker().walkAge() - this.angryToTick <= 10 && this.angryTo < 16.0;
    }

    protected boolean detourAngry() {
        return true;
    }

    void shiftNRoadReset() {
        this.detourGo = false;
        this.detourTail = List.of();
        this.own2 = List.of();
        this.waitOwn = false;
    }

    void fromRuns(Danger angry2, double toMe) {
        boolean counts;
        long now2;
        this.fromRunsIn = now2 = walker().motionTime();
        long began = System.nanoTime();
        Route away = Escape.find(walker().walkWorld(), walker().walkCell(), walker().body(), angry2, WalkerEntity.WAY_ANGRY >= 6 ? 16 : 22, 26, 2500);
        double ms = (double)(System.nanoTime() - began) / 1000000.0;
        TickMeter.searched(ms);
        if (away.moves().isEmpty()) {
            McFriend.LOGGER.info(this.label() + "Ходок: злой в {} бл, а отбежать некуда", String.format(Locale.ROOT, "%.0f", toMe));
            return;
        }
        boolean go2 = !this.route.isEmpty() && this.step < this.route.size();
        counts = WalkerEntity.WAY_ANGRY >= 5 && !go2 && this.thinking != null && this.rejoinAt < 0 && !this.detourGo;
        if (WalkerEntity.WAY_ANGRY >= 5 && !counts) {
            if (this.detourGo) {
                this.own2 = this.detourTail;
                this.ownSteppedTo = this.detourSteppedToWould;
            } else if (go2) {
                ArrayList<Move> remainder = new ArrayList<Move>(this.route.moves().subList(Math.min(this.step + 1, this.route.size()), this.route.size()));
                boolean reached = this.route.reached();
                if (!this.next.isEmpty()) {
                    remainder.addAll(this.next.moves());
                    reached = this.next.reached();
                }
                this.own2 = List.copyOf(remainder);
                this.ownSteppedTo = reached;
            }
        } else if (WalkerEntity.WAY_ANGRY < 5) {
            this.own2 = List.of();
        }
        if (!counts && this.thinking != null) {
            this.thinking.drop();
            this.thinking = null;
        }
        this.waitOwn = counts;
        this.rejoinAt = -1;
        walker().stopDigging();
        this.detourGo = false;
        this.detourTail = List.of();
        this.shiftNOnPrepMove = true;
        ++this.fromRuns2;
        this.route = new Route(away.moves(), false, away.visited(), false, 0);
        this.next = Route.NONE;
        this.waitStockWith = -1;
        this.step = 0;
        this.stuck = 0;
        this.traced = 0;
        this.closest = Double.MAX_VALUE;
        this.fruitless = 0;
        this.nearestTick = now2;
        this.running = true;
        this.applyDefaultSpeed();
        McFriend.LOGGER.info(this.label() + "Ходок: злой в {} бл — отбегаю в {} ({} ходов; отбег сосчитан за {} мс в тике, клеток {}), {}", new Object[]{String.format(Locale.ROOT, "%.0f", toMe), PositionText.format((this.route.isEmpty() ? walker().walkCell() : this.route.target(this.route.size() - 1))), this.route.size(), String.format(Locale.ROOT, "%.1f", ms), away.visited(), counts ? "дорога к цели считается дальше — вернусь на неё" : (!this.own2.isEmpty() ? "потом на свою дорогу" : "дорогу к цели считаю оттуда")});
        if (counts) {
            return;
        }
        if (!this.own2.isEmpty() && this.returnName()) {
            return;
        }
        walker().begin(true, "от злого", false, true);
    }

    boolean returnName() {
        if (this.own2.isEmpty() || walker().goal == null) {
            return false;
        }
        Danger angry2 = this.angryNearby();
        boolean go2 = !this.route.isEmpty() && this.step < this.route.size();
        int whereTo = -1;
        double better = Double.MAX_VALUE;
        for (int i = 0; i < this.own2.size(); ++i) {
            Move candidate = this.own2.get(i);
            if (angry2.exists() && angry2.far(candidate.to()) < 20.0) continue;
            double distance = walker().returnDistance(go2, candidate);
            if (distance > better) continue;
            better = distance;
            whereTo = i;
        }
        if (whereTo < 0) {
            McFriend.LOGGER.info(this.label() + "Ходок: вся своя дорога у злых ({} ходов) — считаю новую", this.own2.size());
            this.own2 = List.of();
            return false;
        }
        Move destination = this.own2.get(whereTo);
        McFriend.LOGGER.info(this.label() + "Ходок: на свою дорогу — ход {} из {} в {} ({} бл)",
            whereTo + 1, this.own2.size(), PositionText.format(destination.to()), String.format(Locale.ROOT, "%.0f", better));
        this.detourTail = List.copyOf(this.own2.subList(whereTo + 1, this.own2.size()));
        this.detourSteppedToWould = this.ownSteppedTo;
        this.detourToOwn = true;
        this.detourGo = true;
        this.detourIn = walker().motionTime();
        this.shiftNOnPrepMove = true;
        this.next = Route.NONE;
        if (!go2) {
            this.waitStockWith = walker().walkAge();
        }
        walker().begin(true, "на свою дорогу", false, true, walker().returnOrigin(go2), destination.to());
        return true;
    }

    protected void fled() {
    }

    boolean flooded() {
        walker().refreshFlood();
        return this.flood.flowing() && this.flood.body(walker().walkCell()) <= 1 && walker().flee(this.flood, 3, "на пути разливается вода");
    }

    void flee(String why) {
        walker().flee(this.heat, 5, why);
    }

    boolean flee(Route escape, String why) {
        if (escape.moves().isEmpty()) {
            if (walker().motionTime() - this.nowhereAt >= 40L) {
                this.nowhereAt = walker().motionTime();
                McFriend.LOGGER.info(this.label() + "Ходок: ОПАСНО — {}, а отойти некуда", why);
            }
            return false;
        }
        if (walker().goal != null && this.orderedBy != null) {
            walker().resumeGoal = walker().goal;
            this.resumeOwner = this.orderedBy;
        }
        if (this.thinking != null) {
            this.thinking.drop();
            this.thinking = null;
        }
        this.leaping = false;
        walker().stopDigging();
        this.rejoinAt = -1;
        this.fleeing = true;
        walker().goal = escape.moves().get(escape.moves().size() - 1).to();
        this.route = escape;
        this.next = Route.NONE;
        this.step = 0;
        this.stuck = 0;
        this.running = true;
        this.applyDefaultSpeed();
        this.fled();
        McFriend.LOGGER.info(this.label() + "Ходок: ОПАСНО — {}, отхожу в {} ({} ходов)", new Object[]{why, PositionText.format(walker().goal), escape.moves().size()});
        return true;
    }

    double maxLeap() {
        Moves.Body body = walker().body();
        return Math.max(1.0 / body.walkCost(), Moves.airSpeed(body));
    }

    boolean mustBrake(double ux, double uz) {
        if (this.step + 1 >= this.route.size()) {
            return true;
        }

        Move next = this.route.move(this.step + 1);
        double nx = next.to().getX() - next.from().getX();
        double nz = next.to().getZ() - next.from().getZ();
        double len = Math.sqrt(nx * nx + nz * nz);
        return len < 1.0E-4 ? true : nx / len * ux + nz / len * uz < 0.7;
    }

    protected boolean hasWaterDoor() {
        return false;
    }

    int airOnPrep(int block, double behindTick) {
        return (int)Math.ceil((double)block / behindTick) + 30;
    }

    boolean dryShaft(Move move) {
        return walker().shaft.tick(move.from(), Settings.get().layPause());
    }

    private record LeapFailure(int times, long until) {
    }

    // In 1.16 the drop callback runs on the walker. Later versions call the companion directly.
    void releaseLegacyDrops(java.util.function.Consumer<BoryaEntity> restore) {
        if (!(this instanceof BoryaEntity)) return;
        BoryaEntity borya = (BoryaEntity)this;
        borya.tasks().craftingOrder().dropOnDeath(borya);
        restore.accept(borya);
    }

    boolean canGatherDrops() {
        return !(this instanceof BoryaEntity) || !((BoryaEntity)this).hasBagOverflow();
    }

    static Moves.Body dimensions(boolean run, double height, double width) {
        Moves.Body body = new Moves.Body(ticksPerBlock(run ? RUN_SPEED : WALK_SPEED), STEP_HEIGHT, height, false, width,
            run ? 1.1385 : 0.818).honestly();
        return run ? body.hopping() : body;
    }

    Moves.Body movementBody(double attribute, boolean run, double stepHeight, double height) {
        Moves.Body body = new Moves.Body(ticksPerBlock(attribute), stepHeight, height, true, walker().stepWidth(),
            run ? 1.1385 : 0.818).honestly().digging(walker().digs()).laying(walker().bricks());
        return run ? body.hopping() : body;
    }

    static final String MODE_KEY = "Режим";

    void readMode(boolean direction) {
        mode = direction ? Mode.DIRECTION : Mode.FULL;
    }

    boolean directionMode() {
        return mode == Mode.DIRECTION;
    }

    void applySpeed(boolean loud) {
        boolean run = running && !held && !quietGo();
        setSprinting(run);
        double base = run ? DEFAULT_SPEED : WALK_SPEED;
        if (!walker().updateSpeed(base)) return;
        if (loud) {
            double effective = run ? RUN_SPEED : WALK_SPEED;
            McFriend.LOGGER.info(label() + "Ходок: {} — база {}, действует {}, {} бл/тик, {} тиков на блок",
                run ? "БЕГОМ" : "ШАГОМ", String.format("%.4f", base), String.format("%.4f", effective),
                String.format("%.4f", 1.0 / ticksPerBlock(effective)), String.format("%.2f", ticksPerBlock(effective)));
        }
    }

    boolean icy(Move move) {
        return move != null && (walker().slippery(move.from()) || walker().slippery(move.to()));
    }

    public Mode flipMode() {
        mode = mode == Mode.FULL ? Mode.DIRECTION : Mode.FULL;
        if (walker().goal != null) replan();
        return mode;
    }

    boolean guardedOrder(Object where, java.util.function.BooleanSupplier ready, java.util.function.BooleanSupplier order) {
        try {
            return where != null && ready.getAsBoolean() && isAlive() && !withoutConsciousness() && order.getAsBoolean();
        } catch (RuntimeException fault) {
            if (mayReportFault()) McFriend.LOGGER.error("Ходок: WalkTo в {} не удался — сбросил дорогу", where, fault);
            stop();
            return false;
        }
    }

    private int lastMotionFault = -1000;

    boolean mayReportFault() {
        if (walker().walkAge() - lastMotionFault <= 200) return false;
        lastMotionFault = walker().walkAge();
        return true;
    }

    double approach(Move move, double dx, double dz) {
        if (glide() < 1.0) return 0.0;
        if (step < route.size() - 1 || move.kind() == Move.Kind.JUMP) return 1.0;
        double gap = Math.sqrt(dx * dx + dz * dz);
        if (gap >= BRAKE_FROM) return 1.0;
        double part = (gap - ARRIVED) / ARRIVED;
        return Math.max(MIN_APPROACH, Math.min(1.0, MIN_APPROACH + MIN_APPROACH * part));
    }

    void logDamage(String name, float amount) {
        if (walker().clientWorld()) return;
        McFriend.LOGGER.info(label() + "Ходок: УРОН {} от «{}» | здоровье {} -> {} | стоял {} | ход {} из {} | в прыжке={}",
            String.format("%.1f", amount), name, String.format("%.1f", getHealth()), String.format("%.1f", Math.max(0.0F, getHealth() - amount)),
            PositionText.format(walker().walkCell()), step, route.size(), leaping);
    }

    void afterDamage(boolean painful, boolean block, boolean effect, String name) {
        WalkerEntity who = walker();
        if (!painful || who.clientWorld() || !isAlive() || isSleeping() || withoutConsciousness() || !block) return;
        boolean need = !fleeing || route.isEmpty();
        if (!need && who.goal != null) {
            Hazard danger = Escape.danger(who.walkWorld());
            need = danger.body(who.goal) < 2 && danger.body(who.walkCell()) < 2;
        }
        if (need && (!effect || who.onPrepDanger())) who.retreatOffFromBlock("урон от блока «" + name + "»");
    }

    boolean retreatOffFromBlock(String why) {
        WalkerEntity who = walker();
        if (who.flee(Escape.danger(who.walkWorld()), 2, why)) return true;
        if (Terrain.painStands(who.walkWorld(), who.walkCell()) ||
            !Terrain.standable(who.walkWorld(), who.walkCell(), who.body().height())) return false;
        double x = who.walkCell().getX() + 0.5;
        double z = who.walkCell().getZ() + 0.5;
        if (Math.hypot(getX() - x, getZ() - z) <= 0.08) return false;
        who.getNavigation().stop();
        who.approachFloor(x, who.walkCell().getY(), z);
        return true;
    }

    int firstHotStep() {
        int last = Math.min(route.size(), step + 6);
        for (int i = step; i < last; i++) {
            if (heat.body(route.target(i)) <= 1) return i;
        }
        return -1;
    }

    void refreshFlood() {
        if (++floodAge < 4 || !walker().serverWorldForFlood()) return;
        floodAge = 0;
        flood = walker().nearbyFlood();
    }

    void up() {
        walker().towardMiddle();
        walker().jumpStep();
    }

    void onPrepSmelter() {
        if (walker().inWater() && walker().waterDepth() > walker().waterJumpDepth()) walker().jumpStep();
    }

    static List<Integer> kinds(Route road) {
        List<Integer> out = new ArrayList<>(road.size());
        for (Move move : road.moves()) out.add(move.kind().ordinal());
        return out;
    }

    boolean sendReport(boolean server) {
        if (++sinceReport < 10 || !server) return false;
        sinceReport = 0;
        return true;
    }

    static boolean reportVisible(double distanceSquared) {
        return distanceSquared < 4096.0;
    }
}
