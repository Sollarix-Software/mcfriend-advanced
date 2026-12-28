package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;

public final class GoesOut extends GoesOutWorld {
    static final int RANK = 57;
    static final int STEP = 8;
    static final int DOWN = 3;
    static final double ANGRY_NEAREST = 8.0;
    static final int SEARCH_EVERY = 5;
    static final int RUN = 160;
    static final int NOT_SEARCH = 60;
    private boolean underRain;
    private int with;
    private int searchIn = -1073741824;
    private int notSearchTo;
    private boolean ended;

    @Override
    public String name() {
        return "тушится";
    }

    @Override
    public int rank() {
        return 57;
    }

    @Override
    public String doing() {
        return this.underRain ? "горит, бежит под дождь" : "горит, бежит в воду";
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.isOnFire()
            && !ErrandWorld.wet(who)
            && !who.isInLava()
            && !who.isSleeping()
            && !who.inFaint()
            && !ErrandWorld.riding(who)
            && ErrandWorld.age(who) >= this.notSearchTo) {
            Task task2 = who.tasks().current();
            if (!(task2 instanceof Fight)
                && !who.fightHimNow()
                && !(task2 instanceof Foe && !((Foe)task2).conduct2())
                && !(task2 instanceof Faint)
                && !(task2 instanceof Fallen)
                && !(task2 instanceof WalledIn)
                && who.enemy().aim(who) == null
                && who.enemy().nearest2(who, 8.0) == null) {
                if (ErrandWorld.age(who) - this.searchIn >= 5) {
                    this.searchIn = ErrandWorld.age(who);
                    this.found2 = SEARCH.find(ErrandWorld.level(who), ErrandWorld.block(who), ErrandWorld.height(who), ErrandWorld.level(who).isRaining());
                }

                return this.found2 != null;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.with = ErrandWorld.age(who);
        this.ended = false;
        this.whereTo = this.found2 != null ? this.found2 : SEARCH.find(ErrandWorld.level(who), ErrandWorld.block(who), ErrandWorld.height(who), ErrandWorld.level(who).isRaining());
        if (this.whereTo == null) {
            this.ended = true;
        } else {
            this.underRain = !Terrain.wet(ErrandWorld.level(who), this.whereTo);
            who.swimming(true);
            if (!ErrandWorld.send(who, this.whereTo)) {
                this.ended = true;
                this.notSearchTo = ErrandWorld.age(who) + 60;
            } else {
                McFriend.LOGGER.info("Боря: горю — бегу {} {}", this.underRain ? "под дождь" : "в воду", PositionText.format(this.whereTo));
            }
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!who.isOnFire()) {
            McFriend.LOGGER.info("Боря: потушился за {} тиков{}", ErrandWorld.age(who) - this.with, ErrandWorld.wet(who) ? ", в воде" : "");
            this.ended = true;
        } else {
            if (ErrandWorld.age(who) - this.with > 160) {
                McFriend.LOGGER.info("Боря: горю — к {} не добежал за {} с, бросаю", PositionText.format(this.whereTo), 8);
                this.ended = true;
                this.notSearchTo = ErrandWorld.age(who) + 60;
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended || !who.isOnFire();
    }

    @Override
    public void end(BoryaEntity who) {
        who.swimming(false);
        who.stop();
        this.whereTo = null;
        this.found2 = null;
    }
}
