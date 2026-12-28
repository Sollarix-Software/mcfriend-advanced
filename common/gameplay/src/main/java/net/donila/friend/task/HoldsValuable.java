package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;

public final class HoldsValuable extends GiftReaction {
    static final int RANK = 11;
    private HoldsValuable.Step step2 = HoldsValuable.Step.LOOK2;
    private Valuables.Gift gift2;
    private boolean hold2;
    private boolean ended;

    @Override
    public String name() {
        return "ценное";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.step2 == HoldsValuable.Step.LOOK2 ? "смотрит, что дали" : "говорит про ценное";
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.tasks().current() instanceof HoldsValuable
            ? true
            : (Flowers.free(who) || Follow.selfStands(who)) && !who.bubble().say() && who.valuable().first(who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.step2 = HoldsValuable.Step.LOOK2;
        this.ended = false;
        this.hold2 = false;
        this.wasLeft = empty();
        this.gift2 = who.valuable().first(who);
        if (this.gift2 == null) {
            this.ended = true;
        } else {
            who.stop();
            this.you = this.gift2.offFrom();
            this.takeIn = ErrandWorld.age(who);
            this.lookWith2 = -1;
            this.wasLeft = offhand(who);
            display(who, this.gift2.thing2());
            this.hold2 = true;
            who.show2(true);
            this.hand = whereHand(who);
            who.eyes().look2(this.hand, false);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended) {
            if (this.step2 == HoldsValuable.Step.SAY) {
                if (this.you != null) {
                    Gaze.eye3(who, this.you);
                }
            } else {
                if (inspected(who, 10)) {
                    if (this.you != null) {
                        who.eyes().look2(this.you);
                    }

                    Valuables ts = who.valuable();
                    if (!Remark.say2(who, Valuables.kind(this.gift2), this, Valuables.mark2(this.gift2), Valuables.mark2(this.gift2))) {
                        ts.forgets(this.gift2);
                        this.ended = true;
                    } else {
                        ts.willSay(this.gift2, ErrandWorld.time(who));
                        this.step2 = HoldsValuable.Step.SAY;
                    }
                }
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended || this.step2 == HoldsValuable.Step.SAY && !who.bubble().my(this);
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.hold2) {
            this.hold2 = false;
            who.show2(false);
            restore(who, this.wasLeft);
            this.wasLeft = empty();
        }

        release(who);
        this.gift2 = null;
    }

    private enum Step {
        LOOK2,
        SAY;
    }
}
