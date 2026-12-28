package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

public final class Pickup extends DropAccess implements Task {
    static final int RANK = 3;
    static final double FAR = 8.0;
    static final int LONG = 200;
    static final int RESEND = 20;
    private int with;
    private int sentOffIn;
    private boolean willReachFor;

    @Override
    public String name() {
        return "поднимает, что ты бросил";
    }

    @Override
    public int rank() {
        return 3;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.hasBagOverflow()) return false;
        return java.util.Optional.ofNullable(who.throwMe()).filter(e -> available(who, e) && lying(e)
            && !tookOut2(who, e) && e.distanceTo(who) <= FAR && !who.isSleeping() && !who.flowerTrash(e)).isPresent();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.what = who.throwMe();
        this.with = ErrandWorld.age(who);
        this.sentOffIn = -1073741824;
        this.willReachFor = false;
        this.whereTo = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.what != null && this.what.isAlive()) {
            Gaze.eye3(who, this.what);
            if (tookOut2(who, this.what)) {
                if (!this.willReachFor) {
                    this.willReachFor = true;
                    McFriend.LOGGER.info("Боря: дотянулся до {} — жду, когда можно поднять", HouseholdAccess.name(this.what));
                }

                who.stop();
            } else {
                if (ErrandWorld.age(who) - this.sentOffIn >= 20
                    && (who.goalsMove() == null || this.whereTo == null || distance(this.what, this.whereTo) > 2.25)) {
                    this.whereTo = ErrandWorld.block(this.what);
                    boolean iWillGo = ErrandWorld.send(who, this.whereTo);
                    this.sentOffIn = ErrandWorld.age(who);
                    McFriend.LOGGER
                        .info(
                            "Боря: иду за {}, до неё {} бл{}",
                            new Object[]{
                                HouseholdAccess.name(this.what),
                                String.format(Locale.ROOT, "%.1f", this.what.distanceTo(who)),
                                iWillGo ? "" : " — ноги не пошли"
                            }
                        );
                }
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        Gaze.release2(who, this.what);
        if (this.what != null && this.what.isAlive() && ErrandWorld.age(who) - this.with > 200) {
            McFriend.LOGGER
                .info(
                    "Боря: за {} не дошёл за 10 с (до неё {} бл{}), бросаю",
                    new Object[]{
                        HouseholdAccess.name(this.what),
                        String.format(Locale.ROOT, "%.1f", this.what.distanceTo(who)),
                        this.willReachFor ? ", дотягивался" : ""
                    }
                );
            who.throwName2().cannotReach(this.what);
        }

        this.what = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.what == null || !this.what.isAlive() || ErrandWorld.age(who) - this.with > 200 || this.what.distanceTo(who) > 12.0;
    }

    @Override
    public String doing() {
        return "идёт за вещью";
    }

}
