package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.ArrayList;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Escape;
import net.donila.friend.move.Route;
import net.donila.friend.move.Construction;

abstract class MakeRoom implements Task {
    private final GivesWay.Site site = new GivesWay.Site();
    static final int RANK = 11;
    public static final int NEAREST = 2;
    static final int DOWN = 2;
    static final int UP = 1;
    static final int STEP_AWAY = 3;
    static final long REMEMBERS = 200L;
    static final int OVERVIEW = 16;
    static final double ALONG_RETURN = 30.0;
    static final int LOOK_TICK = 20;
    static final int BACKS_AWAY_TICK = 80;
    static final long TALLY_REMEMBERS = 1200L;
    static final int TIME_N_OFF_FROM = 3;
    static final int TIME_N_TO = 5;
    static final int ALONG_FAR = 8;
    static final int GO_TICK = 200;
    private Step step2 = Step.LOOK;
    private boolean ended;
    private int tick2;
    private boolean aimed;
    private long lookIn;
    private int timeN;
    private long timeNIn;
    private int needTimeN;
    private int trip = -1;

    @Override
    public String name() {
        return "уступает";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.step2.word;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.ended;
        }

        if (ErrandWorld.server(who) && !who.isSleeping() && !who.inFaint() && !who.ordered() && who.tasks().withoutDoes()) {
            long now2 = ErrandWorld.time(who);
            if (this.lookIn == 0L) {
                this.lookIn = now2;
                return false;
            }

            long withOfWhat = Math.max(this.lookIn, now2 - 200L);
            this.lookIn = now2;
            if (who.aimedIn() != null && who.aimedWhen() >= withOfWhat) {
                site.newName = who.aimedIn();
                site.cell = site.newName;
                this.aimed = true;
                return true;
            }

            if (who.cramped()) {
                return false;
            }

            if (who.brokeWhere() != null && who.brokeWhen() >= withOfWhat && GivesWay.onPrepHisHeight(who, who.brokeWhere())) {
                site.newName = who.brokeWhere();
                site.cell = site.newName;
                this.aimed = false;
                return true;
            }

            site.blocks = new ArrayList<>(Placed.of(GivesWay.world(who)).fresh(ErrandWorld.block(who), 2, withOfWhat));
            site.blocks.removeIf(block -> !GivesWay.onPrepHisHeight(who, block));
            if (site.blocks.isEmpty()) {
                return false;
            }

            site.newName = site.blocks.get(site.blocks.size() - 1);
            site.cell = null;
            this.aimed = false;
            return true;
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        this.ended = false;
        this.step2 = Step.LOOK;
        this.tick2 = 0;
        this.trip = -1;
        who.stop();
        who.sneaks(true);
        site.you = this.aimed ? GivesWay.nearby(who) : null;
        site.point = site.you != null ? ErrandWorld.eyes(site.you) : ErrandWorld.center(site.newName);
        who.eyes().look2(site.point, false);
        if (this.needTimeN == 0 || now2 - this.timeNIn > 1200L) {
            this.timeN = 0;
            this.needTimeN = 3 + IdleWorld.random(who).nextInt(3);
        }

        this.timeN++;
        this.timeNIn = now2;
        McFriend.LOGGER
            .info(
                "Боря: мешаю строить — {} {}, пятюсь, {}-й раз из {}",
                new Object[]{
                    this.aimed ? "ты целишься в мою клетку" : (site.cell != null ? "ты сломал блок" : "твой блок"),
                    PositionText.format(site.newName),
                    this.timeN,
                    this.needTimeN
                }
            );
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!(ErrandWorld.server(who))) {
            this.ended = true;
        } else {
            this.tick2++;
            switch (this.step2) {
                case LOOK:
                    who.eyes().look2(site.point, false);
                    if (Gaze.asideTo(who, site.point) <= 30.0 || this.tick2 >= 20) {
                        this.step2 = Step.BACKS_AWAY;
                        this.tick2 = 0;
                    }
                    break;
                case BACKS_AWAY:
                    Construction building = this.building(who);
                    if (building.body(ErrandWorld.block(who)) >= 3) {
                        this.stepAway(who, building);
                    } else if ((this.tick2 > 80 || !Fear.stepBack(who, site.point)) && !this.iWillGo(who, building, 3, Step.GO_AROUND)) {
                        this.ended = true;
                    }
                    break;
                case GO_AROUND:
                    if (who.trip() != this.trip || this.tick2 > 200) {
                        this.stepAway(who, this.building(who));
                    }
                    break;
                case ALONG_FAR:
                    if (who.trip() != this.trip || this.tick2 > 200) {
                        this.ended = true;
                    }
            }
        }
    }

    private void stepAway(BoryaEntity who, Construction building) {
        if (this.timeN >= this.needTimeN && !who.switched("ходить за мной") && !who.cramped() && this.iWillGo(who, building, 8, Step.ALONG_FAR)) {
            McFriend.LOGGER.info("Боря: мешаю строить — пятился {} раз, ухожу подальше", this.timeN);
            this.timeN = 0;
            this.needTimeN = 0;
        } else {
            this.ended = true;
        }
    }

    private boolean iWillGo(BoryaEntity who, Construction building, int howFar, Step which2) {
        Route whereTo = Escape.find(ErrandWorld.level(who), ErrandWorld.block(who), who.body(), building, howFar);
        if (whereTo.moves().isEmpty()) {
            return false;
        } else {
            site.end = whereTo.moves().get(whereTo.moves().size() - 1).to();
            if (building.body(site.end) >= howFar && ErrandWorld.send(who, site.end)) {
                who.sneaks(false);
                who.eyes().release2();
                this.step2 = which2;
                this.tick2 = 0;
                this.trip = who.trip();
                return true;
            } else {
                return false;
            }
        }
    }

    private Construction building(BoryaEntity who) {
        site.blocks = new ArrayList<>(Placed.of(GivesWay.world(who)).fresh(ErrandWorld.block(who), 16, ErrandWorld.time(who) - 200L));
        site.blocks.removeIf(block -> !GivesWay.onPrepHisHeight(who, block));
        if (site.cell != null) {
            site.blocks.add(site.cell);
        }

        return new Construction(site.blocks);
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        who.sneaks(false);
        who.eyes().release2();
        this.ended = false;
        this.trip = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    private enum Step {
        LOOK("глядит, что там"),
        BACKS_AWAY("пятится"),
        GO_AROUND("обходит"),
        ALONG_FAR("уходит подальше");

        final String word;

        Step(String word) {
            this.word = word;
        }
    }
}
