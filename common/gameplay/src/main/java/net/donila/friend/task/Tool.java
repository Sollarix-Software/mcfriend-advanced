package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;

public final class Tool extends GiftReaction {
    static final int RANK = 11;
    private Tool.Step step2 = Tool.Step.LOOK2;
    private boolean hold2;
    private boolean threw;
    private boolean ended;
    private Tools.Choice choice;

    @Override
    public String name() {
        return "инструмент";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        if (this.step2 == Tool.Step.LOOK2) {
            return "смотрит, что дали";
        } else {
            return this.choice != null && this.choice.hold() ? (this.threw ? "отдал" : "говорит и отдаёт") : "говорит про инструмент";
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        Tools m = who.gear().tool();
        return m.waitHand(who) && (m.free(who) || who.tasks().current() instanceof Tool) && !who.bubble().say();
    }

    @Override
    public void begin(BoryaEntity who) {
        Tools m = who.gear().tool();
        this.step2 = Tool.Step.LOOK2;
        this.ended = false;
        this.threw = false;
        this.choice = null;
        this.you = null;
        this.hand = null;
        this.hold2 = false;
        this.wasLeft = empty();
        Tools.Choice FOR_NOW = m.choice(who, Tools.Mode.HAND);
        if (FOR_NOW != null && FOR_NOW.kind() != null && !FOR_NOW.inHand().isEmpty()) {
            who.stop();
            this.you = FOR_NOW.offFrom();
            this.takeIn = ErrandWorld.age(who);
            this.lookWith2 = -1;
            this.wasLeft = offhand(who);
            display(who, FOR_NOW.inHand());
            this.hold2 = true;
            who.show2(true);
            this.hand = whereHand(who);
            who.eyes().look2(this.hand, false);
        } else {
            m.withoutHand(who, Tools.Mode.WITHOUT_HAND);
            this.ended = true;
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.step2 != Tool.Step.SAY) {
            if (inspected(who, 10)) {
                this.say2(who);
            }
        } else {
            if (this.choice.hold() && !this.threw && (who.bubble().whose() == this && pieceWithHold(who) || !who.bubble().my(this))) {
                this.threw2(who);
            }

            if (this.you != null && (!this.choice.lookOnPrepThing() || this.threw)) {
                Gaze.eye3(who, this.you);
            }
        }
    }

    private void say2(BoryaEntity who) {
        Tools m = who.gear().tool();
        this.choice = m.choice(who, Tools.Mode.HAND);
        if (this.choice == null) {
            this.ended = true;
        } else {
            m.accepted2(who, this.choice, Tools.Mode.HAND);
            if (this.choice.kind() == null) {
                this.threw2(who);
                this.ended = true;
            } else {
                if (!this.choice.inHand().isEmpty() && !same(offhand(who), this.choice.inHand())) {
                    display(who, this.choice.inHand());
                    this.hold2 = true;
                }

                who.show2(true);
                if (this.choice.lookOnPrepThing()) {
                    who.lookForNowSay(this.hand, this);
                } else if (this.you != null) {
                    who.eyes().look2(this.you);
                }

                if (!Remark.say2(who, this.choice.kind(), this, this.choice.mark2())) {
                    this.threw2(who);
                    this.ended = true;
                } else {
                    this.step2 = Tool.Step.SAY;
                }
            }
        }
    }

    private void threw2(BoryaEntity who) {
        this.threw = true;
        this.byTakeFromHand(who);
        if (this.choice != null && !this.choice.back().isEmpty()) {
            swing(who);
            who.gear().tool().threw2(who, this.choice);
        }
    }

    private void byTakeFromHand(BoryaEntity who) {
        if (this.hold2) {
            this.hold2 = false;
            who.show2(false);
            restore(who, this.wasLeft);
            this.wasLeft = empty();
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended || this.step2 == Tool.Step.SAY && !who.bubble().my(this);
    }

    @Override
    public void end(BoryaEntity who) {
        if (!this.threw && this.choice != null) {
            this.threw2(who);
        }

        this.byTakeFromHand(who);
        release(who);
        this.choice = null;
    }

    private enum Step {
        LOOK2,
        SAY;
    }
}
