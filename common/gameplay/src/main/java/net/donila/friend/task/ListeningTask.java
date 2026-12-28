package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

abstract class ListeningTask implements Task {
    private final Listens.Target site = new Listens.Target();
    static final int RANK = 11;
    static final int LONG = 120;
    static final int FREEZES = 25;
    static final int LISTEN_OFF_FROM = 20;
    static final int LISTEN_TO = 40;
    private int sayIn;
    private boolean willSay;
    static final double YOU_I_WILL_GO = 0.6;
    static final double BETWEEN = 1.5;
    static final double HUDDLES = 1.2;
    private boolean notAfraid;
    private boolean ended;
    private int with;
    private int youIWillGoIn;
    private int trip = -1;
    private boolean onPrepPlace;

    @Override
    public String name() {
        return "прислушивается";
    }

    @Override
    public String doing() {
        return this.notAfraid ? "встал между тобой и звуком" : "жмётся к тебе";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.tasks().current() == this ? !this.ended : who.underGround().heard(who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        site.mob = who.underGround().takeHeard();
        site.you = Underground.you(who);
        this.with = ErrandWorld.age(who);
        this.ended = site.mob == null || site.you == null;
        this.trip = -1;
        this.onPrepPlace = false;
        this.youIWillGoIn = -1;
        if (!this.ended) {
            who.underGround().listen(who, site.mob);
            who.enemy().lookedAround2(site.mob);
            site.sound = ErrandWorld.eyes(site.mob);
            this.notAfraid = Underground.notAfraid(who, site.mob);
            site.youWhere = ErrandWorld.position(site.you);
            who.stop();
            who.eyes().look2(site.sound, false);
            this.willSay = false;
            this.sayIn = this.with + 20 + IdleWorld.random(who).nextInt(21);
            McFriend.LOGGER
                .info(
                    "Боря: под землёй слышу злого, не вижу — {} в {} бл: {}",
                    new Object[]{
                        ErrandWorld.description(site.mob),
                        String.format(Locale.ROOT, "%.1f", site.mob.distanceTo(who)),
                        this.notAfraid ? "встаю между тобой и звуком" : "жмусь к тебе"
                    }
                );
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.ended && site.you != null) {
            who.eyes().fight(this.notAfraid ? 10 : 15);
            Gaze.at(who, site.sound);
            boolean iWillGo = ErrandWorld.position(site.you).distanceTo(site.youWhere) > 0.6;
            if (iWillGo && this.youIWillGoIn < 0) {
                this.youIWillGoIn = ErrandWorld.age(who);
            }

            if (!this.willSay && (ErrandWorld.age(who) >= this.sayIn || this.youIWillGoIn >= 0 && ErrandWorld.age(who) - this.youIWillGoIn >= 25)) {
                this.willSay = true;
                long early = who.underGround().aboutItKindEarly(who, site.mob);
                boolean said = early < 0L && Underground.sayAboutItAngry(who, site.mob, this, false, this.notAfraid);
                if (said) {
                    who.underGround().aboutItKindWillSay(who, site.mob);
                }

                McFriend.LOGGER
                    .info(
                        "Боря: дослушал — слышно злых, не видных: {}{}",
                        who.enemy().listenUnseen(),
                        said ? "" : (early >= 0L ? ", промолчал: про этот вид говорил " + early + " с назад" : ", промолчал")
                    );
            }

            if (iWillGo) {
                if (ErrandWorld.age(who) - this.youIWillGoIn >= 25) {
                    this.ended = true;
                }
            } else {
                if (this.trip < 0 && !this.onPrepPlace && ErrandWorld.age(who) - this.with >= 10) {
                    site.place = site.find(who, notAfraid);
                    if (site.place != null && !(ErrandWorld.position(who).distanceTo(ErrandWorld.bottom(site.place)) <= 0.8)) {
                        ErrandWorld.send(who, site.place);
                        this.trip = who.trip();
                    } else {
                        this.onPrepPlace = true;
                    }
                }
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended || site.you == null || !site.you.isAlive() || site.mob == null || ErrandWorld.age(who) - this.with > 120 || who.enemy().saw2(site.mob);
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        if (site.sound != null) {
            Gaze.release2(who, site.sound);
        }

        site.mob = null;
        site.you = null;
        this.trip = -1;
    }
}
