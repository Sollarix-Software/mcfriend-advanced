package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class AsksByNight implements Task {
    static final int RANK = 11;
    static final double ALONG_STEPPED_TO = 4.0;
    static final double NOT_CAUGHT_UP = 40.0;
    static final int NOT_WILL_REACH = 200;
    static final int SAY_TRY = 40;
    private final ErrandWorld.Recipient recipient = new ErrandWorld.Recipient();
    private int trip = -1;

    private int sentOffIn;
    private double nearest;
    private int nearestIn;
    private int sayTo = -1;
    private String makes = "";

    @Override
    public String name() {
        return "просится тренироваться";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.makes;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (ErrandWorld.server(who) && !who.isSleeping() && !who.inFaint() && !who.perished()) {
            AsksHimself self = who.mine().self();
            return self.askedBrawl() || self.timeToBrawl(who);
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        recipient.player = who.nearbyOwner(-1.0);
        this.trip = -1;
        recipient.target = null;
        this.sentOffIn = 0;
        this.nearest = Double.MAX_VALUE;
        this.nearestIn = ErrandWorld.age(who);
        this.sayTo = -1;
        this.makes = "идёт к тебе";
        who.mine().self().beganNights();
        McFriend.LOGGER.info("Боря: стемнело, мы наверху, я без дела — иду к тебе проситься тренироваться драться");
    }

    @Override
    public void tick(BoryaEntity who) {
        AsksHimself self = who.mine().self();
        if (recipient.player == null || !recipient.player.isAlive() || !ErrandWorld.sameLevel(recipient.player, who)) {
            recipient.player = who.nearbyOwner(-1.0);
        }

        if (recipient.player == null) {
            self.notAskedNights(who, "тебя нет");
        } else {
            double to = who.distanceTo(recipient.player);
            if (to > 40.0) {
                self.notAskedNights(who, "ты ушёл, пока я шёл к тебе");
            } else {
                if (to < this.nearest - 1.0) {
                    this.nearest = to;
                    this.nearestIn = ErrandWorld.age(who);
                }

                boolean cannotReach = ErrandWorld.age(who) - this.nearestIn > 200;
                if (!(to <= 4.0) && !cannotReach && this.sayTo < 0) {
                    this.makes = "идёт к тебе";
                    this.go(who);
                } else {
                    this.stands2(who);
                    Gaze.eye3(who, recipient.player);
                    this.makes = "просится";
                    if (this.sayTo < 0) {
                        this.sayTo = ErrandWorld.age(who) + 40;
                    }

                    boolean willSay = Remark.say2(who, Lines.FIGHT_ASKED_NIGHTS, this);
                    if (willSay || ErrandWorld.age(who) >= this.sayTo) {
                        self.askedNights(who);
                        self.notify(who, recipient.player, "fight");
                        McFriend.LOGGER
                            .info(
                                "Боря: {} — прошусь тренироваться драться{}; ответа не жду, этой ночью сам не ложусь и держусь рядом",
                                cannotReach && to > 4.0 ? "не дойти до тебя, говорю отсюда" : "подошёл",
                                willSay ? "" : " (фразу сказать не вышло)"
                            );
                    }
                }
            }
        }
    }

    private void go(BoryaEntity who) {
        recipient.current = ErrandWorld.block(recipient.player);
        boolean go2 = this.trip >= 0 && who.trip() == this.trip;
        if (!go2 || ErrandWorld.age(who) - this.sentOffIn >= 20 && (recipient.target == null || ErrandWorld.distanceSquared(recipient.current, recipient.target) > 2.25)) {
            this.trip = ErrandWorld.send(who, recipient.current) ? who.trip() : -1;
            recipient.target = recipient.current;
            this.sentOffIn = ErrandWorld.age(who);
        }
    }

    private void stands2(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        this.trip = -1;
        recipient.target = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !who.mine().self().askedBrawl();
    }

    @Override
    public void end(BoryaEntity who) {
        this.stands2(who);
        Gaze.release2(who, recipient.player);
        if (who.mine().self().askedBrawl() && who.tasks().pushesOut() != null) {
            who.mine().self().askedNightsAgain();
            McFriend.LOGGER.info("Боря: просился тренироваться — перебили ({}), потом попрошусь снова", who.tasks().pushesOut().name());
        }

        recipient.player = null;
    }
}
