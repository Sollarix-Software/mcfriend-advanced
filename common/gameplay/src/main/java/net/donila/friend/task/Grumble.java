package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

public final class Grumble implements Task {
    static final int RANK = 1;
    private final ErrandWorld.Recipient recipient = new ErrandWorld.Recipient();
    private boolean caughtUp;
    private int sentOffIn;

    @Override
    public String name() {
        return "ворчит на тебя";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return (who.grumblingOnPrep() != null || who.changeDueWait()) && !who.isSleeping();
    }

    @Override
    public void begin(BoryaEntity who) {
        recipient.player = who.grumblingOnPrep();
        who.stop();
    }

    @Override
    public void tick(BoryaEntity who) {
        boolean grumbling = who.grumblingOnPrep() != null || who.changeDueWhomDat() != null;
        if (grumbling) {
            recipient.player = who.grumblingOnPrep() != null ? who.grumblingOnPrep() : who.changeDueWhomDat();
            Gaze.eye3(who, recipient.player);
        }

        if (who.changeDueCaughtUp() && grumbling && !who.mine().cannotBehindByYou()) {
            if (!this.caughtUp || HelpMovement.now(who) - this.sentOffIn >= 10 && ErrandWorld.distanceSquared(ErrandWorld.block(recipient.player), recipient.target) > 2.25) {
                who.hurry(true);
                recipient.target = ErrandWorld.block(recipient.player);
                ErrandWorld.send(who, recipient.target);
                this.caughtUp = true;
                this.sentOffIn = HelpMovement.now(who);
            }
        } else if (this.caughtUp) {
            this.stop(who);
        }
    }

    private void stop(BoryaEntity who) {
        who.hurry(false);
        who.stop();
        this.caughtUp = false;
        recipient.target = null;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.caughtUp) {
            this.stop(who);
        }

        Gaze.release2(who, recipient.player);
        recipient.player = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return who.grumblingOnPrep() == null && !who.changeDueWait();
    }
}
