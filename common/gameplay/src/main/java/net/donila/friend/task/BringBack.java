package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;

public final class BringBack extends GiftReaction {
    static final int RANK = 11;
    static final int WAIT = 60;
    private BringBack.Step step2 = BringBack.Step.LOOK2;
    private boolean threw;
    private boolean ended;

    static boolean may(BoryaEntity who) {
        return Received.may(who) || who.tasks().current() instanceof BringBack;
    }

    @Override
    public String name() {
        return "отдаёт обратно";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.step2 == BringBack.Step.LOOK2 ? "смотрит, что дали" : (this.threw ? "отдал" : "говорит, что не умеет");
    }

    @Override
    public boolean claims(BoryaEntity who) {
        Gear.Back o = who.gear().back();
        if (o == null) {
            return false;
        } else if (ErrandWorld.time(who) - o.whenName() > 60L) {
            who.gear().returnAlongOld(who);
            return false;
        } else {
            return may(who) && !who.bubble().say();
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        Gear.Back o = who.gear().back();
        this.step2 = BringBack.Step.LOOK2;
        this.ended = o == null;
        this.threw = false;
        this.you = null;
        this.hand = null;
        this.wasLeft = empty();
        if (o != null) {
            who.stop();
            this.you = o.offFrom();
            this.takeIn = ErrandWorld.age(who);
            this.lookWith2 = -1;
            this.wasLeft = offhand(who);
            display(who, o.what());
            who.show2(true);
            this.hand = whereHand(who);
            who.eyes().look2(this.hand, false);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.step2 != BringBack.Step.SAY) {
            if (inspected(who, 10)) {
                this.say2(who);
            }
        } else {
            if (!this.threw && (who.bubble().whose() == this && pieceWithHold(who) || !who.bubble().my(this))) {
                this.threw2(who);
            }

            if (this.threw && this.you != null) {
                Gaze.eye3(who, this.you);
            }
        }
    }

    private void say2(BoryaEntity who) {
        Gear.Back o = who.gear().back();
        if (o == null) {
            this.ended = true;
        } else {
            who.lookForNowSay(this.hand, this);
            if (!Remark.say2(who, Gear.notCan(o.what()), this, o.mark2())) {
                this.threw2(who);
                this.ended = true;
            } else {
                this.step2 = BringBack.Step.SAY;
            }
        }
    }

    private void threw2(BoryaEntity who) {
        this.threw = true;
        this.byTakeFromHand(who);
        swing(who);
        who.gear().returnNow(who);
    }

    private void byTakeFromHand(BoryaEntity who) {
        who.show2(false);
        restore(who, this.wasLeft);
        this.wasLeft = empty();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended || this.step2 == BringBack.Step.SAY && this.threw && !who.bubble().my(this);
    }

    @Override
    public void end(BoryaEntity who) {
        if (!this.threw && who.gear().back() != null) {
            this.threw2(who);
        }

        release(who);
    }

    private enum Step {
        LOOK2,
        SAY;
    }
}
