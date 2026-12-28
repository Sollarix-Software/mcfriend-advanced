package net.donila.friend.task;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import net.donila.friend.meter.Meter;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.mind.Settings;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.module.FriendModules;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Shared meal planning and lifecycle. The loader supplies world, player, prey, position, stack, storage and item entity operations. */
public abstract class MealRoutine<W, P, A, B, S, C, E, I> implements Task {
    private static final Pattern WORD_FROM_GIVE = Pattern.compile("(^|[^а-яё])(держи|на|вот|бери|возьми|угощайся|забери)([^а-яё]|$)");
    static final int RANK = 11;
    public static final double FOOD_LOWER = 7.0;
    public static final double MINES_LOWER = 5.0;
    static final double STOCK = 10.0;
    static final int HOME_FAR = 64;
    static final int HOME_FAR_WITH_BUTTON = 32;
    static final int BEAST_FAR = 64;
    static final int BEAST_FAR_WITH_BUTTON = 16;
    static final double YOU_FAR = 64.0;
    static final double SHOUTED_NEAREST = 10.0;
    static final int WAIT_ANSWER = 30;
    static final double WAIT_GO = 3.0;
    static final int WAIT_FIRST = 10;
    static final int MEAT_THROW = 100;
    static final double FROM_WATER = 4.0;
    static final int PLAN_EVERY = 20;
    static final int GO_LONG = 1200;
    static final int CHASE_LONG = 600;
    static final long NOT_TOOK_OUT = 1200L;
    static final int PICKS_UP = 400;
    static final double MINES_FAR = 8.0;
    static final double TOOK_OUT = 2.6;
    static final int HIT_EVERY = 12;
    static final int PEN_FAR = 16;
    static final int PEN_CELL = 400;
    static final int BY_CHEST = 10;
    static final long NO_ROOM_BREAK_TIME = 1200L;
    long chestNoRoomTo;
    static final String WANTED = "голод: охота";
    VillagerHome.Chest foreign;
    long foreignWith;
    boolean willSayForeign;
    final Map<Long, Long> foreignCannotReach = new HashMap<>();
    static final long UP_AGAIN = 1200L;
    long upNotTo;
    static final double GO_AROUND_WITHOUT_YOU_DAT = 64.0;
    static final double GO_AROUND_WITH_BY_YOU = 48.0;
    static final int GO_AROUND_POINT = 8;
    static final int GO_AROUND_TO_POINT = 600;
    public static final double HOME_LOWER = 3.0;
    static final int FAR_LONG = 6000;
    static final double ARRIVED_HE = 48.0;
    Plan plan = Plan.NOTHING;
    long planTo;
    Step step2 = Step.FOOD;
    boolean ended;
    long stepWith;
    B chest;
    B opens;
    boolean take;
    long pauseTo;
    A beast;
    boolean hunt2;
    boolean byTakeAxe;
    long readyIn;
    int notSteppedTo;
    long byShoreWith = -1L;
    static final int BY_SHORE = 40;
    B whereTo;
    long sentOffIn;
    P you;
    boolean askedQuestion;
    boolean nearbyAsked;
    double nearestAll;
    long nearestWith = -1L;
    static final long NOT_NEAREST_TICK = 300L;
    long askedQuestionIn;
    long waitTo;
    long takeTo;
    final List<BoryaEntity.PickedUp> atOnce = new ArrayList<>();
    long atOnceWith;
    static final long WAIT_AT_ONCE = 80L;
    boolean reminded;
    boolean thank;
    boolean own;
    final Object huntWhose = new Object();
    static final double PICKED_UP_YOU = 3.0;
    static final long POUTS = 1200L;
    P goAroundYou;
    double goAroundCorner;
    int goAroundPoint;
    long pointWith;
    B pointWhereTo;
    double pointWas;
    long pointCheck;
    P towardYouDat;
    Object gaze;
    int trip = -1;
    B sentOff;
    final Map<UUID, Long> cannotReach2 = new HashMap<>();
    final Set<UUID> inWater = new HashSet<>();
    boolean inHand;
    int pause;
    int wait;
    int chew;
    int chew2;
    boolean towardThrowWent;
    long towardThrowSentOff;
    static final long CANNOT_TAKE = 200L;
    static final long CANNOT_TAKE_BREAK_TIME = 1200L;
    private final PickupRetry pickup = new PickupRetry();
    boolean leaveWithButton;
    long goldIn;
    long fromGaveOwnIn;
    long grumbleIn;
    static final int ORDER_LONG = 12000;
    long orderWith = -1L;
    int orderGoals;
    int orderCircle;
    boolean goAroundWidth;
    int deferred2;
    P deferredWhomDat;
    long deferredWith;
    boolean foodSelf;
    long fromGiveWith;
    long threwIn;
    boolean far;
    boolean atMet;
    long atMetFor;
    static final double AT_MET_FAR = 60.0;
    double nearestToward = Double.MAX_VALUE;
    long nearestIn;
    long requestWordTo;
    P whomDat;
    long backWith;

    public boolean asked3() {
        return this.step2 == Step.ASKED;
    }

    boolean notNearest(BoryaEntity who, P you, long now2) {
        double d = distance(who, you);
        if (this.nearestWith >= 0L && !(d < this.nearestAll - 1.0)) {
            if (now2 - this.nearestWith >= 300L && (!(d <= 3.0) || !visible(who, you))) {
                if (!eitherUnderground(who, you)) {
                    return false;
                }

                this.nearestWith = now2;
                McFriend.LOGGER.info("Боря: голоден — {} с не ближе к тебе ({} бл), под землёй: переношусь к тебе", 15L, String.format(Locale.ROOT, "%.0f", d));
                return true;
            } else {
                return false;
            }
        } else {
            this.nearestAll = d;
            this.nearestWith = now2;
            return false;
        }
    }

    @Override
    public String name() {
        return "Поесть";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        if (this.towardThrowWent) {
            return "берёт еду, что ты кинул";
        }

        switch (this.step2) {
            case FOOD: return "ест";
            case TOWARD_CHEST:
            case CHEST: return this.foreign != null ? "ворует еду в доме жителя" : "за едой в сундук";
            case HUNT: return "охотится";
            case PICKS_UP: return "подбирает добычу";
            case ASKED: return "просит еду";
            case GO_AROUND: return "обходит округу, ищет зверя";
            case HOME2: return "идёт домой за едой";
            case TOWARD_YOU_DAT: return "идёт к тебе за едой";
            case GIVES: return "несёт тебе еду";
            case UP: return "выбирается наверх за едой";
            default: throw new AssertionError(this.step2);
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        W world3 = server(who);
        if (world3 != null && !who.perished() && !who.inFaint() && !who.isSleeping()) {
            double sated = satiety(who);
            if (FriendModules.ridingWithPlayer(who)) {
                return sated < FOOD_LOWER && !empty(selectFood(who, sated));
            }
            this.deferred(who);
            this.alongTheWay(who, world3, sated);
            if (who.hunger().pieceFar() != null) {
                return true;
            }

            if (who.foundFood() != null && (sated >= 7.0 || sated >= 5.0 && empty(selectFood(who, sated)))) {
                return this.order(who, world3);
            }

            if (sated >= 7.0) {
                return false;
            }

            if (!empty(selectFood(who, sated))) {
                return true;
            }

            if (sated >= 5.0) {
                return false;
            }

            if (berryPatch(who, world3)) {
                return false;
            }

            long now2 = time(world3);
            if (now2 >= this.planTo) {
                this.planTo = now2 + 20L;
                this.plan = this.planIt(who, world3, sated);
                who.hunger().nowhere(this.plan == Plan.NOTHING && !who.inPathHome());
            }

            return this.plan != Plan.NOTHING;
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        W world3 = server(who);
        this.ended = false;
        this.stepWith = time(world3);
        this.nearbyAsked = false;
        this.nearestWith = -1L;
        this.opens = null;
        this.take = false;
        resetHunt();
        this.hunt2 = false;
        this.byTakeAxe = false;
        this.whereTo = null;
        this.notSteppedTo = 0;
        this.byShoreWith = -1L;
        this.sentOffIn = -4611686018427387904L;
        this.askedQuestion = false;
        this.takeTo = who.pickedUp() != null ? who.pickedUp().whenName() : Long.MIN_VALUE;
        this.atOnce.clear();
        this.reminded = false;
        this.thank = false;
        this.own = false;
        this.trip = -1;
        this.sentOff = null;
        this.leaveWithButton = false;
        this.towardThrowWent = false;
        long now = time(world3);
        pickup.begin(now);
        double sated = satiety(who);
        if (FriendModules.ridingWithPlayer(who)) {
            S meal = selectFood(who, sated);
            if (empty(meal)) {
                this.ended = true;
            } else {
                this.beganExists(who, meal);
            }
            return;
        }
        BoryaEntity.PickedUp piece = who.hunger().takePiece();
        if (piece != null) {
            S inSack = receivedPortion(who, piece);
            if (!empty(inSack)) {
                this.thank = true;
                this.beganExists(who, inSack);
                McFriend.LOGGER.info("Боря: ем, что ты дал на «дашь откусить?» — {}", description(inSack));
            } else {
                Remark.say2(who, Lines.FOOD_THANKS, null);
                this.ended = true;
            }
        } else {
            S own = selectFood(who, sated);
            if (empty(own) || who.foundFood() != null && !(sated < 7.0)) {
                this.fromGiveWith = 0L;
                this.threwIn = 0L;
                switch (this.plan) {
                    case CHEST:
                        this.step2 = Step.TOWARD_CHEST;
                        this.leave(who);
                        break;
                    case HUNT:
                        this.step2 = Step.HUNT;
                        this.leave(who);
                        this.takeWeapon(who);
                        if (!who.switched("ходить за мной")) {
                            Remark.say2(who, Lines.FOOD_HUNT, this.huntWhose, java.util.Collections.singleton("охота"));
                        }
                        break;
                    case ASKED:
                        this.step2 = Step.ASKED;
                        break;
                    case GO_AROUND:
                        this.step2 = Step.GO_AROUND;
                        this.beganGoAround(who, world3);
                        break;
                    case HOME2:
                        this.step2 = Step.HOME2;
                        Remark.say2(who, Lines.FOOD_HOME, null);
                        break;
                    case TOWARD_YOU_DAT:
                        this.step2 = Step.TOWARD_YOU_DAT;
                        requestFood(true, time(world3) + 6000L);
                        break;
                    case FROM_GIVE:
                        this.step2 = Step.GIVES;
                        break;
                    case VILLAGE:
                        this.chest = foreignChest();
                        this.step2 = Step.TOWARD_CHEST;
                        this.foreignWith = time(world3);
                        this.willSayForeign = false;
                        this.leave(who);
                        McFriend.LOGGER
                            .info(
                                "Боря: голоден, еды нигде нет — иду в дом жителя к сундуку {}{}",
                                chestLocation(),
                                this.foreign.your() ? " (сундук поставил игрок)" : ""
                            );
                        break;
                    case UP:
                        this.step2 = Step.UP;
                        break;
                    default:
                        this.ended = true;
                }

                McFriend.LOGGER.info("Боря: голоден, сытость {} — {}", String.format(Locale.ROOT, "%.1f", sated), this.doing());
            } else {
                this.beganExists(who, own);
            }
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        W world3 = server(who);
        if (!this.ended && world3 != null) {
            long now2 = time(world3);
            this.show(who, now2);
            this.deferred(who);
            if (this.step2 != Step.ASKED && who.pickedUp() != null) {
                this.takeTo = Math.max(this.takeTo, who.pickedUp().whenName());
            }

            if (!this.searchOneself(who) || !this.towardThrow(who, world3, now2)) {
                if (this.foreign == null || !this.fromVillage(who, world3, now2)) {
                    if (who.foundFood() != null && who.foundFoodCalledOver() && this.step2 != Step.GIVES && this.step2 != Step.FOOD) {
                        McFriend.LOGGER.info("Боря: «Найди еды» — ты позвал, бросаю «{}», несу тебе, что добыл", this.doing());
                        if (this.trip >= 0 && who.trip() == this.trip) {
                            who.stop();
                        }

                        this.trip = -1;
                        this.step2 = Step.GIVES;
                        this.fromGiveWith = 0L;
                        this.threwIn = 0L;
                    }

                    switch (this.step2) {
                        case FOOD:
                            this.exists(who);
                            break;
                        case TOWARD_CHEST:
                        case CHEST:
                            this.towardChest(who, world3, now2);
                            break;
                        case HUNT:
                            this.hunt(who, world3, now2);
                            break;
                        case PICKS_UP:
                            this.picksUp(who, world3, now2);
                            break;
                        case ASKED:
                            this.asked2(who, world3, now2);
                            break;
                        case GO_AROUND:
                            this.goAround(who, world3, now2);
                            break;
                        case HOME2:
                            this.home2(who, world3, now2);
                            break;
                        case TOWARD_YOU_DAT:
                            this.towardYouDat(who, world3, now2);
                            break;
                        case GIVES:
                            this.fromGive(who, world3, now2);
                            break;
                        case UP:
                            this.up(who, world3, now2);
                    }
                }
            }
        }
    }

    boolean searchOneself(BoryaEntity who) {
        return (
                this.step2 == Step.HUNT
                    || this.step2 == Step.GO_AROUND
                    || this.step2 == Step.TOWARD_CHEST
                    || this.step2 == Step.CHEST
                    || this.step2 == Step.HOME2
                    || this.step2 == Step.TOWARD_YOU_DAT
                    || this.step2 == Step.UP
            )
            && (who.foundFood() == null || satiety(who) < 7.0);
    }

    void eatInPlace(BoryaEntity who) {
        if (!this.ended) this.exists(who);
    }

    boolean eatingInPlace() {
        return this.step2 == Step.FOOD && !this.hunt2;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.inHand) {
            clearActive(who);
        }

        if (this.leaveWithButton && who.switched("ходить за мной")) {
            who.behindMeFromHere(null, 0L);
            McFriend.LOGGER.info("Боря: с «Иди за мной» ходил есть — полминуты стоянки считаю заново");
        }

        this.leaveWithButton = false;
        this.foreign = null;
        this.tookOff(who);
        this.fromGiveBack(who);
        this.goAroundWidth = false;
        who.hunger().notWait();
        this.askedQuestion = false;
        W world3 = server(who);
        if (this.opens != null && world3 != null) {
            closeChest(world3);
        }

        this.opens = null;
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        this.trip = -1;
        who.hurry(false);
        who.caughtUp(false);
        who.swimming(false);
        who.building3(false);
        who.notWanted("голод: охота");
        this.look2(who, null);
        if (this.byTakeAxe) {
            stowAxe(who);
            this.byTakeAxe = false;
        }

        this.planTo = 0L;
        this.beast = null;
        this.you = null;
    }

    private Plan planIt(BoryaEntity who, W world3, double sated) {
        Plan p = this.choicePlan(who, world3, sated);
        return this.firstOfAllUp(who, world3, p) ? Plan.UP : p;
    }

    boolean firstOfAllUp(BoryaEntity who, W world3, Plan p) {
        return (p == Plan.CHEST || p == Plan.VILLAGE || p == Plan.HUNT || p == Plan.GO_AROUND || p == Plan.HOME2)
            && time(world3) >= this.upNotTo
            && !surface(who, world3)
            && !who.mine().deeper(who);
    }

    private Plan choicePlan(BoryaEntity who, W world3, double sated) {
        this.chest = null;
        this.beast = null;
        this.you = null;
        this.foreign = null;
        if (!free(who, sated)) {
            return Plan.NOTHING;
        }

        if (who.mine().deeper(who)) {
            this.you = whomGen(who, world3, time(world3));
            return this.you != null ? Plan.ASKED : Plan.NOTHING;
        }

        if (who.inPathHome()) {
            if (mayHunt(who, world3, sated)) {
                this.beast = this.foundBeast(who, world3, 16, time(world3));
                if (this.beast != null) {
                    return Plan.HUNT;
                }
            }

            return Plan.NOTHING;
        } else {
            boolean button = who.switched("ходить за мной");
            long now2 = time(world3);
            this.chest = now2 < this.chestNoRoomTo ? null : foodSearch().nearestFood(who, world3, button ? 32 : 64);
            if (this.chest != null) {
                return Plan.CHEST;
            }

            P you = whomGen(who, world3, now2);
            if (you != null && who.weather().outsideRain() && (!who.weather().inSheltered() || distance(who, you) > 6.0)) {
                you = null;
            }

            if (you != null && who.hunger().atOnceNowAsked()) {
                this.you = you;
                requestFood(false, now2 + 600L);
                return Plan.ASKED;
            }

            boolean hunt = mayHunt(who, world3, sated);
            if (hunt) {
                this.beast = this.foundBeast(who, world3, button ? 16 : 64, now2);
                if (this.beast != null) {
                    return Plan.HUNT;
                }
            }

            if (button) {
                if (this.inVillage(who, world3, true, now2)) {
                    return Plan.VILLAGE;
                }

                this.you = you;
                return you != null ? Plan.ASKED : Plan.NOTHING;
            } else {
                P nearby = closePlayer(who, world3);
                HomeMemory.Home home = who.home().home();
                if (nearby == null && sated < 3.0) {
                    if (this.inVillage(who, world3, false, now2)) {
                        return Plan.VILLAGE;
                    }

                    if (home != null && inFarOffFromHome(who)) {
                        return Plan.HOME2;
                    }

                    if (home == null) {
                        this.towardYouDat = anyPlayer(who, world3);
                        if (this.towardYouDat != null) {
                            return Plan.TOWARD_YOU_DAT;
                        }
                    }
                }

                if (hunt && !who.hunger().goAroundRecently(now2) && !skipSearch(who)) {
                    return Plan.GO_AROUND;
                }

                if (this.inVillage(who, world3, false, now2)) {
                    return Plan.VILLAGE;
                }

                if (you != null) {
                    this.you = you;
                    return Plan.ASKED;
                }

                if (nearby == null && hunt) {
                    this.towardYouDat = anyPlayer(who, world3);
                    if (this.towardYouDat != null) {
                        return Plan.TOWARD_YOU_DAT;
                    }
                }

                return Plan.NOTHING;
            }
        }
    }

    static boolean inFarOffFromHome(BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        return home == null || Math.hypot(who.getX() - home.x(), who.getZ() - home.z()) > 64.0;
    }

    private static boolean free(BoryaEntity who, double sated) {
        Task task2 = who.tasks().current();
        if (task2 instanceof Eat) {
            return true;
        } else if (Sleep.timeToSleep(who)) {
            return false;
        } else {
            return task2 != null
                    && !(task2 instanceof NothingToDo)
                    && !(task2 instanceof HomeIdle)
                    && !(task2 instanceof AtEntrance)
                    && !(task2 instanceof Follow)
                    && !(task2 instanceof Hide)
                    && !(task2 instanceof Blocks)
                ? sated < (inFarOffFromHome(who) ? 3.0 : 2.0)
                : true;
        }
    }

    void leave(BoryaEntity who) {
        if (who.switched("ходить за мной")) {
            this.leaveWithButton = true;
            if (!who.hunger().leaveWithButton()) {
                who.hunger().leaveWithButton(true);
                Remark.say2(who, Lines.FOOD_DESCENTS, null);
            }
        }
    }

    static double satiety(BoryaEntity who) {
        return who.meters().value("сытость");
    }

    private P whomGen(BoryaEntity who, W world3, long now2) {
        return !who.angry() && who.hunger().mayAsked(who, now2) ? closePlayer(who, world3) : null;
    }

    boolean fromVillage(BoryaEntity who, W world3, long now2) {
        if (!who.switched("ходить за мной")) {
            return false;
        } else if (now2 - this.foreignWith > 600L) {
            McFriend.LOGGER.info("Боря: в доме жителя уже 30 с — бросаю, к тебе");
            this.ended = true;
            return true;
        } else if (angryNearby(who, world3)) {
            McFriend.LOGGER.info("Боря: в деревне злой — бросаю поход за едой, к тебе");
            VillagerHome.towardYouDat(who);
            this.ended = true;
            return true;
        } else {
            return false;
        }
    }

    boolean mayHunt(BoryaEntity who, W world3, double sated) {
        return sated < 2.0 || !who.weather().outsideRain() && !night(world3) && !Tiredness.tired(who);
    }

    void beganExists(BoryaEntity who, S what) {
        this.step2 = Step.FOOD;
        prepare(what);
        if (who.foundFood() != null) {
            this.foodSelf = true;
            Remark.say2(who, Lines.FOUND_ATE, null, java.util.Collections.singleton("охота"));
        } else if (raw(what) && randomFloat(who) < 0.3F) {
            Remark.say2(who, Lines.FOOD_RAW, null);
        }

        this.inHand = false;
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
            this.trip = -1;
        }

        hold(who, what);
        this.pause = Settings.get().eatPause();
        this.wait = 0;
        this.chew = 0;
        this.chew2 = Math.max(1, duration(what) - 1);
    }

    void exists(BoryaEntity who) {
        if (empty(portion())) {
            this.tookOff(who);
            this.ended = true;
        } else if (this.wait < this.pause) {
            this.wait++;
            if (this.wait == this.pause && this.inHand) {
                startUsing(who);
            }
        } else if (++this.chew >= this.chew2) {
            // The hand holds a visual copy. Modded items can finish using it early.
            if (!hasPortion(who)) {
                this.tookOff(who);
                this.ended = true;
            } else {
                if (this.inHand && who.isUsingItem()) {
                    clearActive(who);
                }

                String name = description(portion());
                double give = consume(who);
                Meter satiety = who.meters().get("сытость");
                if (satiety != null) {
                    satiety.add(give);
                }

                who.tired().ate(who);
                burp(who);
                McFriend.LOGGER
                    .info(
                        "Боря: съел {} — сытости прибыло {}, теперь {}",
                        new Object[]{name, String.format(Locale.ROOT, "%.1f", give), String.format(Locale.ROOT, "%.1f", satiety(who))}
                    );
                this.tookOff(who);
                this.ate(who);
            }
        }
    }

    void ate(BoryaEntity who) {
        double sated = satiety(who);
        if (this.thank) {
            this.thank = false;
            Remark.say2(who, this.own ? Lines.FOOD_MY_THANKS : Lines.FOOD_THANKS, null);
        }

        if (sated >= 5.0 && who.hunger().leaveWithButton()) {
            who.hunger().leaveWithButton(false);
            who.hunger().ateWithButton(who.switched("ходить за мной"));
        }

        S more = sated < FOOD_LOWER ? selectFood(who, sated) : null;
        if (more != null && !empty(more)) {
            this.beganExists(who, more);
        } else {
            W world3 = server(who);
            if (!hunt2 || world3 == null || !huntFar(who, world3, time(world3))) ended = true;
        }
    }

    boolean huntFar(BoryaEntity who, W world3, long now2) {
        if (!(Eat.stock(who) >= 10.0) && mayHunt(who, world3, satiety(who))) {
            A more = this.foundBeast(who, world3, who.switched("ходить за мной") ? 16 : 64, now2);
            if (more == null) {
                return false;
            }

            this.beast = more;
            this.step2 = Step.HUNT;
            this.stepWith = now2;
            this.whereTo = null;
            this.notSteppedTo = 0;
            this.byShoreWith = -1L;
            this.trip = -1;
            this.takeWeapon(who);
            return true;
        } else {
            return false;
        }
    }

    void home2(BoryaEntity who, W world3, long now2) {
        HomeMemory.Home home = who.home().home();
        if (home == null || now2 - this.stepWith > 6000L || Math.hypot(who.getX() - home.x(), who.getZ() - home.z()) <= 48.0) {
            this.ended = true;
        } else if (!this.beastAlongPath(who, world3, now2, true)) {
            this.goFar(who, homePos(home), now2);
        }
    }

    void towardYouDat(BoryaEntity who, W world3, long now2) {
        P you = this.towardYouDat;
        if (you == null
            || !available(you, world3)
            || now2 - this.stepWith > 6000L
            || distance(who, you) <= 48.0
            || who.mine().youUnreachable()) {
            this.ended = true;
        } else if (!this.beastAlongPath(who, world3, now2, true)) {
            this.goFar(who, playerPos(you), now2);
        }
    }

    void goFar(BoryaEntity who, B whereTo, long now2) {
        boolean go2 = this.trip >= 0 && who.trip() == this.trip;
        if ((!go2 || this.whereTo != null && !(distanceSquared(this.whereTo, whereTo) < 64.0)) && now2 - this.sentOffIn >= 40L) {
            this.sentOffIn = now2;
            this.whereTo = whereTo;
            who.hurry(true);
            who.swimming(true);
            who.building3(false);
            if (walk(who, whereTo)) {
                this.trip = who.trip();
            }
        }
    }

    boolean beastAlongPath(BoryaEntity who, W world3, long now2, boolean hurries) {
        if ((now2 - this.stepWith) % 20L == 0L && (mayHunt(who, world3, satiety(who)) || hurries && satiety(who) < 3.0)) {
            A z2 = this.foundBeast(who, world3, 64, now2);
            if (z2 == null) {
                return false;
            }

            McFriend.LOGGER.info("Боря: голоден — по пути нашёл {} {}, охочусь", preyName(z2), preyLocation(z2));
            if (seePrey(who, z2)) {
                Remark.say2(who, Lines.FOOD_NOTICED, null);
            }

            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }

            this.beast = z2;
            this.step2 = Step.HUNT;
            this.stepWith = now2;
            this.whereTo = null;
            this.notSteppedTo = 0;
            this.trip = -1;
            this.leave(who);
            this.takeWeapon(who);
            return true;
        } else {
            return false;
        }
    }

    static boolean askedWouldPiece(BoryaEntity who, double sated) {
        if (!(sated < FOOD_LOWER && Eat.stock(who) <= 0.0)) return false;
        Task current = who.tasks().current();
        return !(current instanceof Eat) || ((Eat)current).step2 != Step.FOOD;
    }

    void deferred3(int howMany, P whomDat, long now2) {
        this.deferred2 = howMany;
        this.deferredWhomDat = whomDat;
        this.deferredWith = now2;
    }

    static boolean readyToGive(long elapsed, String text, boolean speaking) {
        if (elapsed < 5L) return false;
        return !speaking || elapsed >= 100L
            || text != null && WORD_FROM_GIVE.matcher(text.toLowerCase(Locale.ROOT)).find();
    }

    static int giveCount(int requested, int available) {
        return requested < 0 ? available : Math.min(requested, available);
    }

    static boolean orderActive(boolean online, long elapsed, boolean waitingForMeeting) {
        return online && (elapsed <= ORDER_LONG || waitingForMeeting);
    }

    static Plan searchPlan(boolean preyNearby, int circles) {
        if (preyNearby) return Plan.HUNT;
        return circles < 2 ? Plan.GO_AROUND : Plan.FROM_GIVE;
    }

    void deferred(BoryaEntity who) {
        if (this.deferred2 != 0 && this.deferredWhomDat != null) {
            long now2 = time(server(who));
            if (readyToGive(now2 - deferredWith, who.bubble().text(), who.bubble().say())) {
                for (int i = 0; i < size(who) && this.deferred2 != 0; i++) {
                    S s = stack(who, i);
                    if (deliverable(s)) {
                        int howMany = giveCount(deferred2, count(s));
                        drop(who, s, howMany, deferredWhomDat);
                        if (this.deferred2 > 0) {
                            this.deferred2 -= howMany;
                        }
                    }
                }

                this.deferred2 = 0;
                this.deferredWhomDat = null;
            }
        }
    }

    boolean order(BoryaEntity who, W world3) {
        long now2 = time(world3);
        P you = player(world3, who.foundFood());
        if (this.atMet && this.atMetFor != who.foundFoodWith()) {
            this.atMet = false;
        }

        if (orderActive(you != null, now2 - who.foundFoodWith(), atMet)) {
            if (this.atMet) {
                if (sameWorld(you, world3) && !(distance(who, you) > 60.0)) {
                    this.atMet = false;
                    this.you = you;
                    this.plan = Plan.FROM_GIVE;
                    McFriend.LOGGER.info("Боря: «Найди еды» — ты ближе {} блоков, несу и отдаю", 60);
                    return true;
                } else {
                    return false;
                }
            } else {
                if (who.foundFoodCalledOver()) {
                    this.you = you;
                    this.plan = Plan.FROM_GIVE;
                    return true;
                }

                if (who.weather().outsideRain()) {
                    return false;
                }

                if (now2 < this.planTo) {
                    return this.plan != Plan.NOTHING;
                }

                this.planTo = now2 + 20L;
                if (this.orderWith != who.foundFoodWith()) {
                    this.orderWith = who.foundFoodWith();
                    remember(you);
                    this.orderGoals = 4 + randomGoal(who);
                    this.orderCircle = 0;
                    this.foodSelf = false;
                }

                this.you = you;
                if (food2(who) >= this.orderGoals) {
                    this.plan = Plan.FROM_GIVE;
                    return true;
                }

                if (who.mine().deeper(who)) {
                    this.plan = Plan.FROM_GIVE;
                    return true;
                }

                this.beast = this.foundBeast(who, world3, 64, now2);
                Plan p = searchPlan(beast != null, orderCircle);
                if (this.firstOfAllUp(who, world3, p)) {
                    this.plan = Plan.UP;
                    return true;
                }

                if (p == Plan.GO_AROUND) {
                    this.goAroundWidth = this.orderCircle == 1;
                    this.orderCircle++;
                }

                this.plan = p;
                return true;
            }
        } else {
            McFriend.LOGGER.info("Боря: «Найди еды» — тебя нет или ищу дольше 10 минут, бросаю");
            who.foundFood(null, 0L, false);
            this.atMet = false;
            return false;
        }
    }

    void up(BoryaEntity who, W world3, long now2) {
        if (this.trip < 0 || who.trip() != this.trip) {
            if (surface(who, world3)) {
                McFriend.LOGGER.info("Боря: голоден — выбрался наверх в {}, ищу еду отсюда", location(who));
                this.ended = true;
            } else {
                if (this.trip < 0) {
                    who.hurry(false);
                    who.swimming(true);
                    who.building3(true);
                    if (who.choiceUp()) {
                        this.trip = who.trip();
                        McFriend.LOGGER.info("Боря: голоден — под землёй ({}), за едой сперва наверх", location(who));
                        return;
                    }
                }

                this.upNotTo = now2 + 1200L;
                this.ended = true;
                McFriend.LOGGER.info("Боря: голоден — наверх не выбрался ({}), решаю, как было", location(who));
            }
        }
    }

    int food2(BoryaEntity who) {
        int all2 = 0;

        for (int i = 0; i < size(who); i++) {
            S s = stack(who, i);
            if (deliverable(s)) {
                all2 += count(s);
            }
        }

        return all2;
    }

    void towardChest(BoryaEntity who, W world3, long now2) {
        if (this.chest == null) {
            this.ended = true;
        } else if (this.step2 == Step.TOWARD_CHEST) {
            if (this.alongWillReach(who, this.chest, 1.8)) {
                if (this.foreign != null && !this.foreign.your() && !this.willSayForeign) {
                    this.willSayForeign = true;
                    Remark.say2(who, Lines.FOOD_VILLAGER, null);
                }

                who.stop();
                this.trip = -1;
                openChest(world3);
                this.opens = this.chest;
                this.look2(who, chestCenter());
                this.step2 = Step.CHEST;
                this.pauseTo = now2 + 10L;
            } else {
                if (this.foreign != null && now2 - this.stepWith > 300L) {
                    McFriend.LOGGER.info("Боря: голоден — до сундука в доме жителя {} не дошёл за 15 с, 5 минут к нему не иду", chestLocation());
                    this.foreignCannotReach.put(chestId(), now2 + 6000L);
                    this.ended = true;
                } else if (now2 - this.stepWith > 1200L) {
                    McFriend.LOGGER.info("Боря: голоден — до сундука {} не дошёл", chestLocation());
                    this.ended = true;
                }
            }
        } else {
            this.look2(who, chestCenter());
            if (now2 >= this.pauseTo) {
                if (!this.take) {
                    this.takeRides(who, world3);
                    swing(who);
                    this.take = true;
                    this.pauseTo = now2 + 10L;
                } else {
                    closeChest(world3);
                    this.opens = null;
                    this.look2(who, null);
                    this.ate(who);
                }
            }
        }
    }

    private void takeRides(BoryaEntity who, W world3) {
        C boxN = storage(who, world3);
        if (boxN != null) {
            double exists = Eat.stock(who);
            List<Integer> place2 = new ArrayList<>();

            for (int i = 0; i < slots(boxN); i++) {
                if (maySelfServe(contents(boxN, i))) {
                    place2.add(i);
                }
            }

            place2.sort(java.util.Comparator.comparingDouble(ix -> restores(contents(boxN, ix))));
            int take = 0;
            boolean noRoom = false;

            for (int i : place2) {
                S stack;
                for (stack = contents(boxN, i); exists < 10.0 && !empty(stack); take++) {
                    S one = splitOne(stack);
                    if (!store(who, one)) {
                        refund(stack);
                        exists = 10.0;
                        noRoom = true;
                        break;
                    }

                    rememberFood(who, one);
                    exists += restores(one);
                }

                update(boxN, i, stack);
                if (exists >= 10.0) {
                    break;
                }
            }

            changed(boxN);
            McFriend.LOGGER.info("Боря: голоден — взял из сундука {} шт. еды, в кармане на {} сытости", take, String.format(Locale.ROOT, "%.1f", Eat.stock(who)));
            if (take == 0 && noRoom) {
                this.noRoomForFood(who, world3);
            }
        }
    }

    A foundBeast(BoryaEntity who, W world3, int far, long now2) {
        this.cannotReach2.values().removeIf(to -> to < now2);
        pens.values().removeIf(pen -> pen.until < now2);
        A best2 = null;
        double nearest = (double)far * far;

        for (A a : candidates(who, world3, far)) {
            double d = preyDistanceSquared(who, a);
            if (this.inWater.contains(preyId(a))) {
                if (swimming(a)) {
                    continue;
                }

                this.inWater.remove(preyId(a));
            }

            if (!(d > nearest) && !this.cannotReach2.containsKey(preyId(a)) && !this.inPen(world3, a, now2)) {
                best2 = a;
                nearest = d;
            }
        }

        return best2;
    }

    void hunt(BoryaEntity who, W world3, long now2) {
        A z2 = this.beast;
        if (z2 == null) {
            this.ended = true;
        } else if (!alive(z2)) {
            if (killedBy(who, z2)) {
                McFriend.LOGGER.info("Боря: голоден — добыл {}", preyName(z2));
                Remark.say2(who, Lines.FOOD_MINES, this.huntWhose);
                this.nearestToward = Double.MAX_VALUE;
                this.nearestIn = now2;
                markKill(who, z2, now2 + PICKS_UP + 40L);
                this.step2 = Step.PICKS_UP;
                this.stepWith = now2;
            } else {
                this.beast = null;
                if (!this.huntFar(who, world3, now2)) {
                    this.ended = true;
                }
            }
        } else if (now2 - this.stepWith > 600L) {
            McFriend.LOGGER.info("Боря: голоден — {} не догнать, бросаю", preyName(z2));
            Remark.say2(who, Lines.FOOD_BY_RUN, null);
            failedHunt(now2 + 600L);
            this.cannotReach2.put(preyId(z2), now2 + 1200L);
            this.ended = true;
        } else {
            who.gear().fightHim(who);
            this.look2(who, z2);
            if (!(preyDistance(who, z2) > 2.6) && seePrey(who, z2)) {
                this.notSteppedTo = 0;
                this.byShoreWith = -1L;
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }

                if (now2 >= this.readyIn) {
                    this.hit(who, z2, now2);
                }
            } else {
                this.caughtUp(who, world3, z2, now2);
            }
        }
    }

    private void caughtUp(BoryaEntity who, W world3, A z2, long now2) {
        B there2 = preyPos(z2);
        boolean leave2 = this.whereTo == null || distanceSquared(there2, this.whereTo) > 2.25;
        boolean stands = this.trip < 0 || who.trip() != this.trip;
        if (swimming(z2) && stands && this.whereTo != null && !inWater(who)) {
            this.trip = -1;
            if (this.byShoreWith < 0L) {
                this.byShoreWith = now2;
                McFriend.LOGGER
                    .info("Боря: голоден — {} {} в воде, с берега не достаю, смотрю пару секунд", preyName(z2), preyLocation(z2));
            }

            if (now2 - this.byShoreWith >= 40L) {
                this.byShoreWith = -1L;
                McFriend.LOGGER
                    .info(
                        "Боря: голоден — {} {} в воде, с берега не достать, бросаю, пока не выйдет на сушу",
                        preyName(z2),
                        preyLocation(z2)
                    );
                this.inWater.add(preyId(z2));
                Remark.say2(who, Lines.FOOD_BEAST_IN_WATER, null);
                if (!this.huntFar(who, world3, now2)) {
                    this.ended = true;
                }
            }
        } else {
            this.byShoreWith = -1L;
            if (this.trip >= 0 && who.trip() != this.trip) {
                this.trip = -1;
                if (swimming(z2)) {
                    McFriend.LOGGER
                        .info(
                            "Боря: голоден — {} {} в воде, с берега не достать, бросаю, пока не выйдет на сушу",
                            preyName(z2),
                            preyLocation(z2)
                        );
                    this.inWater.add(preyId(z2));
                    Remark.say2(who, Lines.FOOD_BEAST_IN_WATER, null);
                    if (!this.huntFar(who, world3, now2)) {
                        this.ended = true;
                    }

                    return;
                }

                if (!leave2 && ++this.notSteppedTo >= 2) {
                    McFriend.LOGGER.info("Боря: голоден — до {} {} не дойти, бросаю", preyName(z2), preyLocation(z2));
                    this.notTookOut(who, z2, now2);
                    this.cannotReach2.put(preyId(z2), now2 + 1200L);
                    if (!this.huntFar(who, world3, now2)) {
                        this.ended = true;
                    }

                    return;
                }

                leave2 = true;
            }

            if (leave2 && now2 - this.sentOffIn >= 10L) {
                this.sentOffIn = now2;
                this.whereTo = there2;
                who.hurry(true);
                who.swimming(false);
                who.building3(preyHeight(z2) - who.getY() >= 1.0);
                who.caughtUp(preyDistance(who, z2) > 6.0);
                if (walk(who, there2)) {
                    this.trip = who.trip();
                }
            }
        }
    }

    void asked2(BoryaEntity who, W world3, long now2) {
        P you = this.you;
        if (you == null || !available(you, world3)) {
            this.ended = true;
        } else if (who.mine().youUnreachable()) {
            McFriend.LOGGER.info("Боря: голоден — ты в шахте, вниз просить не иду");
            who.hunger().notWait();
            if (this.askedQuestion) {
                who.hunger().didNotAsk();
            }

            this.ended = true;
        } else {
            long to = this.takeTo;

            for (BoryaEntity.PickedUp p : who.picksUp()) {
                if (p.whenName() > this.takeTo) {
                    to = Math.max(to, p.whenName());
                    if (p.offFrom() == you) {
                        if (this.atOnce.isEmpty()) {
                            this.atOnceWith = now2;
                        }

                        this.atOnce.add(p);
                    }
                }
            }

            this.takeTo = to;
            if (!this.atOnce.isEmpty()) {
                BoryaEntity.PickedUp answer = answer(this.atOnce);
                if (!Eat.mayFromHand(answer.what()) && now2 - this.atOnceWith < 80L && foodInPlace(who, world3, you, this.atOnce, now2)) {
                    this.wait2(who, world3, you, now2);
                    return;
                }

                if (this.atOnce.size() > 1) {
                    McFriend.LOGGER
                        .info("Боря: голоден — ты кинул разом {} вещей: отвечаю на {}, прочее молча себе", this.atOnce.size(), description(gift(answer)));
                }

                this.atOnce.clear();
                if (this.askedQuestion
                    || this.reminded
                    || Eat.mayFromHand(answer.what())
                    || golden(gift(answer))) {
                    this.askedQuestion = false;
                    who.hunger().notWait();
                    this.far2(who, you, gift(answer), now2);
                    return;
                }
            }

            if (!this.askedQuestion) {
                double d = distance(who, you);
                if (!(d > 80.0) && now2 - this.stepWith <= 1200L) {
                    if (d <= 10.0) {
                        this.nearbyAsked = true;
                    } else if (d > 16.0) {
                        this.nearbyAsked = false;
                    }

                    if (this.notNearest(who, you, now2) && teleport(who, you, "голоден, иду просить еду")) {
                        this.nearestWith = -1L;
                    } else if (!this.nearbyAsked) {
                        this.alongWillReach(who, playerPos(you), 3.0);
                    } else if (!visible(who, you)) {
                        B fromWhere = sightPoint(who, you);
                        this.alongWillReach(who, fromWhere != null ? fromWhere : playerPos(you), fromWhere != null ? 1.0 : 3.0);
                    } else {
                        if (this.trip >= 0 && who.trip() == this.trip) {
                            who.stop();
                            this.trip = -1;
                        }

                        this.look2(who, you);
                        if (!who.bubble().say() || now2 - this.stepWith >= 100L) {
                            String key = ask(who, now2);
                            this.askedQuestion = true;
                            this.askedQuestionIn = now2;
                            this.waitTo = now2 + (this.reminded ? 30 : 10) * 20L;
                            who.hunger().wait2(playerId(you));
                            who.hunger().asked(now2);
                            McFriend.LOGGER.info("Боря: голоден — прошу у тебя еду ({}), жду ответа колесом", key);
                        }
                    }
                } else {
                    this.ended = true;
                }
            } else if (who.weather().outsideRain() && !who.weather().inSheltered()) {
                McFriend.LOGGER.info("Боря: голоден — пошёл дождь, ждать ответа не стал, прячусь");
                who.hunger().notWait();
                who.hunger().didNotAsk();
                this.ended = true;
            } else {
                boolean no = who.hunger().answerNo2();
                if (!no && now2 <= this.waitTo) {
                    this.wait2(who, world3, you, now2);
                } else if (!no && !this.reminded && !this.own) {
                    McFriend.LOGGER.info("Боря: голоден — ты промолчал, напоминаю");
                    this.reminded = true;
                    this.askedQuestion = false;
                    this.stepWith = now2 - 100L;
                } else {
                    McFriend.LOGGER.info("Боря: голоден — ты {}", no ? "ответил «Нет»" : "промолчал");
                    who.hunger().notWait();
                    if (this.own) {
                        Remark.say2(who, Lines.FOOD_MY_NO, null);
                        pout(who, you, now2 + 1200L);
                        who.hurtBehindMines(now2 + 1200L);
                    } else {
                        Remark.say2(who, Lines.FOOD_WELL_THEN_ALRIGHT, null);
                    }

                    this.ended = true;
                }
            }
        }
    }

    private BoryaEntity.PickedUp answer(List<BoryaEntity.PickedUp> atOnce) {
        for (BoryaEntity.PickedUp p : atOnce) {
            if (Eat.mayFromHand(p.what())) {
                return p;
            }
        }

        for (BoryaEntity.PickedUp p : atOnce) {
            if (golden(gift(p))) {
                return p;
            }
        }

        return atOnce.get(0);
    }

    private void far2(BoryaEntity who, P you, S far2, long now2) {
        if (brew(far2)) {
            return;
        }
        McFriend.LOGGER.info("Боря: голоден — ты дал {}", description(far2));
        if (accepted(far2)) {
            S inSack = matching(who, far2);
            if (!empty(inSack)) {
                this.thank = true;
                this.beganExists(who, inSack);
            } else {
                Remark.say2(who, this.own ? Lines.FOOD_MY_THANKS : Lines.FOOD_THANKS, null);
                this.ended = true;
            }
        } else if (!golden(far2)) {
            this.show2(who, takeBack(who, far2), you, now2);
            Remark.say2(who, Lines.FOOD_NOT_FOOD, null);
            if (!this.reminded) {
                this.reminded = true;
                this.stepWith = now2;
            } else {
                this.ended = true;
            }
        } else {
            if (!Remark.say2(who, Lines.FOOD_GOLD_IN_PLACE, this)) {
                who.bubble().say2(Eat.phrase(who, Lines.FOOD_REMINDED), "спокойно", this);
            }

            this.reminded = true;
            this.askedQuestion = true;
            this.askedQuestionIn = now2;
            this.waitTo = now2 + 600L;
            who.hunger().wait2(playerId(you));
            McFriend.LOGGER.info("Боря: голоден — ты дал яблоко вместо еды: сберегу, жду обычную еду");
        }
    }

    boolean alongWillReach(BoryaEntity who, B whereTo, double nearest) {
        double dx = who.getX() - (blockX(whereTo) + 0.5);
        double dz = who.getZ() - (blockZ(whereTo) + 0.5);
        if (Math.hypot(dx, dz) <= nearest && Math.abs(who.getY() - blockY(whereTo)) < 2.5) {
            return true;
        }

        boolean go2 = this.trip >= 0 && who.trip() == this.trip;
        boolean went = this.sentOff == null || distanceSquared(this.sentOff, whereTo) > 9.0;
        if (!go2 || went) {
            who.swimming(true);
            who.building3(false);
            who.hurry(true);
            if (walk(who, whereTo)) {
                this.trip = who.trip();
                this.sentOff = fixed(whereTo);
            }
        }

        return false;
    }

    void alongTheWay(BoryaEntity who, W world3, double sated) {
        if (age(who) % 20 == 0) {
            long now2 = time(world3);
            if (who.getHealth() < who.getMaxHealth() * 0.35F && now2 >= this.goldIn) {
                for (int i = 0; i < size(who); i++) {
                    S s = stack(who, i);
                    if (golden(s)) {
                        eatApple(who, world3, s);
                        this.goldIn = now2 + 600L;
                        Remark.say2(who, Lines.FOOD_GOLD_ATE, null);
                        McFriend.LOGGER.info("Боря: съел золотое яблоко от беды, здоровье {}", who.getHealth());
                        return;
                    }
                }
            }

            if (who.switched("ходить за мной") && sated >= 5.0 && sated < 7.0 && now2 >= this.grumbleIn) {
                if (this.grumbleIn != 0L) {
                    Remark.say2(who, Lines.FOOD_GRUMBLE, null);
                }

                this.grumbleIn = now2 + (this.grumbleIn == 0L ? 600 + random(who, 600) : 2400 + random(who, 1200));
            }

            P you = visibleOwner(who);
            if (you != null) {
                if (hunger(you) <= 6 && now2 >= this.fromGaveOwnIn && !who.angry()) {
                    for (int i = 0; i < size(who); i++) {
                        S s = stack(who, i);
                        if (deliverable(s)) {
                            this.fromGaveOwnIn = now2 + 6000L;
                            Remark.say2(who, Lines.FOOD_GIVES_OWN, null);
                            this.deferred3(1, you, now2);
                            McFriend.LOGGER.info("Боря: у тебя полоска еды почти пустая — отдал своё");
                            return;
                        }
                    }
                }

                if (eating(you) && askedWouldPiece(who, sated) && who.hunger().mayPiece(now2) && Remark.say2(who, Lines.FOOD_YOU_FOOD, null)) {
                    who.hunger().piece(playerId(you), now2);
                }
            }
        }
    }

    void fromGive(BoryaEntity who, W world3, long now2) {
        P you = this.you;
        if (you != null && playerAlive(you) && sameWorld(you, world3)) {
            if (this.fromGiveWith == 0L) {
                this.fromGiveWith = now2;
                this.far = movedAway(you);
            }

            if (this.threwIn != 0L || !(distance(who, you) > 3.5) && seePlayer(who, you)) {
                this.look2(who, you);
                if (this.threwIn == 0L) {
                    if (this.trip >= 0 && who.trip() == this.trip) {
                        who.stop();
                        this.trip = -1;
                    }

                    int exists = food2(who);
                    Set<String> mark2 = new HashSet<>();
                    mark2.add("охота");

                    for (int i = 0; i < size(who); i++) {
                        if (raw(stack(who, i))) {
                            mark2.add("сырое");
                        }
                    }

                    if (this.foodSelf) {
                        mark2.add("ел сам");
                    }

                    String key = deliveryLine(who, you, exists, mark2);
                    McFriend.LOGGER.info("Боря: «Найди еды» — принёс тебе {} ({})", exists, key);
                    if (exists > 0) {
                        this.deferred3(-1, you, now2);
                    }

                    this.threwIn = now2;
                }

                if (who.foundFoodBehindMe()) {
                    who.flip("ходить за мной", true);
                }

                who.foundFood(null, 0L, false);
                this.ended = true;
            } else if (distance(who, you) > 60.0) {
                this.atMet = true;
                this.atMetFor = who.foundFoodWith();
                this.ended = true;
                McFriend.LOGGER.info("Боря: «Найди еды» — ты дальше {} блоков, ношу с собой, отдам при встрече", 60);
            } else if (this.notNearest(who, you, now2) && teleport(who, you, "«Найди еды», несу тебе")) {
                this.nearestWith = -1L;
            } else if (now2 - this.fromGiveWith > 6000L) {
                McFriend.LOGGER.info("Боря: «Найди еды» — до тебя не дойти, бросаю");
                who.foundFood(null, 0L, false);
                this.ended = true;
            } else {
                if (now2 % 10L == 0L || lookingAtPrey()) {
                    this.look2(who, visible(who, you) ? you : null);
                }

                this.goFar(who, playerPos(you), now2);
            }
        } else {
            who.foundFood(null, 0L, false);
            this.ended = true;
        }
    }

    boolean towardThrow(BoryaEntity who, W world3, long now2) {
        if (this.towardThrowWent) {
            S own = selectFood(who, satiety(who));
            if (!empty(own)) {
                this.towardThrowWent = false;
                McFriend.LOGGER.info("Боря: голоден, искал еду — поднял, что ты кинул: ем {}", description(own));
                this.beganExists(who, own);
                return true;
            }
        }

        E thing2 = nearestDrop(who, thrownFood(who, world3, now2));
        if (thing2 == null) {
            if (this.towardThrowWent) {
                this.towardThrowWent = false;
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }
            }

            return false;
        } else {
            if (!this.towardThrowWent) {
                McFriend.LOGGER.info("Боря: голоден, ищу еду — ты кинул {}, беру", dropName(thing2));
            }

            this.towardThrowWent = true;
            this.look2(who, thing2);
            if (reachable(who, thing2)) {
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }

                clearDelay(thing2);

                if (!pull(who, thing2) && this.cannotTake(who, thing2, now2)) {
                    this.towardThrowWent = false;
                    return false;
                }

                return true;
            } else {
                if (now2 - this.towardThrowSentOff >= 20L || who.goalsMove() == null) {
                    this.towardThrowSentOff = now2;
                    if (walk(who, dropPos(thing2))) {
                        this.trip = who.trip();
                    }
                }

                return true;
            }
        }
    }

    void picksUp(BoryaEntity who, W world3, long now2) {
        List<E> lying = loot(world3);
        P tookAway = this.whoTookAway(world3, lying);
        if (tookAway != null) {
            McFriend.LOGGER.info("Боря: голоден — ты подобрал мою добычу, прошу назад");
            who.bubble().breakOff(this.huntWhose);
            who.notWanted("голод: охота");
            this.look2(who, null);
            this.you = tookAway;
            this.own = true;
            this.askedQuestion = false;
            this.reminded = false;
            this.step2 = Step.ASKED;
            this.stepWith = now2;
            clearLoot();
        } else {
            boolean pulled = false;

            for (E e : lying) {
                if (dropAlive(e) && wet(e) && !reachable(who, e) && dropDistance(who, e) <= 4.0 && canSeeDrop(who, e) && pull(who, e)) {
                    McFriend.LOGGER
                        .info(
                            "Боря: голоден — добыча {} на воде в {} бл: притянул к себе",
                            dropName(e),
                            String.format(Locale.ROOT, "%.1f", dropDistance(who, e))
                        );
                    pulled = true;
                }
            }

            if (pulled) {
                lying = lying.stream().filter(this::dropAlive).collect(java.util.stream.Collectors.toList());
            }

            E nearest = nearestDrop(who, lying);
            if (nearest != null && !reachable(who, nearest)) {
                double d3 = dropDistance(who, nearest);
                if (d3 < this.nearestToward - 0.5) {
                    this.nearestToward = d3;
                    this.nearestIn = now2;
                } else if (now2 - this.nearestIn > 100L) {
                    McFriend.LOGGER
                        .info(
                            "Боря: голоден — к добыче {} не подойти 5 с, бросаю{}",
                            shortPos(dropPos(nearest)),
                            wet(nearest) ? " (в воде)" : ""
                        );
                    if (wet(nearest)) {
                        Remark.say2(who, Lines.FOOD_MEAT_IN_WATER, null);
                    }

                    nearest = null;
                }
            }

            if (nearest != null && now2 - this.stepWith <= PICKS_UP) {
                this.look2(who, nearest);
                if (reachable(who, nearest)) {
                    if (this.trip >= 0 && who.trip() == this.trip) {
                        who.stop();
                        this.trip = -1;
                    }
                } else {
                    if (now2 - this.sentOffIn >= 20L
                        && (who.goalsMove() == null || this.whereTo == null || distanceSquared(dropPos(nearest), this.whereTo) > 2.25)) {
                        this.sentOffIn = now2;
                        this.whereTo = dropPos(nearest);
                        if (walk(who, dropPos(nearest))) {
                            this.trip = who.trip();
                        }
                    }
                }
            } else {
                who.notWanted("голод: охота");
                this.look2(who, null);
                this.hunt2 = true;
                this.ate(who);
            }
        }
    }

    void beganGoAround(BoryaEntity who, W world3) {
        this.goAroundYou = closePlayer(who, world3);
        centerX = goAroundYou != null ? playerX(goAroundYou) : who.getX();
        centerZ = goAroundYou != null ? playerZ(goAroundYou) : who.getZ();
        double dx = who.getX() - centerX;
        double dz = who.getZ() - centerZ;
        goAroundCorner = dx * dx + dz * dz < 1.0 ? angleSeed(who) * Math.PI * 2.0 : Math.atan2(dz, dx);
        this.goAroundPoint = 0;
        this.trip = -1;
        McFriend.LOGGER.info("Боря: голоден — зверей в {} бл нет, обхожу округу {}", 64, this.goAroundYou != null ? "вокруг тебя" : "вокруг себя");
    }

    void goAround(BoryaEntity who, W world3, long now2) {
        if (!this.beastAlongPath(who, world3, now2, false)) {
            if (this.goAroundPoint >= 8) {
                who.hunger().goAround(now2);
                McFriend.LOGGER.info("Боря: голоден — обошёл округу, зверей нет");
                noPrey(now2 + 600L);
                this.ended = true;
            } else if (this.trip >= 0) {
                boolean go2 = who.trip() == this.trip;
                boolean far = this.goAroundYou != null
                    && playerAlive(goAroundYou)
                    && sameWorld(goAroundYou, world3)
                    && distance(who, goAroundYou) > 64.0 * (this.goAroundWidth ? 2.0 : 1.0);
                boolean stands = false;
                if (go2 && now2 - this.pointCheck >= 60L) {
                    double d3 = pointDistance(who, pointWhereTo);
                    stands = d3 > this.pointWas - 2.0;
                    this.pointWas = d3;
                    this.pointCheck = now2;
                }

                if (!go2 || far || stands || now2 - this.pointWith >= 600L) {
                    if (go2) {
                        who.stop();
                    }

                    if (far || stands) {
                        McFriend.LOGGER
                            .info("Боря: голоден — обход: к точке {} {}, дальше", this.goAroundPoint + 1, far ? "ушёл бы от тебя дальше 64" : "не подойти");
                    }

                    this.trip = -1;
                    this.goAroundPoint++;
                }
            } else {
                boolean aroundYou = this.goAroundYou != null && playerAlive(goAroundYou) && sameWorld(goAroundYou, world3);
                double x = aroundYou ? playerX(goAroundYou) : centerX;
                double z = aroundYou ? playerZ(goAroundYou) : centerZ;
                double radius = (this.goAroundYou != null ? 48.0 : 64.0) * (this.goAroundWidth ? 2.0 : 1.0);
                double corner2 = this.goAroundCorner + this.goAroundPoint * (Math.PI / 4);
                B whereTo = null;

                for (double r : new double[]{radius, radius - 12.0, radius - 24.0, radius + 12.0}) {
                    whereTo = ground(world3, (int)Math.floor(x + Math.cos(corner2) * r), (int)Math.floor(z + Math.sin(corner2) * r));
                    if (whereTo != null) {
                        break;
                    }
                }

                if (whereTo == null) {
                    McFriend.LOGGER.info("Боря: голоден — обход: точка {} из {} в воде, в лаве или не загружена, дальше", this.goAroundPoint + 1, 8);
                    this.goAroundPoint++;
                } else {
                    McFriend.LOGGER.info("Боря: голоден — обход: точка {} из {}, {}", new Object[]{this.goAroundPoint + 1, 8, shortPos(whereTo)});
                    who.hurry(false);
                    who.swimming(false);
                    who.building3(false);
                    if (walk(who, whereTo)) {
                        this.trip = who.trip();
                        this.pointWith = now2;
                        this.pointWhereTo = whereTo;
                        this.pointWas = pointDistance(who, whereTo);
                        this.pointCheck = now2;
                    } else {
                        this.goAroundPoint++;
                    }
                }
            }
        }
    }

    void wait2(BoryaEntity who, W world3, P you, long now2) {
        E thing2 = nearestDrop(who, thrownBy(who, world3, you, now2));
        if (thing2 == null) {
            this.look2(who, you);
            if (who.switched("ходить за мной")) {
                if (this.alongWillReach(who, playerPos(you), 3.0) && this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }
            } else {
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }
            }
        } else {
            this.waitTo++;
            this.look2(who, thing2);
            if (reachable(who, thing2)) {
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }

                // Поднимает сам сбор вещей; если не выходит, ожидание ответа больше не продлеваю.
                this.cannotTake(who, thing2, now2);
            } else {
                if (now2 - this.sentOffIn >= 20L && (who.goalsMove() == null || this.whereTo == null || distanceSquared(dropPos(thing2), this.whereTo) > 2.25)) {
                    this.sentOffIn = now2;
                    this.whereTo = dropPos(thing2);
                    if (walk(who, dropPos(thing2))) {
                        this.trip = who.trip();
                    }
                }
            }
        }
    }

    private double centerX;
    private double centerZ;

    /** A blocked item should not keep Borya waiting indefinitely for a reply. */
    static final class PickupRetry {
        private final Map<UUID, Long> blocked = new HashMap<>();
        private UUID target;
        private long since;

        void begin(long now) {
            target = null;
            blocked.values().removeIf(until -> until <= now);
        }

        boolean allowed(UUID item, long now) {
            return now >= blocked.getOrDefault(item, Long.MIN_VALUE);
        }

        boolean failed(UUID item, long now) {
            if (!item.equals(target)) {
                target = item;
                since = now;
            }
            if (now - since < CANNOT_TAKE) return false;
            target = null;
            blocked.put(item, now + CANNOT_TAKE_BREAK_TIME);
            return true;
        }
    }

    final boolean mayTake(E item, long now) {
        return pickup.allowed(dropId(item), now);
    }

    private boolean cannotTake(BoryaEntity who, E item, long now) {
        if (!pickup.failed(dropId(item), now)) return false;
        McFriend.LOGGER.info("Боря: голоден — {} не поднять за {} с (мешок {}), минуту не жду",
                dropName(item), CANNOT_TAKE / 20L, Excess.packed(who) ? "забит" : "не берёт");
        return true;
    }

    private boolean foodInPlace(BoryaEntity who, W world, P player, List<BoryaEntity.PickedUp> batch, long now) {
        if (batch.isEmpty()) return false;
        long first = Long.MAX_VALUE;
        long last = Long.MIN_VALUE;
        for (BoryaEntity.PickedUp piece : batch) {
            first = Math.min(first, piece.throwName3());
            last = Math.max(last, piece.throwName3());
        }
        for (E item : foodFrom(who, world, player)) {
            long thrown = now - itemAge(item);
            if (thrown >= first - 30L && thrown <= last + 30L) return true;
        }
        return false;
    }

    private S offeredBack;

    private void show2(BoryaEntity who, S what, P player, long now) {
        fromGiveBack(who);
        if (empty(what)) return;
        if (!empty(offHand(who))) {
            tossBack(who, what, player);
            return;
        }
        offeredBack = what;
        whomDat = player;
        backWith = now;
        setOffHand(who, what);
        who.show2(true);
    }

    static boolean finishShowing(long elapsed, boolean speaking) {
        return elapsed > 80 || elapsed > 20 && !speaking;
    }

    private void show(BoryaEntity who, long now) {
        if (offeredBack == null) return;
        watchOffHand(who);
        if (finishShowing(now - backWith, who.bubble().say())) fromGiveBack(who);
    }

    private void fromGiveBack(BoryaEntity who) {
        if (offeredBack == null) return;
        S held = offHand(who);
        who.show2(false);
        Gaze.release2(who, null);
        // An equipment change may have replaced the item during the gesture.
        if (held == offeredBack && !empty(held)) {
            setOffHand(who, emptyStack());
            tossBack(who, held, whomDat);
        }
        offeredBack = null;
        whomDat = null;
    }

    abstract UUID dropId(E item);
    abstract int itemAge(E item);
    abstract List<E> thrownBy(BoryaEntity who, W world, P player, long now);
    abstract List<E> foodFrom(BoryaEntity who, W world, P player);
    abstract S offHand(BoryaEntity who);
    abstract S emptyStack();
    abstract void setOffHand(BoryaEntity who, S what);
    abstract void tossBack(BoryaEntity who, S what, P player);
    abstract void watchOffHand(BoryaEntity who);

    private E nearestDrop(BoryaEntity who, List<E> items) {
        E nearest = null;
        double distance = Double.MAX_VALUE;
        for (E item : items) {
            double d = dropDistanceSquared(who, item);
            if (nearest == null || d < distance) {
                nearest = item;
                distance = d;
            }
        }
        return nearest;
    }

    enum Plan {
        NOTHING,
        CHEST,
        HUNT,
        ASKED,
        GO_AROUND,
        HOME2,
        TOWARD_YOU_DAT,
        FROM_GIVE,
        VILLAGE,
        UP;
    }

    enum Step {
        FOOD,
        TOWARD_CHEST,
        CHEST,
        HUNT,
        PICKS_UP,
        ASKED,
        GO_AROUND,
        HOME2,
        TOWARD_YOU_DAT,
        GIVES,
        UP;
    }

    private static final class Pen<B> {
        final B where;
        final boolean enclosed;
        final long until;

        Pen(B where, boolean enclosed, long until) {
            this.where = where;
            this.enclosed = enclosed;
            this.until = until;
        }
    }

    private final Map<UUID, Pen<B>> pens = new HashMap<>();

    private boolean inPen(W world, A animal, long now) {
        B pos = preyPos(animal);
        UUID id = preyId(animal);
        Pen<B> cached = pens.get(id);
        if (cached != null && foodSearch().manhattan(cached.where, pos) <= 2) return cached.enclosed;
        boolean enclosed = foodSearch().enclosed(world, pos);
        pens.put(id, new Pen<>(pos, enclosed, now + 600));
        McFriend.LOGGER.info("Боря: голоден — {} {}: {}", preyName(animal), preyLocation(animal),
                enclosed ? "в загоне, не трогаю" : "не в загоне");
        return enclosed;
    }

    private void takeWeapon(BoryaEntity who) {
        if (!Gear.bestSword(who).isEmpty()) {
            who.gear().tookOutSword(who, null);
            return;
        }
        S axe = bestAxe(who);
        if (empty(axe) || axe == hand(who)) return;
        for (int i = 0; i < size(who); i++) {
            if (stack(who, i) == axe) {
                equipAxe(who, i, axe);
                byTakeAxe = true;
                return;
            }
        }
    }

    private void noRoomForFood(BoryaEntity who, W world) {
        long now = time(world);
        if (!makeRoom(who, world, now)) {
            chestNoRoomTo = now + NO_ROOM_BREAK_TIME;
            McFriend.LOGGER.info("Боря: голоден — к сундукам за едой {} с не хожу, места в мешке не сделать",
                    NO_ROOM_BREAK_TIME / 20L);
        }
    }
    abstract FoodSearch<W, B, ?> foodSearch();
    abstract S bestAxe(BoryaEntity who);
    abstract S hand(BoryaEntity who);
    abstract void equipAxe(BoryaEntity who, int slot, S axe);
    abstract void stowAxe(BoryaEntity who);
    abstract boolean makeRoom(BoryaEntity who, W world, long now);
    abstract W server(BoryaEntity who);
    abstract long time(W world);
    abstract double distance(BoryaEntity who, P you);
    abstract boolean visible(BoryaEntity who, P you);
    abstract boolean eitherUnderground(BoryaEntity who, P you);
    abstract boolean surface(BoryaEntity who, W world);
    abstract boolean skipSearch(BoryaEntity who);
    abstract S selectFood(BoryaEntity who, double sated);
    abstract S receivedPortion(BoryaEntity who, BoryaEntity.PickedUp piece);
    abstract String description(S stack);
    abstract boolean empty(S stack);
    abstract boolean berryPatch(BoryaEntity who, W world);
    abstract String chestLocation();
    abstract B foreignChest();
    abstract void requestFood(boolean arrived, long to);
    abstract void resetHunt();
    abstract void clearActive(BoryaEntity who);
    abstract void closeChest(W world);
    abstract P closePlayer(BoryaEntity who, W world);
    abstract P anyPlayer(BoryaEntity who, W world);
    abstract boolean inVillage(BoryaEntity who, W world3, boolean button, long now2);
    S food;
    S costume;

    MealRoutine(S none) {
        food = costume = none;
    }

    abstract S handStack(BoryaEntity who);
    abstract void handStack(BoryaEntity who, S value);
    abstract S stowHand(BoryaEntity who, S held);
    abstract S oneMeal(S stack);
    abstract void clearSlot(BoryaEntity who, int i);

    final void tookOff(BoryaEntity who) {
        food = emptyStack();
        if (!inHand) return;
        inHand = false;
        if (handStack(who) == costume) {
            handStack(who, emptyStack());
            BerryAccess.chance(who, 2.0F);
        } else {
            for (int i = 0; i < size(who); i++) {
                if (stack(who, i) != costume) continue;
                clearSlot(who, i);
                break;
            }
        }
        costume = emptyStack();
    }
    abstract void aim(BoryaEntity who, Object target);
    final void look2(BoryaEntity who, Object target) {
        if (gaze != null && gaze != target) Gaze.release2(who, gaze);
        gaze = target;
        aim(who, target);
    }
    abstract boolean angryNearby(BoryaEntity who, W world);
    abstract boolean night(W world);
    abstract void prepare(S what);
    abstract boolean raw(S what);
    abstract float randomFloat(BoryaEntity who);
    abstract int duration(S what);
    abstract S portion();
    abstract void startUsing(BoryaEntity who);
    abstract void burp(BoryaEntity who);
    abstract B homePos(HomeMemory.Home home);
    abstract boolean available(P you, W world);
    abstract B playerPos(P you);
    abstract double distanceSquared(B left, B right);
    abstract boolean walk(BoryaEntity who, B destination);
    abstract String preyName(A animal);
    abstract String preyLocation(A animal);
    abstract boolean seePrey(BoryaEntity who, A animal);
    abstract int size(BoryaEntity who);
    abstract S stack(BoryaEntity who, int i);
    private boolean deliverable(S stack) {
        return edible(stack) && !golden(stack);
    }
    abstract int count(S stack);
    abstract void drop(BoryaEntity who, S stack, int howMany, P you);
    abstract P player(W world, UUID id);
    abstract boolean sameWorld(P you, W world);
    abstract void remember(P you);
    abstract int randomGoal(BoryaEntity who);
    abstract String location(BoryaEntity who);
    final void hold(BoryaEntity who, S what) {
        S held = handStack(who);
        S rest = empty(held) ? emptyStack() : stowHand(who, held);
        if (!empty(rest)) {
            handStack(who, rest);
            return;
        }
        costume = oneMeal(what);
        handStack(who, costume);
        BerryAccess.chance(who, 0.0F);
        inHand = true;
    }
    abstract double consume(BoryaEntity who);
    private boolean hasPortion(BoryaEntity who) {
        S food = portion();
        for (int i = 0; i < size(who); i++) {
            if (stack(who, i) == food) return edible(food);
        }
        return false;
    }

    static boolean hungryWithoutFood(BoryaEntity who) {
        double sated = satiety(who);
        return sated < FOOD_LOWER && Eat.choice(who, sated).isEmpty();
    }
    abstract boolean edible(S stack);
    abstract void openChest(W world);
    abstract Object chestCenter();
    abstract long chestId();
    abstract void swing(BoryaEntity who);
    abstract C storage(BoryaEntity who, W world);
    abstract int slots(C box);
    abstract S contents(C box, int i);
    abstract boolean maySelfServe(S stack);
    abstract double restores(S stack);
    abstract S splitOne(S stack);
    abstract boolean store(BoryaEntity who, S stack);
    abstract void refund(S stack);
    abstract void rememberFood(BoryaEntity who, S stack);
    abstract void update(C box, int i, S stack);
    abstract void changed(C box);
    abstract List<A> candidates(BoryaEntity who, W world, int far);
    abstract double preyDistanceSquared(BoryaEntity who, A animal);
    abstract UUID preyId(A animal);
    abstract boolean swimming(A animal);
    abstract boolean alive(A animal);
    abstract boolean killedBy(BoryaEntity who, A animal);
    abstract void markKill(BoryaEntity who, A animal, long until);
    abstract void failedHunt(long until);
    abstract double preyDistance(BoryaEntity who, A animal);
    abstract B preyPos(A animal);
    abstract boolean inWater(BoryaEntity who);
    abstract double preyHeight(A animal);
    abstract S gift(BoryaEntity.PickedUp piece);
    abstract boolean golden(S s);
    abstract boolean teleport(BoryaEntity who, P you, String why);
    abstract B sightPoint(BoryaEntity who, P you);
    abstract UUID playerId(P you);
    abstract void pout(BoryaEntity who, P you, long until);
    final Eat.Speech speech = new Eat.Speech();

    final String ask(BoryaEntity who, long now) {
        Eat.Speech line = new Eat.Speech();
        if (own) {
            line.kind = Lines.FOOD_MY;
        } else if (reminded) {
            line.kind = Lines.FOOD_REMINDED;
        } else {
            line.kind = now <= requestWordTo ? speech.kind : null;
            speech.kind = null;
            if (Lines.FOOD_ARRIVED_HE.equals(line.kind)) {
                who.hunger().waitedUntil(who);
            } else if (who.hunger().waitYouDat() || who.hunger().waitWould(who, now)) {
                who.hunger().waitedUntil(who);
                line.kind = Lines.FOOD_WAIT;
            } else if (line.kind == null) {
                line.kind = Lines.FOOD_ASKED;
            }
        }
        if (!Remark.say2(who, line.kind, this)) {
            who.bubble().say2(Eat.phrase(who, line.kind), "спокойно", this);
        }
        return line.kind.getPath();
    }
    abstract boolean brew(S stack);
    abstract boolean accepted(S stack);
    abstract S matching(BoryaEntity who, S stack);
    abstract S takeBack(BoryaEntity who, S stack);
    abstract int blockX(B pos);
    abstract int blockY(B pos);
    abstract int blockZ(B pos);
    abstract B fixed(B pos);
    abstract int age(BoryaEntity who);
    abstract void eatApple(BoryaEntity who, W world, S s);
    abstract int random(BoryaEntity who, int bound);
    abstract P visibleOwner(BoryaEntity who);
    abstract int hunger(P you);
    abstract boolean eating(P you);
    abstract boolean playerAlive(P you);
    abstract boolean movedAway(P you);
    abstract boolean seePlayer(BoryaEntity who, P you);
    abstract boolean lookingAtPrey();
    abstract boolean inventoryFull(P player);
    final String deliveryLine(BoryaEntity who, P you, int exists, Set<String> marks) {
        Eat.Speech line = new Eat.Speech();
        line.kind = who.foundFoodCalledOver()
            ? (exists == 0 ? Lines.FOUND_BEHIND_ME_EMPTY : Lines.FOUND_BEHIND_ME_HOLD)
            : exists == 0 ? Lines.FOUND_NOTHING : far ? Lines.FOUND_FOUND_YOU_DAT
            : inventoryFull(you) ? Lines.FOUND_FULL : Lines.FOUND_HOLD;
        Remark.say2(who, line.kind, null, marks);
        return line.kind.getPath();
    }
    abstract void hit(BoryaEntity who, A z2, long now2);
    abstract void identifyPrey(A animal, Eat.Speech line);
    final void notTookOut(BoryaEntity who, A animal, long now) {
        Eat.Speech line = new Eat.Speech();
        identifyPrey(animal, line);
        double higher = preyHeight(animal) - who.getY();
        String where = higher > 1.5 ? "выше" : higher < -1.5 ? "ниже" : "за преградой";
        if (line.kind != null) Remark.say2(who, line.kind, null, java.util.Collections.singleton(where));
        failedHunt(now + 600L);
    }
    abstract List<E> thrownFood(BoryaEntity who, W world, long now);
    abstract List<E> loot(W world);
    abstract String dropName(E item);
    abstract boolean reachable(BoryaEntity who, E item);
    abstract void clearDelay(E item);
    abstract boolean pull(BoryaEntity who, E item);
    abstract B dropPos(E item);
    private final Map<UUID, E> huntedDrops = new HashMap<>();
    private final Map<UUID, Map<I, Integer>> inventoryBefore = new HashMap<>();

    final void clearLoot() {
        huntedDrops.clear();
        inventoryBefore.clear();
    }
    abstract boolean dropAlive(E item);
    abstract boolean wet(E item);
    abstract double dropDistance(BoryaEntity who, E item);
    abstract double dropDistanceSquared(BoryaEntity who, E item);
    abstract boolean canSeeDrop(BoryaEntity who, E item);
    abstract String shortPos(B pos);
    abstract double playerX(P player);
    abstract double playerZ(P player);
    abstract double angleSeed(BoryaEntity who);
    abstract void noPrey(long until);
    abstract double pointDistance(BoryaEntity who, B pos);
    abstract B ground(W world, int x, int z);
    abstract Iterable<P> witnesses(W world);
    abstract I droppedItem(E drop);
    abstract boolean spectator(P player);
    abstract double pickupDistance(P player, E drop);
    abstract double witnessDistance(P player, E drop);
    abstract int inventoryCount(P player, I item);

    final P whoTookAway(W world, List<E> lying) {
        P tookAway = null;
        Set<UUID> exists = new HashSet<>();
        for (E drop : lying) exists.add(dropId(drop));
        java.util.Iterator<Map.Entry<UUID, E>> it = huntedDrops.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, E> entry = it.next();
            if (exists.contains(entry.getKey())) continue;
            it.remove();
            if (tookAway != null) continue;
            E drop = entry.getValue();
            I item = droppedItem(drop);
            for (P player : witnesses(world)) {
                Map<I, Integer> before = inventoryBefore.get(playerId(player));
                if (!spectator(player) && pickupDistance(player, drop) <= PICKED_UP_YOU
                        && before != null && inventoryCount(player, item) > before.getOrDefault(item, 0)) {
                    tookAway = player;
                    break;
                }
            }
        }
        for (E drop : lying) {
            if (huntedDrops.putIfAbsent(dropId(drop), drop) != null) continue;
            I item = droppedItem(drop);
            for (P player : witnesses(world)) {
                if (witnessDistance(player, drop) <= 32.0) {
                    inventoryBefore.computeIfAbsent(playerId(player), id -> new HashMap<>())
                        .putIfAbsent(item, inventoryCount(player, item));
                }
            }
        }
        return tookAway;
    }
}
