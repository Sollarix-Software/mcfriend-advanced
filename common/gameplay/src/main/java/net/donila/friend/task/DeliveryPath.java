package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

public abstract class DeliveryPath<P, V> {
    abstract double distance(V first, V second);
    abstract boolean send(BoryaEntity who, P goal);
    abstract boolean reaim(BoryaEntity who, P goal);

    static final int NOT_OFTEN = 20;
    static final double THING = 1.5;
    static final double YOU = 2.0;
    private int sentOffIn = -1073741824;
    private int trip = -1;
    private V where;

    public void reset() {
        this.sentOffIn = -1073741824;
        this.trip = -1;
        this.where = null;
    }

    public boolean go2(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip && who.goalsMove() != null;
    }

    public boolean timeTo(BoryaEntity who, V goals2, double shift) {
        return HelpMovement.now(who) - this.sentOffIn < 20 ? false : !this.go2(who) || this.where == null || distance(this.where, goals2) > shift;
    }

    public void noteDown(BoryaEntity who) {
        this.sentOffIn = HelpMovement.now(who);
    }

    public void sentOff(BoryaEntity who, V goals2) {
        this.sentOffIn = HelpMovement.now(who);
        this.trip = who.trip();
        this.where = goals2;
    }

    public boolean toward(BoryaEntity who, P whereTo, V goals2, double shift) {
        if (!this.timeTo(who, goals2, shift)) {
            return false;
        }

        boolean iWillGo = send(who, whereTo);
        this.sentOff(who, goals2);
        return iWillGo;
    }

    public void towardYouDat(BoryaEntity who, P whereTo, V you, double shift) {
        if (this.timeTo(who, you, shift)) {
            if (!this.go2(who) || !reaim(who, whereTo)) {
                send(who, whereTo);
            }

            this.sentOff(who, you);
        }
    }
}
