package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

public final class GivesOre implements Task {
    static final int RANK = 11;
    static final double NEAREST = 2.5;
    static final int LONG = 300;
    private final ErrandWorld.Recipient recipient = new ErrandWorld.Recipient();
    private int with;
    private final Parcel parcel = new Parcel();
    private int trip = -1;
    private boolean ended;

    @Override
    public String name() {
        return "отдаёт твою руду";
    }

    @Override
    public String doing() {
        return "несёт тебе руду";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.tasks().current() == this ? !this.ended : who.underGround().timeToFromGive(who) && Underground.free(who);
    }

    @Override
    public void begin(BoryaEntity who) {
        recipient.player = Underground.youForOre(who);
        this.with = HelpMovement.now(who);
        this.parcel.reset();
        this.trip = -1;
        this.ended = recipient.player == null;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended && recipient.player != null) {
            if (who.distanceTo(recipient.player) <= 2.5) {
                who.stop();
                Gaze.at(who, ErrandWorld.eyes(recipient.player));
                who.underGround().fromGive(who, recipient.player);
                this.ended = true;
            } else {
                if (this.parcel.timeTo(who, ErrandWorld.position(recipient.player), 2.0)) {
                    recipient.target = ErrandWorld.near(who, recipient.player, 1, 2, 2, 2);
                    this.parcel.towardYouDat(who, recipient.target != null ? recipient.target : ErrandWorld.block(recipient.player), ErrandWorld.position(recipient.player), 2.0);
                    this.trip = who.trip();
                }
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended || recipient.player == null || !recipient.player.isAlive() || HelpMovement.now(who) - this.with > 300;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        Gaze.release2(who, recipient.player != null ? ErrandWorld.eyes(recipient.player) : null);
        recipient.player = null;
        recipient.target = null;
        this.trip = -1;
    }
}
