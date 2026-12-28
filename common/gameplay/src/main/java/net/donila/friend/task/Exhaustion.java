package net.donila.friend.task;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

abstract class Exhaustion implements Task {
    private final Faint.Target target = new Faint.Target();
    static final int RANK = 60;
    static final int AFTER_HIT = 200;
    private long wakeUpOffFromHit = -1L;
    private boolean lying;
    private int falls = -1;
    static final int FALLS_LONG = 60;
    private boolean byRun;
    private long awayIn = -1L;
    private long calmWith = -1L;
    static final double THREAT_NEAREST = 12.0;
    static final int AWAY = 14;
    static final int CALM = 60;
    static final double CLOSE = 3.0;
    private Burrow burrow;
    private boolean notHid;

    public static boolean lying(BoryaEntity who) {
        Task active = who.tasks().current();
        return active instanceof Exhaustion && ((Exhaustion)active).lying && !((Exhaustion)active).byRun;
    }

    @Override
    public String name() {
        return "обморок";
    }

    @Override
    public int rank() {
        return 60;
    }

    @Override
    public String doing() {
        return "лежит без сил";
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.faintSaved()) {
            if (who.meters().value("энергия") < 3.0 && who.isAlive() && !who.isSleeping()) {
                return true;
            }

            who.faintSaved(false);
        }

        if (!(who.meters().value("энергия") > 0.0) && !who.isSleeping() && who.isAlive()) {
            return this.wakeUpOffFromHit >= 0L && ErrandWorld.time(who) - this.wakeUpOffFromHit < 200L
                ? false
                : ErrandWorld.wet(who) || Faint.grounded(who) && !Faint.climbing(who);
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        boolean far2 = who.faintSaved();
        who.faintSaved(false);
        this.lying = false;
        this.byRun = false;
        this.calmWith = -1L;
        who.stop();
        if (!far2 && !ErrandWorld.wet(who) && Remark.say2(who, Lines.FALLS, this)) {
            this.falls = 0;
            McFriend.LOGGER.info("Боря: силы кончаются — «падаю»");
        } else {
            this.fallen(who, far2);
        }
    }

    private void fallen(BoryaEntity who, boolean far2) {
        this.falls = -1;
        this.lying = true;
        who.bubble().sleep(true);
        ErrandWorld.lieDown(who);
        if (far2) {
            McFriend.LOGGER.info("Боря: перезашли — лежу в обмороке дальше");
        } else {
            long now2 = ErrandWorld.time(who);
            who.diary().write(now2, "обморок", "упал в обморок", "", 1, this.name(), ErrandWorld.wet(who) ? "кончились силы в воде" : "кончились силы");
            if (ErrandWorld.server(who)) Faint.broadcast(who, ErrandWorld.wet(who) ? "mcfriend.faint.water" : "mcfriend.faint");

            McFriend.LOGGER.info("Боря: ОБМОРОК — силы кончились{}", ErrandWorld.wet(who) ? " в воде" : "");
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.falls >= 0) {
            Faint.stopHorizontal(who);
            if (++this.falls >= 60 || !who.bubble().my(this) || ErrandWorld.wet(who)) {
                this.fallen(who, false);
            }
        } else if (ErrandWorld.server(who)) {
            if (this.lying && !this.byRun && !who.burrowOpens().isEmpty() && who.meters().value("энергия") >= 3.0) {
                Burrow.opens2(who, Faint.world(who), this);
            } else if (this.burrow != null && this.burrow.layDown && this.burrow.step2 != Burrow.Step.LYING) {
                this.burrow.tick(who, Faint.world(who));
                if (!Faint.sleepPose(who)) {
                    ErrandWorld.lieDown(who);
                }
            } else {
                boolean inBurrow = !who.burrowOpens().isEmpty() || this.burrow != null && this.burrow.step2 == Burrow.Step.LYING;
                target.mob = inBurrow || ErrandWorld.age(who) % 10 != 0 && !this.byRun ? null : Faint.threat(who);
                if (this.byRun) {
                    if (this.burrow != null) {
                        this.hid(who);
                    } else {
                        this.runAway(who);
                    }
                } else if (target.mob != null) {
                    this.byRun = true;
                    this.calmWith = -1L;
                    ErrandWorld.stand(who);
                    who.bubble().sleep(false);
                    who.diary().write(ErrandWorld.time(who), "обморок", "встал от угрозы", "", 1, this.name(), ErrandWorld.description(target.mob));
                    if (target.mob.distanceTo(who) >= 3.0 && !this.notHid) {
                        this.burrow = Burrow.found(who, Faint.world(who));
                    }

                    if (this.burrow != null) {
                        McFriend.LOGGER.info("Боря: в обмороке — рядом {}, встаю и прячусь: {}", ErrandWorld.description(target.mob), this.burrow);
                    } else {
                        McFriend.LOGGER.info("Боря: в обмороке — рядом {}, встаю и бегу", ErrandWorld.description(target.mob));
                        this.away(who);
                    }
                } else {
                    if (!Faint.sleepPose(who)) {
                        ErrandWorld.lieDown(who);
                    }

                    Faint.stopHorizontal(who);
                }
            }
        }
    }

    private void hid(BoryaEntity who) {
        if (target.mob != null && target.mob.distanceTo(who) < 2.0 && !this.burrow.layDown) {
            McFriend.LOGGER.info("Боря: прятался — {} настиг, бегу", ErrandWorld.description(target.mob));
            this.burrow = null;
            this.away(who);
        } else if (!this.burrow.tick(who, Faint.world(who))) {
            McFriend.LOGGER.info("Боря: спрятаться не вышло — {}", this.burrow);
            this.burrow = null;
            this.notHid = true;
            who.stop();
        } else {
            if (this.burrow.layDown) {
                this.byRun = false;
                who.runsAway(false);
                who.bubble().sleep(true);
                ErrandWorld.lieDown(who);
            }
        }
    }

    private void runAway(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        if (target.mob != null) {
            this.calmWith = -1L;
            if (now2 - this.awayIn >= 40L) {
                this.away(who);
            }
        } else {
            if (this.calmWith < 0L) {
                this.calmWith = now2;
            }

            if (now2 - this.calmWith >= 60L && (Faint.grounded(who) || ErrandWorld.wet(who))) {
                if (!this.notHid) {
                    this.burrow = Burrow.found(who, Faint.world(who));
                    if (this.burrow != null) {
                        McFriend.LOGGER.info("Боря: отбежал — прячусь: {}", this.burrow);
                        return;
                    }
                }

                this.byRun = false;
                who.runsAway(false);
                who.stop();
                who.bubble().sleep(true);
                ErrandWorld.lieDown(who);
                McFriend.LOGGER.info("Боря: угрозы нет — снова падаю");
            }
        }
    }

    private void away(BoryaEntity who) {
        who.runsAway(true);
        double dx = who.getX() - target.mob.getX();
        double dy = who.getY() - target.mob.getY();
        double dz = who.getZ() - target.mob.getZ();
        double flat = dx * dx + dz * dz;
        if (flat < 1.0E-4) {
            Faint.escapeTo(who, who.getX() + AWAY, who.getZ());
        } else {
            double scale = AWAY / Math.sqrt(flat + dy * dy);
            Faint.escapeTo(who, who.getX() + dx * scale, who.getZ() + dz * scale);
        }
        this.awayIn = ErrandWorld.time(who);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return who.meters().value("энергия") >= 3.0 && who.burrowOpens().isEmpty() || !who.isAlive();
    }

    @Override
    public void end(BoryaEntity who) {
        this.falls = -1;
        this.burrow = null;
        target.mob = null;
        this.notHid = false;
        if (!who.burrowOpens().isEmpty() && ErrandWorld.server(who)) {
            who.burrowOpens().forEach(where -> {
                if (who.ownsBurrowBlock(where) && Faint.remove(who, where)) who.underBack(where);
            });
            who.burrowOpens(List.of());
        }

        if (this.lying) {
            this.lying = false;
            if (this.byRun) {
                this.byRun = false;
                who.runsAway(false);
            }

            ErrandWorld.stand(who);
            who.bubble().sleep(false);
            long now2 = ErrandWorld.time(who);
            boolean SLEPT_WELL = who.meters().value("энергия") >= 3.0;
            if (!SLEPT_WELL) {
                this.wakeUpOffFromHit = now2;
                if (who.isAlive()) {
                    Remark.say2(who, Lines.HIT_DREAM, null, Set.of("в обмороке"));
                }
            }

            if (SLEPT_WELL) {
                Remark.say2(who, Lines.WAKE_UP, null);
            }

            who.diary()
                .write(
                    now2,
                    "обморок",
                    SLEPT_WELL ? "очнулся" : "очнулся от удара",
                    "",
                    1,
                    this.name(),
                    String.format(Locale.ROOT, "энергия %.1f", who.meters().value("энергия"))
                );
            McFriend.LOGGER
                .info("Боря: очнулся{} — энергия {}", SLEPT_WELL ? "" : " раньше времени", String.format(Locale.ROOT, "%.1f", who.meters().value("энергия")));
        }
    }
}
