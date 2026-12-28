package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;

abstract class WeatherSpeech extends RainInputs {
    static final int BETWEEN = 80;
    static final double RUN_STILL = 5.0;
    static final int AGAIN_WAIT_OFF_FROM = 2400;
    static final int AGAIN_WAIT_TO = 3600;
    static final int WAIT_SAY = 160;
    static final int WAIT_DRIED = 400;
    static final int WAIT_BEGAN = 100;
    static final int NEW_RAIN = 600;
    static final int LOOK = 20;
    static final int BRING_TO = 20;
    static final int SEARCH_STREET = 8;
    static final double YOU_NEARBY = 16.0;
    public static final String ABOUT_IT_WEATHER = "сказал про погоду";
    private static final AtomicInteger RESET = new AtomicInteger();
    private int withThrow = RESET.get();
    private boolean rain;
    private long rainWas = -1L;
    private boolean beganReady;
    private long beganWaitWith = -1L;
    private boolean runWillSay;
    private boolean hid;
    private Shelter.Kind ranToTo;
    private long ranToWhen = -1L;
    private long waitsOutWith = -1L;
    private boolean nowhereSaid;
    private long nowhereWith = -1L;
    private boolean driedSaid;
    private long driedWaitWith = -1L;
    private boolean wetIntoThisRain;
    private long endWaitWith = -1L;
    private long snowWas = -1L;
    private boolean snowWait;
    RainTalk.Skit scene;
    private long last2 = -1L;
    private Lines.Phrase say;
    private int piece3 = -1;
    private int gaze = Integer.MIN_VALUE;
    private Lines.Phrase lastPhrase;

    public static void reset() {
        RESET.incrementAndGet();
    }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) {
            long var9 = ErrandWorld.time(who);
            if (this.withThrow != RESET.get()) {
                this.withThrow = RESET.get();
                this.reset2(who, var9);
            }

            this.faceSkinAlongPiece(who);
            if (who.bubble().my(this)) {
                this.last2 = var9;
            }

            Weather weather = who.weather();
            boolean outside = outsideRain(weather);
            boolean onPrepHim = outside && weather.now2().where() == Weather.Where.ON_PREP_HIM_LOC;
            boolean hid = who.tasks().current() instanceof Hide;
            if (outside) {
                if (!this.rain || var9 - this.rainWas > 600L) {
                    this.newRain();
                }

                this.rain = true;
                this.rainWas = var9;
            } else if (this.rain && !ErrandWorld.level(who).isRaining()) {
                this.rain = false;
                this.ended(who, var9);
            }

            this.scene(who, var9, hid);
            if (this.rain) {
                this.beganAndRun(who, var9, onPrepHim, hid);
                this.ranTo(who, var9);
                this.dried(who, var9, hid);
                this.waitsOut(who, var9, hid);
                this.nowhere(who, var9, onPrepHim, hid);
            } else {
                this.end(who, var9);
            }

            this.snow(who, var9);
            this.hid = hid;
        }
    }

    private void newRain() {
        this.beganReady = false;
        this.beganWaitWith = -1L;
        this.waitsOutWith = -1L;
        this.nowhereSaid = false;
        this.nowhereWith = -1L;
        this.driedSaid = false;
        this.driedWaitWith = -1L;
        this.wetIntoThisRain = false;
        this.endWaitWith = -1L;
    }

    private void beganAndRun(BoryaEntity who, long now2, boolean onPrepHim, boolean hid) {
        if (!this.beganReady && onPrepHim) {
            if (this.beganWaitWith < 0L) {
                this.beganWaitWith = now2;
            }

            if (!who.said().may(Lines.RAIN_BEGAN, now2) || now2 - this.beganWaitWith > 100L) {
                this.beganReady = true;
            } else if (this.may(who, now2) && this.atOnceNow(who, new Skit(Lines.RAIN_BEGAN, "первые капли"), now2)) {
                this.beganReady = true;
            }
        }

        if (hid && !this.hid) {
            this.runWillSay = false;
        }

        if (hid && !this.runWillSay && who.said().may(Lines.RAIN_RUN, now2)) {
            Shelter.Place m = who.sheltered2().place3();
            if (m != null && Math.sqrt(ErrandWorld.distanceSquared(ErrandWorld.block(who), m.where())) > 5.0 && this.may(who, now2)) {
                this.runWillSay = this.atOnceNow(who, new Skit(Lines.RAIN_RUN, "бежит в укрытие: " + m.word()), now2);
            }
        }
    }

    void hid2(BoryaEntity who, Shelter.Kind kind) {
        this.ranToTo = kind;
        this.ranToWhen = ErrandWorld.time(who);
    }

    private void ranTo(BoryaEntity who, long now2) {
        if (this.ranToTo != null) {
            if (now2 - this.ranToWhen > 160L) {
                this.ranToTo = null;
            } else if (this.may(who, now2)) {
                boolean home = this.ranToTo == Shelter.Kind.HOME || this.ranToTo == Shelter.Kind.HOME_BY_FURNACE;
                topic = home ? Lines.RAIN_HOME : Lines.RAIN_SHELTERED;
                if (who.said().may(topic, now2)) {
                    this.look(who, new Skit(topic, "спрятался: " + this.ranToTo.word2), Set.of(), false, now2);
                }

                this.ranToTo = null;
                this.waitsOutWith = now2 + this.acrossPrep(who);
            }
        }
    }

    private void dried(BoryaEntity who, long now2, boolean hid) {
        int levelN = who.water().levelN();
        if (levelN > 0) {
            this.wetIntoThisRain = true;
        }

        if (!this.driedSaid && this.driedWaitWith < 0L && this.wetIntoThisRain && levelN == 0 && who.weather().inDryByRain() && !hid) {
            this.driedWaitWith = now2;
            this.wetIntoThisRain = false;
            this.ranToTo = null;
        }

        if (this.driedWaitWith >= 0L) {
            if (now2 - this.driedWaitWith <= 400L && who.weather().inDryByRain()) {
                if (this.may(who, now2)) {
                    topic = Shelter.home2(who) ? Lines.RAIN_HOME : Lines.RAIN_SHELTERED;
                    this.look(who, new Skit(topic, "высох в укрытии"), Set.of("сухой"), false, now2);
                    this.driedSaid = true;
                    this.driedWaitWith = -1L;
                }
            } else {
                this.driedWaitWith = -1L;
            }
        }
    }

    private void waitsOut(BoryaEntity who, long now2, boolean hid) {
        if (who.weather().inDryByRain() && !hid) {
            if (this.waitsOutWith < 0L) {
                this.waitsOutWith = now2 + this.acrossPrep(who);
            } else {
                if (now2 >= this.waitsOutWith && this.may(who, now2) && who.said().may(Lines.RAIN_WAIT, now2)) {
                    this.look(who, new Skit(Lines.RAIN_WAIT, "пережидает дождь"), Set.of(), false, now2);
                    this.waitsOutWith = now2 + this.acrossPrep(who);
                }
            }
        }
    }

    private void nowhere(BoryaEntity who, long now2, boolean onPrepHim, boolean hid) {
        if (onPrepHim && !hid && who.sheltered2().no()) {
            boolean timeTo = !this.nowhereSaid || now2 >= this.nowhereWith;
            if (timeTo && this.may(who, now2) && who.said().may(Lines.RAIN_NOWHERE, now2)) {
                this.atOnceNow(who, new Skit(Lines.RAIN_NOWHERE, "укрытия нет"), now2);
                this.nowhereSaid = true;
                this.nowhereWith = now2 + this.acrossPrep(who);
            }
        }
    }

    private void ended(BoryaEntity who, long now2) {
        this.ranToTo = null;
        this.driedWaitWith = -1L;
        if (this.scene != null && this.scene.step2 != RainTalk.Step.SAY) {
            this.throwName2(who);
        }

        if (who.said().may(Lines.RAIN_ENDED, now2)) {
            this.endWaitWith = now2;
        }
    }

    private void end(BoryaEntity who, long now2) {
        if (this.endWaitWith >= 0L) {
            if (now2 - this.endWaitWith > 160L) {
                this.endWaitWith = -1L;
            } else {
                if (this.may(who, now2)) {
                    this.endWaitWith = -1L;
                    this.look(who, new Skit(Lines.RAIN_ENDED, "дождь кончился"), Set.of(), true, now2);
                }
            }
        }
    }

    private void snow(BoryaEntity who, long now2) {
        Weather.Summary with = who.weather().now2();
        boolean onPrepHim = with.what() == Weather.Precipitation.SNOW && with.where() == Weather.Where.ON_PREP_HIM_LOC;
        if (onPrepHim) {
            SeasonalWork.firstSnow(who, now2);
            if (this.snowWas < 0L || now2 - this.snowWas > 600L) {
                this.snowWait = true;
            }

            this.snowWas = now2;
        }

        if (this.snowWait) {
            if (onPrepHim && who.said().may(Lines.SNOW, now2)) {
                if (this.may(who, now2)) {
                    this.atOnceNow(who, new Skit(Lines.SNOW, "пошёл снег"), now2);
                    this.snowWait = false;
                }
            } else {
                this.snowWait = false;
            }
        }
    }

    private boolean atOnceNow(BoryaEntity who, Skit with, long now2) {
        Lines.Phrase f = Lines.aboutIt(with.kind, who, who.met(), IdleWorld.random(who), this.exists(who));
        if (f.empty()) {
            return false;
        }

        with.f = f;
        with.you = f.youDat() ? who.nearbyOwner(YOU_NEARBY) : null;
        this.say2(who, with, now2);
        return true;
    }

    private void look(BoryaEntity who, Skit with, Set<String> need, boolean alongLook, long now2) {
        Lines.Phrase f = Lines.aboutIt(with.kind, who, who.met(), IdleWorld.random(who), this.exists(who), need);
        if (!f.empty()) {
            with.f = f;
            with.you = who.nearbyOwner(YOU_NEARBY);
            with.point = street(who).point;
            if (alongLook && with.point != null) {
                with.step2 = RainTalk.Step.STREET;
                if (!f.youDat()) with.you = null;
            } else {
                with.step2 = RainTalk.Step.TURNS;
                if (f.youDat() && with.you != null) with.point = null;
                else if (with.point != null) with.you = null;
            }

            if (!with.existsWhereTo()) {
                this.say2(who, with, now2);
            } else {
                with.with = now2;
                this.scene = with;
                this.look2(who, with);
            }
        }
    }

    private void scene(BoryaEntity who, long now2, boolean hid) {
        RainTalk.Skit with = this.scene;
        if (with != null) {
            Task task2 = who.tasks().current();
            if (!(task2 instanceof Boom)
                && !(task2 instanceof Fear)
                && !(task2 instanceof Foe)
                && !(task2 instanceof Fallen)
                && !who.ordered()
                && !hid
                && !occupiedBed(task2)
                && who.grumblingOnPrep() == null) {
                long pastTense = now2 - with.with;
                switch (with.step2) {
                    case STREET:
                        this.look2(who, with);
                        if ((!who.eyes().onPrepGoals() || pastTense < 20L) && pastTense < 40L) {
                            return;
                        }

                        if (with.you != null) {
                            with.point = null;
                            with.step2 = RainTalk.Step.TURNS;
                            with.with = now2;
                            this.look2(who, with);
                            return;
                        }

                        this.sayInScene(who, with, now2);
                        break;
                    case TURNS:
                        this.look2(who, with);
                        if (who.eyes().onPrepGoals() || pastTense >= 20L) {
                            this.sayInScene(who, with, now2);
                        }
                        break;
                    case SAY:
                        if (who.bubble().my(this)) {
                            this.look2(who, with);
                            return;
                        }

                        this.throwName2(who);
                }
            } else {
                this.throwName2(who);
            }
        }
    }

    private void sayInScene(BoryaEntity who, RainTalk.Skit with, long now2) {
        if (who.bubble().say()) {
            if (now2 - with.with > 160L) {
                this.throwName2(who);
            }
        } else {
            this.say2(who, with, now2);
        }
    }

    private void look2(BoryaEntity who, RainTalk.Skit with) {
        if (with.step2 == RainTalk.Step.STREET && with.point != null) {
            who.eyes().look2(with.point, false);
        } else if (with.you != null) {
            who.eyes().look2(with.you);
        } else if (with.point != null) {
            who.eyes().look2(with.point, false);
        }
    }

    private void throwName2(BoryaEntity who) {
        RainTalk.Skit with = this.scene;
        this.scene = null;
        if (with != null) {
            boolean our = with.you != null && who.eyes().who2() == with.you || with.point != null && who.eyes().point() == with.point;
            if (our) {
                who.eyes().release2();
            }
        }
    }

    public boolean holdGaze() {
        return this.scene != null && this.scene.existsWhereTo();
    }

    private boolean may(BoryaEntity who, long now2) {
        if (this.scene == null && !who.bubble().say() && (this.last2 < 0L || now2 - this.last2 >= 80L)) {
            Water water = who.water();
            if (!water.inWater() && !water.crumples() && "НЕТ".equals(water.onPrepShore())) {
                Task task2 = who.tasks().current();
                return !(task2 instanceof Boom)
                    && !(task2 instanceof Fear)
                    && !(task2 instanceof Foe)
                    && !(task2 instanceof Fallen)
                    && !(task2 instanceof Tell)
                    && !(task2 instanceof Ashore)
                    && !occupiedBed(task2)
                    && who.grumblingOnPrep() == null;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static boolean occupiedBed(Task task2) {
        return task2 instanceof BedCarry || task2 instanceof Sleep && ((Sleep)task2).occupiedBed();
    }

    private void say2(BoryaEntity who, RainTalk.Skit with, long now2) {
        Lines.Phrase f = with.f;
        who.bubble().say2(f, this);
        who.said().willSay(with.kind, now2);
        who.met().met(with.kind);
        this.say = f;
        this.piece3 = -1;
        this.gaze = Integer.MIN_VALUE;
        this.last2 = now2;
        this.story.add(with.kind);
        this.lastPhrase = f;
        this.lookOnPrepPoint = with.you == null ? with.point : null;
        this.lookOnPrepYouDat = with.you;
        if (with.existsWhereTo()) {
            with.step2 = RainTalk.Step.SAY;
            with.with = now2;
            this.scene = with;
            this.look2(who, with);
        }

        who.diary()
            .write(
                now2,
                f.youDat() ? "сказал игроку" : "сказал про погоду",
                "«" + f.text() + "»",
                "",
                1,
                who.ordered() ? "приказ человека" : who.tasks().now(),
                with.whySo
            );
        McFriend.LOGGER
            .info(
                "Боря: погода — «{}» ({}, {}; глядя {})",
                new Object[]{f.text(), with.kind.getPath(), with.whySo, with.you != null ? "на тебя" : (with.point != null ? "на улицу" : "как есть")}
            );
    }

    private Set<String> exists(BoryaEntity who) {
        Set<String> exists = new HashSet<>();
        if (who.water().levelN() == 0 && !who.water().inWater()) {
            exists.add("сухой");
        } else {
            exists.add("мокрый");
        }

        if (rainingOnPlayer(who)) {
            exists.add("ты под дождём");
        }

        if (!Shelter.home2(who)) {
            exists.add("не дома");
        }

        if (Shelter.furnaceHome(who) != null) {
            exists.add("есть печка");
            if (lit(who, Shelter.furnaceHome(who))) exists.add("печка горит");
        }

        Weather.Roof than = who.weather().now2().than();
        if (than == Weather.Roof.LEAF) {
            exists.add("под деревом");
        } else if (than == Weather.Roof.ROOF || than == Weather.Roof.WATER) {
            exists.add("не под деревом");
        }

        return exists;
    }

    private int acrossPrep(BoryaEntity who) {
        return 2400 + IdleWorld.random(who).nextInt(1201);
    }

    private void reset2(BoryaEntity who, long now2) {
        who.said().forgets();
        this.last2 = -1L;
        this.beganReady = false;
        this.beganWaitWith = -1L;
        this.driedSaid = false;
        this.nowhereSaid = false;
        this.snowWait = this.snowWas >= 0L;
        this.waitsOutWith = now2 + 100L;
        this.nowhereWith = now2 + 100L;
        McFriend.LOGGER.info("Боря: молчание сброшено — из окна");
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
                        this.gaze = faceSkin;
                        if (faceSkin != 0) {
                            float seconds = this.say.hold(now2);
                            if (who.eyes().anticNow() == faceSkin) {
                                who.eyes().extend(faceSkin, seconds);
                            } else {
                                who.eyes().antic(faceSkin, seconds);
                            }
                        }
                    }
                }
            }
        }
    }

    public Lines.Phrase lastPhrase() {
        return this.lastPhrase;
    }

    static {
        Diary.category2("сказал про погоду", Diary.Category.IMPRESSIONS);
    }

    enum Step {
        STREET,
        TURNS,
        SAY;
    }

    boolean streetVisible() {
        return scene != null && (scene.step2 == Step.STREET || scene.you == null);
    }

    private static View street(BoryaEntity who) {
        View view = new View(who);
        if (!view.roof()) {
            view.sky(-45.0F, 6.0);
            return view;
        }
        int x = view.feet.getX();
        int y = view.feet.getY();
        int z = view.feet.getZ();
        // Stable distance order keeps the previous tie-breaker, first X and then Z.
        ArrayList<Opening> openings = new ArrayList<>();
        for (int dx = -SEARCH_STREET; dx <= SEARCH_STREET; dx++) {
            for (int dz = -SEARCH_STREET; dz <= SEARCH_STREET; dz++) {
                if ((dx != 0 || dz != 0) && view.height(x + dx, z + dz) <= y + 1) {
                    openings.add(new Opening(dx, dz));
                }
            }
        }
        openings.sort(Comparator.comparingInt(Opening::distanceSquared));
        for (Opening p : openings) {
            if (view.look(x + p.x + 0.5, z + p.z + 0.5, 2.0)) break;
        }
        return view;
    }

    private static final class Opening {
        final int x;
        final int z;

        Opening(int x, int z) { this.x = x; this.z = z; }
        int distanceSquared() { return x * x + z * z; }
    }
}
