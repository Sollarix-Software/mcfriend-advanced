package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class AsksForPiece implements Task {
    static final int RANK = 11;
    static final double NEARBY = 8.0;
    static final double ALONG_WILL_REACH = 2.5;
    static final int AFTER = 30;
    private final ErrandWorld.Recipient recipient = new ErrandWorld.Recipient();
    private int notFoodWith = -1;
    private boolean go2;

    private int sentOffIn;

    @Override
    public String name() {
        return "просит кусочек";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.go2 ? "подходит к тебе" : "смотрит, как ты ешь";
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!(ErrandWorld.server(who) && !who.isSleeping() && !who.inFaint() && !who.perished() && !who.angry())) {
            return false;
        } else if (!who.hunger().waitAnswer() && who.hunger().pieceFar() == null) {
            Task now2 = who.tasks().current();
            return now2 != null
                    && !(now2 instanceof NothingToDo)
                    && !(now2 instanceof HomeIdle)
                    && !(now2 instanceof AtEntrance)
                    && !(now2 instanceof Follow)
                ? false
                : Eat.askedWouldPiece(who, Eat.satiety(who)) && wantsPiece(who);
        } else {
            return false;
        }
    }

    private static boolean wantsPiece(BoryaEntity who) {
        return ErrandWorld.eatingInReach(who, who.nearbyOwner(NEARBY));
    }

    @Override
    public void begin(BoryaEntity who) {
        recipient.player = who.nearbyOwner(NEARBY);
        if (!ErrandWorld.eatingInReach(who, recipient.player)) recipient.player = null;
        if (!ErrandWorld.eatingInReach(who, recipient.player)) recipient.player = null;
        this.notFoodWith = -1;
        this.go2 = false;
        recipient.target = null;
        this.sentOffIn = 0;
        if (recipient.player != null) {
            long now2 = ErrandWorld.time(who);
            if (who.hunger().mayPiece(now2) && Remark.say2(who, Lines.FOOD_YOU_FOOD, this)) {
                who.hunger().piece(ErrandWorld.id(recipient.player), now2);
            }

            McFriend.LOGGER.info("Боря: ты ешь, а я голоден и своей еды нет — подхожу, смотрю, прошу кусочек");
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (recipient.player != null && ErrandWorld.server(who)) {
            Gaze.eye3(who, recipient.player);
            if (Eat.youFood(recipient.player)) {
                this.notFoodWith = -1;
            } else if (this.notFoodWith < 0) {
                this.notFoodWith = ErrandWorld.age(who);
            }

            boolean underRoof = who.weather().inSheltered() && ErrandWorld.rainingAbove(recipient.player);
            double to = who.distanceTo(recipient.player);
            if (to > 3.0 && !underRoof) {
                recipient.current = ErrandWorld.block(recipient.player);
                if (!this.go2 || ErrandWorld.age(who) - this.sentOffIn >= 10 && ErrandWorld.distanceSquared(recipient.current, recipient.target) > 2.25) {
                    ErrandWorld.send(who, recipient.current);
                    this.go2 = true;
                    recipient.target = recipient.current;
                    this.sentOffIn = ErrandWorld.age(who);
                }
            } else if (this.go2 && (to <= 2.5 || underRoof)) {
                who.stop();
                this.go2 = false;
                recipient.target = null;
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (recipient.player == null || !recipient.player.isAlive() || recipient.player.isSpectator() || !ErrandWorld.sameLevel(recipient.player, who)) {
            return true;
        } else if (who.hunger().pieceFar() != null || who.hunger().waitAnswer()) {
            return true;
        } else {
            return !(who.distanceTo(recipient.player) > 16.0) && Eat.askedWouldPiece(who, Eat.satiety(who))
                ? this.notFoodWith >= 0 && ErrandWorld.age(who) - this.notFoodWith > 30
                : true;
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.go2) {
            who.stop();
            this.go2 = false;
        }

        Gaze.release2(who, recipient.player);
        recipient.player = null;
        recipient.target = null;
    }
}
