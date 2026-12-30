package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Sounds;

/** The sleep task owns timing, priorities and transitions. Sleep binds beds and players to Minecraft. */
abstract class SleepCycle implements Task {
    final Sleep.Beds beds = new Sleep.Beds();
    static final int RANK = 3;
    static final int FAR = 48;
    static final double LIE_DOWN = 2.0;
    static final double LIE_DOWN_ALONG_HEIGHT = 1.5;
    static final long NIGHTS_WITH = 12542L;
    static final long NIGHTS_TO = 23460L;
    public static final int CHECK = 20;
    static final int GO = 1200;
    int goTick = 1200;
    static final int SEARCH = 300;
    final BedShelter canopy = new BedShelter();
    boolean search2;
    int search;
    int look2;
    static final int SIGHT = 8;
    static final int BREAKS = 30;
    static final int SWING = 6;
    int breaks = -1;
    boolean foreign;
    long foreignWholeSaw = -1L;
    int grumbling = -1;
    static final int GRUMBLING = 40;
    Object gaze;
    long layDownIn = -1L;
    boolean behindByYouLayDown;
    boolean layDownWithYou;
    public static final int HOME_VERY_FAR = 300;
    boolean layDownDay;
    boolean layDownOnTheWayThere;
    boolean inMine;
    boolean youSetDown;
    static final double IN_MINE_TO = 7.0;
    static final Object GO_SLEEP_WHOSE = new Object();
    boolean layDownDry;
    boolean aboutWet;
    public static final double WAIT_BY_BED = 16.0;
    public static final long WOKE_HIM = 1200L;
    static final long WOKE_HIM_WITHOUT_STRENGTH = 200L;
    static final double SLEPT_WELL = 9.0;
    boolean wants;
    boolean wished;
    boolean wet;
    boolean wetWithoutStrength;
    static final double STRENGTH_CARRY = 1.0;
    boolean yields;
    long yieldsTo = -1L;
    boolean yieldsWillSay;
    static final int YIELDS_WAIT = 160;
    int drives = -1;
    static final int CHASE = 30;
    static final long YIELDS = 200L;
    BedShelter.Place whereTo;
    boolean layDown;
    boolean ended;
    int trip = -1;
    int went;
    long nightsBad = -1L;
    static final int NEARBY_TIE = 24;
    static final int SLEEP_LONG = 100;
    boolean cannotLieDown;
    static final double MONSTER_ASIDE = 8.0;
    static final double MONSTER_HEIGHT = 5.0;
    static final double WISHED_NEARBY = 16.0;
    static final double LEAVE = 6.0;

    abstract void damageBed(BoryaEntity who, int stage, boolean swing);
    abstract boolean faceVillager(BoryaEntity who);
    abstract void wakeVillager(BoryaEntity who);
    abstract String nearbyMonster(BoryaEntity who, boolean look);
    abstract void cracksAway(BoryaEntity who);
    abstract void faceOccupant(BoryaEntity who);
    abstract boolean fallbackBed(BoryaEntity who);
    abstract void lookAtRequester(BoryaEntity who);
    abstract void findAlternative(BoryaEntity who, long now);
    abstract boolean playerInPair(BoryaEntity who);
    abstract void findBed(BoryaEntity who);
    abstract void lookAtBed(BoryaEntity who);
    abstract double bedAngle(BoryaEntity who);

    static boolean reportHit(boolean retaliated, boolean speakAfterRetaliation) {
        return !retaliated || speakAfterRetaliation;
    }

    private void returnBlow(BoryaEntity who, long now) {
        ErrandWorld.Recipient attacker = new ErrandWorld.Recipient();
        attacker.player = Sleep.attackingPlayer(who);
        boolean retaliated = attacker.player != null && who.hitInSleep(now) >= 3
            && !who.keepsDistance(ErrandWorld.id(attacker.player));
        if (retaliated) {
            who.hitInSleepForgets();
            who.hurtTo(now + WOKE_HIM);
            who.grumbling2(Lines.GAVE_CHANGE_DUE, Set.of(), attacker.player);
            who.giveChangeDue(attacker.player);
        }
        if (reportHit(retaliated, Sleep.SPEAK_AFTER_RETALIATION)) {
            Remark.say2(who, Lines.HIT_DREAM, null, java.util.Collections.singleton(caseSleep(who, layDownWithYou)));
        }
    }

    static long wakeDelay(double strength, boolean exhausted, boolean untilMorning) {
        if (strength < 3.0 || exhausted) return WOKE_HIM_WITHOUT_STRENGTH;
        if (strength < SLEPT_WELL || !untilMorning) return WOKE_HIM;
        return -1L;
    }

    static boolean notLiesDown(BoryaEntity who) {
        long in = who.wokeHimIn();
        if (in < 0L) {
            return false;
        }
        double strength = who.meters().value("энергия");
        long delay = wakeDelay(strength, who.wokeHimWithoutStrength(), who.wokeHimToMorning());
        if (delay >= 0L) return ErrandWorld.time(who) - in < delay;
        if (Sleep.day(who)) {
            who.wokeHimForgets();
            return false;
        }
        return true;
    }

    @Override
    public String name() {
        return "спать";
    }

    @Override
    public int rank() {
        return this.layDown ? 50 : (this.occupiedBed() ? 15 : 3);
    }

    @Override
    public String doing() {
        if (this.layDown) {
            return "спит";
        }
        if (this.grumbling >= 0) {
            return "ворчит: в его кровати лежат";
        }
        if (this.drives >= 0) {
            return "прогоняет жителя из своей кровати";
        }
        return beds.bed == null ? "" : (this.foreign ? "идёт в другую кровать " : "идёт к кровати ") + PositionText.format(beds.bed);
    }

    boolean occupiedBed() {
        return this.search2 || this.breaks >= 0 || this.grumbling >= 0 || this.drives >= 0 || this.yieldsTo >= 0L;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.isSleeping()) {
            return true;
        }
        if (ErrandWorld.age(who) % 20 != 0 || !ErrandWorld.server(who)) {
            return false;
        }
        if (who.inPathHome() && !Tiredness.tired(who)) {
            return false;
        }
        if (Sleep.hurt(who)) {
            return false;
        }
        if (who.waitNightsBy() != null && (!Tiredness.tired(who) || !Sleep.waitingBedExists(who))) {
            who.waitNightsBy(null);
        }
        if (!timeToAlongTime(who)) {
            return false;
        }
        if (who.waitNightsBy() != null && !timeToLieDown(who) && (Sleep.waitNearby(who) || who.tasks().current() instanceof Hide)) {
            return false;
        }
        if (ErrandWorld.time(who) < who.hurtTo()) {
            return false;
        }
        if (notLiesDown(who) && !Sleep.youLayDown(Sleep.level(who), who)) {
            return false;
        }
        Task now2 = who.tasks().current();
        if (!(now2 == null || now2 instanceof NothingToDo || now2 instanceof HomeIdle || Tiredness.tired(who))) {
            return false;
        }
        who.bed().check(who);
        who.bed().fromSack(who, Sleep.level(who));
        findBed(who);
        return beds.found != null && Sleep.timeToSleep(who);
    }

    static boolean timeToAlongTime(BoryaEntity who) {
        if (who.ownMine().inTrip()) {
            return Tiredness.rested(who);
        }
        if (who.mine().locked() || who.behindMeFar()) {
            return Sleep.bedInMine(Sleep.level(who), who) != null || Sleep.maySleep(Sleep.level(who)) && Sleep.youLayDown(Sleep.level(who), who);
        }
        boolean behindMe = who.switched("ходить за мной");
        if (Tiredness.rested(who) || Tiredness.tired(who) && !behindMe) {
            return true;
        }
        if (!Sleep.maySleep(Sleep.level(who))) {
            return false;
        }
        return Sleep.nights(Sleep.level(who)) && !behindMe && !who.mine().self().trainingNights(who) || Sleep.youLayDown(Sleep.level(who), who);
    }

    static boolean inPathFar(BoryaEntity who) {
        HomeMemory.Home d3 = who.home().home();
        return who.inPathHome() && d3 != null && Math.hypot(who.getX() - d3.x(), who.getZ() - d3.z()) > 32.0;
    }

    static boolean timeToLieDown(BoryaEntity who) {
        if (who.mine().locked() || who.behindMeFar()) {
            return Sleep.bedInMine(Sleep.level(who), who) != null || Sleep.maySleep(Sleep.level(who)) && Sleep.youLayDown(Sleep.level(who), who);
        }
        if (Sleep.inPathFar(who) && Tiredness.tired(who)) {
            return true;
        }
        if (Tiredness.rested(who)) {
            return true;
        }
        if (!Sleep.maySleep(Sleep.level(who))) {
            return false;
        }
        boolean behindMe = who.switched("ходить за мной");
        return Sleep.nights(Sleep.level(who)) && !behindMe && (!who.mine().self().trainingNights(who) || Tiredness.tired(who)) || Sleep.youLayDown(Sleep.level(who), who);
    }

    static String caseSleep(BoryaEntity who, boolean withYou) {
        double strength = who.meters().value("энергия");
        return withYou ? "лёг с тобой" : (strength <= 1.0 ? "без сил" : (strength < 5.0 ? "уставший" : "бодрый"));
    }

    public static boolean sleepLong(BoryaEntity who) {
        if (!who.isSleeping()) return false;
        Task task = who.tasks().current();
        if (!(task instanceof Sleep)) return false;
        Sleep sleep = (Sleep)task;
        if (!sleep.layDown) return false;
        if (sleep.layDownIn < 0L) return false;
        if (ErrandWorld.time(who) - sleep.layDownIn < 100L) return false;
        return true;
    }

    public static boolean goSleep(BoryaEntity who) {
        Task now2 = who.tasks().current();
        return who.isSleeping() || now2 instanceof Sleep || now2 instanceof BedCarry || Sleep.timeToSleep(who);
    }

    public static boolean timeToSleep(BoryaEntity who) {
        return ErrandWorld.server(who) && !who.ordered() && !who.isSleeping() && timeToAlongTime(who)
            && Sleep.whereToLieDown(Sleep.level(who), who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ended = false;
        this.cannotLieDown = false;
        this.went = 0;
        this.trip = -1;
        this.search2 = false;
        this.breaks = -1;
        this.drives = -1;
        this.wants = false;
        this.wished = false;
        this.wet = false;
        this.wetWithoutStrength = false;
        this.yields = false;
        beds.yieldsWhomDat = null;
        this.yieldsTo = -1L;
        beds.yieldsWhomDat2 = null;
        beds.yields2 = null;
        this.behindByYouLayDown = false;
        this.layDownWithYou = false;
        if (Tiredness.rested(who) && who.switched("ходить за мной") && Sleep.existsWhereLieDown(who) && !who.mine().locked() && !who.behindMeFar()) {
            who.flip("ходить за мной", false);
            McFriend.LOGGER.info("Боря: сил нет — иду спать, «ходи за мной» снял");
        }
        this.layDown = who.isSleeping();
        if (this.layDown) {
            beds.bed = Sleep.sleepingBed(who);
            this.layDownIn = ErrandWorld.time(who);
            this.layDownDay = Sleep.day(who);
            this.layDownOnTheWayThere = Sleep.inPathFar(who);
            this.behindByYouLayDown = who.switched("ходить за мной") && !Tiredness.rested(who);
            this.layDownWithYou = this.behindByYouLayDown || Sleep.worldStorm(who) && Sleep.youLayDownNearby(who);
            this.inMine = who.mine().locked() && Tiredness.tired(who) && !Sleep.youLayDownNearby(who);
            if (this.inMine) {
                this.behindByYouLayDown = false;
                this.layDownWithYou = false;
            }
            this.youSetDown = false;
            who.bubble().sleep(true);
            McFriend.LOGGER.info("Боря: сплю дальше");
            return;
        }
        beds.bed = beds.found;
        this.layDownIn = -1L;
        this.inMine = ErrandWorld.server(who) && beds.bed != null
            && beds.bed.equals(Sleep.bedInMine(Sleep.level(who), who)) && !Sleep.youLayDownNearby(who);
        this.youSetDown = this.inMine && who.pickaxe().youSetDownBed(who) != null && beds.bed.equals(who.pickaxe().youSetDownBed(who));
        this.foreign = beds.bed != null && !beds.bed.equals(who.bed().where());
        this.grumbling = -1;
        if (beds.bed == null || !ErrandWorld.server(who)) {
            this.ended = true;
            return;
        }
        if (BoryaBed.headboard(Sleep.level(who), beds.bed) && !Sleep.free(Sleep.level(who), beds.bed)) {
            beds.pair = Sleep.paired(Sleep.level(who), beds.bed);
            if (beds.pair != null && Sleep.free(Sleep.level(who), beds.pair) && !Sleep.occupiedVillager(Sleep.level(who), beds.bed)) {
                McFriend.LOGGER.info("Боря: на моей половине двойной лежат — лягу на другую {}", PositionText.format(beds.pair));
                beds.bed = beds.pair;
                this.foreign = true;
                who.bed().replacement(Sleep.level(who), beds.pair);
            } else if (!Sleep.occupiedPlayer(Sleep.level(who), beds.bed) && !Sleep.occupiedVillager(Sleep.level(who), beds.bed)) {
                this.ended = true;
                return;
            }
        } else if (this.foreign) {
            who.bed().replacement(Sleep.level(who), beds.bed);
        }
        who.withoutShovel(true);
        who.swimming(true);
        if (!ErrandWorld.send(who, beds.bed)) {
            this.notPassed(who, "ноги не взяли цель");
            return;
        }
        this.trip = who.trip();
        this.goTick = GO + (int)(Math.sqrt(ErrandWorld.distanceSquared(beds.bed, ErrandWorld.block(who))) / 3.0 * 20.0);
        if (Tiredness.withoutStrength(who)) {
            this.wished |= Remark.say2(who, Lines.WITHOUT_STRENGTH, null);
        } else if (Tiredness.tired(who) && Sleep.raining(who)) {
            this.wished |= Remark.say2(who, Lines.SLEEP_UNDER_RAIN, null);
        } else if (Sleep.nights(Sleep.level(who)) && Sleep.whomDat(Sleep.level(who), who) == null) {
            this.wished |= Remark.say2(who, Lines.GO_SLEEP, GO_SLEEP_WHOSE);
        }
        McFriend.LOGGER.info("Боря: иду спать — кровать {}", PositionText.format(beds.bed));
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.ended || beds.bed == null || !ErrandWorld.server(who)) {
            return;
        }
        if (this.layDown) {
            if (!who.isSleeping()) {
                this.gettingUp(who, "разбудили");
                if (Sleep.hurt(who)) {
                    Remark.say2(who, Lines.HIT_DREAM, null, java.util.Collections.singleton(Sleep.caseSleep(who, this.layDownWithYou)));
                }
                return;
            }
            if (this.yields) {
                this.yields3(who);
                return;
            }
            if (this.behindByYouLayDown && who.switched("ходить за мной") && Sleep.youLeave(Sleep.level(who), who)) {
                Sleep.wake(who);
                this.gettingUp(who, "ты встал и ушёл — иду за тобой");
                this.sayGettingUp(who);
                return;
            }
            if (this.inMine) {
                if (who.meters().value("энергия") >= IN_MINE_TO) {
                    Sleep.wake(who);
                    this.gettingUp(who, "в шахте выспался до 7");
                    who.pickaxe().wokeInMine(who, Sleep.level(who), beds.bed);
                }
                return;
            }
            if (this.layDownDay && Sleep.nights(Sleep.level(who))) {
                this.layDownDay = false;
            }
            if (!this.aboutWet && this.layDownDry && ErrandWorld.age(who) % 20 == 0 && BoryaBed.underRain(Sleep.level(who), beds.bed)) {
                this.aboutWet = true;
            }
            if (Sleep.day(who)) {
                if (this.layDownDay && (Tiredness.rested(who) || this.layDownOnTheWayThere && who.meters().value("энергия") < 5.0)) {
                    return;
                }
                Sleep.wake(who);
                this.gettingUp(who, this.layDownDay ? "отдохнул до 5" : "утро");
                if (!this.layDownDay) {
                    boolean sleepless = !this.aboutWet && who.meters().value("энергия") < 5.0;
                    who.aboutTired().morning(who, sleepless ? Lines.NOT_SLEPT_WELL : (this.aboutWet ? Lines.ABOUT_WET_IN_SLEEP : Lines.MORNING));
                }
            }
            return;
        }
        if (this.yieldsTo >= 0L) {
            this.yieldsGo(who);
            return;
        }
        if (!timeToAlongTime(who)) {
            if (this.go2(who)) {
                who.stop();
            }
            this.canopy.throwName2();
            this.ended = true;
            McFriend.LOGGER.info("Боря: не пора спать — не иду (утро, или ты встал)");
            return;
        }
        if (this.wants) {
            if (who.bubble().my(this)) {
                return;
            }
            this.wants = false;
        }
        if (this.drives >= 0) {
            this.chase(who);
            return;
        }
        if (this.breaks >= 0) {
            this.breaks2(who);
            return;
        }
        if (this.search2) {
            this.searchCanopy(who);
            return;
        }
        if (this.grumbling >= 0) {
            this.grumbling2(who);
            return;
        }
        if (this.grumblingStands2(who)) {
            return;
        }
        if (!this.foreign && ErrandWorld.age(who) % 20 == 0) {
            who.bed().check(who);
            if (!beds.bed.equals(who.bed().where())) {
                if (this.go2(who)) {
                    who.stop();
                }
                this.ended = true;
                if (who.bed().where() != null) {
                    Remark.say2(who, Lines.BED_SHIFT_N_IN_PATH, null);
                }
                McFriend.LOGGER.info("Боря: кровать {} больше не моя — иду к своей", PositionText.format(beds.bed));
                return;
            }
        }
        if (BoryaBed.headboard(Sleep.level(who), beds.bed) && this.foreign && BoryaBed.sawPlace(who, beds.bed)) {
            this.foreignWholeSaw = ErrandWorld.time(who);
        }
        if (!BoryaBed.headboard(Sleep.level(who), beds.bed)) {
            if (this.foreign && BoryaBed.noticedWillVanish(who, beds.bed, this.foreignWholeSaw)) {
                if (this.go2(who)) {
                    who.stop();
                }
                if (!this.inPlace(who)) {
                    this.notSteppedTo(who, "кровать на ночь сломали, другой нет");
                }
                return;
            }
        } else if (!Sleep.free(Sleep.level(who), beds.bed)) {
            if (this.foreign && !Sleep.occupiedVillager(Sleep.level(who), beds.bed)) {
                if (this.go2(who)) {
                    who.stop();
                }
                if (!this.inPlace(who)) {
                    this.notSteppedTo(who, "и эту кровать заняли, другой нет");
                }
                return;
            }
            if (!Sleep.occupiedPlayer(Sleep.level(who), beds.bed) && !Sleep.occupiedVillager(Sleep.level(who), beds.bed)) {
                if (this.go2(who)) {
                    who.stop();
                }
                this.notSteppedTo(who, "кровать занята или её нет");
                return;
            }
        }
        if (Sleep.nearby(who, beds.bed)) {
            if (this.go2(who)) {
                who.stop();
            }
            if (!BoryaBed.headboard(Sleep.level(who), beds.bed)) {
                if (this.foreign) {
                    if (!this.inPlace(who)) {
                        this.notSteppedTo(who, "кровать на ночь сломали, другой нет");
                    }
                } else {
                    who.bed().noOnPrepPlace(who);
                    this.ended = true;
                }
                return;
            }
            if (!timeToLieDown(who)) {
                this.wait2(who);
                return;
            }
            if (!this.foreign && Sleep.occupiedPlayer(Sleep.level(who), beds.bed)) {
                this.grumbling = 0;
                return;
            }
            if (Sleep.occupiedVillager(Sleep.level(who), beds.bed)) {
                this.drives = 0;
                return;
            }
            if (!this.foreign && !this.wet && BoryaBed.underRain(Sleep.level(who), beds.bed)) {
                if (who.meters().value("энергия") < 1.0) {
                    who.bed().wet(who, "сил нет переносить");
                    this.wet = true;
                    this.wetWithoutStrength = true;
                } else if (who.bed().mayAgainCarry(Sleep.level(who))) {
                    this.search2 = true;
                    this.search = 0;
                    this.look2 = 0;
                    this.canopy.search(who, beds.bed, Set.of());
                    McFriend.LOGGER.info("Боря: на кровать {} льёт — ищу навес", PositionText.format(beds.bed));
                    return;
                }
            }
            this.lieDown(who);
            return;
        }
        if (!this.go2(who)) {
            this.notPassed(who, String.format(Locale.ROOT, "ноги встали в %.1f бл от кровати", Sleep.bedDistance(who, beds.bed)));
            return;
        }
        if (++this.went > this.goTick) {
            who.stop();
            this.notPassed(who, "за " + this.goTick / 20 + " с не дошёл");
        }
    }

    void searchCanopy(BoryaEntity who) {
        if (!Sleep.free(Sleep.level(who), beds.bed)) {
            this.search2 = false;
            this.canopy.throwName2();
            this.notSteppedTo(who, "кровать занята или её нет");
            return;
        }
        if (!BoryaBed.underRain(Sleep.level(who), beds.bed)) {
            this.search2 = false;
            this.canopy.throwName2();
            McFriend.LOGGER.info("Боря: дождь над кроватью кончился — ложусь");
            this.lieDown(who);
            return;
        }
        lookAtBed(who);
        ++this.look2;
        this.canopy.tick(who);
        BedShelter.Place place3 = this.canopy.place3();
        if (place3 != null && (this.look2 < 8 || bedAngle(who) > 15.0) && this.look2 < 30) {
            return;
        }
        if (place3 != null) {
            this.search2 = false;
            this.whereTo = place3;
            this.breaks = 0;
            Remark.say2(who, Lines.CARRY_BED, null);
            return;
        }
        if (this.canopy.no() || ++this.search > 300) {
            String whySo = this.canopy.no() ? this.canopy.result() : "искал 15 с";
            this.search2 = false;
            this.canopy.throwName2();
            who.bed().wet(who, whySo);
            this.wet = true;
            this.lieDown(who);
        }
    }

    void lieDown(BoryaEntity who) {
        if (monsterPresent(who)) {
            return;
        }
        if (this.cannotLieDown) {
            this.cannotLieDown = false;
            this.notLook(who);
            McFriend.LOGGER.info("Боря: монстры ушли — ложусь");
        }
        if (!this.foreign) {
            who.bed().check(who);
            if (!beds.bed.equals(who.bed().where())) {
                this.alreadyNotMy(who);
                return;
            }
        }
        if (!this.wished && this.wet && Remark.say2(who, this.wetWithoutStrength ? Lines.WET_WITHOUT_STRENGTH : Lines.WET, this)) {
            this.wished = true;
            this.wants = true;
            return;
        }
        if (!this.wished && Sleep.day(who) && Tiredness.rested(who) && Remark.say2(who, Lines.SLEEP_DAY, this)) {
            this.wished = true;
            this.wants = true;
            return;
        }
        boolean own = who.bubble().my(this);
        if (who.bubble().say() && !own) {
            return;
        }
        boolean THANKS = this.youSetDown && !own && !this.wished && !beds.bed.equals(who.pickaxe().thankedBehind) && Remark.say2(who, Lines.DREAM_YOU_SET_DOWN, this);
        if (THANKS) {
            who.pickaxe().thankedBehind = Sleep.copy(beds.bed);
        }
        this.wished |= THANKS;
        boolean wish = !THANKS && !own && !this.wished && this.wished2(who);
        this.wished |= wish;
        this.notLook(who);
        Sleep.start(who, beds.bed);
        if (!who.isSleeping()) {
            ended = true;
            return;
        }
        who.wokeHimForgets();
        who.bubble().sleep(true, wish || own || THANKS);
        this.layDown = true;
        this.layDownWithYou = !this.inMine && who.switched("ходить за мной") && !Tiredness.rested(who) || Sleep.worldStorm(who) && Sleep.youLayDownNearby(who);
        this.layDownIn = ErrandWorld.time(who);
        this.behindByYouLayDown = !this.inMine && who.switched("ходить за мной") && !Tiredness.rested(who);
        this.layDownDay = Sleep.day(who);
        this.layDownOnTheWayThere = Sleep.inPathFar(who);
        this.layDownDry = !(ErrandWorld.server(who) && BoryaBed.underRain(Sleep.level(who), beds.bed));
        this.aboutWet = false;
        who.waitNightsBy(null);
        McFriend.LOGGER.info("Боря: лёг спать — кровать {}", PositionText.format(beds.bed));
    }

    void wait2(BoryaEntity who) {
        boolean already = beds.bed.equals(who.waitNightsBy());
        who.waitNightsBy(beds.bed);
        this.notLook(who);
        this.ended = true;
        McFriend.LOGGER.info("Боря: устал — жду ночи у кровати {}, брожу рядом", PositionText.format(beds.bed));
        if (!already) {
            Remark.say2(who, Lines.WAIT_NIGHTS, null);
        }
    }

    void gettingUp(BoryaEntity who, String whySo) {
        who.bubble().sleep(false);
        this.layDown = false;
        this.ended = true;
        McFriend.LOGGER.info("Боря: проснулся — {}", whySo);
    }

    void notLook(BoryaEntity who) {
        Gaze.release2(who, this.gaze);
        this.gaze = null;
    }

    void notPassed(BoryaEntity who, String whySo) {
        Remark.say2(who, Lines.BED_NOT_PASSED, null);
        this.notSteppedTo(who, whySo);
    }

    void alreadyNotMy(BoryaEntity who) {
        this.ended = true;
        if (who.bed().where() != null) {
            Remark.say2(who, Lines.BED_ALREADY_NOT_MY, null);
        }
        McFriend.LOGGER.info("Боря: у самой кровати {} — уже не моя", PositionText.format(beds.bed));
    }

    void notSteppedTo(BoryaEntity who, String whySo) {
        this.notLook(who);
        this.ended = true;
        beds.bad.add(beds.bed);
        if (ErrandWorld.server(who)) {
            if (beds.bed.equals(who.bed().where())) {
                who.bed().unreachable(beds.bed, Sleep.level(who));
            }
        }
        McFriend.LOGGER.info("Боря: до кровати {} не дошёл — {}", PositionText.format(beds.bed), whySo);
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.isSleeping()) {
            Sleep.wake(who);
        }
        who.bubble().sleep(false);
        who.bubble().breakOff(Sleep.GO_SLEEP_WHOSE);
        if (this.layDown && Sleep.hurt(who)) {
            long now2 = ErrandWorld.time(who);
            returnBlow(who, now2);
        }
        if (this.go2(who)) {
            who.stop();
        }
        this.canopy.throwName2();
        this.search2 = false;
        if (this.breaks >= 0 && beds.bed != null && ErrandWorld.server(who)) {
            this.cracksAway(who);
        }
        this.breaks = -1;
        this.grumbling = -1;
        this.drives = -1;
        this.wants = false;
        this.yields = false;
        beds.yieldsWhomDat = null;
        this.yieldsTo = -1L;
        beds.yieldsWhomDat2 = null;
        beds.yields2 = null;
        this.layDownIn = -1L;
        this.foreign = false;
        this.notLook(who);
        who.withoutShovel(false);
        who.swimming(false);
        this.layDown = false;
        this.trip = -1;
        beds.bed = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    boolean go2(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private void grumbling2(BoryaEntity who) {
        faceOccupant(who);
        if (grumbling == 0 && !Remark.say2(who, Lines.BED_OCCUPIED, this)) {
            Sounds.voice(who, "ворчит");
        }
        if (++grumbling < GRUMBLING) return;
        grumbling = -1;
        who.bed().pastGrumbling(Gaze.asideTo(who, beds.occupantLook));
        notLook(who);
        if (!Sleep.free(Sleep.level(who), beds.bed) && !inPlace(who)) {
            ended = true;
            McFriend.LOGGER.info("Боря: в моей кровати лежат, а другой свободной нет — не сплю");
        }
    }

    private boolean inPlace(BoryaEntity who) {
        if (!fallbackBed(who)) return false;
        foreign = true;
        went = 0;
        who.bed().replacement(Sleep.level(who), beds.bed);
        if (!ErrandWorld.send(who, beds.bed)) return false;
        trip = who.trip();
        McFriend.LOGGER.info("Боря: иду спать в другую — {}", PositionText.format(beds.bed));
        return true;
    }

    private boolean wished2(BoryaEntity who) {
        if (!ErrandWorld.server(who)) return false;
        boolean nearby = Sleep.whomDat(Sleep.level(who), who) != null;
        long now = ErrandWorld.time(who);
        boolean pair = playerInPair(who);
        beds.wish = pair ? Lines.DOUBLE : Sleep.worldStorm(who)
            ? Lines.STORM_DAY : Lines.CALM_NIGHTS;
        if (who.mine().self().wantedBrawl(who)) beds.wish = Lines.FIGHT_WANTED_BRAWL;
        if ((!nearby && !pair) || !Lines.know(beds.wish) || !who.said().may(beds.wish, now)) return false;
        Lines.Phrase phrase = Lines.aboutIt(beds.wish, who, who.met(), IdleWorld.random(who));
        if (phrase.empty()) return false;
        who.said().willSay(beds.wish, now);
        who.met().met(beds.wish);
        who.bubble().sayWithFaceSkin(phrase, this);
        who.diary().write(now, "сказал игроку", "«" + phrase.text() + "»", "", 1, name(), "ты уже лёг спать, и я лёг");
        McFriend.LOGGER.info("Боря: «{}» — ты уже лежишь", phrase.text());
        return true;
    }

    private void yields3(BoryaEntity who) {
        yields = false;
        wants = false;
        beds.yields2 = beds.bed;
        Sleep.wake(who);
        who.bubble().sleep(false);
        layDown = false;
        layDownIn = -1L;
        String whose = beds.yields2.equals(who.bed().where()) ? "своя"
            : BoryaBed.bedPlayer(Sleep.level(who)).contains(beds.yields2) ? "твоя" : "ничья";
        beds.yieldsWhomDat2 = beds.yieldsWhomDat;
        beds.yieldsWhomDat = null;
        yieldsWillSay = beds.yieldsWhomDat2 != null
            ? who.grumbling2(Lines.YIELDS, Set.of(whose), beds.yieldsWhomDat2)
            : Remark.say2(who, Lines.YIELDS, this, Set.of(whose));
        if (!yieldsWillSay) Sounds.voice(who, "ворчит");
        long now = ErrandWorld.time(who);
        who.bed().yields2(beds.yields2, now + YIELDS);
        yieldsTo = now + (yieldsWillSay ? YIELDS_WAIT : 20);
        if (beds.yieldsWhomDat2 != null) lookAtRequester(who);
    }

    private void yieldsGo(BoryaEntity who) {
        long now = ErrandWorld.time(who);
        if (now < yieldsTo && (!yieldsWillSay || who.grumblingOnPrep() != null)) {
            if (beds.yieldsWhomDat2 != null && beds.yieldsWhomDat2.isAlive()) lookAtRequester(who);
            return;
        }
        yieldsTo = -1L;
        beds.yieldsWhomDat2 = null;
        notLook(who);
        findAlternative(who, now);
        McFriend.LOGGER.info("Боря: ты хочешь в кровать {}, где я сплю, — уступаю, {}",
            PositionText.format(beds.yields2), beds.other == null ? "другой нет, стою" : "иду в " + PositionText.format(beds.other));
        beds.yields2 = null;
        if (beds.other == null || !ErrandWorld.send(who, beds.other)) {
            ended = true;
            return;
        }
        beds.bed = beds.other;
        foreign = !beds.bed.equals(who.bed().where());
        went = 0;
        trip = who.trip();
        if (foreign) who.bed().replacement(Sleep.level(who), beds.bed);
    }

    static void chooseBed(Sleep.Choice choice, BoryaEntity who, long now) {
        choice.own = who.bed().where();
        if (who.mine().locked()) {
            chooseMineBed(choice, who, now);
            if (choice.result == null && Sleep.youLayDown(choice.world, who)) {
                nearbyBed(choice, who, now, NEARBY_TIE, false);
            }
            return;
        }
        if (ownBed(choice, who, now, FAR, true)) {
            choice.result = choice.own;
            return;
        }
        if (Tiredness.tired(who)) {
            nearbyBed(choice, who, now, FAR, Tiredness.withoutStrength(who));
            if (choice.result == null && !inPathFar(who) && ownBed(choice, who, now, HOME_VERY_FAR, false)) {
                choice.result = choice.own;
            }
        } else if (choice.own == null || !who.bed().reachable(choice.own, choice.world)
                || ErrandWorld.distanceSquared(choice.own, ErrandWorld.block(who)) > FAR * FAR
                || who.switched("ходить за мной") && Sleep.youLayDown(choice.world, who)) {
            choice.result = Sleep.tieNearby(choice.world, who, now);
            if (choice.result == null) nearbyBed(choice, who, now, NEARBY_TIE, false);
        }
    }

    private static boolean ownBed(Sleep.Choice choice, BoryaEntity who, long now, int radius, boolean allowPair) {
        return choice.own != null && who.bed().reachable(choice.own, choice.world)
            && !who.bed().yields22(choice.own, now)
            && ErrandWorld.distanceSquared(choice.own, ErrandWorld.block(who)) <= radius * radius
            && (Sleep.free(choice.world, choice.own) || Sleep.occupiedVillager(choice.world, choice.own)
                || !BoryaBed.headboard(choice.world, choice.own)
                || allowPair && Sleep.occupiedPlayer(choice.world, choice.own)
                    && Sleep.whereToInPlace(choice.world, who, choice.own) != null);
    }

    private static void nearbyBed(Sleep.Choice choice, BoryaEntity who, long now, int radius, boolean allowPlayerBed) {
        choice.result = Sleep.tieNearby(choice.world, who, now, radius, allowPlayerBed, true);
        if (choice.result == null) choice.result = Sleep.withVillagerNearby(choice.world, who, now, radius);
    }

    static void chooseMineBed(Sleep.Choice choice, BoryaEntity who, long now) {
        if (!who.mine().locked() || !Tiredness.tired(who)) return;
        choice.result = who.pickaxe().youSetDownBed(who);
        if (choice.result != null && Sleep.free(choice.world, choice.result)
                && who.bed().reachable(choice.result, choice.world)) return;
        choice.result = Tiredness.withoutStrength(who)
            ? Sleep.tieNearby(choice.world, who, now, NEARBY_TIE, false, false) : null;
    }

    static int breakStage(int ticks) {
        return Math.min(9, ticks * 10 / BREAKS);
    }

    private void breaks2(BoryaEntity who) {
        if (!Sleep.free(Sleep.level(who), beds.bed)) {
            cracksAway(who);
            breaks = -1;
            notSteppedTo(who, "кровать занята или её нет");
            return;
        }
        boolean swing = breaks % SWING == 0;
        int stage = breakStage(++breaks);
        damageBed(who, stage, swing);
        who.bed().cracks(stage);
        if (breaks < BREAKS) return;
        cracksAway(who);
        breaks = -1;
        who.bed().check(who);
        if (!beds.bed.equals(who.bed().where())) {
            alreadyNotMy(who);
            return;
        }
        who.bed().pastTookOff(bedAngle(who));
        who.bed().take(who, Sleep.level(who), whereTo.head(), whereTo.look3());
        notLook(who);
        beds.bed = null;
        ended = true;
    }

    private boolean monsterPresent(BoryaEntity who) {
        boolean look = ErrandWorld.age(who) % 60 < 20;
        String monster = nearbyMonster(who, look);
        if (monster == null) return false;
        if (!cannotLieDown) {
            cannotLieDown = true;
            McFriend.LOGGER.info("Боря: у кровати {} — не могу лечь", monster);
            Remark.say2(who, Lines.FIGHT_NOT_LIE_DOWN, this);
        }
        if (!look) notLook(who);
        return true;
    }

    private boolean sayBedLine(BoryaEntity who) {
        long now = ErrandWorld.time(who);
        if (!Lines.know(beds.wish) || !who.said().may(beds.wish, now)) return false;
        Lines.Phrase phrase = Lines.aboutIt(beds.wish, who, who.met(), IdleWorld.random(who));
        if (phrase.empty()) return false;
        who.said().willSay(beds.wish, now);
        who.met().met(beds.wish);
        who.bubble().sayWithFaceSkin(phrase, this);
        return true;
    }

    private void sayGettingUp(BoryaEntity who) {
        beds.wish = Lines.GETTING_UP_BEHIND_BY_YOU;
        sayBedLine(who);
    }

    private void chase(BoryaEntity who) {
        if (!faceVillager(who)) {
            drives = -1;
            notLook(who);
            return;
        }
        if (drives == 0) {
            beds.wish = foreign ? Lines.VILLAGER_IN_FOREIGN : Lines.VILLAGER_IN_BED;
            if (!sayBedLine(who)) Sounds.voice(who, "ворчит");
        }
        if (++drives < CHASE) return;
        wakeVillager(who);
        drives = -1;
        notLook(who);
        McFriend.LOGGER.info("Боря: прогнал жителя из {} кровати {}", foreign ? "чужой" : "своей", PositionText.format(beds.bed));
    }

    static boolean wakeByCommand(BoryaEntity who) {
        if (!who.isSleeping() || !(who.tasks().current() instanceof Sleep)) return false;
        Sleep sleep = (Sleep)who.tasks().current();
        double strength = who.meters().value("энергия");
        who.wokeHim(ErrandWorld.time(who), strength >= SLEPT_WELL, strength < 3.0);
        Sleep.wake(who);
        sleep.gettingUp(who, "разбудил ты — колесом");
        return true;
    }

    void resetBadBeds(long dayTime) {
        long night = dayTime / 24000L;
        if (night == nightsBad) return;
        beds.bad.clear();
        nightsBad = night;
    }

    private boolean grumblingStands2(BoryaEntity who) {
        if (who.grumblingOnPrep() != null && who.bubble().whose() == who.grumbling()) {
            if (beds.grumblingStands == null) {
                beds.grumblingStands = who.grumblingOnPrep();
                if (this.go2(who)) {
                    who.stop();
                }
            }

            Gaze.eye3(who, who.grumblingOnPrep());
            return true;
        } else {
            if (beds.grumblingStands == null) {
                return false;
            }

            Gaze.release2(who, beds.grumblingStands);
            beds.grumblingStands = null;
            if (!this.go2(who) && !Sleep.nearby(who, beds.bed)) {
                if (!ErrandWorld.send(who, beds.bed)) {
                    this.notPassed(who, "договорил — а ноги не взяли цель");
                    return true;
                }

                this.trip = who.trip();
            }

            return false;
        }
    }

    abstract static class BedSearch<P> {
        abstract P closest(P center, int radius, boolean taken, java.util.function.Predicate<P> accepts);
        abstract boolean free(P pos);
        abstract boolean villager(P pos);
        abstract boolean reachable(P pos);
        abstract boolean yielded(P pos, long now);

        final P nearby(P center, int radius, boolean taken, Set<?> playerBeds, long now) {
            return closest(center, radius, taken, p -> free(p) && !playerBeds.contains(p)
                    && reachable(p) && !yielded(p, now));
        }

        final P villagerBed(P center, int radius, Set<?> playerBeds, long now) {
            return closest(center, radius, true, p -> villager(p) && !playerBeds.contains(p)
                    && reachable(p) && !yielded(p, now));
        }

        final P afterYield(P previous, long now, java.util.function.Predicate<P> failed) {
            return closest(previous, FAR, false, p -> !p.equals(previous) && free(p)
                    && reachable(p) && !yielded(p, now) && !failed.test(p));
        }

        final P anyFree(P center, Set<?> playerBeds, Set<?> failed) {
            return closest(center, FAR, false, p -> !playerBeds.contains(p) && !failed.contains(p) && free(p));
        }

        final P alternative(P own, P pair, java.util.function.LongSupplier clock) {
            if (pair != null && free(pair)) return pair;
            long now = clock.getAsLong();
            P vacant = closest(own, FAR, false, p -> !p.equals(own) && free(p)
                    && reachable(p) && !yielded(p, now));
            if (vacant != null) return vacant;
            if (pair != null && villager(pair)) return pair;
            return closest(own, FAR, true, p -> !p.equals(own) && villager(p)
                    && reachable(p) && !yielded(p, now));
        }
    }

    static <P> boolean chooseFallback(P own, java.util.function.Function<P, P> alternative,
            java.util.function.Predicate<P> failed, java.util.function.Consumer<P> setBed) {
        P next = own == null ? null : alternative.apply(own);
        if (next == null || failed.test(next)) return false;
        setBed.accept(next);
        return true;
    }

    static <E> boolean ownerLeft(Iterable<E> players, java.util.function.ToDoubleFunction<E> squaredDistance,
            java.util.function.Predicate<E> spectator, java.util.function.Predicate<E> sleeping) {
        E closest = null;
        double best = Double.MAX_VALUE;
        for (E player : players) {
            double distance = squaredDistance.applyAsDouble(player);
            if (!spectator.test(player) && distance < best) {
                best = distance;
                closest = player;
            }
        }
        return closest != null && !sleeping.test(closest) && best > 36;
    }

    static <E> E sleeper(Iterable<E> players, java.util.function.Predicate<E> sleeping,
            java.util.function.Predicate<E> matches) {
        for (E player : players) if (sleeping.test(player) && matches.test(player)) return player;
        return null;
    }

    static <E> E sleeperNearby(Iterable<E> players, java.util.function.Predicate<E> sleeping,
            java.util.function.ToDoubleFunction<E> distance) {
        return sleeper(players, sleeping, p -> distance.applyAsDouble(p) <= 16);
    }

    static boolean yieldBed(BoryaEntity who, Object bed, java.util.function.Supplier<Object> current,
            java.util.function.Consumer<Sleep> requester) {
        if (!who.isSleeping() || !bed.equals(current.get())) return false;
        Task task = who.tasks().current();
        if (!(task instanceof Sleep)) return false;
        Sleep sleep = (Sleep)task;
        if (!sleep.layDown) return false;
        sleep.yields = true;
        requester.accept(sleep);
        return true;
    }

    final <E> void watchOccupant(E occupant, boolean player, java.util.function.Supplier<String> name,
            Runnable lookAtEntity, Runnable lookAtBed, java.util.function.Consumer<String> complain) {
        if (occupant != null) lookAtEntity.run();
        else lookAtBed.run();
        if (grumbling == 0) complain.accept(occupant == null ? "кто-то" : player ? "ты" : name.get());
    }

    static boolean sleepTime(long time) {
        long local = time % 24000L;
        return local >= NIGHTS_WITH && local < NIGHTS_TO;
    }

    static boolean daylightStorm(boolean thundering, java.util.function.BooleanSupplier night) {
        return thundering && !night.getAsBoolean();
    }

    static <P> P usableBed(P bed, java.util.function.Predicate<P> failed) {
        return bed == null || failed.test(bed) ? null : bed;
    }

    static <P> boolean remoteHome(P bed, java.util.function.ToDoubleFunction<P> distanceSquared) {
        return bed != null && distanceSquared.applyAsDouble(bed) > HOME_VERY_FAR * HOME_VERY_FAR;
    }

    static <P> boolean waitingNearby(BoryaEntity who, P bed, java.util.function.ToIntFunction<P> x,
            java.util.function.ToIntFunction<P> z) {
        if (bed == null) return false;
        double dx = who.getX() - (x.applyAsInt(bed) + .5);
        double dz = who.getZ() - (z.applyAsInt(bed) + .5);
        return dx * dx + dz * dz <= WAIT_BY_BED * WAIT_BY_BED;
    }

    static <E> boolean playerResting(Iterable<E> players, java.util.function.Predicate<E> sleeping,
            java.util.function.ToDoubleFunction<E> squaredDistance) {
        return sleeper(players, sleeping, p -> squaredDistance.applyAsDouble(p) <= FAR * FAR) != null;
    }

    static <P,E> E bedOccupant(P bed, Iterable<? extends E> players, java.util.function.Predicate<E> sleeping,
            java.util.function.Function<E,P> position,
            java.util.function.Function<java.util.function.Predicate<E>,java.util.List<E>> nearby) {
        java.util.function.Predicate<E> here = e -> sleeping.test(e) && bed.equals(position.apply(e));
        for (E player : players) if (here.test(player)) return player;
        return nearby.apply(here).stream().findFirst().orElse(null);
    }

    static <M> M closestThreat(java.util.List<M> candidates, java.util.function.ToDoubleFunction<M> distance) {
        return candidates.stream().min(java.util.Comparator.comparingDouble(distance)).orElse(null);
    }

    static <M> String identifyThreat(M monster, boolean face, java.util.function.Consumer<M> watch,
            java.util.function.Function<M,String> name) {
        if (monster == null) return null;
        if (face) watch.accept(monster);
        return name.apply(monster);
    }

    static boolean wakeAndComplain(BoryaEntity who, Runnable complain) {
        if (!wakeByCommand(who)) return false;
        complain.run();
        return true;
    }

    abstract static class BedGeometry<P,D,V> {
        abstract D facing(P p);
        abstract boolean head(P p);
        abstract P offset(P p, D side);
        abstract D opposite(D d);
        abstract D side(D d, boolean clockwise);
        abstract V above(P p, double height);
        abstract V eyes(BoryaEntity who);
        abstract P obstruction(BoryaEntity who, V from, V to);
        abstract int x(P p);
        abstract int y(P p);
        abstract int z(P p);

        final P paired(P p) {
            D direction = facing(p);
            if (direction == null) return null;
            P first = offset(p, side(direction, true));
            if (direction.equals(facing(first)) && head(first)) return first;
            P second = offset(p, side(direction, false));
            return direction.equals(facing(second)) && head(second) ? second : null;
        }

        final boolean nearby(BoryaEntity who, P bed) {
            if (reachable(who, bed)) return true;
            D direction = facing(bed);
            return direction != null && reachable(who, offset(bed, opposite(direction)));
        }

        private boolean reachable(BoryaEntity who, P cell) {
            double dx = who.getX() - (x(cell) + .5);
            double dz = who.getZ() - (z(cell) + .5);
            if (dx * dx + dz * dz > LIE_DOWN * LIE_DOWN || Math.abs(who.getY() - y(cell)) > LIE_DOWN_ALONG_HEIGHT)
                return false;
            P hit = obstruction(who, eyes(who), above(cell, .3));
            if (hit == null || cell.equals(hit)) return true;
            D direction = facing(cell);
            return direction != null && offset(cell, head(cell) ? opposite(direction) : direction).equals(hit);
        }

        final boolean exposed(BoryaEntity who, P bed, V center, V eye) {
            D direction = facing(bed);
            P foot = direction == null ? bed : offset(bed, opposite(direction));
            return exposedHalf(who, bed, center, eye) || exposedHalf(who, foot, center, eye);
        }

        private boolean exposedHalf(BoryaEntity who, P half, V center, V eye) {
            V over = above(half, .85);
            return obstruction(who, over, center) == null || obstruction(who, over, eye) == null;
        }
    }
}
