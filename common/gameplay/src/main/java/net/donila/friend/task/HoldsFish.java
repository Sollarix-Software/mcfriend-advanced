package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class HoldsFish extends GiftAccess.Thrown {
    static final int RANK = 11;
    static final int LOOK2 = 60;
    static final int LOOK = 40;
    static final int TURN_MORE = 12;
    static final int LONG = 200;
    static final int YOU_EVERY = 10;
    static final int NOT_RETURN = 40;
    static final float PINCH_SECONDS = 12.0F;
    private HoldsFish.Step step2 = HoldsFish.Step.LOOK2;
    private int with;
    private final Parcel parcel = new Parcel();
    private int lookWith;
    private int notGoTo;
    private boolean ended;

    @Override
    public String name() {
        return "рыба";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        switch (this.step2) {
            case GO: return "идёт к рыбе";
            case LOOK2: return "смотрит на рыбу";
            case LOOK: return "держит рыбу, глядит на тебя";
            case SAY: return "«я в деле»";
            default: throw new IllegalStateException(step2.name());
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        return who.fish().existsGift(now2)
            ? Flowers.free(who) && !who.bubble().say()
            : ErrandWorld.age(who) >= this.notGoTo && who.fish().wait2(now2) && Follow.standsWithYou(who) && lying(who, false);
    }

    private boolean lying(BoryaEntity who, boolean keep) {
        candidate = who.throwMe(Fish::fish);
        boolean valid = candidate != null && Fish.fish(stack(candidate)) && !who.flowerTrash(candidate)
            && Pickup.lying(candidate) && !Pickup.tookOut2(who, candidate) && candidate.distanceTo(who) <= Pickup.FAR;
        if (keep) drop = valid ? candidate : null;
        candidate = null;
        return valid;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.with = ErrandWorld.age(who);
        this.ended = false;
        this.you = null;
        this.hand = null;
        this.youWas = null;
        if (who.fish().existsGift(ErrandWorld.time(who))) {
            this.look2(who);
        } else {
            this.step2 = HoldsFish.Step.GO;
            lying(who, true);
            this.parcel.reset();
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        switch (this.step2) {
            case GO:
                this.go2(who);
                break;
            case LOOK2:
                this.look3(who);
                break;
            case LOOK:
                this.look(who);
                break;
            case SAY:
                if (this.you != null) {
                    Gaze.eye3(who, this.you);
                }
        }
    }

    private void go2(BoryaEntity who) {
        if (who.fish().existsGift(ErrandWorld.time(who))) {
            this.look2(who);
        } else if (this.drop != null && this.drop.isAlive()) {
            if (this.youIWillGo(who)) {
                this.notGoTo = ErrandWorld.age(who) + 40;
                this.ended = true;
            } else {
                Gaze.eye3(who, this.drop);
                if (Pickup.tookOut2(who, this.drop)) {
                    who.stop();
                } else {
                    this.parcel.toward(who, ErrandWorld.block(this.drop), location(this.drop), 1.5);
                }
            }
        }
    }

    private boolean youIWillGo(BoryaEntity who) {
        if ((ErrandWorld.age(who) - with) % YOU_EVERY != 0) return false;
        return ownerMoved(drop, 0.5);
    }

    private void look2(BoryaEntity who) {
        who.stop();
        Fish.Gift gift2 = who.fish().gift2();
        this.step2 = HoldsFish.Step.LOOK2;
        this.you = gift2.offFrom();
        this.takeIn = ErrandWorld.age(who);
        this.lookWith2 = -1;
        display(who, gift2.what());
        who.fish().forgets();
        this.hand = whereHand(who);
        who.eyes().look2(this.hand, false);
        who.eyes().antic(3, 12.0F);
        McFriend.LOGGER.info("Боря: держу рыбу, смотрю на неё");
    }

    private void look3(BoryaEntity who) {
        if (inspected(who, 60)) {
            Gaze.release2(who, this.hand);
            if (this.you != null && this.you.isAlive() && sameWorld(who, this.you)) {
                this.step2 = HoldsFish.Step.LOOK;
                this.lookWith = ErrandWorld.age(who);
                who.eyes().look2(this.you);
            } else {
                this.say2(who);
            }
        }
    }

    private void look(BoryaEntity who) {
        Gaze.eye3(who, this.you);
        if (ErrandWorld.age(who) - this.lookWith >= 40) {
            this.say2(who);
        }
    }

    private void say2(BoryaEntity who) {
        if (!Remark.say2(who, Lines.FISH_IN_DOES, this)) {
            McFriend.LOGGER.info("Боря: рыба, «я в деле» сказать не вышло");
            this.ended = true;
        } else {
            McFriend.LOGGER.info("Боря: рыба — «я в деле»");
            this.step2 = HoldsFish.Step.SAY;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (this.ended) {
            return true;
        }

        switch (this.step2) {
            case GO: return !who.fish().existsGift(ErrandWorld.time(who))
                && (this.drop == null || !this.drop.isAlive() || ErrandWorld.age(who) - this.with > 200 || this.drop.distanceTo(who) > 12.0);
            case LOOK2: case LOOK: return false;
            case SAY: return !who.bubble().my(this);
            default: throw new IllegalStateException(step2.name());
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.step2 == HoldsFish.Step.GO) {
            who.stop();
            Gaze.release2(who, this.drop);
        }

        who.fish().forgets();
        if (this.step2 != HoldsFish.Step.GO) {
            who.eyes().extinguish(3);
        }

        byTakeFromHand(who);
        release(who);
        this.drop = null;
        candidate = null;
    }

    public static void byTakeFromHand(BoryaEntity who) {
        if (!offhand(who).isEmpty() && Fish.fish(offhand(who))) {
            restore(who, empty());
        }
    }

    private enum Step {
        GO,
        LOOK2,
        LOOK,
        SAY;
    }
}
