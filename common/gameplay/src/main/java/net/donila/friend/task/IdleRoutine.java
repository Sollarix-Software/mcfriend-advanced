package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import net.donila.friend.perception.Ears;
import net.donila.friend.talk.Hears;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;
import net.donila.friend.talk.Lines;

/** Shared decisions for both free wandering and the at-home routine. */
abstract class IdleRoutine<Pos, Point, Key> implements Task {
    final IdleWorld.Focus focus = new IdleWorld.Focus();
    final boolean home2;
    Object masterN = this;
    static final double LEASH = 32.0;
    static final double WANDER_MIN = 4.0;
    static final double WANDER_MAX = 28.0;
    static final double FAR = 64.0;
    static final double SHORT_MAX = 10.0;
    static final int CHECK_EVERY = 20;
    static final int WATER_WAIT = 20;
    static final double ROOM = 24.0;
    static final double ROOM_UNDER_GROUND = 6.0;
    boolean youUnderGround;
    static final int WANDER_TRIES = 16;
    static final int WANDER_SPAN = 6;
    static final double NEAR = 2.5;
    static final int PAUSE_FIRST = 40;
    static final int PAUSE_MOST = 600;
    static final int WANDER_LIMIT = 900;
    static final int LOOK_LIMIT = 600;
    static final float INSPECT_CHANCE = 0.35F;
    static final int INSPECT_GAP = 600;
    static final int SEEN_FOR = 6000;
    static final int SIGHT_RADIUS = 12;
    static final int SIGHT_HEIGHT = 4;
    static final int SIGHT_TRIES = 4;
    static final double LOOK_REACH = 3.5;
    static final double THROUGH_GLASS = 6.0;
    static final int LOOK_MIN = 30;
    static final int LOOK_MAX = 50;
    static final int GLANCE_MIN = 40;
    static final int GLANCE_MAX = 60;
    static final int GLANCE_GAP = 400;
    static final float ALONG_EYE = 0.5F;
    static final double GLANCES = 10.0;
    static final int GAZE_OFF_FROM = 40;
    static final int GAZE_TO = 80;
    static final int LOOK_OFF_FROM = 30;
    static final int LOOK_TO = 60;
    static final double REBUILD = 2.5;
    static final int CHECK = 10;
    static final int ALONG_LOOK = 10;
    static final int WAIT_SIGHT = 100;
    static final double REQUEST_WORD = 24.0;
    static final int SKY_OFF_FROM = 1200;
    static final int SKY_TO = 6000;
    static final int ON_PREP_SKY_OFF_FROM = 60;
    static final int ON_PREP_SKY_TO = 100;
    static final int SKY_AGAIN = 100;
    static final double SKY_LOWER = 0.1;
    static final double TO_SKY = 100.0;
    static final int NEW_MOON = 4;
    static final float ALONG_RETURN = 15.0F;
    static final int TURNS_LONG = 40;
    static final int LOOKED_AROUND = 10;
    static final int STARED_OFF_FROM = 40;
    static final int STARED_TO = 60;
    static final int STARED_SAY = 120;
    static final int LOOK_AND_SAY = 20;
    static final int LED_AWAY_GAZE = 20;
    static final int LOOK_LONG = 200;
    static final int NOT_ANSWER = 400;
    static final int NOT_ANSWER_AT_ONCE_NOW = 40;
    static final int LOOK_INNER = 1;
    static final int LOOK_OUTER = 2;
    static final int LOOK_DOWN = 2;
    static final int LOOK_UP = 1;
    public static final long THOUGHT_SILENT = 3600L;
    static final double THOUGHT_YOU_NEAREST = 16.0;
    static final double THOUGHT_IN_FAR = 24.0;
    int thoughtNotEarly;
    Phase phase = Phase.REST;
    boolean wantedSay;
    boolean willSay;
    int sight2;
    int waitSight;
    boolean surprise;
    int gaze = 0;
    int piece3 = -1;
    int look;
    int toGaze;
    Point beastWas;
    int caughtUp2;
    Lines.Phrase line;
    int left;
    final Idle idle = new Idle(false);
    final Survey inspects = new Survey();
    final Watches track = new Watches();
    int trip = -1;
    Pos target;
    int walked;
    int fails;
    boolean company;
    int nextCheck;
    Sights.Thing sight;
    boolean ordered;
    int nextInspect;
    int nextGlance;
    int nextSky;
    Pos whereToGo;
    Phase whyGo;
    int turnsTick;
    int lookedAround;
    int noticedBehind = 60;
    int ledAway;
    int inAnswerTick;
    int notAnswerTo;
    int notLookedAroundTo;
    Point youLook;
    int youLookTick;
    int notThereToSameTo;
    static final double LISTEN = 12.0;
    static final int LOOKED_AROUND2 = 30;
    static final int NOT_LOOKED_AROUND = 160;
    static final int YOU_STARED = 40;
    static final int THERE_TO_SAME = 40;
    static final int NOT_THERE_TO_SAME = 400;
    static final double THAT_SAME = 1.5;
    static final int THERE_TO_SAME_EVERY = 5;
    static final double YOU_FAR = 24.0;
    static final double LANDMARK_OFF_FROM = 3.0;
    static final double LANDMARK_TO = 12.0;
    static final double TOWARD_LANDMARK = 0.4;
    static final int LOOK_OVER = 40;
    Sights.Notable towardLandmark;
    final Map<Object, Integer> seen = new HashMap<>();
    boolean waitNights;
    static final int ALONG_FAR_OFF_FROM = 3;
    static final int ALONG_FAR_TO = 4;
    static final int ALONG_FAR_UP = 3;
    static final double UNDER_RAIN_FAR = 4.0;
    static final int UNDER_RAIN_ATTEMPTS = 6;

    IdleRoutine(boolean home2) {
        this.home2 = home2;
    }

    enum Phase {
        REST("осматривается"),
        LOOK_GO("идёт осмотреть"),
        LOOK_AT("осматривает"),
        GLANCE("смотрит на игрока"),
        SKY("смотрит на солнце"),
        MOON("смотрит на луну"),
        THINK("думает вслух"),
        TURN("поворачивается"),
        EYE("смотрит в ответ"),
        WANDER("бродит"),
        PAUSE("передышка");

        final String label;

        Phase(String label) {
            this.label = label;
        }
    }

    enum Walk {
        GOING,
        ARRIVED,
        FAILED;
    }

    static final class Visit<P> {
        final Sights.Thing thing;
        final P spot;

        Visit(Sights.Thing thing, P spot) {
            this.thing = thing;
            this.spot = spot;
        }
    }

    abstract List<Sights.Thing> things(BoryaEntity who);
    abstract Point animalPosition();
    abstract double animalShift();
    abstract double rangeSquared(Sights.Thing thing, Point anchor);
    abstract double animalDistanceSquared(BoryaEntity who, Sights.Thing thing);
    abstract boolean fromHere(BoryaEntity who, Sights.Thing thing);
    abstract String keyPath(Key key);
    abstract Sights.Thing nearestRequested(BoryaEntity who, Key kind, double radius);
    abstract Point whereToLook(BoryaEntity who);
    abstract double gazeDistance(Point destination);
    abstract void shareGaze(BoryaEntity who, int ticks);
    abstract void faceDestination(BoryaEntity who, boolean ground);
    abstract float turnError(BoryaEntity who);
    abstract List<Sights.Notable> landmarks(BoryaEntity who);
    abstract double landmarkDistance(Sights.Notable mark, Point anchor);
    abstract double playerDistance(Sights.Notable mark);
    abstract Pos standNear(BoryaEntity who, Sights.Notable mark);
    abstract Point wanderCenter(BoryaEntity who, boolean bed);
    abstract Pos sample(BoryaEntity who, Point center, double min, double max, double radius);
    abstract boolean dry(BoryaEntity who, Pos pos);
    abstract Pos approach(BoryaEntity who, Sights.Thing thing, boolean moving);

    abstract Key order(BoryaEntity who);
    abstract Spots.Columns columns(BoryaEntity who);
    abstract void walkTo(BoryaEntity who, Pos spot);
    abstract boolean reached(BoryaEntity who, Pos spot);
    abstract double distance(BoryaEntity who, Pos pos);
    abstract boolean mayVisit(BoryaEntity who, Pos spot);
    abstract double distanceFromBed(BoryaEntity who, Pos spot);
    abstract String label(Pos pos);
    abstract void findBeast(BoryaEntity who);
    abstract boolean seesAnimal(BoryaEntity who);
    abstract void thoughtDirection(BoryaEntity who);
    abstract void skyDirection(BoryaEntity who, boolean moon);
    abstract void selectSky(Key what);
    abstract Key visibleSky(BoryaEntity who);
    final void findPlayer(BoryaEntity who) {
        focus.player = home2 ? null : who.nearbyOwner(FAR);
        if (focus.player != null && who.keepsDistance(ErrandWorld.id(focus.player))) focus.player = null;
    }
    abstract boolean seesPlayer(BoryaEntity who);

    void masterN(Object whose) {
        this.masterN = whose;
    }

    boolean listen2(BoryaEntity who) {
        return !this.home2 || !who.silentWithoutYouDat();
    }

    double room() {
        return this.youUnderGround ? 6.0 : 24.0;
    }

    @Override
    public String name() {
        return "nothing to do";
    }

    @Override
    public int rank() {
        return 0;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        this.notice(who);
        return this.company;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.trip = -1;
        this.target = null;
        this.sight = null;
        this.fails = 0;
        who.hurry(false);
        this.rest(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        this.waitNights = who.waitNightsBy() != null;
        this.notice(who);
        if (this.company) {
            Key ordered = order(who);
            if (ordered != null) {
                this.alongRequestWord(who, ordered);
            }

            boolean eyeMy = this.phase == Phase.REST && focus.lookOnPrep == null
                || this.phase == Phase.PAUSE
                || this.phase == Phase.GLANCE
                || this.phase == Phase.WANDER
                || this.phase == Phase.TURN
                || this.phase == Phase.LOOK_GO;
            this.track.tick(who, focus, eyeMy && this.phase != Phase.TURN && this.mayDistract(who), eyeMy);
            if (this.track.sits()) {
                if (this.walking(who)) {
                    who.stop();
                }

                this.idle.halt();
                this.rest(who);
            }

            Watched gaze = who.watched();
            boolean look3 = gaze.look3();
            if (gaze.began()) {
                this.noticedBehind = this.between(who, 40, 60);
            }

            if (this.phase != Phase.EYE
                && look3
                && focus.player != null
                && gaze.piggyBank() >= this.noticedBehind
                && ErrandWorld.age(who) >= this.notAnswerTo
                && this.mayDistract(who)) {
                this.inAnswer(who);
            }

            this.ears(who);
            this.thereToSame(who, look3);
            this.trifles2(who);
            switch (this.phase) {
                case REST:
                    if (!this.track.crouch()) {
                        this.idle.tick(who, true);
                    }

                    boolean gazeOccupied = who.aboutRain().holdGaze();
                    if (!gazeOccupied) {
                        this.glances(who);
                    }

                    if (focus.lookOnPrep == null && !gazeOccupied && !this.track.occupied()) {
                        this.inspects.tick(who);
                    }

                    boolean water = who.water().occupied(who);
                    Key sky = !this.idle.stepping() && !water && !who.enemy().alert() ? this.timeToOnPrepSky(who) : null;
                    if (!this.idle.stepping() && !water && !gazeOccupied && this.timeToThinks(who)) {
                        this.thinks2(who);
                    } else if (sky != null) {
                        this.onPrepSky(who, sky);
                    } else if (--this.left <= 0 && !this.idle.stepping()) {
                        if (water) {
                            this.left = 20;
                        } else {
                            this.afterRest(who);
                        }
                    }
                    break;
                case LOOK_GO:
                    if (this.becameThreat(who)) {
                        return;
                    }

                    if (this.caughtUp(who)) {
                        return;
                    }

                    Walk walk = this.walk(who, 600);
                    if (walk == Walk.ARRIVED) {
                        this.lookAt(who);
                    } else if (walk == Walk.FAILED) {
                        this.pause(who, "не подошёл к " + this.sight.what());
                        this.sight = null;
                        who.eyes().release2();
                    }
                    break;
                case LOOK_AT:
                    this.inspecting(who);
                    break;
                case GLANCE:
                    this.glancing(who);
                    break;
                case SKY:
                case MOON:
                    this.lookOnPrepSky(who);
                    break;
                case THINK:
                    this.thinks(who);
                    break;
                case TURN:
                    this.turns(who);
                    break;
                case EYE:
                    this.lookInReply(who);
                    break;
                case WANDER:
                    if (!who.water().occupied(who) && !who.aboutRain().holdGaze() && this.timeToThinks(who)) {
                        this.thinks2(who);
                    } else {
                        this.arrive(who, this.walk(who, 900));
                    }
                    break;
                case PAUSE:
                    this.idle.tick(who, false);
                    if (!who.aboutRain().holdGaze() && !this.track.occupied()) {
                        this.inspects.tick(who);
                    }

                    if (!who.water().occupied(who) && !who.aboutRain().holdGaze() && this.timeToThinks(who)) {
                        this.thinks2(who);
                    } else if (--this.left <= 0) {
                        this.roam(who);
                    }
            }

            if (this.phase != Phase.REST && this.phase != Phase.PAUSE) {
                this.idle.halt();
                this.inspects.reset(who);
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.diary().summary();
        if (this.walking(who)) {
            who.stop();
        }

        who.hurry(false);
        who.withoutShovel(false);
        if (!this.company) {
            McFriend.LOGGER.info("Боря: игрока нет ближе {} блоков — стою, жду", String.format("%.0f", 64.0));
        }

        this.idle.halt();
        this.inspects.reset(who);
        this.track.ended();
        who.eyes().release2();
        who.crouch(false);
        if (this.phase == Phase.LOOK_AT && this.surprise) {
            who.eyes().extinguish(this.gaze);
        }

        if (this.phase == Phase.SKY || this.phase == Phase.MOON || this.phase == Phase.EYE) {
            who.eyes().extinguish(this.gaze);
        }

        this.trip = -1;
        this.target = null;
        this.sight = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !this.company;
    }

    @Override
    public String doing() {
        String occupied = this.occupied();
        return this.waitNights ? "ждёт ночи у кровати · " + occupied : occupied;
    }

    String occupied() {
        if (this.track.occupied()) {
            return this.track.crouch() ? "смотрит, как ты строишь" : "следит за тобой";
        } else {
            String what = this.inspects.what();
            if (this.phase == Phase.REST && this.idle.stepping()) {
                return what.isEmpty() ? "переступает" : "переступает · " + what;
            } else {
                return (this.phase == Phase.REST || this.phase == Phase.PAUSE) && !what.isEmpty()
                    ? this.phase.label + " · " + what
                    : this.phase.label;
            }
        }
    }

    void rest(BoryaEntity who) {
        Settings settings = Settings.get();
        this.phase = Phase.REST;
        this.left = this.between(who, settings.idleStandMinTicks(), settings.idleStandMaxTicks());
        focus.lookOnPrep = null;
        this.look = 0;
        this.toGaze = this.between(who, 20, 40);
        this.idle.reset(who, this.columns(who));
    }

    void afterRest(BoryaEntity who) {
        this.notLook(who);
        Point anchor = this.anchor(who);
        Visit<Pos> beast = anchor == null ? null : this.beastNearby(who, anchor);
        if (beast != null) {
            this.nextInspect = ErrandWorld.age(who) + 600;
            this.inspect(who, beast);
        } else {
            if (anchor != null && IdleWorld.random(who).nextFloat() < 0.5F) {
                Visit<Pos> silent = this.beastAlongEye(who, anchor);
                if (silent != null) {
                    this.inspect(who, silent);
                    return;
                }
            }

            if (ErrandWorld.age(who) >= this.nextInspect && IdleWorld.random(who).nextFloat() < 0.35F) {
                this.nextInspect = ErrandWorld.age(who) + 600;
                Visit<Pos> visit = anchor == null ? null : this.visit(who, anchor);
                if (visit != null) {
                    this.inspect(who, visit);
                    return;
                }
            }

            this.afterLook(who);
        }
    }

    void inspecting(BoryaEntity who) {
        if (!this.becameThreat(who)) {
            if (this.sight == null || !this.sight.still(who, 24.0)) {
                this.sight = null;
                who.eyes().release2();
                who.crouch(false);
                this.afterLook(who);
            } else if (this.wantedSay && !this.willSay) {
                this.waitOutAndSay(who);
            } else if (who.bubble().say()) {
                this.faceSkinAlongPiece(who);
                this.listen(who);
            } else {
                if (--this.left <= 0) {
                    this.sight = null;
                    who.eyes().release2();
                    who.crouch(false);
                    this.afterLook(who);
                }
            }
        }
    }

    void throwName2(BoryaEntity who, String whySo) {
        if (this.walking(who)) {
            who.stop();
        }

        this.trip = -1;
        this.pause(who, whySo);
        this.sight = null;
        this.beastWas = null;
        who.eyes().release2();
    }

    void faceSkinAlongPiece(BoryaEntity who) {
        int now2 = who.bubble().whose() == this.masterN ? who.bubble().piece3() : -1;
        if (this.line != null && now2 >= 0 && now2 != this.piece3) {
            this.piece3 = now2;
            if (now2 < this.line.piece2().size() && this.line.piece2().get(now2).blink2()) {
                who.eyes().blinkNow();
            }

            int must = this.line.gazePiece(now2);
            if (must != this.gaze) {
                this.gaze = must;
                who.eyes().antic(must, this.line.runThrough(now2));
            }
        }
    }

    void afterLook(BoryaEntity who) {
        if (ErrandWorld.age(who) >= this.nextGlance && focus.player != null && this.seesPlayer(who)) {
            this.nextGlance = ErrandWorld.age(who) + 400;
            this.phase = Phase.GLANCE;
            this.left = this.between(who, 40, 60);
        } else {
            this.decide(who);
        }
    }

    void glancing(BoryaEntity who) {
        if (focus.player != null && IdleWorld.present(focus.player)) {
            if (--this.left <= 0) {
                this.decide(who);
            }
        } else {
            this.decide(who);
        }
    }

    boolean mayDistract(BoryaEntity who) {
        if (who.bubble().say()) {
            return false;
        }

        if (who.water().occupied(who)) {
            return false;
        }

        if (who.aboutRain().holdGaze()) {
            return false;
        }

        switch (this.phase) {
            case REST: return focus.lookOnPrep == null;
            case GLANCE: case WANDER: case PAUSE: return true;
            case TURN: return this.whyGo == Phase.WANDER;
            default: return false;
        }
    }

    void fromLeadEye(BoryaEntity who, int notAnswer) {
        who.eyes().release2();
        if (this.gaze != 0) {
            who.eyes().extinguish(this.gaze);
        }

        this.notAnswerTo = ErrandWorld.age(who) + notAnswer;
        this.rest(who);
    }

    void sayOnPrepGaze(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        if (Lines.know(Lines.STARED) && who.said().may(Lines.STARED, now2)) {
            Lines.Phrase phrase = Lines.aboutIt(Lines.STARED, who, who.met(), IdleWorld.random(who));
            if (!phrase.empty()) {
                this.line = phrase;
                this.gaze = phrase.gazeBegan();
                who.said().willSay(Lines.STARED, now2);
                who.met().met(Lines.STARED);
                who.eyes().antic(this.gaze, phrase.runThrough(0));
                who.bubble().sayStareQuestion(phrase, this.masterN);
                who.fish().willSay(who, phrase);
                who.diary().write(now2, "сказал игроку", "«" + phrase.text() + "»", "", 1, this.name(), "игрок смотрел на меня долго не отрываясь");
                this.beganPhrase(who, phrase);
                this.piece3 = 0;
                McFriend.LOGGER.info("Боря: на меня уставились — «{}»", phrase.text());
            }
        }
    }

    void beganPhrase(BoryaEntity who, Lines.Phrase phrase) {
        if (phrase.notBlink()) {
            who.eyes().notBlink(Math.round(phrase.lasts() * 20.0F) + 10);
        }

        if (!phrase.piece2().isEmpty() && phrase.piece2().get(0).blink2()) {
            who.eyes().blinkNow();
        }
    }

    boolean timeToThinks(BoryaEntity who) {
        return focus.player != null
                && !focus.player.isSpectator()
                && Lines.know(Lines.THOUGHT)
                && !who.isSleeping()
                && !who.angry()
                && !who.enemy().alert()
                && !who.bubble().say()
            ? ErrandWorld.age(who) >= this.thoughtNotEarly && who.bubble().silent() >= 3600L && who.distanceTo(focus.player) <= 16.0 && Sights.sawYouDat(who, focus.player)
            : false;
    }

    void thinks(BoryaEntity who) {
        if (!who.bubble().my(this.masterN) || --this.left <= 0) {
            who.eyes().release2();
            this.afterLook(who);
        }
    }

    void decide(BoryaEntity who) {
        if (IdleWorld.random(who).nextDouble() < Settings.get().idleStandAgainChance()) {
            this.rest(who);
        } else {
            this.roam(who);
        }
    }

    void roam(BoryaEntity who) {
        Point anchor = this.anchor(who);
        if (anchor != null && !this.track.occupied()) {
            this.towardLandmark = null;
            if (!(IdleWorld.random(who).nextDouble() < landmarkChance(who)) || !this.towardLandmark2(who)) {
                boolean small = IdleWorld.firstBottom(who)
                    || who.mine().self().trainingNights(who)
                    || IdleWorld.random(who).nextDouble() < Settings.get().idleShortWalkChance();
                Pos spot = this.wanderSpot(who, anchor, small ? 4.0 : 10.0, small ? 10.0 : 28.0);
                if (spot == null) {
                    spot = this.wanderSpot(who, anchor, 4.0, 28.0);
                }

                if (spot != null && !mayVisit(who, spot)) {
                    spot = null;
                }

                if (spot == null) {
                    this.pause(who, "некуда пойти");
                } else {
                    McFriend.LOGGER
                        .info("Боря: брожу — к {} ({} бл)", label(spot), String.format("%.0f", distance(who, spot)));
                    this.go(who, spot, Phase.WANDER);
                }
            }
        } else {
            this.rest(who);
        }
    }

    static double landmarkChance(BoryaEntity who) {
        return SeasonalWork.season(who, "SPRING") || SeasonalWork.season(who, "SUMMER") ? 0.65 : 0.4;
    }

    static boolean landmarkAllowed(BoryaEntity who, Sights.Landmark landmark) {
        return landmark == Sights.Landmark.FLOWER || landmark == Sights.Landmark.LIGHT_N || landmark == Sights.Landmark.ORE
            || landmark == Sights.Landmark.WATER && SeasonalWork.season(who, "SUMMER");
    }

    void arrive(BoryaEntity who, Walk walk) {
        switch (walk) {
            case GOING:
            default:
                break;
            case ARRIVED:
                this.fails = 0;
                if (this.towardLandmark != null) {
                    who.eyes().lookedAround2(ErrandWorld.center(this.towardLandmark.where()), 40);
                    this.towardLandmark = null;
                }

                this.rest(who);
                break;
            case FAILED:
                this.pause(who, "не дошёл до " + label(this.target));
        }
    }

    static int pauseTicks(int failures) {
        return Math.min(PAUSE_MOST, PAUSE_FIRST << Math.min(failures - 1, 10));
    }

    void pause(BoryaEntity who, String why) {
        this.fails++;
        this.phase = Phase.PAUSE;
        this.left = pauseTicks(this.fails);
        this.idle.reset(who, this.columns(who));
        McFriend.LOGGER.info("Боря: {} — передышка {} с", why, this.left / 20);
    }

    void go(BoryaEntity who, Pos spot, Phase then) {
        if (who.waitNightsBy() != null && distanceFromBed(who, spot) > 256.0) {
            this.pause(who, "жду ночи — от кровати дальше 16 блоков не иду");
        } else if ((then == Phase.WANDER || then == Phase.LOOK_GO) && !this.walking(who)) {
            this.alongReturn(who, spot, then);
        } else {
            this.iWillGo(who, spot, then);
        }
    }

    boolean goTowardBeast() {
        return this.whyGo == Phase.LOOK_GO && this.sight != null && this.sight.animal() != null;
    }

    void iWillGo(BoryaEntity who, Pos spot, Phase then) {
        this.phase = then;
        this.target = spot;
        this.walked = 0;
        who.hurry(false);
        who.withoutShovel(then == Phase.LOOK_GO);
        this.walkTo(who, spot);
        this.trip = who.trip();
    }

    boolean walking(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    Walk walk(BoryaEntity who, int limit) {
        if (this.walking(who)) {
            if (!who.hurrying() && who.isSprinting()) {
                McFriend.LOGGER.info("Боря: шагом до {} не дойти, а бегом незачем — бросаю", label(this.target));
                return this.quit(who);
            }

            if (++this.walked <= limit) {
                return Walk.GOING;
            }

            McFriend.LOGGER.info("Боря: шёл {} с и не дошёл до {} — бросаю", limit / 20, label(this.target));
            return this.quit(who);
        } else {
            this.trip = -1;
            who.hurry(false);
            return this.reached(who, this.target) ? Walk.ARRIVED : Walk.FAILED;
        }
    }

    Walk quit(BoryaEntity who) {
        who.stop();
        who.hurry(false);
        this.trip = -1;
        return Walk.FAILED;
    }

    void notice(BoryaEntity who) {
        if (ErrandWorld.age(who) >= this.nextCheck) {
            this.nextCheck = ErrandWorld.age(who) + 20;
            this.findPlayer(who);
            this.company = this.home2 || focus.player != null && !who.mine().cannotBehindByYou();
            if (!this.home2 && who.byHome()) {
                this.company = false;
            }

            this.youUnderGround = focus.player != null && IdleWorld.underground(who, focus.player);
        }
    }

    int between(BoryaEntity who, int least, int most) {
        return least + IdleWorld.random(who).nextInt(most - least + 1);
    }

    void lookAt(BoryaEntity who) {
        if (this.sight != null && this.sight.animal() != null && !seesAnimal(who)) {
            this.throwName2(who, this.sight.what() + " — отсюда не видно");
        } else {
            this.phase = Phase.LOOK_AT;
            this.left = this.between(who, 30, 50);
            this.sight2 = 0;
            this.waitSight = 0;
            this.willSay = false;
            this.surprise = false;
            this.piece3 = -1;
            this.wantedSay = this.sayMay(who);
            if (this.sight.animal() != null) {
                who.eyes().look2(this.sight.animal());
                who.crouch(true);
            }
        }
    }

    boolean becameThreat(BoryaEntity who) {
        if (this.sight != null && this.sight.animal() != null && Threat.threat(this.sight.animal())) {
            who.bubble().breakOff(this.masterN);
            if (this.phase == Phase.LOOK_AT && this.surprise) {
                who.eyes().extinguish(this.gaze);
            }

            who.crouch(false);
            String who2 = NothingToDo.called(this.sight.animal());
            who.diary().write(ErrandWorld.time(who), "бросил разговор", "", "", 1, this.name(), who2 + " злится на нас", who2);
            this.throwName2(who, this.sight.what() + " злится на нас — разговор кончен");
            return true;
        } else {
            return false;
        }
    }

    void waitOutAndSay(BoryaEntity who) {
        if (who.eyes().onPrepGoals()) {
            if (!this.surprise) {
                this.line = Lines.aboutIt(this.sight.animal(), who.met(), IdleWorld.random(who));
                this.gaze = this.line.gazeBegan();
                float hold = 0.5F + this.line.runThrough(0);
                who.eyes().antic(this.gaze, hold);
                this.surprise = true;
            }

            if (++this.sight2 >= 10) {
                this.sayAboutIt(who, this.line);
                this.willSay = true;
            }
        } else {
            this.sight2 = 0;
            if (++this.waitSight > 100) {
                this.wantedSay = false;
            }
        }
    }

    private boolean sayMay(BoryaEntity who) {
        return this.sight.animal() != null && this.listen2(who) && Lines.know(this.sight.animal()) && who.said().may(Lines.name(this.sight.animal()), ErrandWorld.time(who));
    }

    private void sayAboutIt(BoryaEntity who, Lines.Phrase line) {
        if (line != null && !line.empty()) {
            boolean firstTime = who.met().met2(Lines.name(this.sight.animal())) == 0;
            who.said().willSay(Lines.name(this.sight.animal()), ErrandWorld.time(who));
            who.met().met(Lines.name(this.sight.animal()));
            who.bubble().say2(line, this.masterN);
            this.beganPhrase(who, line);
            this.inJournal(who, line, firstTime);
            this.piece3 = 0;
            this.listen(who);
            McFriend.LOGGER.info("Боря: заметил {} — «{}»", Lines.name(this.sight.animal()), line.text());
        }
    }

    void trifles2(BoryaEntity who) {
        if (!who.bubble().say()) {
            String aboutIt = "";
            String what;
            switch (this.phase) {
                case REST:
                case PAUSE:
                    if (focus.lookOnPrep != null) {
                        what = "поглядывал на зверей";
                        aboutIt = NothingToDo.called(focus.lookOnPrep);
                    } else {
                        what = "осматривался";
                        String whereTo = this.inspects.what();
                        if (whereTo.startsWith("через плечо ")) {
                            whereTo = whereTo.substring("через плечо ".length());
                        }

                        aboutIt = whereTo.startsWith("на ") ? whereTo : "";
                    }
                    break;
                case LOOK_GO:
                    what = this.sight != null && this.sight.animal() != null ? "подошёл к зверю" : "подошёл к вещи";
                    aboutIt = this.whatThis();
                    break;
                case LOOK_AT:
                    what = this.sight != null && this.sight.animal() != null ? "разглядывал зверя" : "разглядывал вещь";
                    aboutIt = this.whatThis();
                    break;
                case GLANCE:
                    what = "поглядывал на тебя";
                    break;
                case SKY:
                    what = "смотрел на солнце";
                    break;
                case MOON:
                    what = "смотрел на луну";
                    break;
                case THINK:
                default:
                    what = null;
                    break;
                case TURN:
                    if (this.whyGo == Phase.LOOK_GO && this.sight != null) {
                        what = this.sight.animal() != null ? "подошёл к зверю" : "подошёл к вещи";
                        aboutIt = this.whatThis();
                    } else {
                        what = "гулял";
                    }
                    break;
                case EYE:
                    what = "смотрел на тебя";
                    break;
                case WANDER:
                    what = "гулял";
            }

            if (what != null) {
                who.diary().trifles2(ErrandWorld.time(who), what, aboutIt, this.name());
            }
        }
    }

    private String whatThis() {
        if (this.sight == null) {
            return "";
        } else {
            return this.sight.animal() != null ? NothingToDo.called(this.sight.animal()) : this.sight.what().toLowerCase(Locale.ROOT);
        }
    }

    private void inJournal(BoryaEntity who, Lines.Phrase line, boolean firstTime) {
        boolean manual = Lines.manual(this.sight.animal());
        String who2 = NothingToDo.called(this.sight.animal()) + (manual ? " игрока" : "");
        String whySo = this.ordered ? "велели посмотреть из окна" : (firstTime ? "первая встреча: " : "рядом ") + who2;
        String what = line.youDat() ? "сказал игроку" : (manual ? "сказал зверю игрока" : "сказал зверю");
        who.diary().write(ErrandWorld.time(who), what, "«" + line.text() + "»", "", 1, this.name(), whySo, line.youDat() ? "" : who2);
    }

    void glances(BoryaEntity who) {
        if (focus.lookOnPrep == null) {
            if (--this.toGaze <= 0) {
                this.toGaze = this.between(who, 40, 80);
                findBeast(who);
                if (focus.lookOnPrep != null) {
                    this.look = this.between(who, 30, 60);
                    who.eyes().look2(focus.lookOnPrep);
                }
            }
        } else {
            boolean lost = !focus.lookOnPrep.isAlive() || focus.lookOnPrep.distanceTo(who) > 15.0 || Threat.threat(focus.lookOnPrep);
            if (--this.look <= 0 || lost) {
                this.notLook(who);
            }
        }
    }

    void notLook(BoryaEntity who) {
        if (focus.lookOnPrep != null) {
            who.eyes().release2();
        }

        focus.lookOnPrep = null;
        this.look = 0;
    }

    void listen(BoryaEntity who) {
        if (this.sight != null && this.sight.animal() instanceof Hears) {
            ((Hears)this.sight.animal()).mcfriend$listen(who, ErrandWorld.time(who) + 2L);
        }
    }

    void ears(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        Ears.Sound sound = who.ears().take2(now2, z2 -> NothingToDo.wasHeard(who, z2));
        if (sound != null && ErrandWorld.age(who) >= this.notLookedAroundTo && !who.eyes().lookedAround() && this.phase != Phase.EYE && this.mayDistract(who)) {
            who.eyes().lookedAround2(sound.where(), 30);
            this.notLookedAroundTo = ErrandWorld.age(who) + 160;
            McFriend.LOGGER.info("Боря: послышалось — {}, оглянулся", Ears.word(sound.what()));
        }
    }

    void inAnswer(BoryaEntity who) {
        this.notLook(who);
        if (this.walking(who)) {
            who.stop();
        }

        this.trip = -1;
        who.hurry(false);
        who.crouch(false);
        this.phase = Phase.EYE;
        this.ledAway = 0;
        this.inAnswerTick = 0;
        this.willSay = false;
        this.piece3 = -1;
        this.line = null;
        this.gaze = 0;
        who.eyes().look2(focus.player);
        McFriend.LOGGER.info("Боря: на меня смотрят — смотрю в ответ");
    }

    void lookInReply(BoryaEntity who) {
        this.inAnswerTick++;
        if (who.bubble().say()) {
            this.faceSkinAlongPiece(who);
        } else if (who.watched().look3()) {
            this.ledAway = 0;
            if (this.inAnswerTick >= 200) {
                this.fromLeadEye(who, 400);
            } else {
                if (!this.willSay && who.watched().piggyBank() >= 120 && this.inAnswerTick >= 20) {
                    this.willSay = true;
                    this.sayOnPrepGaze(who);
                }
            }
        } else {
            if (++this.ledAway >= 20) {
                this.fromLeadEye(who, 40);
            }
        }
    }

    void thinks2(BoryaEntity who) {
        this.thoughtNotEarly = ErrandWorld.age(who) + 3600;
        Lines.Phrase phrase = Lines.aboutIt(Lines.THOUGHT, who, who.met(), IdleWorld.random(who));
        if (phrase != null && !phrase.empty()) {
            this.notLook(who);
            if (this.walking(who)) {
                who.stop();
            }

            who.crouch(false);
            this.phase = Phase.THINK;
            this.sight = null;
            thoughtDirection(who);
            who.bubble().sayWithFaceSkin(phrase, this.masterN, Lines.THOUGHT.getPath());
            this.beganPhrase(who, phrase);
            who.said().willSay(Lines.THOUGHT, ErrandWorld.time(who));
            who.met().met(Lines.THOUGHT);
            this.left = Math.round(phrase.lasts() * 20.0F) + 60;
            McFriend.LOGGER.info("Боря: мысль вслух — «{}»", phrase.text());
        }
    }

    Key timeToOnPrepSky(BoryaEntity who) {
        if (this.nextSky == 0) {
            this.nextSky = ErrandWorld.age(who) + this.between(who, 1200, 6000);
        }

        if (ErrandWorld.age(who) < this.nextSky) {
            return null;
        }

        Key what = visibleSky(who);
        if (what == null) {
            this.nextSky = ErrandWorld.age(who) + 100;
        }

        return what;
    }

    void onPrepSky(BoryaEntity who, Key what) {
        this.notLook(who);
        if (this.walking(who)) {
            who.stop();
        }

        who.crouch(false);
        boolean MOON = Lines.MOON.equals(what);
        this.phase = MOON ? Phase.MOON : Phase.SKY;
        selectSky(what);
        this.sight = null;
        this.left = this.between(who, 60, 100);
        this.nextSky = ErrandWorld.age(who) + this.between(who, 1200, 6000);
        this.sight2 = 0;
        this.willSay = false;
        this.piece3 = -1;
        long now2 = ErrandWorld.time(who);
        this.line = this.listen2(who) && Lines.know(focus.sky) && who.said().may(focus.sky, now2) ? Lines.aboutIt(focus.sky, who, who.met(), IdleWorld.random(who)) : null;
        this.wantedSay = this.line != null && !this.line.empty();
        skyDirection(who, MOON);
        float hold = this.left / 20.0F;
        if (this.wantedSay) {
            hold = Math.max(hold, 0.5F + this.line.lasts());
        }

        this.gaze = Lines.gaze(focus.sky);
        if (this.wantedSay) {
            who.eyes().antic(this.gaze, hold);
        } else {
            who.eyes().past(this.gaze, hold);
        }

        McFriend.LOGGER.info("Боря: смотрит на {}{}", MOON ? "луну" : "солнце", this.wantedSay ? " и скажет" : "");
    }

    void lookOnPrepSky(BoryaEntity who) {
        this.left--;
        if (this.wantedSay && !this.willSay) {
            if (++this.sight2 >= 10 && who.eyes().guards() == null && !who.eyes().lookedAround()) {
                this.sayAboutItSky(who);
            } else if (this.sight2 >= 10 && this.left <= 0) {
                this.wantedSay = false;
            }
        } else if (who.bubble().say()) {
            this.faceSkinAlongPiece(who);
        } else {
            if (this.left <= 0) {
                who.eyes().release2();
                who.eyes().extinguish(this.gaze);
                this.afterLook(who);
            }
        }
    }

    private void sayAboutItSky(BoryaEntity who) {
        who.said().willSay(focus.sky, ErrandWorld.time(who));
        who.met().met(focus.sky);
        who.bubble().say2(this.line, this.masterN);
        this.beganPhrase(who, this.line);
        who.diary()
            .write(
                ErrandWorld.time(who),
                "сказал про небо",
                "«" + this.line.text() + "»",
                "",
                1,
                this.name(),
                Lines.MOON.equals(focus.sky) ? "посмотрел на луну" : "посмотрел на солнце"
            );
        this.willSay = true;
        this.piece3 = 0;
        McFriend.LOGGER.info("Боря: про {} — «{}»", focus.sky.getPath(), this.line.text());
    }

    void inspect(BoryaEntity who, Visit<Pos> visit) {
        this.notLook(who);
        this.sight = visit.thing;
        this.ordered = false;
        this.seen.put(this.sight.key(), ErrandWorld.age(who) + 6000);
        if (visit.spot == null) {
            this.lookAt(who);
        } else {
            McFriend.LOGGER.info("Боря: пойду посмотрю — {} в {}", this.sight.what(), PositionText.format(this.sight.where()));
            if (this.sight.animal() != null) {
                who.eyes().look2(this.sight.animal());
                this.beastWas = animalPosition();
                this.caughtUp2 = 0;
            }

            this.go(who, visit.spot, Phase.LOOK_GO);
        }
    }

    boolean caughtUp(BoryaEntity who) {
        if (this.sight != null && this.sight.animal() != null && this.beastWas != null) {
            if (++this.caughtUp2 % 10 != 0) {
                return false;
            } else {
                if (this.caughtUp2 > 600) {
                    this.throwName2(who, "догонял " + this.sight.what() + " и не догнал");
                    return true;
                } else if (this.fromHere(who, this.sight)) {
                    who.stop();
                    this.trip = -1;
                    this.lookAt(who);
                    return true;
                } else if (animalShift() <= 2.5) {
                    return false;
                } else {
                    Pos where = approach(who, sight, true);
                    if (where == null) {
                        this.throwName2(who, this.sight.what() + " ушла туда, где не встать рядом");
                        return true;
                    } else {
                        McFriend.LOGGER.info("Боря: {} ушла — перестраиваю дорогу к {}", this.sight.what(), label(where));
                        this.beastWas = animalPosition();
                        int howMany = this.caughtUp2;
                        this.go(who, where, Phase.LOOK_GO);
                        this.caughtUp2 = howMany;
                        return true;
                    }
                }
            }
        } else {
            return false;
        }
    }

    Visit<Pos> beastAlongEye(BoryaEntity who, Point anchor) {
        this.seen.values().removeIf(until -> until <= ErrandWorld.age(who));
        List<Sights.Thing> beast = new ArrayList<>();

        for (Sights.Thing thing2 : this.things(who)) {
            if (thing2.animal() != null
                && !this.seen.containsKey(thing2.key())
                && !Underground.firstLeftBehind(who, thing2.animal())
                && rangeSquared(thing2, anchor) <= this.room() * this.room()) {
                beast.add(thing2);
            }
        }

        while (!beast.isEmpty()) {
            Sights.Thing thing2 = beast.remove(IdleWorld.random(who).nextInt(beast.size()));
            if (this.fromHere(who, thing2)) {
                return new Visit<>(thing2, null);
            }

            Pos where = approach(who, thing2, false);
            if (where != null) {
                return new Visit<>(thing2, where);
            }
        }

        return null;
    }

    Visit<Pos> beastNearby(BoryaEntity who, Point anchor) {
        long now2 = ErrandWorld.time(who);
        Sights.Thing best2 = null;
        int importance = Integer.MIN_VALUE;
        double nearest = Double.MAX_VALUE;

        for (Sights.Thing thing2 : this.things(who)) {
            if (thing2.animal() != null
                && Lines.know(thing2.animal())
                && !Underground.firstLeftBehind(who, thing2.animal())
                && who.said().may(Lines.name(thing2.animal()), now2)
                && !(rangeSquared(thing2, anchor) > this.room() * this.room())) {
                int HIS = Lines.priority(thing2.animal());
                double far = animalDistanceSquared(who, thing2);
                if (HIS > importance || HIS == importance && far < nearest) {
                    best2 = thing2;
                    importance = HIS;
                    nearest = far;
                }
            }
        }

        if (best2 == null) {
            return null;
        }

        if (this.fromHere(who, best2)) {
            return new Visit<>(best2, null);
        }

        Pos where = approach(who, best2, false);
        return where == null ? null : new Visit<>(best2, where);
    }

    Visit<Pos> visit(BoryaEntity who, Point anchor) {
        this.seen.values().removeIf(until -> until <= ErrandWorld.age(who));
        List<Sights.Thing> found = this.things(who);
        found.removeIf(
            thingx -> this.seen.containsKey(thingx.key())
                || rangeSquared(thingx, anchor) > this.room() * this.room()
                || Underground.firstLeftBehind(who, thingx.animal())
        );

        for (int tries = 0; tries < 4 && !found.isEmpty(); tries++) {
            Sights.Thing thing = found.remove(IdleWorld.random(who).nextInt(found.size()));
            if (this.fromHere(who, thing)) {
                return new Visit<>(thing, null);
            }

            Pos spot = approach(who, thing, false);
            if (spot != null) {
                return new Visit<>(thing, spot);
            }
        }

        return null;
    }

    void alongRequestWord(BoryaEntity who, Key kind) {
        if (who.water().occupied(who)) {
            McFriend.LOGGER.info("Боря: просили посмотреть на {}, а он занят водой", keyPath(kind));
        } else if (!Lines.SUN.equals(kind) && !Lines.MOON.equals(kind)) {
            Sights.Thing thing2 = nearestRequested(who, kind, REQUEST_WORD);
            if (thing2 == null) {
                McFriend.LOGGER.info("Боря: просили посмотреть на «{}», а рядом таких нет", kind);
                return;
            }
            boolean visible = fromHere(who, thing2);
            Pos where = visible ? null : approach(who, thing2, false);
            if (!visible && where == null) {
                McFriend.LOGGER.info("Боря: к «{}» не подойти — встать негде", kind);
                return;
            }
            inspect(who, new Visit<>(thing2, where));
            ordered = true;
        } else {
            boolean saw22 = Lines.MOON.equals(kind) ? NothingToDo.moonSaw(who) : NothingToDo.sunSaw(who);
            if (who.bubble().say()) {
                McFriend.LOGGER.info("Боря: просили посмотреть на {}, а он договаривает", keyPath(kind));
            } else if (saw22) {
                this.onPrepSky(who, kind);
            } else {
                McFriend.LOGGER.info("Боря: просили посмотреть на {}, а не видно", keyPath(kind));
            }
        }
    }

    void thereToSame(BoryaEntity who, boolean onPrepMe) {
        if (ErrandWorld.age(who) % THERE_TO_SAME_EVERY == 0) {
            Point whereTo = !onPrepMe && focus.player != null ? this.whereToLook(who) : null;
            if (whereTo == null) {
                this.youLook = null;
                this.youLookTick = 0;
            } else if (this.youLook != null && !(gazeDistance(whereTo) > 1.5)) {
                this.youLookTick += THERE_TO_SAME_EVERY;
                if (this.youLookTick >= YOU_STARED
                    && ErrandWorld.age(who) >= this.notThereToSameTo
                    && !who.eyes().lookedAround()
                    && this.phase != Phase.EYE
                    && this.mayDistract(who)) {
                    shareGaze(who, THERE_TO_SAME);
                    this.notThereToSameTo = ErrandWorld.age(who) + NOT_THERE_TO_SAME;
                    this.youLookTick = 0;
                    McFriend.LOGGER.info("Боря: ты куда-то смотришь — глянул туда же");
                }
            } else {
                this.youLook = whereTo;
                this.youLookTick = 0;
            }
        }
    }

    boolean towardLandmark2(BoryaEntity who) {
        List<Sights.Notable> nearby = new ArrayList<>();
        Point byHome = this.home2 ? this.anchor(who) : null;

        for (Sights.Notable p : landmarks(who)) {
            if (landmarkAllowed(who, p.kind())
                && who.mine().mayThereTo(who, p.where())
                && (byHome == null || !(landmarkDistance(p, byHome) > this.room() * this.room()))
                && (!this.youUnderGround || focus.player == null || !(playerDistance(p) > ROOM_UNDER_GROUND * ROOM_UNDER_GROUND))) {
                double far = Math.hypot(p.where().getX() + 0.5 - who.getX(), p.where().getZ() + 0.5 - who.getZ());
                Integer to = this.seen.get(p.where());
                if (far >= LANDMARK_OFF_FROM && far <= LANDMARK_TO && (to == null || ErrandWorld.age(who) >= to) && Sights.sawCell(who, p.where())) {
                    nearby.add(p);
                }
            }
        }

        while (!nearby.isEmpty()) {
            Sights.Notable p = nearby.remove(IdleWorld.random(who).nextInt(nearby.size()));
            Sights.Landmark preferred = SeasonalWork.season(who, "SPRING") ? Sights.Landmark.FLOWER
                : SeasonalWork.season(who, "SUMMER") ? Sights.Landmark.WATER : null;
            if (preferred != null && p.kind() != preferred) {
                for (int i = 0; i < nearby.size(); i++) {
                    if (nearby.get(i).kind() == preferred) {
                        p = nearby.set(i, p);
                        break;
                    }
                }
            }
            Pos gettingUp = standNear(who, p);
            if (gettingUp != null) {
                this.towardLandmark = p;
                this.seen.put(p.where(), ErrandWorld.age(who) + SEEN_FOR);
                McFriend.LOGGER.info("Боря: брожу — к приметному, {} у {}", p.kind().word, PositionText.format(p.where()));
                this.go(who, gettingUp, Phase.WANDER);
                return true;
            }
        }

        return false;
    }

    void alongReturn(BoryaEntity who, Pos spot, Phase then) {
        this.phase = Phase.TURN;
        this.whereToGo = spot;
        this.whyGo = then;
        this.turnsTick = 0;
        this.lookedAround = -1;
        if (!this.goTowardBeast()) {
            faceDestination(who, false);
        }
    }

    static boolean readyToWalk(float angle, int ticks) {
        return Math.abs(angle) <= ALONG_RETURN || ticks >= TURNS_LONG;
    }

    private void turns(BoryaEntity who) {
        if (goTowardBeast() && becameThreat(who)) return;
        turnsTick++;
        if (lookedAround < 0) {
            if (readyToWalk(turnError(who), turnsTick)) {
                lookedAround = LOOKED_AROUND;
                if (!goTowardBeast()) faceDestination(who, true);
            }
        } else if (--lookedAround <= 0) {
            if (!goTowardBeast()) who.eyes().release2();
            iWillGo(who, whereToGo, whyGo);
        }
    }

    private Pos wanderSpot(BoryaEntity who, Point anchor, double least, double most) {
        boolean bed = who.waitNightsBy() != null;
        boolean shelter = who.weather().inSheltered();
        boolean requireDry = shelter || who.weather().inDryByRain();
        boolean server = ErrandWorld.server(who);
        if (bed) {
            anchor = wanderCenter(who, true);
            return sampleArea(who, anchor, 1.0, Math.min(most, Sleep.WAIT_BY_BED), Sleep.WAIT_BY_BED, requireDry && server);
        }
        if (shelter) {
            if (!server) return null;
            anchor = wanderCenter(who, false);
            return sampleArea(who, anchor, 1.0, UNDER_RAIN_FAR, UNDER_RAIN_FAR, true);
        }
        if (!requireDry || !server) return sample(who, anchor, least, most, room());
        return sampleArea(who, anchor, least, most, room(), true);
    }

    private Pos sampleArea(BoryaEntity who, Point center, double min, double max, double radius, boolean requireDry) {
        for (int attempt = 0; attempt < UNDER_RAIN_ATTEMPTS; attempt++) {
            Pos spot = sample(who, center, min, max, radius);
            if (spot != null && (!requireDry || dry(who, spot))) return spot;
        }
        return null;
    }

    static <E> E visibleAnimal(Iterable<E> nearby, java.util.function.Predicate<E> visible,
            java.util.function.IntUnaryOperator random) {
        List<E> seen = new ArrayList<>();
        for (E entity : nearby) if (visible.test(entity)) seen.add(entity);
        return seen.isEmpty() ? null : seen.get(random.applyAsInt(seen.size()));
    }

    static <E> boolean inView(double distance, E beast, java.util.function.Predicate<E> visible,
            java.util.function.Predicate<E> throughGlass) {
        if (distance <= LOOK_REACH) return beast == null || visible.test(beast);
        return beast != null && distance <= THROUGH_GLASS && throughGlass.test(beast);
    }

    interface Viewpoint<P> {
        P find(int min, int max, int up, int down, java.util.function.Predicate<P> accepts);
    }

    static <P> P viewpoint(boolean animal, java.util.function.Predicate<P> visible,
            java.util.function.Predicate<P> dry, Viewpoint<P> search) {
        java.util.function.Predicate<P> accepts = p -> dry.test(p) && (!animal || visible.test(p));
        P close = search.find(1, 2, 2, 1, accepts);
        return close == null && animal ? search.find(3, 4, 2, 3, accepts) : close;
    }

    static <D,P> P closestSide(Iterable<D> sides, java.util.function.Function<D,P> ground,
            java.util.function.ToDoubleFunction<P> distance) {
        P best = null;
        double nearest = Double.MAX_VALUE;
        for (D side : sides) {
            P cell = ground.apply(side);
            if (cell == null) continue;
            double far = distance.applyAsDouble(cell);
            if (far < nearest) {
                nearest = far;
                best = cell;
            }
        }
        return best;
    }

    static boolean reachedSpot(BoryaEntity who, int x, int y, int z) {
        double dx = who.getX() - (x + .5);
        double dz = who.getZ() - (z + .5);
        return dx * dx + dz * dz <= NEAR * NEAR && Math.abs(who.getY() - y) <= 2;
    }

    static boolean heard(boolean self, double distance, boolean placed,
            java.util.function.BooleanSupplier explosive, boolean broken, boolean container, boolean opened, boolean ate) {
        if (self || distance > SIGHT_RADIUS || placed && explosive.getAsBoolean()) return false;
        return broken || placed || container || opened || ate;
    }

    static <V> V towardLight(double angle, SightSurvey.Vector<V> make) {
        return make.create(-Math.sin(angle), Math.cos(angle), 0);
    }

    static boolean clearSky(boolean skylight, boolean ceiling, boolean raining) {
        return skylight && !ceiling && !raining;
    }

    static <V> boolean lightVisible(boolean sky, java.util.function.BooleanSupplier phase,
            java.util.function.Supplier<V> direction, java.util.function.ToDoubleFunction<V> altitude,
            java.util.function.Predicate<V> sees) {
        if (!sky || !phase.getAsBoolean()) return false;
        V vector = direction.get();
        return altitude.applyAsDouble(vector) >= SKY_LOWER && sees.test(vector);
    }

    static <T> T visibleLight(BoryaEntity who, T sun, T moon) {
        if (NothingToDo.sunSaw(who)) return sun;
        return NothingToDo.moonSaw(who) ? moon : null;
    }

    static <V> V thinkingDirection(double lengthSquared, float yaw,
            java.util.function.DoubleSupplier random, java.util.function.BooleanSupplier clockwise,
            SightSurvey.Vector<V> make, java.util.function.Function<Float,V> rotate) {
        if (lengthSquared < .25) {
            float angle = yaw * ((float)Math.PI / 180);
            return make.create(-Math.sin(angle), 0, Math.cos(angle));
        }
        double angle = Math.toRadians(100 + random.getAsDouble() * 40);
        return rotate.apply((float)(clockwise.getAsBoolean() ? angle : -angle));
    }

    static <E> Sights.Thing requested(Iterable<E> candidates, double radius,
            java.util.function.Predicate<E> requested, java.util.function.ToDoubleFunction<E> squaredDistance,
            java.util.function.Function<E,Sights.Thing> describe) {
        E best = null;
        double limit = radius * radius;
        for (E entity : candidates) {
            if (!requested.test(entity)) continue;
            double distance = squaredDistance.applyAsDouble(entity);
            if (distance < limit) {
                limit = distance;
                best = entity;
            }
        }
        return best == null ? null : describe.apply(best);
    }

    static <V> void lookAhead(BoryaEntity who, boolean ground, int x, int y, int z,
            SightSurvey.Vector<V> make, java.util.function.Consumer<V> glance, java.util.function.Consumer<V> focus) {
        if (ground) glance.accept(make.create(x + .5, y + .1, z + .5));
        else focus.accept(make.create(x + .5, who.getEyeY(), z + .5));
    }

    static float turnTo(BoryaEntity who, int x, int z) {
        double dx = x + .5 - who.getX();
        double dz = z + .5 - who.getZ();
        return Gaze.wrap((float)Math.toDegrees(Math.atan2(dz, dx)) - 90F - IdleWorld.yaw(who));
    }

    static <P,V> V chooseCenter(BoryaEntity who, P at, java.util.function.Function<P,V> center,
            java.util.function.Supplier<V> fallback) {
        return at == null ? fallback.get() : center.apply(at);
    }

    static <V> V gazeHit(V entity, boolean missed, V block) {
        if (entity != null) return entity;
        return missed ? null : block;
    }

    final Point anchor(BoryaEntity who) {
        if (!home2) return focus.player == null ? null : playerPosition();
        net.donila.friend.home.HomeMemory.Home home = who.home().home();
        return home == null ? null : point(home.x(), home.lower(), home.z());
    }

    abstract Point playerPosition();
    abstract Point point(double x, double y, double z);
}
