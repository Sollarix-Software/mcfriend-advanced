package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Move;
import net.donila.friend.move.Terrain;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Sounds;

public final class Water extends WaterWorld {
    static final int LOOK = 20;
    static final int PAUSE_MIN = 40;
    static final int PAUSE_MAX = 60;
    static final int WAIT_WATER = 200;
    static final double DEEPER = 0.3;
    static final int ENDURANCE = 5;
    static final int CLIMBED_OUT = 20;
    static final float ANGRY = 2.0F;
    static final int UNHAPPY = 200;
    static final int RELEASE = 100;
    static final int STOCK = 60;
    static final double NEARBY = 5.0;
    static final double ALONG_WILL_REACH = 10.0;
    static final int ALONG_LOOK = 10;
    static final int WAIT_DOES = 60;
    static final int GETTING_UP = 30;
    static final double BY_MIDDLE = 0.5;
    static final double ON_PREP_CELL = 0.9;
    static final int LEVEL_N = 15;
    static final int WET = 300;
    static final double DRIPPED_ON_PREP_1 = 2.0;
    static final double DRIPPED_ON_PREP_15 = 80.0;
    static final double GROWTH = 2.0;
    static final double GROWTH_CROUCH = 1.75;
    static final double UNDER_CROWN = 0.1;
    public static final String CRUMPLES = "мялся у воды";
    public static final String USEFUL = "полез в воду";
    public static final String FALLEN = "упал в воду";
    public static final String ESCAPED = "прыгнул в воду от огня";
    public static final String CLIMBED_OUT_FROM_WATER = "вылез из воды";
    private long crumplesWith = -1L;
    private Lines.Phrase beforeWater;
    private boolean willSay;
    private long waitWaterTo = -1L;
    private boolean inWater;
    private int wetTick;
    private int dryTick;
    private boolean escaped;
    private boolean run;
    private boolean offFromHeat;
    private long climbedOutWith = -1L;
    private int wet2;
    private boolean pours;
    private boolean underRain;
    private long faceSkinTo = -1L;
    private long tick;
    private boolean willSayClimbedOut;
    static final long PUSHED_TICK = 40L;
    static final long POUTS_BEHIND_WATER = 1200L;
    private Water.Shore shore = Water.Shore.NO;
    private long shoreWith;
    private Lines.Phrase climbedOutPhrase;
    private String howOnPrepShore = "";
    private int climbedOutWillSay;
    private boolean holdOnPrepShore;
    private double soakedTo;
    private double dripped4;
    private int dripped2;
    private double drippedTo;
    private Lines.Phrase say;
    private int piece3 = -1;
    private int gaze = 0;
    private int hitches;
    private int splashIn2;
    private int phrase;
    private String last = "";

    public boolean standAWhile(BoryaEntity who, Move move) {
        long now2 = ErrandWorld.time(who);
        if (this.shore != Water.Shore.LOOK2 && this.shore != Water.Shore.SAY) {
            if (this.crumplesWith >= 0L) {
                if (enters(who, move) && !this.timeToGo(who, now2)) {
                    return true;
                }

                this.grip2(who, enters(who, move) ? "пошёл в воду" : "дорога увела от воды");
                return false;
            } else {
                if (!enters(who, move) || ErrandWorld.wet(who)) {
                    return false;
                }

                if (who.tasks().current() instanceof Foe) {
                    return false;
                }

                if (who.tasks().current() instanceof GoesOut) {
                    return false;
                }

                if (!who.said().may(Lines.BEFORE_WATER, now2)) {
                    return false;
                }

                this.crumples2(who, move, now2);
                return true;
            }
        } else {
            if (!this.holdOnPrepShore) {
                ErrandWorld.Look middle = new ErrandWorld.Look();
                middle.point = ErrandWorld.bottom(move.from());
                double toMiddle = Math.hypot(who.getX() - middle.point.x, who.getZ() - middle.point.z);
                boolean jump = move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP;
                this.holdOnPrepShore = toMiddle <= 0.5 || jump && FollowWorld.grounded(who) && toMiddle <= 0.9;
            }

            return this.holdOnPrepShore;
        }
    }

    static boolean enters(BoryaEntity who, Move move) {
        return !Terrain.wet(ErrandWorld.level(who), move.from()) && !Terrain.pocket(ErrandWorld.level(who), move.from()) && Terrain.wet(ErrandWorld.level(who), move.to());
    }

    private boolean timeToGo(BoryaEntity who, long now2) {
        long stands = now2 - this.crumplesWith;
        return stands < 40L ? false : stands >= 60L || this.willSay && !who.bubble().my(this);
    }

    private void crumples2(BoryaEntity who, Move move, long now2) {
        this.crumplesWith = now2;
        this.willSay = false;
        this.waitWaterTo = now2 + 60L + 200L;
        this.onPrepWater = ErrandWorld.center(move.to());
        this.hitches++;
        who.said().was(Lines.BEFORE_WATER, now2);
        this.beforeWater = Lines.aboutIt(Lines.BEFORE_WATER, who, who.met(), who.getRandom());
        who.eyes().look2(this.onPrepWater, false);
        int tick2 = Math.max(40, 20 + Math.round(this.beforeWater.hold(0) * 20.0F));
        this.faceSkin(who, this.beforeWater.gazeBegan(), tick2 / 20.0F);
        McFriend.LOGGER.info("Боря: вода — мнусь у края {}, впереди вода {}", PositionText.format(move.from()), PositionText.format(move.to()));
    }

    private void grip2(BoryaEntity who, String whySo) {
        McFriend.LOGGER.info("Боря: вода — мялся {} тиков, {}", ErrandWorld.time(who) - this.crumplesWith, whySo);
        if (!this.willSay) {
            who.eyes().extinguish(this.gaze);
            this.written2(who, "мялся у воды", "молча — " + whySo, "дорога легла через воду", ErrandWorld.time(who));
        }

        if (this.onPrepWater != null && this.onPrepWater.equals(who.eyes().point())) {
            who.eyes().release2();
        }

        this.crumplesWith = -1L;
        this.onPrepWater = null;
    }

    public void tick(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        this.tick = now2;
        if (this.crumplesWith >= 0L) {
            if (!who.stands() && !who.pondering()) {
                this.grip2(who, "дорогу бросили");
            } else if (!this.willSay && now2 - this.crumplesWith >= 20L) {
                this.sayBeforeWater(who, now2);
            }
        }

        if (!who.perished() && !who.inFaint()) {
            this.faceSkinAlongPiece(who);
            this.water(who, now2);
            this.wet(who);
            if (!who.isSleeping()) {
                this.dripped(who, now2);
            }

            this.onPrepShore(who, now2);
            who.eyes().state(this.wet3());
            this.unhappy(who, now2);
        } else {
            if (this.inWater || this.shore != Water.Shore.NO) {
                this.inWater = false;
                this.wetTick = 0;
                this.dryTick = 0;
                this.willSayClimbedOut = false;
                this.forgetsShore();
            }

            this.wet(who);
            who.eyes().state(false);
        }
    }

    private void sayBeforeWater(BoryaEntity who, long now2) {
        this.willSay = true;
        if (this.beforeWater.empty()) {
            Sounds.voice(who, this.beforeWater.voice());
            this.written2(who, "мялся у воды", "молча — фраз нет", "дорога легла через воду", now2);
        } else {
            this.say2(who, this.beforeWater, Lines.BEFORE_WATER, "мялся у воды", "дорога легла через воду", now2);
        }
    }

    private void water(BoryaEntity who, long now2) {
        boolean wet = depth(who) > 0.3;
        boolean run2 = who.fleeing();
        if (run2 && !this.run) {
            this.offFromHeat = Heat.of(ErrandWorld.level(who)).body(ErrandWorld.block(who)) < 5;
        }

        this.run = run2;
        if (this.inWater) {
            this.dryTick = wet ? 0 : this.dryTick + 1;
            if (this.dryTick == 1) {
                this.climbedOutWith = now2;
            }

            if (this.dryTick >= 20) {
                this.inWater = false;
                this.wetTick = 0;
                this.climbedOut(who, now2);
            }
        } else if (wet) {
            if (++this.wetTick >= 5 || now2 <= this.waitWaterTo) {
                this.inWater = true;
                this.dryTick = 0;
                this.splashIn(who, now2);
            }
        } else {
            this.wetTick = 0;
            if (!ErrandWorld.wet(who)) {
                this.escaped = run2 && this.offFromHeat || who.tasks().current() instanceof GoesOut;
            }
        }
    }

    private void splashIn(BoryaEntity who, long now2) {
        this.splashIn2++;
        boolean afterHesitation = now2 <= this.waitWaterTo;
        this.waitWaterTo = -1L;
        Task task2 = who.tasks().current();
        if (task2 instanceof NothingToDo || task2 instanceof Afar || task2 instanceof HomeIdle && ((HomeIdle)task2).alive()) {
            who.tasks().interrupted(who, "плюхнулся в воду");
        }

        this.willSayClimbedOut = false;
        boolean self = afterHesitation || !who.getRoute().isEmpty() && !who.fleeing();
        String event = self ? "полез в воду" : "упал в воду";
        String whySo = self ? "дорога легла через воду" : "не сам: провалился или столкнули";
        if (this.escaped) {
            Sounds.ow(who);
            this.last = "спасался";
            this.written2(who, "прыгнул в воду от огня", "одно «ай»", "огонь рядом", now2);
            McFriend.LOGGER.info("Боря: вода — плюхнулся, спасаясь от жара: одно «ай»");
        } else if (Tiredness.withoutStrength(who) && Remark.say2(who, Lines.IN_WATER_WITHOUT_STRENGTH, null)) {
            this.last = "без сил";
            this.written2(who, event, "«сил плыть нет»", whySo, now2);
            McFriend.LOGGER.info("Боря: вода — плюхнулся без сил: «сил плыть нет»");
        } else {
            ErrandWorld.Recipient cause = new ErrandWorld.Recipient();
            cause.player = who.pushed(PUSHED_TICK);
            if (cause.player != null) {
                Sounds.ow(who);
                this.faceSkin(who, 11, 2.0F);
                this.last = "столкнул";
                this.willSayClimbedOut = true;
                this.pushed = cause.player;
                this.written2(who, "упал в воду", "«ай» и злость", "столкнул " + pushed.getName().getString() + ": удар или толчок не раньше 2 с", now2);
                McFriend.LOGGER.info("Боря: вода — меня столкнул {}: «ай» и злость, вылезу — скажу", pushed.getName().getString());
            } else {
                if (!afterHesitation) {
                    if (!who.said().may(Lines.BEFORE_WATER, now2)) {
                        Sounds.ow(who);
                        this.last = "перерыв";
                        this.written2(who, event, "молча, одно «ай» — пяти минут не прошло", whySo, now2);
                        McFriend.LOGGER.info("Боря: вода — плюхнулся, пяти минут не прошло: одно «ай»");
                        return;
                    }

                    who.said().was(Lines.BEFORE_WATER, now2);
                }

                this.last = "злится";
                this.willSayClimbedOut = true;
                Lines.Phrase f = Lines.aboutIt(Lines.SPLASH_IN, who, who.met(), who.getRandom(), Set.of(afterHesitation ? "нарочно" : "случайно"));
                boolean owInRemark = !f.empty() && f.piece2().get(0).pause() == 0 && "урон".equals(f.piece2().get(0).voice());
                if (!owInRemark) {
                    Sounds.ow(who);
                }

                this.faceSkin(who, f.gazeBegan(), f.empty() ? 2.0F : f.hold(0));
                if (f.empty()) {
                    this.written2(who, event, "«ай» и обида, молча — фраз нет", whySo, now2);
                    McFriend.LOGGER.info("Боря: вода — плюхнулся: «ай» и злость, фраз в water_in.md нет");
                } else {
                    this.say2(who, f, Lines.SPLASH_IN, event, whySo, now2);
                }
            }
        }
    }

    private void climbedOut(BoryaEntity who, long now2) {
        if (!this.willSayClimbedOut) {
            this.written2(who, "вылез из воды", "молча — заходил без слов", "вылез мокрым", now2);
        } else {
            this.willSayClimbedOut = false;
            Lines.Phrase f = Lines.aboutIt(this.pushed != null ? Lines.WATER_PUSHED : Lines.CLIMBED_OUT, who, who.met(), who.getRandom());
            if (f.empty()) {
                this.pushed = null;
                this.written2(who, "вылез из воды", "молча — фраз нет", "вылез мокрым", now2);
            } else {
                ErrandWorld.Recipient target = new ErrandWorld.Recipient();
                target.player = this.pushed != null && this.pushed.isAlive() && ErrandWorld.sameLevel(this.pushed, who)
                    ? this.pushed
                    : Boom.player(who);
                double far = target.player == null ? Double.MAX_VALUE : who.distanceTo(target.player);
                if (!(far <= 5.0) && (!(far <= 10.0) || !who.ordered())) {
                    if (far <= 10.0) {
                        this.shore = Water.Shore.WAIT_ALONG_WILL_REACH;
                        this.shoreWith = now2;
                        this.you = target.player;
                        this.climbedOutPhrase = f;
                    } else {
                        this.sayClimbedOut(who, f, "на ходу — тебя рядом нет", now2);
                    }
                } else {
                    this.sayOnPrepShore(who, f, target.player, "встал рядом с тобой");
                }
            }
        }
    }

    @Override
    void startShore(BoryaEntity who, Lines.Phrase f, String how, boolean present) {
        if (!present) {
            this.sayClimbedOut(who, f, "на ходу — тебя рядом нет", ErrandWorld.time(who));
            return;
        }
        this.shore = Shore.LOOK2;
        this.shoreWith = ErrandWorld.time(who);
        this.climbedOutPhrase = f;
        this.howOnPrepShore = how;
        who.eyes().look2(this.you);
    }

    private void sayClimbedOut(BoryaEntity who, Lines.Phrase f, String how, long now2) {
        this.climbedOutWillSay++;
        ErrandWorld.Recipient cause = new ErrandWorld.Recipient();
        cause.player = this.pushed;
        this.say2(who, f, cause.player != null ? Lines.WATER_PUSHED : Lines.CLIMBED_OUT, "вылез из воды", "вылез из воды — " + how, now2);
        if (cause.player != null) {
            this.pushed = null;
            who.hurtBehindWater(now2 + 1200L);
            who.pouts(cause.player, now2 + 1200L);
            McFriend.LOGGER.info("Боря: вода — {} меня столкнул: минуту злюсь и дуюсь", cause.player.getName().getString());
        }
    }

    private void onPrepShore(BoryaEntity who, long now2) {
        switch (this.shore) {
            case NO:
            default:
                break;
            case LOOK2:
                who.eyes().look2(this.you);
                long pastTense = now2 - this.shoreWith;
                boolean gettingUp = who.stands() || who.getRoute().isEmpty();
                if ((who.eyes().onPrepGoals() || pastTense >= 10L) && (gettingUp || pastTense >= 30L)) {
                    this.sayClimbedOut(who, this.climbedOutPhrase, this.howOnPrepShore, now2);
                    this.shore = Water.Shore.SAY;
                }
                break;
            case SAY:
                if (who.bubble().my(this)) {
                    who.eyes().look2(this.you);
                    return;
                }

                if (this.you != null && who.eyes().who2() == this.you) {
                    who.eyes().release2();
                }

                this.forgetsShore();
                break;
            case WAIT_ALONG_WILL_REACH:
                if (now2 - this.shoreWith > 60L) {
                    this.sayClimbedOut(who, this.climbedOutPhrase, "на ходу — подойти не вышло", now2);
                    this.forgetsShore();
                }
        }
    }

    private void forgetsShore() {
        this.shore = Water.Shore.NO;
        this.you = null;
        this.climbedOutPhrase = null;
        this.holdOnPrepShore = false;
    }

    public boolean waitAlongWillReach() {
        return this.shore == Water.Shore.WAIT_ALONG_WILL_REACH;
    }

    public Lines.Phrase takeAlongWillReach() {
        Lines.Phrase f = this.climbedOutPhrase;
        this.forgetsShore();
        return f;
    }

    private void dripped(BoryaEntity who, long now2) {
        double DEEPER = depth(who);
        if (DEEPER > 0.3) {
            this.soakedTo = Math.max(this.soakedTo, who.isSwimming() ? 2.0 : Math.min(2.0, DEEPER));
            this.dripped4 = 0.0;
        } else {
            if (this.underRain) {
                this.soakedTo = 2.0;
            }

            int levelN = this.levelN();
            if (levelN <= 0) {
                if (!this.wet3()) {
                    this.soakedTo = 0.0;
                }
            } else if (!(this.soakedTo <= 0.0) && ErrandWorld.server(who)) {
                double var11 = 2.0 * Math.pow(40.0, (levelN - 1) / 14.0);
                this.dripped4 += var11 / 20.0;

                while (this.dripped4 >= 1.0) {
                    this.dripped4--;
                    double height = drop(who, this.soakedTo);
                    this.dripped2++;
                    this.drippedTo = Math.max(this.drippedTo, height);
                }
            }
        }
    }

    private void wet(BoryaEntity who) {
        boolean inWater = depth(who) > 0.3;
        Weather.Summary weather = who.weather().now2();
        boolean rain = weather.where() == Weather.Where.ON_PREP_HIM_LOC && weather.what() != Weather.Precipitation.SNOW;
        this.underRain = rain;
        this.pours = this.inWater || inWater || rain;
        if (inWater) {
            this.wet2 = 300;
        } else if (rain) {
            this.wet2 = Math.min(300, this.wet2 + 1);
        } else {
            this.wet2 = Math.max(0, this.wet2 - 1);
        }
    }

    public int levelN() {
        return (this.wet2 + 19) / 20;
    }

    public boolean occupied(BoryaEntity who) {
        return this.wet3() || this.crumplesWith >= 0L || this.shore != Water.Shore.NO || who.bubble().my(this);
    }

    public boolean wet3() {
        return this.inWater || this.wet2 > 0;
    }

    private void unhappy(BoryaEntity who, long now2) {
        if (now2 >= who.hurtTo()) {
            long hold;
            if (this.pours) {
                hold = now2 + 60L;
            } else {
                if (this.wet2 <= 100) {
                    return;
                }

                hold = now2 + this.wet2 - 100L;
            }

            int go2 = who.eyes().anticNow();
            if (go2 == 0) {
                who.eyes().antic(14, (float)(hold - now2) / 20.0F);
                this.faceSkinTo = hold;
            } else if (go2 == 14) {
                if (this.pours ? this.faceSkinTo - now2 < 20L : this.faceSkinTo < hold) {
                    who.eyes().extend(14, (float)(hold - now2) / 20.0F);
                    this.faceSkinTo = hold;
                }
            }
        }
    }

    @Override
    void describe(BoryaEntity who, Lines.Phrase f, String event, String whySo, long now2) {
        this.say = f;
        this.piece3 = -1;
        this.phrase++;
        who.diary().write(now2, f.youDat() ? "сказал игроку" : event, "«" + f.text() + "»", "", 1, task2(who), whySo);
        McFriend.LOGGER.info("Боря: вода — «{}» ({})", f.text(), whySo);
    }

    private void written2(BoryaEntity who, String event, String what, String whySo, long now2) {
        who.diary().write(now2, event, what, "", 1, task2(who), whySo);
    }

    private static String task2(BoryaEntity who) {
        return who.ordered() ? "приказ человека" : who.tasks().now();
    }

    private void faceSkinAlongPiece(BoryaEntity who) {
        if (this.say != null) {
            if (who.bubble().whose() != this) {
                this.say = null;
            } else {
                int now2 = who.bubble().piece3();
                if (now2 >= 0 && now2 != this.piece3) {
                    this.piece3 = now2;
                    if (now2 < this.say.piece2().size() && this.say.piece2().get(now2).blink2()) {
                        who.eyes().blinkNow();
                    }

                    int faceSkin = this.say.gazePiece(now2);
                    if (faceSkin != this.gaze) {
                        this.faceSkin(who, faceSkin, this.say.hold(now2));
                    }
                }
            }
        }
    }

    private void faceSkin(BoryaEntity who, int faceSkin, float seconds) {
        this.gaze = faceSkin;
        if (faceSkin != 0) {
            if (who.eyes().anticNow() == faceSkin) {
                who.eyes().extend(faceSkin, seconds);
            } else {
                who.eyes().antic(faceSkin, seconds);
            }
        }
    }

    public boolean crumples() {
        return this.crumplesWith >= 0L;
    }

    public boolean inWater() {
        return this.inWater;
    }

    public long climbedOut() {
        return this.climbedOutWith;
    }

    public int climbedOutWillSay() {
        return this.climbedOutWillSay;
    }

    public int dripped2() {
        return this.dripped2;
    }

    public double drippedTo() {
        return this.drippedTo;
    }

    public double soakedTo() {
        return this.soakedTo;
    }

    public String onPrepShore() {
        return this.shore.name();
    }

    public int hitches() {
        return this.hitches;
    }

    public int splashIn2() {
        return this.splashIn2;
    }

    public int phrase() {
        return this.phrase;
    }

    public String last() {
        return this.last;
    }

    static {
        Diary.category2("мялся у воды", Diary.Category.IMPRESSIONS);
        Diary.category2("полез в воду", Diary.Category.IMPRESSIONS);
        Diary.category2("упал в воду", Diary.Category.DANGER);
        Diary.category2("прыгнул в воду от огня", Diary.Category.DANGER);
        Diary.category2("вылез из воды", Diary.Category.IMPRESSIONS);
    }

    private enum Shore {
        NO,
        LOOK2,
        SAY,
        WAIT_ALONG_WILL_REACH;
    }
}
