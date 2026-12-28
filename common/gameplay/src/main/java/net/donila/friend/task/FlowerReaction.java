package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;

abstract class FlowerReaction extends GiftAccess.Thrown {
    static final int RANK = 11;
    static final int LOOK2 = 10;
    static final int TURN_MORE = 12;
    static final int LONG = 200;
    static final int YOU_EVERY = 10;
    static final int NOT_RETURN = 40;
    private Step step2 = Step.LOOK2;
    private int with;
    private final Parcel parcel = new Parcel();
    private int notGoTo;
    private boolean ended;

    @Override
    public String name() {
        return "цветок";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        switch (this.step2) {
            case GO: return "идёт к цветку";
            case LOOK2: return "смотрит на цветок";
            case SAY: return "говорит про цветок";
            default: throw new IllegalStateException(step2.name());
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.flowers().wait2(ErrandWorld.time(who))
            ? Flowers.free(who) && !who.bubble().say()
            : ErrandWorld.age(who) >= this.notGoTo && Follow.standsWithYou(who) && lying(who, false);
    }

    private boolean lying(BoryaEntity who, boolean keep) {
        candidate = who.throwMe(s -> Flowers.kind(s) != null);
        boolean valid = candidate != null && Flowers.kind(stack(candidate)) != null && !who.flowerTrash(candidate)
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
        if (who.flowers().wait2(ErrandWorld.time(who))) {
            this.look2(who);
        } else {
            this.step2 = Step.GO;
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
            case SAY:
                if (this.you != null) {
                    Gaze.eye3(who, this.you);
                }
        }
    }

    private void go2(BoryaEntity who) {
        if (who.flowers().wait2(ErrandWorld.time(who))) {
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
        Flowers.Gift first = who.flowers().first();
        this.step2 = Step.LOOK2;
        this.you = first.offFrom();
        this.takeIn = ErrandWorld.age(who);
        this.lookWith2 = -1;
        display(who, first.what());
        this.hand = whereHand(who);
        who.eyes().look2(this.hand, false);
    }

    private void look3(BoryaEntity who) {
        if (inspected(who, 10)) {
            this.say2(who);
        }
    }

    private void say2(BoryaEntity who) {
        Flowers flowers = who.flowers();
        if (!flowers.wait2(ErrandWorld.time(who))) {
            this.ended = true;
        } else {
            Flowers.Gift original = flowers.first();
            Flowers.Choice choice = flowers.choice(who);
            if (choice == null) {
                this.faceSkin(who, original);
            } else {
                display(who, choice.inHand());
                if (this.you != null) {
                    who.eyes().look2(this.you);
                }

                if (!Remark.say2(who, choice.kind(), this, choice.exists())) {
                    McFriend.LOGGER.info("Боря: цветок, сказать не вышло: {}", choice.kind().getPath());
                    this.faceSkin(who, original);
                } else {
                    flowers.willSay(who, choice);
                    this.step2 = Step.SAY;
                }
            }
        }
    }

    private void faceSkin(BoryaEntity who, Flowers.Gift original) {
        who.flowers().forgets();
        who.eyes().antic(Flowers.faceSkin(original.kind()), 1.5F);
        this.ended = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (this.ended) {
            return true;
        }

        switch (this.step2) {
            case GO: return !who.flowers().wait2(ErrandWorld.time(who))
                && (this.drop == null || !this.drop.isAlive() || ErrandWorld.age(who) - this.with > 200 || this.drop.distanceTo(who) > 12.0);
            case LOOK2: return false;
            case SAY: return !who.bubble().my(this);
            default: throw new IllegalStateException(step2.name());
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.step2 == Step.GO) {
            who.stop();
            Gaze.release2(who, this.drop);
        }

        who.flowers().forgets();
        byTakeFromHand(who);
        release(who);
        this.drop = null;
        candidate = null;
    }

    public static void byTakeFromHand(BoryaEntity who) {
        if (Flower.flower(who)) {
            restore(who, empty());
        }
    }

    private enum Step {
        GO,
        LOOK2,
        SAY;
    }
}
