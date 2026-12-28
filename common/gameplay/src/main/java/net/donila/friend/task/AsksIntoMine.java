package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class AsksIntoMine implements Task {
    static final int RANK = 10;
    static final double ALONG_STEPPED_TO = 4.0;
    static final double ALONG_WILL_REACH = 5.0;
    static final double LEAVE = 24.0;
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
    private int behindBackNIn = -1073741824;

    @Override
    public String name() {
        return "просится с тобой в шахту";
    }

    @Override
    public int rank() {
        return 10;
    }

    @Override
    public String doing() {
        return this.makes;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return ErrandWorld.server(who) && who.mine().asked2() && !who.isSleeping() && !who.inFaint() && !who.perished();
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
        this.behindBackNIn = -1073741824;
        this.makes = who.mine().waitAnswer() ? "ждёт ответа" : "идёт к тебе";
        McFriend.LOGGER.info("Боря: ты в шахте без кнопки — {}", who.mine().waitAnswer() ? "жду ответа: «Пошли» или «Нет»" : "иду к тебе, попрошусь с тобой");
    }

    @Override
    public void tick(BoryaEntity who) {
        if (recipient.player == null || !recipient.player.isAlive() || !ErrandWorld.sameLevel(recipient.player, who)) {
            recipient.player = who.nearbyOwner(-1.0);
        }

        if (recipient.player == null) {
            who.mine().notAnswer(who, "тебя нет");
        } else {
            double to = who.distanceTo(recipient.player);
            if (who.mine().waitAnswer()) {
                this.makes = "ждёт ответа";
                if (to > 24.0) {
                    who.mine().notAnswer(who, "не ответил и ушёл дальше 24 блоков");
                } else if (who.mine().waitLong(ErrandWorld.time(who))) {
                    who.mine().keptQuiet(who);
                } else {
                    Gaze.at(who, ErrandWorld.eyes(recipient.player));
                    this.stands2(who);
                }
            } else if (to > 40.0) {
                who.mine().notAnswer(who, "ты ушёл, пока я шёл к тебе");
            } else {
                if (to < this.nearest - 1.0) {
                    this.nearest = to;
                    this.nearestIn = ErrandWorld.age(who);
                }

                boolean cannotReach = ErrandWorld.age(who) - this.nearestIn > 200;
                if (!(to <= 4.0) && !cannotReach && this.sayTo < 0) {
                    if (ErrandWorld.age(who) - this.behindBackNIn >= 20) {
                        this.behindBackNIn = ErrandWorld.age(who);
                        if (Teleport.behindBackN(who, recipient.player, 4.0)) {
                            this.stands2(who);
                            this.nearest = who.distanceTo(recipient.player);
                            this.nearestIn = ErrandWorld.age(who);
                            return;
                        }
                    }

                    this.makes = "идёт к тебе";
                    this.go(who);
                } else {
                    this.stands2(who);
                    Gaze.eye3(who, recipient.player);
                    this.makes = "просится";
                    if (this.sayTo < 0) {
                        this.sayTo = ErrandWorld.age(who) + 40;
                    }

                    boolean willSay = Remark.say2(who, Lines.MINE_ASKED, this);
                    if (willSay || ErrandWorld.age(who) >= this.sayTo) {
                        who.mine().asked();
                        McFriend.LOGGER
                            .info(
                                "Боря: {} — прошусь с тобой в шахту{}, жду ответа колесом",
                                cannotReach && to > 4.0 ? "не дойти до тебя, прошу отсюда" : "подошёл",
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
        return !who.mine().asked2();
    }

    @Override
    public void end(BoryaEntity who) {
        this.stands2(who);
        Gaze.release2(who, recipient.player);
        Task who2 = who.tasks().pushesOut();
        if (who.mine().asked2()
            && (
                who2 instanceof Foe
                    || who2 instanceof Fight
                    || who2 instanceof Fear
                    || who2 instanceof Boom
                    || who2 instanceof Faint
                    || who2 instanceof Fallen
                    || who2 instanceof GoesOut
                    || who2 instanceof Ashore
                    || who2 instanceof WalledIn
            )) {
            who.mine().askedAgain();
            McFriend.LOGGER.info("Боря: просился с тобой — перебили ({}), потом попрошусь снова", who2.name());
        }

        recipient.player = null;
    }
}
