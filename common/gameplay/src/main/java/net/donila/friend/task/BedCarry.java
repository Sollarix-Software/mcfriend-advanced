package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;

public final class BedCarry implements Task {
    static final int RANK = 15;
    static final int GO = 1800;
    static final int ATTEMPTS = 3;
    static final double STEPPED_TO = 1.0;
    static final double FAR = 100.0;
    private final BedShelter canopy = new BedShelter();
    private final BedWorld site = new BedWorld();
    private BedShelter.Place place3;
    private int places = -1;
    static final int SIGHT = 6;
    static final double LOOK = 15.0;
    private boolean search2;
    private boolean ended;
    private int trip = -1;
    private int went;
    private int attempts;

    @Override
    public String name() {
        return "нести кровать";
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public String doing() {
        return this.place3 == null ? "ищет навес" : "к " + PositionText.format(this.place3.head());
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return ErrandWorld.server(who) && who.bed().carry2();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ended = false;
        this.search2 = false;
        this.place3 = null;
        this.places = -1;
        this.trip = -1;
        this.went = 0;
        this.attempts = 0;
        site.bad.clear();
        if (ErrandWorld.server(who)) {
            who.withoutShovel(true);
            who.swimming(true);
            BoryaBed toward = who.bed();
            if (toward.carryIn() != null && toward.carryLook() != null) {
                site.stand = BedWorld.fit(who);
                if (site.stand != null) {
                    double far = toward.takeFromHere() == null ? 0.0 : Math.sqrt(ErrandWorld.distanceSquared(toward.carryIn(), toward.takeFromHere()));
                    go(who, new BedShelter.Place(toward.carryIn(), toward.carryLook(), site.stand, false, far));
                    return;
                }
            }

            this.search(who);
        } else {
            this.ended = true;
        }
    }

    private void search(BoryaEntity who) {
        site.origin = who.bed().takeFromHere();
        if (site.origin == null) {
            site.origin = ErrandWorld.block(who);
        }

        if (ErrandWorld.position(who).distanceTo(ErrandWorld.center(site.origin)) > FAR) {
            this.placedNearby(who, "унесло далеко от старого места");
        } else {
            this.place3 = null;
            this.search2 = true;
            this.canopy.search(who, site.origin, site.bad);
        }
    }

    private void go(BoryaEntity who, BedShelter.Place whereTo) {
        this.place3 = whereTo;
        this.went = 0;
        this.places = -1;
        who.bed().carryIn(whereTo.head(), whereTo.look3());
        if (!ErrandWorld.send(who, whereTo.gettingUp())) {
            this.notSteppedTo(who, "ноги не взяли цель");
        } else {
            this.trip = who.trip();
            McFriend.LOGGER.info("Боря: несу кровать — {}", whereTo.word());
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended && ErrandWorld.server(who)) {
            if (!who.bed().carry2()) {
                this.ended = true;
            } else if (this.search2) {
                this.canopy.tick(who);
                if (this.canopy.place3() != null) {
                    this.search2 = false;
                    this.go(who, this.canopy.place3());
                } else if (this.canopy.no()) {
                    this.search2 = false;
                    this.placedNearby(who, "навеса нет: " + this.canopy.result());
                }
            } else if (this.place3 != null) {
                if (this.places < 0 && !this.steppedTo2(who)) {
                    if (!this.go2(who)) {
                        this.notSteppedTo(
                            who,
                            String.format(Locale.ROOT, "ноги встали в %.1f бл от места", Sleep.bedDistance(who, place3.gettingUp()))
                        );
                    } else {
                        if (++this.went > GO) {
                            who.stop();
                            this.notSteppedTo(who, "за 90 с не дошёл");
                        }
                    }
                } else {
                    if (this.go2(who)) {
                        who.stop();
                    }

                    site.goal = BoryaBed.middle(this.place3.head(), this.place3.look3());
                    Gaze.eye3(who, site.goal);
                    site.gaze = who.eyes().point();
                    if (++this.places >= SIGHT && (Gaze.asideTo(who, site.goal) <= LOOK || this.places >= 30)) {
                        this.setDown2(who);
                    }
                }
            }
        }
    }

    private boolean steppedTo2(BoryaEntity who) {
        double dx = who.getX() - (place3.gettingUp().getX() + 0.5);
        double dz = who.getZ() - (place3.gettingUp().getZ() + 0.5);
        return Math.sqrt(dx * dx + dz * dz) <= STEPPED_TO && Math.abs(who.getY() - place3.gettingUp().getY()) <= STEPPED_TO;
    }

    private void setDown2(BoryaEntity who) {
        BedShelter.Place m = this.place3;
        if (BedWorld.fits(who, m) && BoryaBed.nobody(Sleep.level(who), who, m.head(), m.feet())) {
            double past = Gaze.asideTo(who, BoryaBed.middle(m.head(), m.look3()));
            who.bed().pastSetDown(past);
            McFriend.LOGGER.info(String.format(Locale.ROOT, "Боря: ставлю кровать — взгляд мимо места на %.0f° (поворачивался %d тиков)", past, this.places));
            Gaze.release2(who, site.gaze);
            site.gaze = null;
            BedWorld.swing(who);
            if (!BoryaBed.setDown2(Sleep.level(who), who, who.bed().carry(), m.head(), m.look3())) {
                this.notSteppedTo(who, "не удалось поставить кровать");
                return;
            }
            who.bed().setDown(who, m.head(), "под навес");
            BedWorld.clearCollision(who, m);
            this.ended = true;
        } else {
            this.notSteppedTo(who, "место заняли");
        }
    }

    private void notSteppedTo(BoryaEntity who, String whySo) {
        McFriend.LOGGER.info("Боря: с кроватью до {} не дошёл — {}", this.place3 == null ? "места" : PositionText.format(this.place3.head()), whySo);
        if (this.place3 != null) {
            site.bad.add(this.place3.head());
        }

        this.place3 = null;
        this.places = -1;
        this.trip = -1;
        Gaze.release2(who, site.gaze);
        site.gaze = null;
        if (++this.attempts >= ATTEMPTS) {
            this.placedNearby(who, whySo);
        } else {
            this.search(who);
        }
    }

    private void placedNearby(BoryaEntity who, String whySo) {
        who.bed().placedNearby(who, Sleep.level(who), whySo);
        this.ended = true;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.go2(who)) {
            who.stop();
        }

        this.canopy.throwName2();
        who.withoutShovel(false);
        who.swimming(false);
        this.search2 = false;
        this.place3 = null;
        this.places = -1;
        this.trip = -1;
        Gaze.release2(who, site.gaze);
        site.gaze = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    private boolean go2(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }
}
