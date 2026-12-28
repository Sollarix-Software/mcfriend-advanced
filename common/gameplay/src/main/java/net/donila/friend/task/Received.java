package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;

public final class Received extends GiftReaction {
    static final int RANK = 11;
    static final int LOOK2 = 10;
    static final int TURN_MORE = 12;
    static final int WAIT = 60;
    private Received.Step step2 = Received.Step.LOOK2;
    private boolean ended;

    static boolean may(BoryaEntity who) {
        return Flowers.free(who) || Follow.selfStands(who) || who.tasks().current() instanceof Wood || who.tasks().current() instanceof Received;
    }

    @Override
    public String name() {
        return "получил";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.step2 == Received.Step.LOOK2 ? "смотрит, что дали" : "говорит спасибо";
    }

    @Override
    public boolean claims(BoryaEntity who) {
        Gear.ReceivedStack far2 = who.gear().received();
        if (far2 == null) {
            return false;
        } else if (ErrandWorld.time(who) - far2.whenName() > 60L) {
            who.gear().forgetsReceived();
            who.answer2(far2.kind(), far2.offFrom(), far2.mark2());
            return false;
        } else {
            return may(who) && !who.bubble().say();
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        Gear.ReceivedStack far2 = who.gear().received();
        this.step2 = Received.Step.LOOK2;
        this.ended = far2 == null;
        this.you = null;
        this.hand = null;
        if (far2 != null) {
            who.stop();
            this.you = far2.offFrom();
            this.takeIn = ErrandWorld.age(who);
            this.lookWith2 = -1;
            display(who, far2.what());
            this.hand = whereHand(who);
            who.eyes().look2(this.hand, false);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.step2 == Received.Step.SAY) {
            if (this.you != null) {
                Gaze.eye3(who, this.you);
            }
        } else {
            if (inspected(who, 10)) {
                this.say2(who);
            }
        }
    }

    private void say2(BoryaEntity who) {
        Gear.ReceivedStack far2 = who.gear().received();
        who.gear().forgetsReceived();
        if (far2 == null) {
            this.ended = true;
        } else {
            if (this.you != null) {
                who.eyes().look2(this.you);
            }

            if (!Remark.say2(who, far2.kind(), this, far2.mark2())) {
                this.ended = true;
            } else {
                this.step2 = Received.Step.SAY;
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended || this.step2 == Received.Step.SAY && !who.bubble().my(this);
    }

    @Override
    public void end(BoryaEntity who) {
        byTakeFromHand(who);
        release(who);
    }

    public static void byTakeFromHand(BoryaEntity who) {
        if (tool(offhand(who)) || Tools.genus(offhand(who)) != null) {
            restore(who, empty());
        }
    }

    private enum Step {
        LOOK2,
        SAY;
    }
}
