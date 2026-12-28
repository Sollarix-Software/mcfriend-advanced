package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Comparator;
import net.donila.friend.entity.WalkerEntity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.module.dynamictrees.DynamicTreesModule;
import net.donila.friend.wood.Chops;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.wood.Axes;
import net.donila.friend.wood.Request;
import net.donila.friend.wood.Trees;

/** State and lifecycle of a logging order, independent of world and entity mappings. */
public abstract class LoggingTask<W, P, V, E, U, S, T> implements Task {
    static final int RANK = 2;
    static final double HAND = 4.5;
    static final double ALONG_WILL_REACH = 2.5;
    static final int WAIT_AXE = 600;
    static final int WAIT_ANSWER = 1200;
    static final int RADIUS = 128;
    public static int radius = 128;
    static final int FAR2 = 256;
    static final double YOU_FAR = 60.0;
    static final double ALONG_STEPPED_TO = 60.0;
    static final double RAIN_YOU_NEARBY = 16.0;
    static final double HOME_FAR = 100.0;
    static final double TOWARD_SHELTERED = 6.0;
    static final int PILLAR_MAX = 32;
    static final int SWING = 5;
    static final double RESEND_FAR = 3.0;
    Trees.Search searching;
    int trip = -1;
    int upTripWire = -1;
    long upNotTo;
    static final long UP_AGAIN = 1200L;
    P sentOff;
    long goTo;
    P stands2;
    Trees.Tree tree;
    P choppedWood2;
    P beat2;
    double made;
    int swing;
    P jumpWith;
    boolean sid;
    long jumpIn;
    int notOnPrepGround;
    long pauseTo;
    V stepOffFrom;
    V stepWhereTo;
    int stepTick;
    int stepTick2;
    final List<E> throwName3 = new ArrayList<>();
    long throwIn = -1L;
    long picksUpTo = -1L;
    boolean fromGiveAgain;
    int again;
    BoryaEntity.PickedUp sawPicksUp;
    boolean ended;
    boolean yields2;
    Request requestWord;
    static final double TOOK_OUT_HEIGHT = 2.0;
    static final double TOOK_OUT_NEARBY = 3.0;
    static final double TOOK_OUT_SPIDER = 4.0;
    public static int cubeWall = 0;
    Workshop workshop;
    P ownCraftingTable;
    boolean craftGo;
    int logToCraft;
    int stickToCraft;
    Request.Step afterCraft;
    long craftNotEarly;
    int craftNotLeftPlace2;
    static final int CRAFT_ATTEMPTS = 2;
    static final double GO_STEP_AWAY = 1.5;
    static final double ONESELF_YOU_FAR = 48.0;
    static final int ONESELF_WITHOUT_HOME = 32;
    Request changesFor;
    int sawChanges;
    final LongOpenHashSet badPlace = new LongOpenHashSet();
    int notSteppedTo;
    final Set<P> cannotReach2 = new HashSet<>();
    P cannotReachFromWhere;
    public static final String BEHIND_ME = "за мной";
    static final int HELP_WITHOUT_COUNTS = 100000;
    static final int NEARBY_WITH_BY_YOU = 16;
    static final double SAW_CHOPPED_WOOD = 24.0;
    static final long CHOPPED_WOOD_NOW = 100L;
    static final double LEAVE_FAR = 20.0;
    static final int AFTER_LOADED = 200;
    static final int FAR_OFF_FROM_YOU_DAT = 64;
    long refusalInSeries = -1L;
    static final double WAIT_NEARBY = 3.0;
    static final int SEARCHING_AGAIN = 40;
    boolean searchingFar;
    boolean waitABitWillSay;
    long waitSearchIn;
    final List<P> yourLog = new ArrayList<>();
    static final int YOUR_ASIDE = 2;
    static final int YOUR_UP = 14;
    static final double STEP_SPEED = 0.216;
    static final int BRIDGE_MAX = 4;
    long remainderTo = -1L;
    P byRemainder;
    Object gaze;
    Request.Step gazeStep;
    static final double LOOK_ON_PREP_APPROACH = 32.0;
    static final double LOOK_ON_PREP_TREE = 5.0;
    static final double TREE_AHEAD = 60.0;
    static final int BEFOREHAND_REMAINED = 3;
    static final double HIGHER = 1.0;
    static final long WAIT_DESCENT = 1200L;
    static final long TRY_AGAIN = 400L;
    boolean upThrow;
    boolean willSayGiving;
    V youWhereThrow;
    static final double YOU_NOT_BY_RUN = 3.0;
    static final long THROW_NOT_EARLY = 20L;
    static final long THROW_NOT_LATER = 40L;
    long throwNotEarly;
    long throwNotLater;
    long willReachIn;
    static final double THROW_FROM_HERE = 5.0;
    long nearbyWith = -1L;
    static final int THROW_ACROSS_PREP = 20;
    static final int THROW_ON_PREP_MOVE = 100;
    static final int TOWARD_YOU_MAX = 16;
    static final int TOWARD_YOU_SEARCH = 6;
    static final int FAR_STANDS = 40;
    static final int UP_WAIT = 600;
    P towardYouDatLower;
    int towardYouDatTop;
    long towardTopWith = -1L;
    long standsWith = -1L;
    V standsWhere;
    long standsTick = -1L;
    boolean fromAfar;
    boolean sackFull;
    static final double PLACE_NEARBY = 16.0;
    P chestWhereTo;
    int chestStep;
    boolean homeNowhere;
    int homeTripWire = -1;
    long homeNotEarly;
    int homeSentOff;
    static final double HOME = 4.0;
    static final double HOME_BY_WALL = 16.0;
    static final int HOME_ATTEMPTS = 5;
    int lyingAtQuestion = -1;
    int glanceIn;
    static final int GLANCE_IN_GO = 1;
    static final int GLANCE_IN_LOOK = 2;
    static final int EMPTY_TOWARD_YOU_DAT = 3;
    static final double BY_CHEST = 5.0;
    static final long EMPTY_GO_LONG = 400L;
    long emptyGoWith = -1L;
    P sheltered2;

    @Override
    public String name() {
        Request r2 = this.requestWord;
        if (r2 != null && r2.step2 == Request.Step.CRAFT) {
            return "делает топор";
        } else {
            return r2 == null || !r2.oneself && (r2.youDat < 0 || !axeInDoes(r2.step2)) ? "добыть дерево" : "рубит себе дерево";
        }
    }

    @Override
    public int rank() {
        return 2;
    }

    @Override
    public String doing() {
        Request r2 = this.requestWord;
        if (r2 == null) {
            return "";
        }

        switch (r2.step2) {
            case AXE: return r2.askedAxe ? "ждёт топор" : "идёт просить топор";
            case SEARCH: return r2.far ? "ищет лес" : "ищет дерево";
            case ASKED_QUESTION: return "спрашивает про твоё дерево";
            case GO: return "идёт к дереву";
            case CHOPPED_WOOD: return (r2.help ? "помогает, " + r2.chopped : "рубит " + r2.chopped + "/" + r2.howMany)
                + (r2.pillar2.isEmpty() ? "" : ", на столбе " + r2.pillar2.size());
            case DESCENT: return "слезает";
            case FROM_GIVE: return "несёт тебе";
            case CHEST: return "несёт в сундук";
            case HID: return "прячется от дождя";
            case REPORT: return "говорит про сундук";
            case AT_MET: return "отдаёт при встрече";
            case PLACE: return "ждёт, когда у тебя будет место";
            case WAIT: return "ждёт тебя";
            case CRAFT: return "делает топор";
            default: throw new IllegalStateException(r2.step2.name());
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!available(who)) return false;
        Request order = who.firewood();
        if (order == null) return help(who);
        if (Tiredness.rested(who)) return false;
        if (order.go2()) return !Sleep.youLayDown(Wood.world(who), who) || onPrepHeight(order);
        return canDeliver(who, order, Wood.recipient(who, order));
    }

    private static boolean available(BoryaEntity who) {
        return ErrandWorld.server(who) && !who.isSleeping() && !who.inFaint();
    }

    private static boolean canDeliver(BoryaEntity who, Request order, double distance) {
        if (order.step2 == Request.Step.PLACE) {
            return distance <= PLACE_NEARBY && ErrandWorld.time(who) >= order.waitTo
                && Wood.fitsWhatCarry(who, Wood.whomDat(who, Wood.world(who), order));
        }
        return distance <= YOU_FAR && ErrandWorld.time(who) >= order.notEarly;
    }

    static boolean givingNow(BoryaEntity who) {
        Request order = who.firewood();
        return order != null && (order.step2 == Request.Step.PLACE || order.step2 == Request.Step.AT_MET)
            && available(who) && !Tiredness.rested(who) && canDeliver(who, order, Wood.recipient(who, order));
    }

    static boolean onPrepHeight(Request r2) {
        return !r2.pillar2.isEmpty() || !r2.bridge.isEmpty();
    }

    @Override
    public void begin(BoryaEntity who) {
        boolean thatSame = this.requestWord != null && this.requestWord == who.firewood();
        this.requestWord = who.firewood();
        this.searching = null;
        this.trip = -1;
        this.upTripWire = -1;
        this.stands2 = null;
        this.tree = null;
        this.choppedWood2 = null;
        this.jumpWith = null;
        this.stepWhereTo = null;
        this.sid = false;
        this.pauseTo = 0L;
        this.throwName3.clear();
        this.throwIn = -1L;
        this.picksUpTo = -1L;
        this.fromGiveAgain = false;
        this.again = 0;
        this.nearbyWith = -1L;
        this.fromAfar = false;
        this.sackFull = false;
        this.remainderTo = -1L;
        this.byRemainder = null;
        this.lyingAtQuestion = -1;
        this.glanceIn = 0;
        this.emptyGoWith = -1L;
        this.gaze = null;
        this.gazeStep = null;
        this.cannotReach2.clear();
        this.cannotReachFromWhere = null;
        this.searchingFar = false;
        this.waitABitWillSay = false;
        this.waitSearchIn = 0L;
        this.yourLog.clear();
        this.homeTripWire = -1;
        this.standsTick = -1L;
        this.towardTopWith = -1L;
        this.throwNotLater = 0L;
        if (!thatSame) {
            this.willSayGiving = false;
            this.sawPicksUp = who.pickedUp();
            this.homeNowhere = false;
            this.homeSentOff = 0;
            this.towardYouDatLower = null;
            this.craftGo = false;
            this.craftNotLeftPlace2 = 0;
            this.craftNotEarly = 0L;
            this.afterCraft = null;
        }

        this.ended = false;
        this.yields2 = false;
        Request r2 = this.requestWord;
        if (r2 != null && (r2.step2 == Request.Step.PLACE || r2.step2 == Request.Step.AT_MET)) {
            this.willSayGiving = false;
        }

        if (r2 != null && r2.sleep && r2.go2()) {
            r2.sleep = false;
            Remark.say2(who, Lines.FIREWOOD_WILL_CHOP, this);
        }

        if (r2 != null && (r2.step2 == Request.Step.GO || r2.step2 == Request.Step.CHOPPED_WOOD) && !onPrepHeight(r2)) {
            r2.step2 = Request.Step.GO;
        }

        McFriend.LOGGER.info("Боря: дрова — {} ({}/{})", new Object[]{r2 == null ? "?" : r2.step2, r2 == null ? 0 : r2.chopped, r2 == null ? 0 : r2.howMany});
    }

    @Override
    public void end(BoryaEntity who) {
        if (ErrandWorld.server(who)) {
            releaseChoppedWood(who, level(who));
            throwCraft(who, level(who));
        }
        this.choppedWood2 = null;
        this.jumpWith = null;
        this.stepWhereTo = null;
        this.sid = false;
        if (this.trip >= 0 && who.trip() == this.trip || this.upTripWire >= 0 && who.trip() == this.upTripWire) {
            who.stop();
        }

        who.swimming(false);
        who.hurry(false);
        who.building3(false);
        this.trip = -1;
        this.upTripWire = -1;
        this.sentOff = null;
        this.releaseGaze(who);
        this.gazeStep = null;
        Wood.byTakeAxe(who);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended || this.yields2 || who.firewood() == null;
    }

    @Override
    public boolean hold2(BoryaEntity who) {
        Request order = who.firewood();
        if (order == null || !onPrepHeight(order)) return false;
        if (jumpWith != null) return true;
        P below = below(who);
        return (order.pillar2.contains(below) || order.bridge.contains(below)) && Wood.tookOut2(who) == null;
    }

    @Override
    public void tick(BoryaEntity who) {
        Request r2 = who.firewood();
        if (r2 == null || !ErrandWorld.server(who)) {
            ended = true;
            return;
        }
        W world3 = level(who);
        requestWord = r2;
        if (ErrandWorld.age(who) < AFTER_LOADED && !ownerPresent(world3, r2)) return;
        picksUp(who, r2);
        if (collectDynamicLogs(who, world3, r2) || step(who)) return;
        if (hold2(who) && jumpWith == null && guardPillar(who)) return;
        if (ErrandWorld.time(who) < this.pauseTo) {
            return;
        }
        if (r2.go2()) {
            this.throwName2(who, world3, r2);
            if (this.yields2) {
                return;
            }
        }
        if ((r2.oneself || r2.youDat >= 0 || r2.shiftN) && this.oneself(who, world3, r2)) {
            return;
        }
        this.goSay(who, r2);
        if (r2.step2 != Request.Step.CRAFT && (this.workshop != null || this.ownCraftingTable != null)) {
            this.throwCraft(who, world3);
        }
        if (r2.step2 != this.gazeStep) {
            this.releaseGaze(who);
            this.gazeStep = r2.step2;
        }
        if (!axeInDoes(r2.step2)) {
            Wood.byTakeAxe(who);
        }
        switch (r2.step2) {
            case AXE:
                this.axe(who, world3, r2);
                break;
            case SEARCH:
                this.search(who, world3, r2);
                break;
            case ASKED_QUESTION:
                this.askedQuestion(who, world3, r2);
                break;
            case GO:
                this.go(who, world3, r2);
                break;
            case CHOPPED_WOOD:
                this.choppedWood(who, world3, r2);
                break;
            case DESCENT:
                this.descent(who, world3, r2);
                break;
            case FROM_GIVE:
            case AT_MET:
            case PLACE:
                this.fromGive(who, world3, r2);
                break;
            case CHEST:
                this.inChest(who, world3, r2);
                break;
            case HID:
                this.hid(who, world3, r2);
                break;
            case REPORT:
                this.report(who, world3, r2);
                break;
            case WAIT:
                this.wait2(who, world3, r2);
                break;
            case CRAFT:
                this.craft(who, world3, r2);
        }
    }

    static boolean axeInDoes(Request.Step step2) {
        return step2 == Request.Step.AXE
            || step2 == Request.Step.SEARCH
            || step2 == Request.Step.ASKED_QUESTION
            || step2 == Request.Step.GO
            || step2 == Request.Step.CHOPPED_WOOD
            || step2 == Request.Step.DESCENT;
    }

    public static boolean willAskedAxe(BoryaEntity who) {
        if (Axes.best2(who).isEmpty() && Axes.can() > 0) {
            Request r2 = who.firewood();
            if (minesAxe(who, r2)) {
                throwCube(who, r2);
                return r2.cube == 1;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    static boolean minesAxe(BoryaEntity who, Request r2) {
        return r2 != null && !r2.help && Axes.best2(who).isEmpty() && Axes.can() > 0 && WoodenThings.mines2();
    }

    static void throwCube(BoryaEntity who, Request r2) {
        if (r2.cube == 0) {
            if (r2.oneself || !(ErrandWorld.server(who) && Wood.player(Wood.world(who), r2) != null)) {
                r2.cube = 2;
            } else if (cubeWall != 1 && cubeWall != 2) {
                r2.cube = who.getRandom().nextInt(6) == 0 ? 1 : 2;
            } else {
                r2.cube = cubeWall;
            }

            McFriend.LOGGER.info("Боря: дрова — топора нет, «Добыча»: {}", r2.cube == 1 ? "попрошу (1 из 6)" : "сделаю сам в лесу");
        }
    }

    public static boolean givingWhenClimbedOut(BoryaEntity who) {
        return who.firewood() != null && who.home().home() == null;
    }

    public static void oneselfThrow(BoryaEntity who) {
        Request r2 = who.firewood();
        if (r2 != null && r2.oneself) {
            if (!onPrepHeight(r2)) {
                who.firewood(null);
                McFriend.LOGGER.info("Боря: дрова себе — «Иди за мной»: бросил ({}/{}), брёвна при мне", r2.chopped, r2.howMany);
            } else {
                r2.throwName = "за мной";
                r2.behindMe = false;
                McFriend.LOGGER.info("Боря: дрова себе — «Иди за мной»: слезу со столба и брошу");
            }
        }
    }

    static int ownLog(Request r2) {
        return r2 != null && WoodenThings.mines2() ? Math.max(0, r2.own) + (r2.youDat >= 0 ? Math.max(0, r2.chopped - r2.youDat) : 0) : 0;
    }

    static int ownStick(Request r2) {
        return r2 != null && WoodenThings.mines2() ? Math.max(0, r2.ownStick) : 0;
    }

    static int radiusSearching(BoryaEntity who, Request r2) {
        if (r2.far) {
            return 64;
        } else {
            return r2.oneself && who.home().home() == null ? Math.min(radius, 32) : radius;
        }
    }

    void cannotThis(Request r2) {
        if (r2.tree != null) {
            r2.cannot.add(r2.tree.asLong());
        }

        r2.tree = null;
        r2.logTree.clear();
        r2.question = "";
        r2.answer = "";
        this.tree = null;
        r2.step2 = Request.Step.SEARCH;
    }

    static boolean throwName(Request r2) {
        return !r2.throwName.isEmpty() && !"топор".equals(r2.throwName);
    }

    static double smooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    void releaseGaze(BoryaEntity who) {
        if (this.gaze != null) {
            Gaze.release2(who, this.gaze);
            this.gaze = null;
        }
    }

    void ready(BoryaEntity who, Request r2, boolean clean) {
        if (r2.behindMe) {
            who.flip("ходить за мной", true);
        }

        who.firewood(null);
        this.ended = true;
        McFriend.LOGGER.info("Боря: дрова — просьба кончилась{}", clean ? "" : " (не всё ты поднял)");
    }

    public static boolean helpAlongButton(BoryaEntity who) {
        return ErrandWorld.server(who) && who.firewood() == null && !who.mine().locked() && help(who);
    }

    abstract P below(BoryaEntity who);
    abstract W level(BoryaEntity who);
    abstract boolean populated(W world);

    final boolean ownerPresent(W world, Request order) {
        return order.oneself ? populated(world) : owner(world, order) != null;
    }

    void search(BoryaEntity who, W world3, Request r2) {
        if (this.searching != null || !this.up(who, world3, r2)) {
            if (r2.help && this.searching == null) {
                if (this.sessionEnded(who, world3, r2)) {
                    r2.step2 = Request.Step.FROM_GIVE;
                    return;
                }

                Chops.Chop you = Chops.last2(r2.whose);
                recordChop(world3, r2, you);
                this.searching = new Trees.Search(you.where(), this.searchingFar ? 64 : 16);
            }

            if (r2.help && this.waitABitWillSay) {
                U youWait = owner(world3, r2);
                if (youWait != null) {
                    lookAt(who, youWait);
                }
            }

            if (this.searching == null) {
                this.searching = new Trees.Search(r2.far ? ErrandWorld.block(who) : r2.fromWhere, radiusSearching(who, r2));
            }

            if (this.searching.step2(Wood.world(who))) {
                Trees.Tree d3 = this.choice(who, world3, r2, this.searching.found());
                McFriend.LOGGER
                    .info(
                        "Боря: дрова — найдено деревьев {}, негодных {} — выбрал {}",
                        new Object[]{
                            this.searching.found().size(),
                            this.searching.unfit(),
                            d3 == null
                                ? "никакое"
                                : d3.species() + " у " + PositionText.format(d3.lower()) + (d3.giant() ? " (гигант)" : "") + (d3.your() ? " (твоё)" : "")
                        }
                    );
                this.searching = null;
                if (d3 != null || !r2.help) {
                    this.searchingFar = false;
                    this.waitABitWillSay = false;
                    if (d3 == null) {
                        this.noTree(who, world3, r2);
                    } else {
                        r2.tree = d3.lower();
                        this.tree = d3;
                        this.remember(r2, d3);
                        if (r2.help) {
                            this.sayAboutItTree(who, world3, r2, d3);
                        }

                        if (d3.your() && !r2.mayYour) {
                            r2.step2 = Request.Step.ASKED_QUESTION;
                        } else {
                            r2.step2 = Request.Step.GO;
                        }
                    }
                } else if (!this.searchingFar) {
                    this.searchingFar = true;
                } else {
                    this.searchingFar = false;
                    if (!this.sessionEnded(who, world3, r2) && this.yourStands(world3)) {
                        r2.step2 = Request.Step.WAIT;
                        this.waitSearchIn = time(world3) + 40L;
                    } else {
                        r2.step2 = Request.Step.FROM_GIVE;
                    }
                }
            }
        }
    }

    void hid(BoryaEntity who, W world3, Request r2) {
        U you = recipientPlayer(who, world3, r2);
        if (you != null && distance(you, who) <= 6.0) {
            r2.throwName = "укрытие";
            r2.step2 = Request.Step.FROM_GIVE;
        } else if (!Wood.rain(Wood.world(who), who) && !Wood.world(who).isRaining()) {
            r2.throwName = "дождь";
            r2.step2 = this.whereToCarry(who, world3, r2) == Request.Step.HID ? Request.Step.FROM_GIVE : this.whereToCarry(who, world3, r2);
            this.sheltered2 = null;
        } else {
            if (this.sheltered2 == null) {
                this.sheltered2 = shelter(world3, who);
                if (this.sheltered2 == null) {
                    return;
                }

                Remark.say2(who, Lines.FIREWOOD_HID, this);
            }

            this.alongWillReach(who, this.sheltered2, 0.8);
        }
    }

    void noTree(BoryaEntity who, W world3, Request r2) {
        boolean oneselfWithoutHome2 = r2.oneself && who.home().home() == null;
        if (!r2.far && !oneselfWithoutHome2) {
            P forest = forest(world3, r2);
            if (forest != null) {
                r2.far = true;
                Remark.say2(who, Lines.FIREWOOD_SEARCH_FAR, this);
                McFriend.LOGGER.info("Боря: дрова — рядом нет, иду к лесу у {}", describe(forest));
                if (this.sentOff2(who, forest)) {
                    this.goTo = time(world3) + 2400L;
                }

                return;
            }
        }

        if (r2.far && this.trip >= 0 && who.trip() == this.trip && time(world3) < this.goTo) {
            this.pauseTo = time(world3) + 40L;
        } else {
            McFriend.LOGGER.info("Боря: дрова — деревьев нет и в {} блоках", oneselfWithoutHome2 ? 32 : 256);
            r2.throwName = "нет деревьев";
            if (r2.oneself) {
                who.stockTree().noTree(Wood.world(who));
                r2.step2 = Request.Step.CHEST;
            } else {
                r2.step2 = Request.Step.FROM_GIVE;
            }
        }
    }

    boolean alongWillReachTimeN(BoryaEntity who, W world3, P whereTo, double nearest) {
        double dx = who.getX() - (px(whereTo) + 0.5);
        double dz = who.getZ() - (pz(whereTo) + 0.5);
        if (Math.hypot(dx, dz) <= nearest && Math.abs(who.getY() - py(whereTo)) < 2.5) {
            return true;
        }

        boolean go2 = this.trip >= 0 && who.trip() == this.trip;
        if (!go2 && time(world3) >= this.willReachIn) {
            this.willReachIn = time(world3) + 40L;
            this.sentOff2(who, whereTo);
        }

        return false;
    }

    void axe(BoryaEntity who, W world3, Request r2) {
        if (r2.help && Axes.best2(who).isEmpty()) {
            r2.hand = true;
        }

        if (!r2.hand && !r2.makesAxe && minesAxe(who, r2)) {
            throwCube(who, r2);
            if (r2.cube == 2) {
                if (WoodenThings.axeNow(who, Wood.world(who)) != null) {
                    r2.makesAxe = true;
                    McFriend.LOGGER.info("Боря: дрова — топора нет: сделаю сам в лесу");
                } else {
                    r2.hand = true;
                    McFriend.LOGGER.info("Боря: дрова — топора нет, а лучший здесь не сделать (камня при мне нет): рублю руками, топор потом сразу каменный");
                }
            }
        }

        if (Axes.best2(who).isEmpty() && !r2.hand && !r2.makesAxe && Axes.can() > 0) {
            U you = owner(world3, r2);
            if (you == null) {
                r2.hand = true;
            } else if (!r2.askedAxe) {
                if (this.alongWillReach(who, playerBlock(you), 4.0) && visible(who, you)) {
                    r2.askedAxe = true;
                    r2.question = "топор";
                    r2.waitTo = time(world3) + 600L;
                    int returned = this.returnNotCan(who, you);
                    Remark.say2(who, returned > 0 ? Lines.FIREWOOD_NOT_CAN : Lines.FIREWOOD_NO_AXE, this);
                    McFriend.LOGGER.info("Боря: дрова — топора нет{}, прошу", returned > 0 ? " (таким не умею, вернул " + returned + ")" : "");
                }
            } else {
                this.look2(who, playerEyes(you));
                if ("руками".equals(r2.answer) || time(world3) > r2.waitTo) {
                    r2.answer = "";
                    r2.question = "";
                    if (minesAxe(who, r2) && WoodenThings.axeNow(who, Wood.world(who)) != null) {
                        r2.makesAxe = true;
                        Remark.say2(who, Lines.TOOL_SHORT_SELF_AXE, this);
                        McFriend.LOGGER.info("Боря: дрова — топора не дали: сделаю сам в лесу");
                        return;
                    }

                    r2.hand = true;
                    Remark.say2(who, Lines.FIREWOOD_HAND, this);
                    McFriend.LOGGER.info("Боря: дрова — топора не дали, руками");
                }
            }
        } else {
            this.decisionHowMany(who, r2);
            this.ownInSack(who, r2);
            r2.step2 = Request.Step.SEARCH;
            this.towardCraft(who, world3, r2, Request.Step.SEARCH);
        }
    }

    void decisionHowMany(BoryaEntity who, Request r2) {
        if (!r2.oneself) {
            int tier = r2.hand ? 0 : Axes.tierBy(who);
            r2.howMany = r2.help ? 100000 : Axes.howMany(tier, r2.choice);
        }

        r2.question = "";
    }

    void ownInSack(BoryaEntity who, Request r2) {
        boolean mines2 = WoodenThings.mines2();
        r2.own = mines2 ? WoodenThings.logInSack(who) : 0;
        r2.ownStick = mines2 ? Box.count(who.bag(), WoodenThings::stick) : 0;
        if (r2.own > 0 || r2.ownStick > 0) {
            McFriend.LOGGER.info("Боря: дрова — своих в мешке: брёвен {}, палок {} (их не отдам)", r2.own, r2.ownStick);
        }
    }

    void throwName2(BoryaEntity who, W world3, Request r2) {
        if (r2.step2 != Request.Step.FROM_GIVE && r2.step2 != Request.Step.CHEST && r2.step2 != Request.Step.HID) {
            if (Sleep.youLayDown(Wood.world(who), who)) {
                if (onPrepHeight(r2)) {
                    r2.step2 = Request.Step.DESCENT;
                } else {
                    r2.sleep = true;
                    this.yields2 = true;
                    McFriend.LOGGER.info("Боря: дрова — ты лёг, иду спать; утром дорублю ({}/{})", r2.chopped, r2.howMany);
                }
            } else {
                if (r2.help && r2.behindMe && r2.throwName.isEmpty() && leftForest(world3, r2)) {
                    r2.throwName = "за мной";
                    r2.leave2 = r2.takeNearby;
                    McFriend.LOGGER.info("Боря: дрова — кнопка нажата, ты ушёл: бросаю и догоняю ({})", r2.chopped);
                }

                String whySo = "";
                if ("хватит".equals(r2.throwName) || "не надо".equals(r2.throwName) || "за мной".equals(r2.throwName)) {
                    whySo = r2.throwName;
                } else if (Wood.rain(Wood.world(who), who)) {
                    whySo = "дождь";
                } else if (Tiredness.tired(who)) {
                    whySo = "устал";
                }

                if (!whySo.isEmpty() && (!whySo.equals(r2.throwName) || r2.step2 != Request.Step.DESCENT)) {
                    if (!whySo.equals(r2.throwName)) {
                        r2.throwName = whySo;
                        McFriend.LOGGER.info("Боря: дрова — бросаю: {} ({}/{})", new Object[]{whySo, r2.chopped, r2.howMany});
                        if ("дождь".equals(whySo)) {
                            Remark.say2(who, Lines.FIREWOOD_RAIN_I_WILL_GO, this);
                        }
                    }

                    this.releaseChoppedWood(who, world3);
                    r2.step2 = onPrepHeight(r2) ? Request.Step.DESCENT : this.whereToCarry(who, world3, r2);
                }
            }
        }
    }

    boolean oneself(BoryaEntity who, W world3, Request r2) {
        if (r2.shiftN) {
            r2.shiftN = false;
            this.searching = null;
            this.changesFor = null;
            return false;
        }

        if (r2.oneself
            && (
                r2.step2 == Request.Step.FROM_GIVE
                    || r2.step2 == Request.Step.AT_MET
                    || r2.step2 == Request.Step.PLACE
                    || r2.step2 == Request.Step.REPORT
                    || r2.step2 == Request.Step.WAIT
            )) {
            r2.step2 = Request.Step.CHEST;
        }

        if (r2.oneself && "за мной".equals(r2.throwName) && !onPrepHeight(r2)) {
            McFriend.LOGGER.info("Боря: дрова себе — «Иди за мной»: бросил ({}/{}), брёвна при мне", r2.chopped, r2.howMany);
            this.ready(who, r2, true);
            return true;
        }

        if (!axeInDoes(r2.step2) || throwName(r2)) {
            return false;
        }

        if (r2.oneself && who.home().home() == null && noPlayerNearby(world3, who)) {
            McFriend.LOGGER.info("Боря: дрова себе — дома нет, а ты ушёл: бросаю ({}/{})", r2.chopped, r2.howMany);
            r2.throwName = "хватит";
            return false;
        }

        int changes = who.stockTree().changes();
        if (this.changesFor != r2) {
            this.changesFor = r2;
            this.sawChanges = r2.changesWas >= 0 ? r2.changesWas : changes;
        }

        if (changes == this.sawChanges) {
            return false;
        }

        this.sawChanges = changes;
        List<WoodenThings.Order> need2 = WoodenThings.onPrepTree(who, Wood.world(who));
        if (r2.oneself && r2.chopped == 0 && !onPrepHeight(r2) && WoodenThings.grip2(WoodenThings.own(who, Wood.world(who), 0), need2, !WoodenThings.craftingTableExists(who, Wood.world(who)))
            )
         {
            McFriend.LOGGER.info("Боря: дрова себе — пересчёт в голове: на вещи уже хватает, а я ещё не рубил — в лес не иду");
            this.ready(who, r2, true);
            return true;
        }

        int more = WoodenThings.logOneself(who, Wood.world(who), need2, r2.oneself ? 0 : Math.max(0, r2.youDat));
        if (more == 0) {
            McFriend.LOGGER
                .info(
                    "Боря: дрова себе — пересчёт в голове: запаса хватает ({}/{}){}",
                    new Object[]{r2.chopped, r2.howMany, r2.oneself ? ", бросаю" : ", дорублю это дерево и несу тебе"}
                );
            if (r2.oneself) {
                r2.throwName = "хватит";
            } else {
                r2.howMany = r2.chopped;
            }

            return false;
        } else {
            int howMany = r2.chopped + more;
            if (howMany != r2.howMany) {
                McFriend.LOGGER
                    .info("Боря: дрова себе — пересчёт в голове: {} → {} брёвен ({} нарублено), иду дальше", new Object[]{r2.howMany, howMany, r2.chopped});
                r2.howMany = howMany;
                r2.oneselfMust = more;
            }

            return false;
        }
    }

    void oneselfAfterYour(BoryaEntity who, W world3, Request r2) {
        if (!r2.oneself && !r2.help && r2.youDat < 0 && WoodenThings.mines2() && BlockStock.day(Wood.world(who))) {
            List<WoodenThings.Order> need2 = WoodenThings.onPrepTree(who, Wood.world(who));
            if (!need2.isEmpty()) {
                int oneself = WoodenThings.logOneself(who, Wood.world(who), need2, r2.chopped);
                if (oneself > 0) {
                    r2.youDat = r2.chopped;
                    r2.oneselfMust = oneself;
                    r2.howMany = r2.chopped + oneself;
                    r2.changesWas = who.stockTree().changes();
                    McFriend.LOGGER.info("Боря: дрова — твоих {} набрал; рублю себе ещё {} (нужно {})", new Object[]{r2.youDat, oneself, need2});
                }
            }
        }
    }

    void choppedWoodFar(BoryaEntity who, W world3, Request r2) {
        if (r2.chopped >= r2.howMany && !throwName(r2)) {
            this.oneselfAfterYour(who, world3, r2);
        }

        if (r2.chopped < r2.howMany && !throwName(r2)) {
            if (!this.towardCraft(who, world3, r2, Request.Step.SEARCH)) {
                r2.step2 = Request.Step.SEARCH;
            }
        } else {
            r2.step2 = this.whereToCarry(who, world3, r2);
        }
    }

    void homeOneself(BoryaEntity who, W world3, Request r2) {
        HomeMemory.Home home = who.home().home();
        if (home == null || this.steppedToHome(who, world3, home) || this.homeSentOff > 5) {
            McFriend.LOGGER.info("Боря: дрова себе — {}: брёвен в мешке {}", home == null ? "дома нет, ношу с собой" : "дома", WoodenThings.logInSack(who));
            this.ready(who, r2, true);
        }
    }

    void askedQuestion(BoryaEntity who, W world3, Request r2) {
        U you = owner(world3, r2);
        if (you == null) {
            this.cannotThis(r2);
        } else if (!"твоё".equals(r2.question)) {
            if (this.alongWillReach(who, playerBlock(you), 4.0) && visible(who, you)) {
                r2.question = "твоё";
                r2.answer = "";
                r2.waitTo = time(world3) + 1200L;
                Remark.say2(who, Lines.FIREWOOD_MAY_YOUR, this);
                McFriend.LOGGER.info("Боря: дрова — спрашиваю про твоё дерево у {}", r2.tree == null ? "?" : PositionText.format(r2.tree));
            }
        } else {
            this.look2(who, playerEyes(you));
            if ("можно".equals(r2.answer)) {
                r2.mayYour = true;
                r2.question = "";
                r2.answer = "";
                Remark.say2(who, Lines.FIREWOOD_MAY, this);
                r2.step2 = Request.Step.GO;
            } else {
                if ("нельзя".equals(r2.answer) || time(world3) > r2.waitTo) {
                    Remark.say2(who, Lines.FIREWOOD_CANNOT, this);
                    this.cannotThis(r2);
                }
            }
        }
    }

    void go(BoryaEntity who, W world3, Request r2) {
        if (this.tree == null) {
            this.tree = this.fromMemory(world3, r2);
            if (this.tree == null || this.tree.remained(Wood.world(who)) == 0) {
                this.cannotThis(r2);
                return;
            }
        }

        if (this.stands2 != null) {
            double toPlace2 = Math.hypot(who.getX() - (px(this.stands2) + 0.5), who.getZ() - (pz(this.stands2) + 0.5));
            boolean go2 = this.trip >= 0 && who.trip() == this.trip;
            boolean steppedTo2 = toPlace2 < 0.6 && Math.abs(who.getY() - py(this.stands2)) < 1.0
                || !go2 && toPlace2 < 1.6 && grounded(who) && this.nextLog(who, world3) != null;
            if (steppedTo2) {
                boolean dynamic = dynamicTrunk();
                if (dynamic) {
                    this.takeAxe(who);
                }
                if (dynamic && !DynamicTreesModule.canStartFelling(who, Wood.world(who), this.tree.lower())) {
                    if (go2 && time(world3) < this.goTo) {
                        return;
                    }

                    who.stop();
                    this.trip = -1;
                    this.badPlace.add(pack(this.stands2));
                    this.stands2 = null;
                    if (++this.notSteppedTo >= 2) {
                        McFriend.LOGGER.info("Боря: дрова — у дерева {} нет места для валки", PositionText.format(this.tree.lower()));
                        this.notSteppedTo = 0;
                        this.badPlace.clear();
                        this.cannotThis(r2);
                    }

                    return;
                }

                who.stop();
                this.trip = -1;
                who.swimming(false);
                r2.step2 = Request.Step.CHOPPED_WOOD;
                this.wantedFallen(who, world3);
            } else if (this.trip >= 0 && who.trip() == this.trip && time(world3) < this.goTo) {
                V trunk = trunkPoint();
                if (toPlace2 < 5.0 && angle(who, trunk) < 60.0) {
                    this.look2(who, trunk);
                } else {
                    this.releaseGaze(who);
                }
            } else {
                who.stop();
                this.trip = -1;
                this.badPlace.add(pack(this.stands2));
                this.stands2 = null;
                if (++this.notSteppedTo >= 2) {
                    McFriend.LOGGER.info("Боря: дрова — до дерева {} не дошёл", PositionText.format(this.tree.lower()));
                    this.notSteppedTo = 0;
                    this.badPlace.clear();
                    this.cannotThis(r2);
                }
            }
        } else if (!who.answer3()) {
            this.stands2 = stand(world3, who);
            if (this.stands2 == null) {
                McFriend.LOGGER.info("Боря: дрова — встать у дерева {} негде", PositionText.format(this.tree.lower()));
                this.cannotThis(r2);
            } else {
                this.releaseGaze(who);
                if (!this.sentOff2(who, this.stands2)) {
                    this.cannotThis(r2);
                } else {
                    this.goTo = time(world3) + 400L + (long)(Math.sqrt(rangeSquared(who, this.stands2)) * 10.0);
                }
            }
        }
    }

    void choppedWood(BoryaEntity who, W world3, Request r2) {
        if (ErrandWorld.age(who) % 200 == 0 && this.tree != null) {
            McFriend.LOGGER
                .info(
                    "Боря: дрова — рублю {}/{}: бревно {}, прыжок {}, на земле {}, столб {}, осталось {}, выше есть {}",
                    new Object[]{
                        r2.chopped,
                        r2.howMany,
                        this.choppedWood2 == null ? "—" : describe(choppedWood2),
                        this.jumpWith != null,
                        grounded(who),
                        r2.pillar2.size(),
                        this.tree.remained(Wood.world(who)),
                        this.higherExists(who, world3)
                    }
                );
        }

        if (this.tree == null) {
            this.tree = this.fromMemory(world3, r2);
            if (this.tree == null) {
                r2.step2 = onPrepHeight(r2) ? Request.Step.DESCENT : Request.Step.SEARCH;
                return;
            }
        }

        this.searchBeforehand(who, world3, r2);
        if (this.jumpWith != null) {
            this.jump(who, world3, r2);
        } else if (!r2.makesAxe || ErrandWorld.age(who) % 10 != 0 || !this.towardCraft(who, world3, r2, Request.Step.GO)) {
            if (!who.answer3()) {
                if (who.grove().giant(this.tree) && r2.chopped >= r2.howMany) {
                    this.treeEnded(who, world3, r2);
                } else {
                    if (this.choppedWood2 == null) {
                        this.choppedWood2 = this.nextLog(who, world3);
                    }

                    if (this.choppedWood2 == null) {
                        if (!r2.bridge.isEmpty() || !this.higherExists(who, world3) || r2.pillar2.size() >= 32 || !this.beganJump(who, world3, r2)) {
                            if (r2.pillar2.isEmpty() || !this.bridge(who, world3, r2)) {
                                if (!this.onPrepOwn(who, r2) && this.tree.remained(Wood.world(who)) > 0 && this.notSteppedTo < 2) {
                                    this.notSteppedTo++;
                                    this.badPlace.add(ErrandWorld.block(who).asLong());
                                    this.stands2 = null;
                                    r2.step2 = Request.Step.GO;
                                } else {
                                    this.notSteppedTo = 0;
                                    this.badPlace.clear();
                                    this.treeEnded(who, world3, r2);
                                }
                            }
                        }
                    } else {
                        S s = state(world3, this.choppedWood2);
                        if (!sameSpecies(s)) {
                            clearProgress(world3, who);
                            this.choppedWood2 = null;
                        } else {
                            P bothers = this.onPrepPath(who, world3, this.choppedWood2);
                            if (bothers != null) {
                                S m = state(world3, bothers);
                                if (softBlock(world3, bothers, m)) {
                                    this.hit(who, world3, bothers, m);
                                } else {
                                    clearProgress(world3, who);
                                    if (sameSpecies(m) && this.tree.log2().contains(bothers) && !this.cannotReach2.contains(bothers)) {
                                        this.choppedWood2 = bothers;
                                    } else {
                                        this.cannotReach2.add(this.choppedWood2);
                                        this.choppedWood2 = null;
                                    }
                                }
                            } else {
                                this.takeAxe(who);
                                if (this.hit(who, world3, this.choppedWood2, s)) {
                                    this.logHouse(who, world3, r2);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    void treeEnded(BoryaEntity who, W world3, Request r2) {
        describeEnd(who, world3, r2);
        who.grove().logHouse(Wood.world(who), this.tree);
        r2.cannot.add(this.tree.lower().asLong());
        r2.cannot.addAll(r2.logTree);
        r2.logTree.clear();
        this.tree = null;
        this.stands2 = null;
        r2.tree = null;
        if (onPrepHeight(r2)) {
            r2.step2 = Request.Step.DESCENT;
        } else if (!r2.help) {
            this.choppedWoodFar(who, world3, r2);
        } else {
            r2.step2 = !this.sessionEnded(who, world3, r2) && !throwName(r2) ? Request.Step.SEARCH : this.whereToCarry(who, world3, r2);
        }
    }

    void wait2(BoryaEntity who, W world3, Request r2) {
        U you = owner(world3, r2);
        if (you != null && !this.sessionEnded(who, world3, r2) && this.yourStands(world3)) {
            if (!this.waitABitWillSay) {
                this.waitABitWillSay = true;
                long series2 = Chops.series2(r2.whose);
                if (r2.chopped > 0) {
                    Remark.say2(who, Lines.FIREWOOD_WAIT_A_BIT, this);
                } else if (series2 != this.refusalInSeries) {
                    this.refusalInSeries = series2;
                    Remark.say2(who, Lines.FIREWOOD_TREE_NO, this);
                }

                McFriend.LOGGER.info("Боря: дрова — помогаю, а деревьев и в {} блоках нет; жду тебя", 64);
            }

            lookAt(who, you);
            if (time(world3) >= this.waitSearchIn) {
                this.waitSearchIn = time(world3) + 40L;
                r2.step2 = Request.Step.SEARCH;
            } else {
                if (this.alongWillReach(who, playerBlock(you), 3.0) && this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }
            }
        } else {
            r2.step2 = this.whereToCarry(who, world3, r2);
        }
    }

    void descent(BoryaEntity who, W world3, Request r2) {
        if (this.searching != null && !this.searching.ready()) {
            this.searching.step2(Wood.world(who));
        }

        if (!r2.bridge.isEmpty()) {
            this.backAlongBridge(who, world3, r2);
        } else if (r2.pillar2.isEmpty()) {
            this.climbedDown(who, world3, r2);
        } else if (grounded(who)) {
            P under = below(who);
            int i = r2.pillar2.indexOf(under);
            if (i < 0 && r2.pillarTowardYou) {
                P up = pillarTop(r2);
                if (this.towardTopWith < 0L) {
                    this.towardTopWith = time(world3);
                }

                if (Math.hypot(who.getX() - px(up) - 0.5, who.getZ() - pz(up) - 0.5) <= 1.5 && Math.abs(who.getY() - py(up)) < 0.6) {
                    this.step2(who, world3, point(px(up) + 0.5, py(up), pz(up) + 0.5), true);
                    return;
                }

                if (time(world3) - this.towardTopWith < 600L) {
                    this.alongWillReach(who, up, 0.45);
                    return;
                }

                if (time(world3) - this.towardTopWith == 600L) {
                    McFriend.LOGGER.info("Боря: дрова — к верху столба не вернуться: разбираю, что достану");
                }
            } else if (i >= 0) {
                this.towardTopWith = -1L;
            }

            if (i < 0) {
                if (this.takesApartWithGround(who, world3, r2)) {
                    this.climbedDown(who, world3, r2);
                }
            } else {
                if (this.choppedWood2 == null || !this.choppedWood2.equals(under)) {
                    this.choppedWood2 = under;
                }

                S s = state(world3, under);
                if (air(s) || this.hit(who, world3, under, s)) {
                    r2.pillar2.remove(i);
                    this.choppedWood2 = null;
                }
            }
        }
    }

    void backAlongBridge(BoryaEntity who, W world3, Request r2) {
        if (grounded(who)) {
            P under = below(who);
            P last = bridgeBlock(r2, 1);
            if (!r2.bridge.contains(under) && !r2.pillar2.contains(under)) {
                r2.pillar2.addAll(r2.bridge);
                r2.bridge.clear();
            } else if (under.equals(last)) {
                P back = r2.bridge.size() >= 2 ? bridgeBlock(r2, 2) : (r2.pillar2.isEmpty() ? null : lastPillar(r2));
                if (back == null) {
                    r2.pillar2.addAll(r2.bridge);
                    r2.bridge.clear();
                } else {
                    this.step2(who, world3, point(px(back) + 0.5, py(back) + 1.0, pz(back) + 0.5), true);
                }
            } else {
                S s = state(world3, last);
                if (air(s) || this.hit(who, world3, last, s)) {
                    r2.bridge.remove(r2.bridge.size() - 1);
                    this.choppedWood2 = null;
                }
            }
        }
    }

    boolean step(BoryaEntity who) {
        if (this.stepWhereTo == null) {
            return false;
        }

        this.stepTick++;
        double t = Math.min(1.0, (double)this.stepTick / this.stepTick2);
        double aside = smooth(t);
        double up = vy(this.stepWhereTo) >= vy(this.stepOffFrom) ? smooth(Math.min(1.0, 2.0 * t)) : smooth(Math.max(0.0, 2.0 * t - 1.0));
        double x = vx(this.stepOffFrom) + (vx(this.stepWhereTo) - vx(this.stepOffFrom)) * aside;
        double y = vy(this.stepOffFrom) + (vy(this.stepWhereTo) - vy(this.stepOffFrom)) * up;
        double z = vz(this.stepOffFrom) + (vz(this.stepWhereTo) - vz(this.stepOffFrom)) * aside;
        stepTo(who, x, y, z);
        if (t < 1.0) {
            return true;
        }

        this.stepWhereTo = null;
        this.stepOffFrom = null;
        return false;
    }

    void step2(BoryaEntity who, W world3, V whereTo, boolean faceSkin) {
        who.stop();
        this.trip = -1;
        V offFrom = origin(who);
        double aside = Math.hypot(vx(whereTo) - vx(offFrom), vz(whereTo) - vz(offFrom));
        double far = aside + Math.abs(vy(whereTo) - vy(offFrom));
        this.stepOffFrom = offFrom;
        this.stepWhereTo = whereTo;
        this.stepTick = 0;
        this.stepTick2 = Math.max(2, (int)Math.ceil(far / 0.144));
        this.pauseTo = time(world3) + this.stepTick2 + 2L;
        if (faceSkin && aside > 0.3) {
            float corner2 = (float)(Math.atan2(vz(whereTo) - vz(offFrom), vx(whereTo) - vx(offFrom)) * (180.0 / Math.PI)) - 90.0F;
            turn(who, corner2);
        }
    }

    void climbedDown(BoryaEntity who, W world3, Request r2) {
        if (r2.pillarTowardYou) {
            r2.pillarTowardYou = false;
            this.towardTopWith = -1L;
            if (!this.carryFirewood(who)) {
                McFriend.LOGGER.info("Боря: дрова — столб к тебе разобрал, всё");
                this.ready(who, r2, true);
            } else {
                McFriend.LOGGER.info("Боря: дрова — столб к тебе разобрал, брёвна при мне: {}", who.home().home() != null ? "несу в сундук" : "ношу с собой");
                r2.pastYouDat = true;
                this.inChestOrWithSelf(who, world3, r2);
            }
        } else if (Sleep.youLayDown(Wood.world(who), who)) {
            r2.sleep = true;
            r2.step2 = Request.Step.GO;
            this.yields2 = true;
        } else {
            this.choppedWoodFar(who, world3, r2);
        }
    }

    Request.Step whereToCarry(BoryaEntity who, W world3, Request r2) {
        U you = recipientPlayer(who, world3, r2);
        HomeMemory.Home home = who.home().home();
        if (r2.oneself) {
            return "дождь".equals(r2.throwName) && home != null && Math.hypot(home.x() - who.getX(), home.z() - who.getZ()) > 100.0
                ? Request.Step.HID
                : Request.Step.CHEST;
        }

        if ("дождь".equals(r2.throwName)) {
            if (you != null && distance(you, who) <= 16.0) {
                return Request.Step.FROM_GIVE;
            } else if (home != null && Math.hypot(home.x() - who.getX(), home.z() - who.getZ()) <= 100.0) {
                return you != null && atHome(home, you) ? Request.Step.FROM_GIVE : Request.Step.CHEST;
            } else {
                return Request.Step.HID;
            }
        } else if (you == null || !r2.help && !(distance(you, who) <= 60.0)) {
            return home != null ? Request.Step.CHEST : Request.Step.AT_MET;
        } else {
            return Request.Step.FROM_GIVE;
        }
    }

    void fromGive(BoryaEntity who, W world3, Request r2) {
        U you = recipientPlayer(who, world3, r2);
        if (r2.step2 == Request.Step.FROM_GIVE && ErrandWorld.wet(who) && !Tiredness.tired(who)) {
            who.swimmingTo(time(world3) + 40L);
        }

        if (this.throwIn >= 0L) {
            if (time(world3) - this.throwIn < 60L) {
                if (you != null) {
                    this.look2(who, playerEyes(you));
                }
            } else {
                if (this.picksUpTo < 0L) {
                    describeDrops();
                }

                this.throwName3.removeIf(e -> !alive(e));
                boolean picked = this.picksUpTo >= 0L;
                if (!this.throwName3.isEmpty() && (!picked || time(world3) < this.picksUpTo)) {
                    if (!picked) {
                        List<E> lie = new ArrayList<>(this.throwName3);
                        who.wanted("обратно", lying -> lie.contains(lying), time(world3) + 600L);
                        this.picksUpTo = time(world3) + 200L;
                        this.fromGiveAgain = you != null && this.again < 2 && lie.stream().anyMatch(e -> fitsDrop(you, e));
                        this.sackFull = you != null && lie.stream().noneMatch(e -> fitsDrop(you, e));
                        if (this.upThrow && you != null) {
                            this.fromGiveAgain = false;
                            this.sackFull = false;
                            this.descent2(who, world3, r2, you);
                        } else if (this.fromGiveAgain) {
                            this.again++;
                            if (this.youWhereThrow == null || moved(you, this.youWhereThrow) < 3.0) {
                                Remark.say2(who, Lines.FIREWOOD_GIVING_AGAIN, this);
                            }

                            McFriend.LOGGER.info("Боря: дрова — не дотянулся до {} — подберу и отдам ещё раз", lie.size());
                        } else {
                            Remark.say2(who, Lines.FIREWOOD_NOT_LIFTS, this);
                            McFriend.LOGGER.info("Боря: дрова — ты не поднял {} — подберу", lie.size());
                        }
                    }

                    this.alongWillReach(who, dropBlock(this.throwName3.get(0)), 0.6);
                } else {
                    boolean again = this.fromGiveAgain;
                    this.throwName3.clear();
                    this.throwIn = -1L;
                    this.picksUpTo = -1L;
                    this.fromGiveAgain = false;
                    this.upThrow = false;
                    if (r2.waitDescentTo < 0L) {
                        if (!again) {
                            if (r2.pillarTowardYou && !r2.pillar2.isEmpty()) {
                                this.sackFull = false;
                                r2.step2 = Request.Step.DESCENT;
                            } else if (picked && this.sackFull && this.carryFirewood(who)) {
                                if (r2.behindMe) {
                                    who.flip("ходить за мной", true);
                                    r2.behindMe = false;
                                }

                                this.sackFull = false;
                                r2.step2 = Request.Step.PLACE;
                                r2.waitTo = time(world3) + 200L;
                                this.ended = true;
                                McFriend.LOGGER.info("Боря: дрова — держу у себя, отдам, когда у тебя будет место");
                            } else {
                                this.ready(who, r2, !picked);
                            }
                        }
                    }
                }
            }
        } else if (r2.step2 != Request.Step.PLACE || you != null && !(distance(you, who) > 16.0) && canGive(who, you)) {
            if (r2.step2 != Request.Step.AT_MET || you != null && !(distance(you, who) > 60.0)) {
                if (r2.help && you != null && r2.step2 == Request.Step.FROM_GIVE && distance(you, who) > 60.0 && ErrandWorld.age(who) % 20 == 0 && teleport(who, you)) {
                    this.trip = -1;
                    this.sentOff = null;
                    r2.byRun = true;
                }

                if (you != null && (r2.help || !(distance(you, who) > 60.0) || r2.step2 != Request.Step.FROM_GIVE)) {
                    if (this.towardYouDatLower == null || this.pillarTowardYou(who, world3, r2, you)) {
                        if (r2.waitDescentTo >= 0L) {
                            if (time(world3) > r2.waitDescentTo) {
                                r2.waitDescentTo = -1L;
                                r2.step2 = who.home().home() != null ? Request.Step.CHEST : Request.Step.AT_MET;
                                this.releaseGaze(who);
                                McFriend.LOGGER
                                    .info(
                                        "Боря: дрова — не спустился за минуту: {}",
                                        r2.step2 == Request.Step.CHEST ? "несу в сундук" : "ношу с собой, отдам, когда до тебя можно будет дойти"
                                    );
                                return;
                            }

                            lookAt(who, you);
                            if (!this.alongWillReachTimeN(who, world3, playerBlock(you), 2.5)) {
                                return;
                            }

                            r2.waitDescentTo = -1L;
                        } else if (!this.alongWillReach(who, playerBlock(you), 2.5)) {
                            this.lookOnPrepApproach(who, you);
                            if (r2.waitDescent) {
                                if (this.notAlongWillReach(who, world3, you)) {
                                    this.nearbyWith = -1L;
                                    r2.step2 = Request.Step.AT_MET;
                                    r2.notEarly = time(world3) + 400L;
                                    this.ended = true;
                                    McFriend.LOGGER.info("Боря: дрова — до тебя не дойти, ношу с собой, попробую позже");
                                }

                                return;
                            }

                            if (!this.notAlongWillReach(who, world3, you)) {
                                if (Math.hypot(playerX(you) - who.getX(), playerZ(you) - who.getZ()) > 5.0 && this.standsOnPrepPlace(who, world3, 40) && deadEnd(who)) {
                                    this.towardYouDatOrChest(who, world3, r2, you);
                                }

                                return;
                            }

                            this.fromAfar = true;
                        }

                        this.nearbyWith = -1L;
                        if (this.trip >= 0) {
                            who.stop();
                            this.trip = -1;
                        }

                        this.look2(who, playerEyes(you));
                        long now2 = time(world3);
                        if (this.throwNotLater > 0L) {
                            if (now2 < this.throwNotEarly || now2 < this.throwNotLater && who.bubble().say()) {
                                return;
                            }

                            this.throwNotLater = 0L;
                        } else if (who.bubble().say()) {
                            return;
                        }

                        boolean up = playerY(you) - who.getY() > 1.0;
                        if (up && this.carryFirewood(who) && !mayThrowUp(who, you)) {
                            this.fromAfar = false;
                            this.descent2(who, world3, r2, you);
                        } else {
                            if (!this.willSayGiving) {
                                this.willSayGiving = true;
                                if (sayGiving(who, r2, up)) {
                                    this.throwNotEarly = now2 + 20L;
                                    this.throwNotLater = now2 + 40L;
                                    return;
                                }
                            }

                            int throwName = giveLogs(who, r2, you, up);
                            if (up && throwName == 0 && this.carryFirewood(who)) {
                                this.descent2(who, world3, r2, you);
                            } else {
                                this.upThrow = up && throwName > 0;
                                McFriend.LOGGER
                                    .info(
                                        "Боря: дрова — отдал тебе {} шт. ({}/{}, {})",
                                        new Object[]{throwName, r2.chopped, r2.howMany, r2.throwName.isEmpty() ? "всё" : r2.throwName}
                                    );
                                if (throwName != 0) {
                                    this.throwIn = time(world3);
                                    this.youWhereThrow = playerPoint(you);
                                } else if (r2.pillarTowardYou && !r2.pillar2.isEmpty()) {
                                    r2.step2 = Request.Step.DESCENT;
                                } else {
                                    this.ready(who, r2, true);
                                }
                            }
                        }
                    }
                } else {
                    this.towardYouDatLower = null;
                    if (r2.pillarTowardYou && !r2.pillar2.isEmpty()) {
                        r2.step2 = Request.Step.DESCENT;
                    } else {
                        r2.pillarTowardYou = false;
                        r2.step2 = who.home().home() != null ? Request.Step.CHEST : Request.Step.AT_MET;
                        r2.waitDescentTo = -1L;
                    }
                }
            } else {
                this.ended = true;
            }
        } else {
            this.ended = true;
        }
    }

    void report(BoryaEntity who, W world3, Request r2) {
        U you = recipientPlayer(who, world3, r2);
        if (you == null) {
            this.ended = true;
        } else if ("отдай".equals(r2.answer)) {
            this.fromChest(who, world3, r2);
        } else if ("пусть".equals(r2.answer)) {
            if (this.glanceIn == 2 && r2.chest != null) {
                Box.close(Wood.world(who), r2.chest);
            }

            McFriend.LOGGER.info("Боря: дрова — пусть лежит в сундуке");
            who.firewood(null);
            this.ended = true;
        } else if (!"сундук".equals(r2.question)) {
            if (distance(you, who) > 60.0) {
                this.ended = true;
            } else if (!this.alongWillReach(who, playerBlock(you), 3.5)) {
                if (this.standsOnPrepPlace(who, world3, 40) && deadEnd(who)) {
                    McFriend.LOGGER.info("Боря: дрова — сказать про сундук: до тебя не дойти, скажу позже");
                    r2.notEarly = time(world3) + 400L;
                    this.ended = true;
                }
            } else if (visible(who, you)) {
                who.stop();
                Remark.say2(who, Lines.FIREWOOD_IN_CHEST, this);
                McFriend.LOGGER.info("Боря: дрова — сообщил, что сложил в сундук, и закончил");
                who.firewood(null);
                this.ended = true;
            }
        } else if (this.glanceIn != 0) {
            this.glanceIn(who, world3, r2, you);
        } else {
            this.look2(who, playerEyes(you));
            if (time(world3) % 10L == 0L && this.youTake(who, world3, r2, you)) {
                McFriend.LOGGER.info("Боря: дрова — ты брал из сундука, пока я спрашивал: загляну");
                this.releaseGaze(who);
                this.glanceIn = 1;
            } else {
                if (time(world3) > r2.waitTo) {
                    who.firewood(null);
                    this.ended = true;
                }
            }
        }
    }

    void inChestOrWithSelf(BoryaEntity who, W world3, Request r2) {
        if (who.home().home() != null) {
            r2.step2 = Request.Step.CHEST;
        } else {
            this.carryItWithSelf(world3, r2);
        }
    }

    void carryItWithSelf(W world3, Request r2) {
        r2.step2 = Request.Step.AT_MET;
        r2.notEarly = time(world3) + 400L;
        this.ended = true;
    }

    void notLeftPlacePillar(BoryaEntity who, W world3, Request r2, String whySo) {
        McFriend.LOGGER
            .info(
                "Боря: дрова — столб к тебе не вышел ({}): {}",
                whySo,
                r2.pillar2.isEmpty() ? (who.home().home() != null ? "несу в сундук" : "ношу с собой") : "разбираю"
            );
        this.towardYouDatLower = null;
        r2.pastYouDat = true;
        if (!r2.pillar2.isEmpty()) {
            r2.step2 = Request.Step.DESCENT;
        } else {
            r2.pillarTowardYou = false;
            this.inChestOrWithSelf(who, world3, r2);
        }
    }

    static boolean deadEnd(BoryaEntity who) {
        return true;
    }

    void searchBeforehand(BoryaEntity who, W world3, Request r2) {
        if (!r2.help && this.tree != null && !who.grove().giant(this.tree)) {
            if (this.searching == null) {
                int remained = this.tree.remained(Wood.world(who));
                if (remained > 3 || r2.chopped + remained >= r2.howMany || !r2.throwName.isEmpty() && !"топор".equals(r2.throwName)) {
                    return;
                }

                this.searching = new Trees.Search(r2.far ? ErrandWorld.block(who) : r2.fromWhere, radiusSearching(who, r2));
            }

            if (!this.searching.ready()) {
                this.searching.step2(Wood.world(who));
            }
        }
    }

    abstract int returnNotCan(BoryaEntity who, U you);
    abstract void takeAxe(BoryaEntity who);
    private void wantedFallen(BoryaEntity who, W world3) {
        if (tree != null) watchDrops(who, world3, GrovePlan.WILL_VANISH);
    }

    abstract void watchDrops(BoryaEntity who, W world3, long lifetime);
    abstract void look2(BoryaEntity who, V whereTo);
    abstract P bridgeBlock(Request order, int fromEnd);
    abstract P lastPillar(Request order);
    abstract P shelter(W world, BoryaEntity who);
    abstract P forest(W world, Request order);
    abstract void recordChop(W world, Request order, Chops.Chop chop);
    abstract long time(W world);
    abstract boolean grounded(BoryaEntity who);
    abstract boolean noPlayerNearby(W world, BoryaEntity who);
    abstract U owner(W world, Request order);
    abstract U recipientPlayer(BoryaEntity who, W world, Request order);
    abstract double distance(U you, BoryaEntity who);
    abstract P playerBlock(U you);
    abstract V playerEyes(U you);
    abstract void lookAt(BoryaEntity who, U you);
    abstract boolean atHome(HomeMemory.Home home, U you);
    abstract int px(P p);
    abstract int py(P p);
    abstract int pz(P p);
    abstract long pack(P p);
    abstract double rangeSquared(BoryaEntity who, P p);
    abstract String describe(P p);
    abstract boolean dynamicTrunk();
    abstract V trunkPoint();
    abstract double angle(BoryaEntity who, V point);
    abstract P stand(W world, BoryaEntity who);
    abstract S state(W world, P p);
    abstract boolean sameSpecies(S s);
    abstract void clearProgress(W world, BoryaEntity who);
    abstract boolean softBlock(W world, P p, S s);
    abstract boolean air(S s);
    abstract P pillarTop(Request order);
    abstract V point(double x, double y, double z);
    abstract V origin(BoryaEntity who);
    abstract double vx(V v);
    abstract double vy(V v);
    abstract double vz(V v);
    abstract void stepTo(BoryaEntity who, double x, double y, double z);
    abstract void turn(BoryaEntity who, float angle);
    abstract boolean alive(E item);
    abstract boolean fitsDrop(U you, E item);
    abstract double moved(U you, V from);
    abstract P dropBlock(E item);
    abstract boolean canGive(BoryaEntity who, U you);
    abstract boolean teleport(BoryaEntity who, U you);
    abstract boolean mayThrowUp(BoryaEntity who, U you);
    abstract V playerPoint(U you);
    abstract double playerX(U you);
    abstract double playerY(U you);
    abstract double playerZ(U you);
    abstract int giveLogs(BoryaEntity who, Request order, U you, boolean up);
    abstract T droppedStack(E item);

    private void describeDrops() {
        List<String> details = new ArrayList<>();
        for (E item : throwName3) {
            details.add(droppedStack(item) + (alive(item) ? " лежит у " + describe(dropBlock(item)) : " поднято"));
        }
        McFriend.LOGGER.info("Боря: дрова — брошено {}: {}", throwName3.size(), details);
    }
    private void describeEnd(BoryaEntity who, W world, Request order) {
        int remaining = tree.remained(Wood.world(who));
        String details = "";
        if (remaining != 0) {
            List<String> positions = new ArrayList<>();
            for (P log : logs(tree)) {
                if (sameSpecies(state(world, log))) positions.add(describe(log));
                if (positions.size() == 4) break;
            }
            details = " " + positions + ", стою " + describe(foot(who));
        }
        McFriend.LOGGER.info("Боря: дрова — дерево у {} всё ({}/{}), осталось брёвен {}{}",
            new Object[]{PositionText.format(tree.lower()), order.chopped, order.howMany, remaining, details});
    }

    boolean towardCraft(BoryaEntity who, W world3, Request r2, Request.Step after) {
        if (r2.makesAxe
            && Axes.best2(who).isEmpty()
            && !onPrepHeight(r2)
            && this.jumpWith == null
            && time(world3) >= this.craftNotEarly
            && WoodenThings.mines2()) {
            WoodenThings.Order which2 = WoodenThings.axeNow(who, Wood.world(who));
            if (which2 == null) {
                return false;
            }

            List<WoodenThings.Order> axe = java.util.Collections.singletonList(which2);
            WoodenThings.Tree exists = WoodenThings.inSack(who);
            if (WoodenThings.grip2(exists, axe, false)
                && (
                    WoodenThings.grip2(exists, axe, true)
                        || tableNearby(world3, who) != null
                        || WoodenThings.craftingTableInSack(who)
                )) {
                this.releaseChoppedWood(who, world3);
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                }

                this.trip = -1;
                this.afterCraft = after;
                r2.step2 = Request.Step.CRAFT;
                McFriend.LOGGER.info("Боря: дрова — дерева на топор хватает ({}): делаю топор", exists);
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    void craft(BoryaEntity who, W world3, Request r2) {
        if (this.workshop == null) {
            if (!Axes.best2(who).isEmpty()) {
                McFriend.LOGGER.info("Боря: дрова — топор уже есть");
                this.accountForCraft(who, r2);
                r2.makesAxe = false;
                this.afterCraft(r2);
                return;
            }

            WoodenThings.Order which2 = WoodenThings.axeNow(who, Wood.world(who));
            if (which2 == null) {
                McFriend.LOGGER.info("Боря: дрова — лучший топор здесь уже не сделать: рублю руками");
                this.accountForCraft(who, r2);
                r2.makesAxe = false;
                r2.hand = true;
                this.afterCraft(r2);
                return;
            }

            if (!this.craftGo) {
                this.craftGo = true;
                this.logToCraft = WoodenThings.logInSack(who);
                this.stickToCraft = Box.count(who.bag(), WoodenThings::stick);
            }

            P craftingTable = tableNearby(world3, who);
            if (craftingTable == null) {
                if (!WoodenThings.craftingTableInSack(who) && !WoodenThings.withDoesCraftingTable(who, Wood.world(who))) {
                    this.craftNotLeftPlace(who, world3, r2, "на верстак не хватило досок");
                    return;
                }

                craftingTable = tableSite(world3, who);
                if (craftingTable == null || !putTable(who, world3, craftingTable)) {
                    this.craftNotLeftPlace(who, world3, r2, "верстак поставить негде");
                    return;
                }

                this.ownCraftingTable = craftingTable;
            }

            this.workshop = workshop(craftingTable, which2);
            this.workshop.withoutPhrase = true;
            if (WoodenThings.youNearby(who) != null) {
                Remark.say2(who, Lines.TOOL_SHORT_AXE_IN_FOREST, this);
            }

            McFriend.LOGGER.info("Боря: дрова — делаю топор у верстака {}{}", describe(craftingTable), this.ownCraftingTable != null ? " (свой, поставил)" : "");
        }

        if (this.workshop.tick(who, Wood.world(who), this)) {
            boolean made = !this.workshop.made.isEmpty();
            String whySo = this.workshop.whySo;
            this.workshop = null;
            this.tookAwayOwnCraftingTable(who, world3);
            if (made && !Axes.best2(who).isEmpty()) {
                this.accountForCraft(who, r2);
                r2.makesAxe = false;
                McFriend.LOGGER.info("Боря: дрова — сделал топор в лесу ({}/{})", r2.chopped, r2.howMany);
                this.afterCraft(r2);
            } else {
                this.craftNotLeftPlace(who, world3, r2, whySo.isEmpty() ? "топора нет" : whySo);
            }
        }
    }

    void accountForCraft(BoryaEntity who, Request r2) {
        if (this.craftGo) {
            this.craftGo = false;
            int went = Math.max(0, this.logToCraft - WoodenThings.logInSack(who));
            if (!r2.oneself) {
                int fromOwn = Math.min(r2.own, went);
                r2.own -= fromOwn;
                r2.chopped = Math.max(0, r2.chopped - (went - fromOwn));
            }

            r2.ownStick = Math.max(0, r2.ownStick + Box.count(who.bag(), WoodenThings::stick) - this.stickToCraft);
            McFriend.LOGGER.info("Боря: дрова — на топор и верстак ушло брёвен {}", went);
        }
    }

    void craftNotLeftPlace(BoryaEntity who, W world3, Request r2, String whySo) {
        this.tookAwayOwnCraftingTable(who, world3);
        this.accountForCraft(who, r2);
        this.craftNotLeftPlace2++;
        this.craftNotEarly = time(world3) + 400L;
        if (this.craftNotLeftPlace2 >= 2) {
            r2.makesAxe = false;
            r2.hand = true;
        }

        McFriend.LOGGER.info("Боря: дрова — топор в лесу не вышел ({}){}", whySo, r2.hand ? ": рублю руками" : ": попробую у другого дерева");
        this.afterCraft(r2);
    }

    void afterCraft(Request r2) {
        r2.step2 = this.afterCraft != null ? this.afterCraft : Request.Step.GO;
        this.afterCraft = null;
        this.tree = null;
        this.stands2 = null;
    }

    void tookAwayOwnCraftingTable(BoryaEntity who, W world3) {
        P where = this.ownCraftingTable;
        this.ownCraftingTable = null;
        if (where != null && table(world3, where)) {
            if (tableRange(who, where) <= 36.0 && removeTable(who, world3, where)) {
                McFriend.LOGGER.info("Боря: дрова — забрал свой верстак {}", describe(where));
            } else {
                rememberTable(who, where);
                McFriend.LOGGER.info("Боря: дрова — свой верстак {} остался, заберу потом", describe(where));
            }
        }
    }

    void throwCraft(BoryaEntity who, W world3) {
        if (this.workshop != null) {
            this.workshop.throwName2(who);
            this.workshop = null;
        }

        this.tookAwayOwnCraftingTable(who, world3);
    }

    void goSay(BoryaEntity who, Request r2) {
        if (r2.goFromWhere != null) {
            if (r2.oneself && !throwName(r2) && r2.step2 != Request.Step.CHOPPED_WOOD && axeInDoes(r2.step2)) {
                if (r2.step2 == Request.Step.GO && !(Math.hypot(who.getX() - r2.goFromWhere.x, who.getZ() - r2.goFromWhere.z) < 1.5)) {
                    r2.goFromWhere = null;
                    if (WoodenThings.youNearby(who) != null) {
                        Object sign = new Object();
                        lookForOrder(who, sign);
                        Remark.say2(who, Lines.TOOL_SHORT_GO, sign);
                    }
                }
            } else {
                r2.goFromWhere = null;
            }
        }
    }

    void releaseChoppedWood(BoryaEntity who, W world3) {
        if (this.choppedWood2 != null) {
            clearProgress(world3, who);
            this.choppedWood2 = null;
        }
    }

    void picksUp(BoryaEntity who, Request r2) {
        BoryaEntity.PickedUp p = who.pickedUp();
        if (p != null && p != this.sawPicksUp) {
            this.sawPicksUp = p;
            if (apple(p)) {
                Remark.say2(who, Lines.FIREWOOD_APPLE, this);
            } else if (r2.step2 == Request.Step.AXE && "топор".equals(r2.question) && p.offFrom() != null) {
                if (Axes.fit(p.what())) {
                    if (!who.gear().show2(who, p.what(), p.offFrom(), Lines.FIREWOOD_TAKE_AXE, Set.of())) {
                        Remark.say2(who, Lines.FIREWOOD_TAKE_AXE, this);
                    }

                    McFriend.LOGGER.info("Боря: дрова — ты дал топор: {}", p.what().getItem());
                } else if (Axes.tier(p.what()) > 0) {
                    boolean hold = false;
                    U you = ErrandWorld.server(who) ? owner(level(who), r2) : null;
                    if (you != null) {
                        hold = holdAxe(who, p, you);
                        if (!hold) {
                            this.returnNotCan(who, you);
                        }

                        rejectAxe(you);
                    }

                    r2.waitTo = ErrandWorld.time(who) + 600L;
                    if (!hold) {
                        Remark.say2(who, Lines.FIREWOOD_NOT_CAN, this);
                    }

                    McFriend.LOGGER
                        .info("Боря: дрова — ты дал топор {}, таким не умею — {}", p.what().getItem(), hold ? "подержу, скажу и верну" : "вернул");
                } else if (Wood.useful(p.what())) {
                    r2.waitTo = ErrandWorld.time(who) + 600L;
                    Remark.say2(who, Lines.FIREWOOD_THANKS_A_AXE, this);
                }
            }
        }
    }

    boolean up(BoryaEntity who, W world3, Request r2) {
        if (this.upTripWire >= 0 && who.trip() == this.upTripWire) {
            return true;
        }

        P feet = foot(who);
        if (WalkerEntity.choice(Wood.world(who), ErrandWorld.block(who))) {
            if (this.upTripWire >= 0) {
                who.building3(false);
                this.upTripWire = -1;
                r2.fromWhere = ErrandWorld.block(who);
                McFriend.LOGGER.info("Боря: дрова — выбрался наверх в {}, ищу дерево отсюда", PositionText.format(r2.fromWhere));
            }

            return false;
        } else if (this.upTripWire >= 0) {
            who.building3(false);
            this.upTripWire = -1;
            this.upNotTo = time(world3) + 1200L;
            McFriend.LOGGER.info("Боря: дрова — наверх не выбрался ({}), ищу дерево, как было", PositionText.format(ErrandWorld.block(who)));
            return false;
        } else if (time(world3) < this.upNotTo) {
            return false;
        } else {
            who.swimming(true);
            who.hurry(true);
            who.building3(true);
            if (!who.choiceUp()) {
                who.building3(false);
                this.upNotTo = time(world3) + 1200L;
                return false;
            } else {
                this.upTripWire = who.trip();
                McFriend.LOGGER.info("Боря: дрова — под землёй ({}), сперва наверх", PositionText.format(ErrandWorld.block(who)));
                return true;
            }
        }
    }

    Trees.Tree choice(BoryaEntity who, W world3, Request r2, List<Trees.Tree> found) {
        List<Trees.Tree> fit = new ArrayList<>();

        for (Trees.Tree d3 : found) {
            if (!r2.cannot.contains(d3.lower().asLong()) && d3.log2().stream().noneMatch(b -> r2.cannot.contains(b.asLong()))) {
                fit.add(d3);
            }
        }

        Grove grove = who.grove();
        if (!r2.help && Grove.byHome(who)) {
            List<Trees.Tree> fromGrove = fit.stream().filter(grove::own).collect(java.util.stream.Collectors.toList());
            if (!fromGrove.isEmpty()) {
                fit = new ArrayList<>(fromGrove);
            }
        }

        List<Trees.Tree> USUALLY = fit.stream().filter(d3 -> !grove.giant(d3)).collect(java.util.stream.Collectors.toList());
        List<Trees.Tree> choice = USUALLY.isEmpty() ? fit : USUALLY;
        if (choice.isEmpty()) {
            return null;
        }

        Set<?> your2 = Chops.species(Wood.world(who), r2.whose);
        List<Trees.Tree> yourSpecies = choice.stream().filter(d3 -> your2.contains(d3.species())).collect(java.util.stream.Collectors.toList());
        if (!yourSpecies.isEmpty()) {
            choice = yourSpecies;
        } else if (!your2.isEmpty() && !r2.otherWillSay) {
            r2.otherWillSay = true;
            Remark.say2(who, Lines.FIREWOOD_OTHER_SPECIES, this);
        }

        return choice.stream().min(Comparator.comparingDouble(d3 -> ErrandWorld.distanceSquared(d3.lower(), ErrandWorld.block(who)))).orElse(null);
    }

    void remember(Request r2, Trees.Tree d3) {
        r2.logTree.clear();

        d3.log2().forEach(b -> r2.logTree.add(b.asLong()));

        r2.treeGiant = d3.giant();
        r2.treeYour = d3.your();
    }

    boolean onPrepOwn(BoryaEntity who, Request r2) {
        P under = below(who);
        return r2.pillar2.contains(under) || r2.bridge.contains(under);
    }

    boolean withoutLog() {
        return this.requestWord != null && this.requestWord.pillarTowardYou;
    }

    void lookOnPrepApproach(BoryaEntity who, U you) {
        if (distance(you, who) <= 32.0 && lineOfSight(who, you) && angle(who, playerEyes(you)) < 60.0) {
            lookAt(who, you);
        } else {
            this.releaseGaze(who);
        }
    }

    void descent2(BoryaEntity who, W world3, Request r2, U you) {
        r2.waitDescent = true;
        r2.waitDescentTo = time(world3) + 1200L;
        this.willReachIn = time(world3) + 40L;
        lookAt(who, you);
        Remark.say2(who, Lines.FIREWOOD_DESCENT, this);
        McFriend.LOGGER.info("Боря: дрова — тебе наверх не докинуть: «спускайся», жду минуту");
    }

    boolean notAlongWillReach(BoryaEntity who, W world3, U you) {
        double far = Math.hypot(playerX(you) - who.getX(), playerZ(you) - who.getZ());
        if (!(far > 5.0) && grounded(who) && !who.water().crumples() && "НЕТ".equals(who.water().onPrepShore())) {
            if (this.nearbyWith < 0L) {
                this.nearbyWith = time(world3);
            }

            long nearby = time(world3) - this.nearbyWith;
            boolean stands = this.standsOnPrepPlace(who, world3, 20);
            if (nearby >= 20L && (stands || nearby >= 100L)) {
                McFriend.LOGGER.info("Боря: дрова — ближе к тебе не подойти, бросаю отсюда ({} бл)", String.format("%.1f", far));
                return true;
            } else {
                return false;
            }
        } else {
            this.nearbyWith = -1L;
            return false;
        }
    }

    boolean standsOnPrepPlace(BoryaEntity who, W world3, int tick2) {
        long now2 = time(world3);
        boolean inARow = this.standsTick == now2 - 1L;
        this.standsTick = now2;
        if (!who.water().crumples() && inARow && grounded(who) && this.standsWhere != null && !(movedSince(who, this.standsWhere) > 0.5)) {
            return now2 - this.standsWith >= tick2;
        }

        this.standsWith = now2;
        this.standsWhere = origin(who);
        return false;
    }

    void towardYouDatOrChest(BoryaEntity who, W world3, Request r2, U you) {
        this.standsTick = -1L;
        if (r2.pastYouDat) {
            McFriend.LOGGER.info("Боря: дрова — до тебя всё ещё не дойти: ношу с собой, попробую позже");
            this.carryItWithSelf(world3, r2);
        } else if (r2.pillarTowardYou) {
            this.notLeftPlacePillar(who, world3, r2, "с крыши к тебе не дойти");
        } else {
            P lower = pillarSite(world3, who, you);
            int height = lower == null ? 0 : py(playerBlock(you)) - py(lower);
            int block = Wood.howManyNotLog(who);
            if (lower != null && block >= height) {
                McFriend.LOGGER
                    .info(
                        "Боря: дрова — до тебя не дойти ({} бл): ставлю столб к тебе у {}, высота {}, блоков {}",
                        new Object[]{Math.round(distance(you, who)), describe(lower), height, block}
                    );
                r2.pillarTowardYou = true;
                this.towardYouDatLower = lower;
                this.towardYouDatTop = py(playerBlock(you));
            } else {
                McFriend.LOGGER
                    .info(
                        "Боря: дрова — до тебя не дойти ({} бл), столб не поставить ({}): {}",
                        new Object[]{
                            Math.round(distance(you, who)),
                            lower == null ? "негде" : "блоков " + block + " из " + height,
                            who.home().home() != null ? "несу в сундук" : "ношу с собой"
                        }
                    );
                r2.pastYouDat = true;
                this.inChestOrWithSelf(who, world3, r2);
            }
        }
    }

    boolean pillarTowardYou(BoryaEntity who, W world3, Request r2, U you) {
        if (py(playerBlock(you)) < this.towardYouDatTop) {
            McFriend.LOGGER.info("Боря: дрова — ты спустился: столб к тебе не нужен");
            this.towardYouDatLower = null;
            if (r2.pillar2.isEmpty()) {
                r2.pillarTowardYou = false;
            } else {
                r2.step2 = Request.Step.DESCENT;
            }

            return false;
        } else {
            if (this.jumpWith != null) {
                this.jump(who, world3, r2);
                return false;
            }

            P feet = foot(who);
            boolean onPrepPillar2 = r2.pillar2.contains(below(who));
            if (onPrepPillar2 && py(feet) >= this.towardYouDatTop) {
                McFriend.LOGGER.info("Боря: дрова — столб к тебе: поднялся ({} бл), иду к тебе", r2.pillar2.size());
                this.towardYouDatLower = null;
                this.standsTick = -1L;
                return true;
            }

            if (onPrepPillar2 || px(feet) == px(this.towardYouDatLower) && pz(feet) == pz(this.towardYouDatLower)) {
                who.stop();
                this.trip = -1;
                if (!this.beganJump(who, world3, r2)) {
                    this.notLeftPlacePillar(who, world3, r2, Wood.thanPlaces(who, false).isEmpty() ? "блоки кончились" : "выше не подняться");
                }

                return false;
            } else if (this.standsOnPrepPlace(who, world3, 80) && deadEnd(who)) {
                this.notLeftPlacePillar(who, world3, r2, "до подножия не дойти");
                return false;
            } else {
                this.alongWillReach(who, this.towardYouDatLower, 0.3);
                return false;
            }
        }
    }

    boolean steppedToHome(BoryaEntity who, W world3, HomeMemory.Home home) {
        double offFromHome2 = Math.hypot(who.getX() - home.x(), who.getZ() - home.z());
        if (!(offFromHome2 <= 4.0) && !net.donila.friend.home.BoryaBed.inHome(home, ErrandWorld.block(who))) {
            if (this.homeTripWire >= 0 && who.trip() == this.homeTripWire) {
                return false;
            }

            if (this.homeTripWire >= 0 && offFromHome2 <= 16.0) {
                this.homeTripWire = -1;
                return true;
            }

            if (time(world3) >= this.homeNotEarly) {
                this.homeSentOff++;
                this.homeNotEarly = time(world3) + 40L;
                this.homeTripWire = this.sentOff2(who, homePoint(home)) ? who.trip() : -1;
            }

            return false;
        } else {
            this.homeTripWire = -1;
            return true;
        }
    }

    void inChest(BoryaEntity who, W world3, Request r2) {
        HomeMemory.Home home = who.home().home();
        if (r2.oneself) {
            this.homeOneself(who, world3, r2);
        } else if (home == null) {
            r2.step2 = Request.Step.AT_MET;
        } else {
            U you = recipientPlayer(who, world3, r2);
            if (!r2.pastYouDat && !"дождь".equals(r2.throwName) && (this.chestWhereTo == null || this.chestStep == 0) && you != null && distance(you, who) <= 60.0) {
                McFriend.LOGGER.info("Боря: дрова — нёс в сундук, а ты в {} бл: несу тебе", Math.round(distance(you, who)));
                this.chestWhereTo = null;
                r2.step2 = Request.Step.FROM_GIVE;
            } else if (!r2.pastYouDat && you != null && atHome(home, you) && distance(you, who) <= 60.0) {
                r2.step2 = Request.Step.FROM_GIVE;
            } else {
                if (this.chestWhereTo == null) {
                    if (this.homeNowhere) {
                        if (this.homeSentOff > 5) {
                            McFriend.LOGGER.info("Боря: дрова — домой не дойти: ношу с собой");
                            this.homeNowhere = false;
                            this.homeSentOff = 0;
                            r2.step2 = Request.Step.AT_MET;
                            return;
                        }

                        if (!this.steppedToHome(who, world3, home)) {
                            return;
                        }

                        this.homeNowhere = false;
                        this.homeSentOff = 0;
                    }

                    this.chestWhereTo = chest(world3, home, who);
                    if (this.chestWhereTo == null) {
                        if (!this.steppedToHome(who, world3, home)) {
                            this.homeNowhere = true;
                            McFriend.LOGGER.info("Боря: дрова — в доме нет сундука с местом: несу домой, там решу");
                            return;
                        }

                        McFriend.LOGGER.info("Боря: дрова — дома, сундука с местом нет, тебя нет: ношу с собой, жду у дома");
                        r2.step2 = Request.Step.AT_MET;
                        return;
                    }

                    this.chestStep = 0;
                }

                if (this.chestStep == 0) {
                    if (!this.alongWillReach(who, this.chestWhereTo, 1.8)) {
                        if (this.standsOnPrepPlace(who, world3, 80) && deadEnd(who)) {
                            McFriend.LOGGER.info("Боря: дрова — до сундука у {} не дойти: ношу с собой", describe(this.chestWhereTo));
                            this.chestWhereTo = null;
                            this.carryItWithSelf(world3, r2);
                        }
                    } else {
                        who.stop();
                        this.look2(who, center(this.chestWhereTo));
                        open(world3, this.chestWhereTo);
                        this.chestStep = 1;
                        this.pauseTo = time(world3) + 10L;
                    }
                } else if (this.chestStep == 1) {
                    int log = deposit(world3, who, r2, this.chestWhereTo);
                    swing(who);
                    rememberChest(r2, this.chestWhereTo);
                    r2.inChest += log;
                    this.chestStep = 2;
                    this.pauseTo = time(world3) + 10L;
                    McFriend.LOGGER.info("Боря: дрова — положил в сундук {} брёвен у {}", log, describe(this.chestWhereTo));
                } else {
                    close(world3, this.chestWhereTo);
                    this.chestWhereTo = null;
                    if (r2.behindMe) {
                        who.flip("ходить за мной", true);
                        r2.behindMe = false;
                    }

                    r2.step2 = r2.inChest > 0 ? Request.Step.REPORT : Request.Step.AT_MET;
                    r2.question = "";
                    this.ended = true;
                }
            }
        }
    }

    boolean youTake(BoryaEntity who, W world3, Request r2, U you) {
        if (r2.chest != null && this.lyingAtQuestion >= 0 && !(rangeToChest(you, r2) > 25.0)) {
            int now2 = Wood.logIntoChest(who, Wood.world(who), r2);
            return now2 >= 0 && now2 < this.lyingAtQuestion;
        } else {
            return false;
        }
    }

    void glanceIn(BoryaEntity who, W world3, Request r2, U you) {
        switch (this.glanceIn) {
            case 1:
                if (r2.chest == null || Box.at(Wood.world(who), who.home().home(), r2.chest) == null) {
                    this.glanceIn = 0;
                    return;
                }

                if (!this.alongWillReach(who, chestPosition(r2), 1.8)) {
                    return;
                }

                who.stop();
                Box.open(Wood.world(who), r2.chest);
                this.look2(who, center(chestPosition(r2)));
                this.glanceIn = 2;
                this.pauseTo = time(world3) + 10L;
                break;
            case 2:
                Box.close(Wood.world(who), r2.chest);
                int remained = Wood.logIntoChest(who, Wood.world(who), r2);
                if (remained == 0) {
                    McFriend.LOGGER.info("Боря: дрова — заглянул в сундук: пусто, ты уже забрал");
                    this.glanceIn = 3;
                    return;
                }

                McFriend.LOGGER.info("Боря: дрова — заглянул в сундук: осталось {}", remained);
                r2.inChest = Math.min(r2.inChest, Math.max(remained, 0));
                this.lyingAtQuestion = remained;
                this.glanceIn = 0;
                break;
            case 3:
                this.emptyTowardYou(who, world3, you);
                break;
            default:
                this.glanceIn = 0;
        }
    }

    void emptyTowardYou(BoryaEntity who, W world3, U you) {
        long now2 = time(world3);
        if (this.emptyGoWith < 0L) {
            this.emptyGoWith = now2;
        }

        if (you == null || !(distance(you, who) > 3.5) || now2 - this.emptyGoWith >= 400L || this.alongWillReach(who, playerBlock(you), 3.5)) {
            who.stop();
            if (you != null) {
                this.look2(who, playerEyes(you));
            }

            McFriend.LOGGER.info("Боря: дрова — сундук пуст, сказал тебе");
            Remark.say2(who, Lines.FIREWOOD_YOU_TOOK_AWAY, this);
            who.firewood(null);
            this.ended = true;
            this.emptyGoWith = -1L;
            this.glanceIn = 0;
        }
    }

    void fromChest(BoryaEntity who, W world3, Request r2) {
        if (this.chestStep == 13) {
            this.emptyTowardYou(who, world3, recipientPlayer(who, world3, r2));
            if (this.ended) {
                this.chestStep = 0;
            }
        } else if (r2.chest == null) {
            r2.step2 = Request.Step.FROM_GIVE;
        } else {
            if (this.chestStep < 10) {
                this.chestStep = 10;
                this.releaseGaze(who);
            }

            if (this.chestStep == 10) {
                if (this.alongWillReach(who, chestPosition(r2), 1.8)) {
                    who.stop();
                    Box.open(Wood.world(who), r2.chest);
                    this.look2(who, center(chestPosition(r2)));
                    this.chestStep = 11;
                    this.pauseTo = time(world3) + 10L;
                }
            } else if (this.chestStep == 11) {
                int take = Wood.SUPPLIES.withdraw(who, r2, Box.at(Wood.world(who), who.home().home(), r2.chest));
                swing(who);
                McFriend.LOGGER.info("Боря: дрова — взял из сундука {} брёвен", take);
                if (take == 0) {
                    Box.close(Wood.world(who), r2.chest);
                    this.chestStep = 13;
                    this.emptyGoWith = -1L;
                    McFriend.LOGGER.info("Боря: дрова — пришёл к сундуку, а там пусто: иду сказать тебе");
                } else {
                    this.chestStep = 12;
                    this.pauseTo = time(world3) + 10L;
                }
            } else {
                Box.close(Wood.world(who), r2.chest);
                r2.chest = null;
                r2.inChest = 0;
                r2.answer = "";
                r2.question = "";
                r2.throwName = "из сундука";
                r2.step2 = Request.Step.FROM_GIVE;
                this.chestStep = 0;
            }
        }
    }

    boolean alongWillReach(BoryaEntity who, P whereTo, double nearest) {
        double dx = who.getX() - (px(whereTo) + 0.5);
        double dz = who.getZ() - (pz(whereTo) + 0.5);
        if (Math.hypot(dx, dz) <= nearest && Math.abs(who.getY() - py(whereTo)) < 2.5) {
            return true;
        }

        boolean go2 = this.trip >= 0 && who.trip() == this.trip;
        boolean went = this.sentOff == null || rangeBetween(this.sentOff, whereTo) > 9.0;
        if (!go2 || went) {
            this.sentOff2(who, whereTo);
        }

        return false;
    }

    boolean sentOff2(BoryaEntity who, P whereTo) {
        who.swimming(true);
        who.hurry(true);
        if (!send(who, whereTo)) {
            return false;
        }

        this.trip = who.trip();
        this.sentOff = copy(whereTo);
        return true;
    }

    boolean sayGiving(BoryaEntity who, Request r2, boolean youHigher) {
        boolean far = fromAfar;
        fromAfar = false;
        if (r2.step2 == Request.Step.PLACE) {
            return Remark.say2(who, Lines.FIREWOOD_PLACE_EXISTS, this);
        }

        if (r2.leave2) {
            r2.leave2 = false;
            if (carryFirewood(who)) return Remark.say2(who, Lines.FIREWOOD_YOU_LEAVE, this);
            return r2.chopped == 0 && Remark.say2(who, Lines.FIREWOOD_NOT_WILL_MANAGE, this);
        }

        if (r2.byRun && this.carryFirewood(who)) {
            r2.byRun = false;
            return Remark.say2(who, Lines.FIREWOOD_YOU_BY_RUN, this);
        }

        if (r2.help && !this.carryFirewood(who)) {
            return false;
        }

        if ("топор".equals(r2.throwName)) {
            return Remark.say2(who, Lines.FIREWOOD_AXE_BROKE, this);
        }

        if (far) {
            return Remark.say2(who, youHigher ? Lines.FIREWOOD_THROW_FROM_BELOW : Lines.FIREWOOD_THROW_FROM_HERE, this);
        }

        if ("нет деревьев".equals(r2.throwName) && r2.chopped == 0) {
            return Remark.say2(who, Lines.FIREWOOD_NOT_FOUND, this);
        }

        if (r2.step2 == Request.Step.AT_MET) {
            return Remark.say2(who, Lines.FIREWOOD_AT_MET, this);
        }

        if ("за мной".equals(r2.throwName)) {
            return carryFirewood(who) && Remark.say2(who, Lines.FIREWOOD_HOLD, this);
        }

        if ("нет деревьев".equals(r2.throwName)) {
            return Remark.say2(who, Lines.FIREWOOD_MORE_NO, this);
        }

        switch (r2.throwName) {
            case "хватит": case "не надо": return Remark.say2(who, Lines.FIREWOOD_GRIP, this);
            case "устал": return Remark.say2(who, Tiredness.tired(who) ? Lines.FIREWOOD_TIRED : Lines.FIREWOOD_SLEPT_WELL, this);
            case "дождь": return Remark.say2(who, Lines.FIREWOOD_RAIN_HOLD, this);
            case "укрытие": return Remark.say2(who, Lines.FIREWOOD_SHELTERED_HOLD, this);
            case "из сундука": return Remark.say2(who, Lines.FIREWOOD_FROM_CHEST, this);
            default: return Remark.say2(who, r2.help ? Lines.FIREWOOD_HELP_HOLD : Lines.FIREWOOD_HOLD, this);
        }
    }

    static void switchOrder(BoryaEntity who, Request r2, int choice) {
        boolean mines2 = WoodenThings.mines2();
        r2.oneself = false;
        r2.shiftN = true;
        r2.choice = choice;
        r2.chopped = 0;
        r2.youDat = -1;
        r2.oneselfMust = 0;
        r2.throwName = "";
        r2.far = false;
        r2.alreadySay = false;
        r2.own = mines2 ? WoodenThings.logInSack(who) : 0;
        r2.ownStick = mines2 ? Box.count(who.bag(), WoodenThings::stick) : 0;
        r2.howMany = Axes.howMany(r2.hand ? 0 : Axes.tierBy(who), choice);
        if (!axeInDoes(r2.step2) && r2.step2 != Request.Step.CRAFT) {
            r2.step2 = onPrepHeight(r2) ? Request.Step.DESCENT : Request.Step.SEARCH;
        }

        McFriend.LOGGER.info("Боря: дрова — рубил себе, ты попросил: теперь рублю тебе {} (своих брёвен {}, шаг {})", new Object[]{r2.howMany, r2.own, r2.step2});
    }

    abstract P tableNearby(W world, BoryaEntity who);
    abstract P tableSite(W world, BoryaEntity who);
    abstract boolean putTable(BoryaEntity who, W world, P p);
    abstract Workshop workshop(P p, WoodenThings.Order order);
    abstract boolean table(W world, P p);
    abstract double tableRange(BoryaEntity who, P p);
    abstract boolean removeTable(BoryaEntity who, W world, P p);
    abstract void rememberTable(BoryaEntity who, P p);
    abstract V forward(BoryaEntity who, double range);
    abstract void lookOrderAt(BoryaEntity who, V point, Object sign);

    private void lookForOrder(BoryaEntity who, Object sign) {
        lookOrderAt(who, tree == null ? forward(who, 8.0) : trunkPoint(), sign);
    }
    abstract boolean apple(BoryaEntity.PickedUp pickup);
    abstract boolean holdAxe(BoryaEntity who, BoryaEntity.PickedUp p, U you);
    abstract void rejectAxe(U you);
    abstract boolean lineOfSight(BoryaEntity who, U you);
    abstract double movedSince(BoryaEntity who, V from);
    abstract P foot(BoryaEntity who);
    abstract P pillarSite(W world, BoryaEntity who, U you);
    abstract P homePoint(HomeMemory.Home home);
    abstract P chest(W world, HomeMemory.Home home, BoryaEntity who);
    abstract void open(W world, P p);
    abstract void close(W world, P p);
    abstract V center(P p);
    abstract void swing(BoryaEntity who);
    abstract int deposit(W world, BoryaEntity who, Request order, P p);
    abstract void rememberChest(Request order, P p);
    abstract P chestPosition(Request order);
    abstract double rangeToChest(U you, Request order);
    abstract double rangeBetween(P first, P second);
    abstract boolean send(BoryaEntity who, P p);
    abstract P copy(P p);

    private Grove.Felled dynamicFall;
    private Request fallRequest;
    private E nextDrop;
    private long nextDropScan;

    abstract P hit(BoryaEntity who, W world, V target);

    private P ray(BoryaEntity who, W world, P goal, V target) {
        P block = hit(who, world, target);
        return block == null || block.equals(goal) ? null : copy(block);
    }

    static int bridgeX(int dx, int dz) {
        return Math.abs(dx) >= Math.abs(dz) ? Integer.signum(dx) : 0;
    }

    private P reachableSupport(BoryaEntity who, List<P> supports) {
        V eyes = eyes(who);
        return supports.stream().filter(p -> distanceBetween(eyes, center(p)) <= HAND)
                .min(Comparator.comparingInt(this::py)).orElse(null);
    }

    boolean beganJump(BoryaEntity who, W world3, Request r2) {
        if (!grounded(who) && this.notOnPrepGround++ < 20) {
            return true;
        }

        this.notOnPrepGround = 0;
        P feet = foot(who);
        int growth = growth(who);

        for (int i = 1; i <= growth; i++) {
            P above = offset(feet, 0, i, 0);
            S s = state(world3, above);
            if (leaves(s)) {
                this.hit(who, world3, above, s);
                return true;
            }

            if (!clear(world3, above)) {
                return false;
            }
        }

        if (Wood.thanPlaces(who, !r2.pillarTowardYou).isEmpty()) {
            McFriend.LOGGER.info("Боря: дрова — столб ставить нечем");
            return false;
        } else {
            who.stop();
            V middle = point(px(feet) + 0.5, who.getY(), pz(feet) + 0.5);
            if (movedSince(who, middle) > 0.05) {
                this.step2(who, world3, middle, false);
                return true;
            } else {
                move(who, vx(middle), vy(middle), vz(middle));
                jumpNow(who);
                this.jumpWith = copy(feet);
                this.jumpIn = time(world3);
                return true;
            }
        }
    }

    void jump(BoryaEntity who, W world3, Request r2) {
        P cell = this.jumpWith;
        verticalOnly(who);
        move(who, px(cell) + 0.5, who.getY(), pz(cell) + 0.5);
        boolean higher = who.getY() >= py(cell) + 1.0;
        boolean longName = time(world3) - this.jumpIn > 12L;
        if (higher || longName) {
            S inFeet = state(world3, cell);
            if (!air(inFeet) && replaceable(inFeet)) {
                breakBlock(who, world3, cell, false);
            }

            if (air(state(world3, cell)) && this.setDown2(who, world3, cell, pillar(r2))) {
                McFriend.LOGGER
                    .info(
                        "Боря: дрова — столб: блок {} в {} ({}, тиков {})",
                        new Object[]{r2.pillar2.size(), describe(cell), higher ? "в прыжке" : "подставил", time(world3) - this.jumpIn}
                    );
                if (!higher) {
                    move(who, px(cell) + 0.5, py(cell) + 1.0, pz(cell) + 0.5);
                }

                this.jumpWith = null;
                this.pauseTo = time(world3) + 4L;
            } else {
                McFriend.LOGGER
                    .info(
                        "Боря: дрова — столб: не поставил в {} ({}), выше {}, тиков {}",
                        new Object[]{describe(cell), block(state(world3, cell)), higher, time(world3) - this.jumpIn}
                    );
                this.jumpWith = null;
            }
        }
    }

    boolean bridge(BoryaEntity who, W world3, Request r2) {
        if (r2.bridge.size() >= 4 || this.tree == null) {
            return false;
        }

        if (!grounded(who)) {
            if (this.notOnPrepGround >= 20) {
                McFriend.LOGGER.info("Боря: дрова — мостик: секунду не на земле, стою в {}", origin(who));
            }

            return this.notOnPrepGround++ < 20;
        } else {
            this.notOnPrepGround = 0;
            P feet = foot(who);
            P goals2 = null;
            double nearest = Double.MAX_VALUE;

            for (P b : logs(this.tree)) {
                if (sameSpecies(state(world3, b)) && Math.abs(py(b) - py(feet)) <= 3) {
                    double d = Math.hypot(px(b) - px(feet), pz(b) - pz(feet));
                    if (d < nearest) {
                        goals2 = b;
                        nearest = d;
                    }
                }
            }

            if (goals2 != null && !(nearest < 1.5)) {
                int dx = px(goals2) - px(feet);
                int dz = pz(goals2) - pz(feet);
                int stepX = bridgeX(dx, dz);
                P whereTo = offset(feet, stepX, 0, stepX == 0 ? Integer.signum(dz) : 0);
                int growth = growth(who);

                for (int k = 0; k < growth; k++) {
                    P c = offset(whereTo, 0, k, 0);
                    S s = state(world3, c);
                    if (leaves(s)) {
                        this.hit(who, world3, c, s);
                        return true;
                    }

                    if (!clear(world3, c)) {
                        McFriend.LOGGER.info("Боря: дрова — мостик: дальше {} ({})", describe(c), block(s));
                        return false;
                    }
                }

                P support = offset(whereTo, 0, -1, 0);
                S under = state(world3, support);
                if (leaves(under)) {
                    this.hit(who, world3, support, under);
                    return true;
                }

                if (!air(under) && !replaceable(under)) {
                    if (!sturdy(world3, support)) {
                        McFriend.LOGGER.info("Боря: дрова — мостик: не на что встать у {} ({})", describe(support), block(under));
                        return false;
                    }
                } else {
                    if (!air(under)) {
                        breakBlock(who, world3, support, false);
                    }

                    if (!this.setDown2(who, world3, support, bridge(r2))) {
                        return false;
                    }
                }

                this.step2(who, world3, point(px(whereTo) + 0.5, py(whereTo), pz(whereTo) + 0.5), true);
                McFriend.LOGGER
                    .info("Боря: дрова — мостик: блок {} к ветке у {}, шагаю {} тиков", new Object[]{r2.bridge.size(), describe(goals2), this.stepTick2});
                return true;
            } else {
                if (goals2 == null && this.tree.remained(Wood.world(who)) > 0) {
                    McFriend.LOGGER.info("Боря: дрова — мостик: веток на высоте ног ±3 нет (ноги {})", describe(feet));
                } else if (goals2 != null) {
                    McFriend.LOGGER.info("Боря: дрова — мостик: ветка у {} рядом, а не достать", describe(goals2));
                }

                return false;
            }
        }
    }

    boolean takesApartWithGround(BoryaEntity who, W world3, Request r2) {
        pillar(r2).removeIf(b -> air(state(world3, b)));
        if (r2.pillar2.isEmpty()) {
            this.remainderTo = -1L;
            this.byRemainder = null;
            return true;
        }

        if (this.remainderTo < 0L) {
            this.remainderTo = time(world3) + 400L;
            McFriend.LOGGER.info("Боря: дрова — сбили со столба, разберу остаток с земли ({} бл)", r2.pillar2.size());
        }

        P goals2 = reachableSupport(who, pillar(r2));
        if (goals2 != null) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
                this.trip = -1;
            }

            S s = state(world3, goals2);
            if (this.hit(who, world3, goals2, s)) {
                r2.pillar2.remove(goals2);
            }

            return false;
        } else {
            if (this.byRemainder == null) {
                P lower = pillar(r2).stream().min(Comparator.comparingInt(this::py)).get();
                this.byRemainder = nearby(world3, lower, who);
            }

            boolean steppedTo2 = this.byRemainder != null && this.alongWillReach(who, this.byRemainder, 0.6);
            if (this.byRemainder != null && time(world3) <= this.remainderTo && !steppedTo2) {
                return false;
            }

            McFriend.LOGGER.info("Боря: дрова — остаток столба не достать, оставляю {} бл", r2.pillar2.size());
            r2.pillar2.clear();
            this.remainderTo = -1L;
            this.byRemainder = null;
            return true;
        }
    }

    P nextLog(BoryaEntity who, W world3) {
        V eye2 = eyes(who);
        P best = null;
        double better = Double.MAX_VALUE;
        if (!foot(who).equals(this.cannotReachFromWhere)) {
            this.cannotReach2.clear();
            this.cannotReachFromWhere = copy(foot(who));
        }

        for (P b : logs(this.tree)) {
            if (sameSpecies(state(world3, b)) && !this.cannotReach2.contains(b)) {
                double d = distanceBetween(eye2, center(b));
                double rate = py(b) * 100.0 + d;
                if (d <= 4.5 && rate < better && this.mayTookOut(who, world3, b)) {
                    best = b;
                    better = rate;
                }
            }
        }

        return best;
    }

    P onPrepPath(BoryaEntity who, W world3, P goals2) {
        P bothers = this.ray(who, world3, goals2, center(goals2));
        if (bothers == null) {
            return null;
        }

        S m = state(world3, bothers);
        boolean own = this.tree != null && sameSpecies(m) && logs(this.tree).contains(bothers);
        if (!softBlock(world3, bothers, m) && !own) {
            for (V shift : offsets()) {
                if (this.ray(who, world3, goals2, add(center(goals2), shift)) == null) {
                    return null;
                }
            }
        }

        return bothers;
    }

    boolean mayTookOut(BoryaEntity who, W world3, P log) {
        P bothers = this.onPrepPath(who, world3, log);
        if (bothers == null) {
            return true;
        }

        S s = state(world3, bothers);
        return softBlock(world3, bothers, s) || sameSpecies(s) && logs(this.tree).contains(bothers);
    }

    boolean higherExists(BoryaEntity who, W world3) {
        double head = who.getEyeY();

        for (P b : logs(this.tree)) {
            if (sameSpecies(state(world3, b))
                && py(b) + 0.5 > head
                && Math.hypot(px(b) + 0.5 - who.getX(), pz(b) + 0.5 - who.getZ()) <= 4.5) {
                return true;
            }
        }

        return false;
    }

    boolean hit(BoryaEntity who, W world3, P where, S s) {
        boolean dynamicBranch = branch(s);
        if ((dynamicBranch || DynamicTreesModule.active() && log(s))
                && !base(world3, where, s)) {
            this.cannotReach2.add(where);
            this.choppedWood2 = null;
            return false;
        }
        if (!where.equals(this.beat2)) {
            if (dynamicBranch && !canStart(who, world3, where)) {
                this.cannotReach2.add(where);
                this.choppedWood2 = null;
                return false;
            }
            this.beat2 = copy(where);
            this.made = 0.0;
            this.swing = 0;
        }

        V middle = center(where);
        V whereTo = middle;
        if (Math.hypot(vx(middle) - who.getX(), vz(middle) - who.getZ()) < 0.3) {
            double turns = Math.toRadians(yaw(who));
            whereTo = point(vx(middle) - Math.sin(turns) * 0.35, py(where) + 1.0, vz(middle) + Math.cos(turns) * 0.35);
        }

        this.look2(who, whereTo);
        faceFeet(who, whereTo);
        if (this.swing++ % 5 == 0) {
            swing(who);
            axeSound(world3, where, s, middle);
        }

        double tick2 = Math.max(1.0, ticks(world3, where, s, who));
        this.made += 1.0 / tick2;
        progress(world3, who, where, Math.min(9, (int)(this.made * 10.0)));
        if (this.made < 1.0) {
            return false;
        }

        progress(world3, who, where, -1);
        if (dynamicBranch) {
            if (!fell(who, world3, where, s)) {
                this.beat2 = null;
                this.cannotReach2.add(where);
                this.choppedWood2 = null;
                return false;
            }
            // Dynamic Trees represents the entire trunk by its base cell.
            dynamicFall = dropSite(where, time(world3));
            fallRequest = who.firewood();
            nextDropScan = 0;
        } else if (!breakBlock(who, world3, where, true)) {
            this.beat2 = null;
            this.cannotReach2.add(where);
            this.choppedWood2 = null;
            return false;
        }
        underBack(who, where);
        this.beat2 = null;
        return true;
    }

    void logHouse(BoryaEntity who, W world3, Request r2) {
        this.choppedWood2 = null;
        r2.chopped++;

        for (P b : logs(this.tree)) {
            if (sameSpecies(state(world3, b))) {
                rememberLog(r2, b);
                break;
            }
        }

        if (!dynamicTrunk() && axeTier(who) > 0) {
            wear(who);
            if (emptyHand(who) && Axes.best2(who).isEmpty()) {
                r2.howMany = Math.min(r2.howMany, 16);
                r2.throwName = "топор";
                McFriend.LOGGER.info("Боря: дрова — топор сломался, запасного нет ({}/{})", r2.chopped, r2.howMany);
            }
        }
    }

    Trees.Tree fromMemory(W world3, Request r2) {
        if (DynamicTreesModule.active()) {
            Trees.Tree base = r2.tree == null ? null : survey(world3, r2, false);
            if (base != null) {
                this.remember(r2, base);
            }
            return base;
        }
        if (r2.logTree.isEmpty()) {
            Trees.Tree d3 = r2.tree == null ? null : survey(world3, r2, r2.chopped > 0);
            if (d3 != null) {
                this.remember(r2, d3);
            }

            return d3;
        } else {
            List<P> stand = new ArrayList<>();
            S species = null;
            for (long packed : r2.logTree) {
                P b = unpack(packed);
                S s = state(world3, b);
                if (log(s) && (species == null || block(s) == block(species))) {
                    species = s;
                    stand.add(b);
                }
            }

            if (stand.isEmpty()) {
                return null;
            }

            stand.sort(Comparator.<P>comparingInt(bX -> py(bX)).thenComparingInt(bX -> px(bX)).thenComparingInt(bX -> pz(bX)));
            return restored(stand, species, r2);
        }
    }

    void notTree(Request r2, P where) {
        if (this.tree != null && logs(this.tree).contains(where)) {
            List<P> WITHOUT = new ArrayList<>(logs(this.tree));
            WITHOUT.remove(where);
            this.tree = withLogs(this.tree, WITHOUT);
        }

        r2.logTree.rem(pack(where));
    }

    boolean collectDynamicLogs(BoryaEntity who, W world, Request request) {
        if (dynamicFall == null) return false;
        long now = time(world);
        long elapsed = now - dynamicFall.whenName();
        if (request == fallRequest && elapsed >= 0 && elapsed < 360 && !who.hasBagOverflow()) {
            if (now >= nextDropScan) {
                nextDropScan = now + 10;
                nextDrop = null;
                for (E drop : fallen(world, dynamicFall)) {
                    if (droppedLog(drop)
                            && (nextDrop == null || dropRange(who, drop) < dropRange(who, nextDrop))) {
                        nextDrop = drop;
                    }
                }
            }
            if (nextDrop != null && alive(nextDrop)) {
                E target = nextDrop;
                who.wanted("dynamic_logs", lying -> (Object)lying == target, now + 20);
                this.alongWillReach(who, dropBlock(target), 0.6);
                return true;
            }
            if (elapsed < 200 || now < nextDropScan && nextDrop != null) return true;
        }
        nextDrop = null;
        dynamicFall = null;
        fallRequest = null;
        return false;
    }

    boolean sessionEnded(BoryaEntity who, W world3, Request r2) {
        Chops.Chop you = Chops.last2(r2.whose);
        U player = owner(world3, r2);
        return you == null || player == null || time(world3) - you.whenName() > 600L || chopRange(player, you) > 1024.0;
    }

    void sayAboutItTree(BoryaEntity who, W world3, Request r2, Trees.Tree d3) {
        U you = owner(world3, r2);
        boolean far = you != null && Math.hypot(playerX(you) - d3.lower().getX(), playerZ(you) - d3.lower().getZ()) > 20.0;
        if (far && !r2.farWillSay) {
            r2.farWillSay = true;
            r2.takeNearby = true;
            answer(who, you, true);
            McFriend.LOGGER.info("Боря: дрова — дерево вдали, говорю и иду");
        } else if (!r2.takeNearby) {
            r2.takeNearby = true;
            if (you != null) {
                answer(who, you, false);
            }
        }
    }

    boolean yourStands(W world3) {
        for (P b : this.yourLog) {
            if (log(state(world3, b))) {
                return true;
            }
        }

        return false;
    }

    void yourNow(W world3, Request r2, P whereChop) {
        this.yourLog.clear();

        for (P p : around(whereChop, YOUR_ASIDE, YOUR_UP)) {
            if (log(state(world3, p)) && !this.yourLog.contains(p)) {
                Trees.Tree your = inspect(world3, p);
                if (your == null) {
                    r2.cannot.add(pack(p));
                } else {
                    this.yourLog.addAll(logs(your));
                    r2.cannot.add(your.lower().asLong());

                    for (P b : logs(your)) {
                        r2.cannot.add(pack(b));
                    }
                }
            }
        }
    }

    boolean carryFirewood(BoryaEntity who) {
        return Wood.carryYour(who, who.firewood()) > 0;
    }

    abstract int growth(BoryaEntity who);
    abstract P offset(P p, int dx, int dy, int dz);
    abstract boolean leaves(S state);
    abstract boolean clear(W world, P p);
    abstract boolean sturdy(W world, P p);
    abstract boolean replaceable(S state);
    abstract Object block(S state);
    abstract boolean breakBlock(BoryaEntity who, W world, P p, boolean drops);
    abstract void move(BoryaEntity who, double x, double y, double z);
    abstract void jumpNow(BoryaEntity who);
    abstract void verticalOnly(BoryaEntity who);
    abstract List<P> pillar(Request order);
    abstract List<P> bridge(Request order);
    abstract List<P> logs(Trees.Tree tree);
    abstract V eyes(BoryaEntity who);
    abstract double distanceBetween(V from, V to);
    private List<V> rayOffsets;

    private List<V> offsets() {
        if (rayOffsets == null) {
            rayOffsets = java.util.Arrays.asList(point(0.35, 0, 0), point(-0.35, 0, 0),
                point(0, 0, 0.35), point(0, 0, -0.35), point(0, 0.35, 0), point(0, -0.35, 0));
        }
        return rayOffsets;
    }
    abstract V add(V point, V shift);
    abstract P nearby(W world, P p, BoryaEntity who);
    abstract boolean branch(S s);
    abstract boolean log(S s);
    abstract boolean base(W world, P p, S s);
    abstract boolean canStart(BoryaEntity who, W world, P p);
    abstract boolean fell(BoryaEntity who, W world, P p, S s);
    abstract double yaw(BoryaEntity who);
    abstract void faceFeet(BoryaEntity who, V point);
    abstract double ticks(W world, P p, S s, BoryaEntity who);
    abstract void progress(W world, BoryaEntity who, P p, int stage);
    abstract void underBack(BoryaEntity who, P p);
    abstract void rememberLog(Request order, P p);
    abstract void wear(BoryaEntity who);
    abstract boolean emptyHand(BoryaEntity who);
    abstract int axeTier(BoryaEntity who);
    abstract P unpack(long pos);
    abstract Trees.Tree survey(W world, Request order, boolean begun);
    abstract Trees.Tree restored(List<P> stand, S s, Request order);
    abstract Trees.Tree withLogs(Trees.Tree old, List<P> logs);
    abstract List<E> fallen(W world, Grove.Felled site);
    abstract boolean droppedLog(E item);
    abstract double dropRange(BoryaEntity who, E item);
    abstract Grove.Felled dropSite(P p, long time);
    abstract void axeSound(W world3, P where, S s, V middle);
    abstract void answer(BoryaEntity who, U you, boolean far);
    abstract double chopRange(U you, Chops.Chop chop);
    abstract Trees.Tree inspect(W world, P p);
    abstract Iterable<P> around(P center, int side, int up);

    abstract boolean hasTargetBelow(BoryaEntity who);
    abstract String targetName();
    abstract Set<String> targetDetails();
    abstract void faceTarget(BoryaEntity who);

    private void faceBelow(BoryaEntity who, boolean warn) {
        if (warn) {
            McFriend.LOGGER.info("Боря: на столбе, внизу {} — сижу", targetName());
            Remark.say2(who, Lines.FIGHT_ON_PREP_PILLAR, this, targetDetails());
        }
        faceTarget(who);
    }
    abstract boolean spotted(BoryaEntity who, U you);
    abstract P vantage(BoryaEntity who, U you);
    abstract T supportStack(BoryaEntity who, boolean useLogs);
    abstract boolean supportItem(T stack);
    abstract void putSupport(W world, P pos, T stack, BoryaEntity who);
    abstract void spendSupport(T stack);

    private boolean placeSupport(BoryaEntity who, W world, P pos, boolean useLogs) {
        T stack = supportStack(who, useLogs);
        if (!supportItem(stack)) return false;
        putSupport(world, pos, stack, who);
        swing(who);
        spendSupport(stack);
        return true;
    }

    boolean guardPillar(BoryaEntity who) {
        if (hasTargetBelow(who)) {
            faceBelow(who, !sid);
            sid = true;
            return true;
        }
        if (sid) {
            sid = false;
            who.eyes().release2();
        }
        return false;
    }

    boolean visible(BoryaEntity who, U you) {
        if (spotted(who, you)) return true;
        P from = vantage(who, you);
        if (from != null) alongWillReach(who, from, 1.0);
        return false;
    }

    boolean setDown2(BoryaEntity who, W world, P where, List<P> supports) {
        if (!placeSupport(who, world, where, !withoutLog())) return false;
        supports.add(copy(where));
        if (requestWord != null) notTree(requestWord, where);
        return true;
    }

    private boolean leftForest(W world, Request order) {
        Chops.Chop chop = Chops.last2(order.whose);
        U player = owner(world, order);
        return chop != null && player != null && chopRange(player, chop) > 1024.0;
    }

    static boolean canAssist(long age, int axe, double distanceSquared, boolean refused) {
        return age <= CHOPPED_WOOD_NOW && axe <= 2
                && distanceSquared <= SAW_CHOPPED_WOOD * SAW_CHOPPED_WOOD && !refused;
    }

    static boolean help(BoryaEntity who) {
        if (ErrandWorld.age(who) % 20 != 0) return false;
        Task current = who.tasks().current();
        if (current != null && !(current instanceof NothingToDo) && !(current instanceof Follow)) return false;
        if (who.angry() || Tiredness.tired(who) || Wood.rain(Wood.world(who), who) || who.ordered()) return false;
        long now = ErrandWorld.time(who);
        return Wood.players(who).anyMatch(player -> {
            Chops.Chop chop = Chops.last2(player);
            if (chop == null || !canAssist(now - chop.whenName(), chop.axe(),
                    Wood.distanceToChop(who, chop), Chops.series2(player) == who.helpNotMust())) return false;
            Request order = new Request(player, chop.where());
            order.help = true;
            order.howMany = HELP_WITHOUT_COUNTS;
            order.behindMe = who.switched("ходить за мной");
            if (order.behindMe) who.flip("ходить за мной", false);
            who.firewood(order);
            McFriend.LOGGER.info("Боря: дрова — ты рубишь {} {}, ищу дерево рядом",
                    chop.species(), chop.axe() == 0 ? "руками" : "топором " + chop.axe());
            return true;
        });
    }
}
