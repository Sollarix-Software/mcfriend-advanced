package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Breaking;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

abstract class WallEscape implements Task {
    private final WalledIn.Site site = new WalledIn.Site();
    static final int RANK = 12;
    static final int FAR = 32;
    static final int OPENS_CELL = 800;
    static final long WAIT = 200L;
    static final long GRUMBLING_TIME_N_IN = 400L;
    static final double TOOK_OUT = 4.0;
    static final float NOT_WITH_BREAKS = 30.0F;
    static final int SEARCH_EXIT = 64;
    static final int STEP_AWAY = 5;
    static final long EXIT_TICK = 400L;
    static final int ROOF_TO = 8;
    static final double STEPPED_TO = 0.6;
    static final double ALONG_RETURN = 25.0;
    static final int GO_AROUND_TO = 4096;
    static final long HOLD_TICK = 2400L;
    private static UUID hold3;
    private static long holdWith;
    private boolean story;
    private final LongOpenHashSet tryName = new LongOpenHashSet();
    private LongOpenHashSet pocketBegan;
    private long bookmarkLookIn;
    private long warnedIn = -1L;
    private final LongOpenHashSet filledIn = new LongOpenHashSet();
    private boolean brokeFilledIn;
    private long leaveWith;
    private Lines.Phrase warned;
    private long finishedSayingIn = -1L;
    static final long SECOND_NOT_EARLY = 100L;
    static final double ANGRY_NEAREST = 16.0;
    static final int LAVA_NEAREST = 2;
    static final long GOODBYE_LONG = 400L;
    private Phase phase = Phase.WAIT;
    private long hurtWas = -1L;
    private long with;
    private long grumblingIn;
    private double made;
    private int swing;
    private int sendIIn;
    private long lookIn;
    private int trip = -1;
    private LongOpenHashSet pocket;
    private boolean lid;

    public static void hold(BoryaEntity who) {
        hold3 = ErrandWorld.id(who);
        holdWith = ErrandWorld.time(who);
    }

    private static boolean hold3(BoryaEntity who) {
        if (!ErrandWorld.id(who).equals(hold3)) {
            return false;
        }

        if (who.enemy().nearest2(who, 16.0) == null
            && ErrandWorld.time(who) - holdWith <= 2400L
            && !Sleep.youLayDown(WalledIn.world(who), who)
            && Placed.of(WalledIn.world(who)).fresh(ErrandWorld.block(who), 32, holdWith + 1L).isEmpty()) {
            return true;
        }

        hold3 = null;
        return false;
    }

    @Override
    public String name() {
        return "замурован";
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public String doing() {
        switch (this.phase) {
            case WAIT: return "ждёт, что откроешь";
            case BREAKS: return "ломает выход";
            case GRUMBLING: return "не сломать, ворчит";
            case EXIT: return "выходит наружу";
            default: return "уходит навсегда";
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!(ErrandWorld.server(who) && !who.isSleeping() && !who.inFaint())) {
            return false;
        } else if (who.walled() == null && !hold3(who)) {
            site.fresh = Placed.of(WalledIn.world(who)).fresh(ErrandWorld.block(who), 32, this.lookIn);
            this.lookIn = ErrandWorld.time(who);
            if (site.fresh.isEmpty()) {
                return false;
            }

            LongOpenHashSet cell2 = WalledIn.closes2(WalledIn.world(who), ErrandWorld.block(who), null);
            if (cell2 == null) {
                return false;
            }

            for (int i = site.fresh.size() - 1; i >= 0; i--) {
                site.block = site.fresh.get(i);
                if (!WalledIn.empty(WalledIn.world(who), site.block, null) && (WalledIn.closes2(WalledIn.world(who), ErrandWorld.block(who), site.block) == null || WalledIn.closesWithTop(WalledIn.world(who), cell2, site.block))) {
                    site.you = WalledIn.nearby(who, site.block);
                    if (!WalledIn.inside(cell2, site.you)) {
                        who.walled(site.block, site.you == null ? null : ErrandWorld.id(site.you));
                        McFriend.LOGGER
                            .info("Боря: замуровал — блок {} закрыл последний выход, я в {}", PositionText.format(site.block), PositionText.format(ErrandWorld.block(who)));
                        return true;
                    }

                    McFriend.LOGGER.info("Боря: блок {} закрыл выход, но ты внутри со мной — укрытие", PositionText.format(site.block));
                }
            }

            return false;
        } else {
            return true;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        long now2 = ErrandWorld.time(who);
        if (!this.story && who.walled() != null && ErrandWorld.server(who)) {
            this.beganStory(who, now2);
        }

        who.stop();
        this.phase = Phase.WAIT;
        this.with = now2;
        site.goals2 = null;
        this.made = 0.0;
        this.trip = -1;
        this.pocket = null;
        this.lid = false;
        if (who.walled() != null && ErrandWorld.server(who)) {
            this.pocket = WalledIn.closes2(WalledIn.world(who), ErrandWorld.block(who), null);
            this.lid = this.pocket != null && WalledIn.closes2(WalledIn.world(who), ErrandWorld.block(who), who.walled()) != null;
        }

        site.broke2 = null;
        site.outward = null;
        if (who.walled() != null && !who.walled().equals(site.willSayBehind)) {
            site.willSayBehind = who.walled();
            this.hurtWas = who.hurtTo();
            who.hurtBehindWall(now2 + 1200L);
            this.grumbling2(who);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) {
            if (this.phase == Phase.LEAVE) {
                this.leave2(who);
            } else if (!this.story || !this.bookmarkNoticed(who)) {
                if (this.phase == Phase.EXIT) {
                    this.exit(who);
                } else if (who.walled() != null) {
                    long now2 = ErrandWorld.time(who);
                    site.you = WalledIn.who2(WalledIn.world(who), who);
                    if (now2 % 10L != 0L || site.you == null || !this.sheltered2(who)) {
                        if (now2 % 10L == 0L && WalledIn.closes2(WalledIn.world(who), ErrandWorld.block(who), null) == null) {
                            this.exitExists(who);
                        } else if (this.lid && site.broke2 == null && WalledIn.empty(WalledIn.world(who), who.walled(), null)) {
                            this.forgave(who);
                            this.diggingOut(who);
                        } else {
                            switch (this.phase) {
                                case WAIT:
                                    if (site.you != null) {
                                        Gaze.eye3(who, site.you);
                                    }

                                    if (now2 - this.with >= 200L) {
                                        who.hurtBehindWall(now2 + 1200L);
                                        if (WalledIn.next(WalledIn.world(who), who) == null && !WalledIn.mayDiggingOut(WalledIn.world(who), who)) {
                                            this.phase = Phase.GRUMBLING;
                                            this.grumblingIn = now2;
                                            McFriend.LOGGER.info("Боря: замуровал — сломать нечего, ворчу");
                                        } else {
                                            this.phase = Phase.BREAKS;
                                            who.grumblingNotLook(Lines.WALLED_BREAKS);
                                            McFriend.LOGGER.info("Боря: замуровал — не открыл, ломаю сам");
                                        }
                                    }
                                    break;
                                case BREAKS:
                                    this.breaks(who);
                                    break;
                                case GRUMBLING:
                                    if (site.you != null) {
                                        Gaze.eye3(who, site.you);
                                    }

                                    if (now2 - this.grumblingIn >= 400L) {
                                        this.grumblingIn = now2;
                                        who.hurtBehindWall(now2 + 1200L);
                                        this.grumbling2(who);
                                    }
                            }
                        }
                    }
                }
            }
        }
    }

    private void grumbling2(BoryaEntity who) {
        if (ErrandWorld.server(who)) {
            site.you = WalledIn.who2(WalledIn.world(who), who);
            if (site.you != null) {
                who.grumbling2(Lines.WALLED_WHY, Set.of(), site.you);
            }
        }
    }

    private void forgave(BoryaEntity who) {
        who.hurtTo(this.hurtWas);
        McFriend.LOGGER.info("Боря: замуровал — ты сам откопал, не злюсь");
    }

    private void exitExists(BoryaEntity who) {
        if (site.broke2 == null) {
            this.forgave(who);
        }

        site.offFrom = site.broke2 != null ? site.broke2 : who.walled();
        site.whereTo = site.offFrom != null && this.pocket != null ? WalledIn.outward(WalledIn.world(who), ErrandWorld.block(who), site.offFrom, this.pocket) : null;
        McFriend.LOGGER.info("Боря: замуровал — выход есть{}", site.whereTo == null ? ", всё" : ", выхожу в " + PositionText.format(site.whereTo));
        this.leave(who);
    }

    private void diggingOut(BoryaEntity who) {
        site.whereTo = WalledIn.up(WalledIn.world(who), ErrandWorld.block(who));
        McFriend.LOGGER.info("Боря: замуровал — выкапываюсь{}", site.whereTo == null ? ", некуда" : " в " + PositionText.format(site.whereTo));
        this.leave(who);
    }

    private void leave(BoryaEntity who) {
        who.walled(null, null);
        site.willSayBehind = null;
        who.eyes().release2();
        who.hurry(false);
        if (site.whereTo != null && ErrandWorld.send(who, site.whereTo)) {
            this.phase = Phase.EXIT;
            site.outward = site.whereTo;
            this.with = ErrandWorld.time(who);
            this.trip = who.trip();
        } else {
            this.endStory("выход есть, идти некуда");
        }
    }

    private void nothingBreaks(BoryaEntity who) {
        if (WalledIn.mayDiggingOut(WalledIn.world(who), who)) {
            this.diggingOut(who);
        } else {
            McFriend.LOGGER.info("Боря: замуровал — сломать нечего, ворчу");
            this.phase = Phase.GRUMBLING;
            this.grumblingIn = ErrandWorld.time(who);
        }
    }

    private void exit(BoryaEntity who) {
        double dx = site.outward.getX() + 0.5 - who.getX();
        double dz = site.outward.getZ() + 0.5 - who.getZ();
        boolean steppedTo2 = dx * dx + dz * dz <= 0.36;
        if (!steppedTo2 && ErrandWorld.time(who) % 10L == 0L) {
            site.fresh = Placed.of(WalledIn.world(who)).fresh(ErrandWorld.block(who), 32, this.with - 20L);
            LongOpenHashSet cell2 = site.fresh.isEmpty() ? null : WalledIn.closes2(WalledIn.world(who), ErrandWorld.block(who), null);
            site.your = cell2 == null ? null : WalledIn.closes(WalledIn.world(who), who, site.fresh);
            if (site.your != null) {
                McFriend.LOGGER.info("Боря: замуровал — выхожу, а ты закрыл проход блоком {}: ломаю его", PositionText.format(site.your));
                this.again(who, cell2);
                return;
            }
        }

        if (steppedTo2 || who.trip() != this.trip || ErrandWorld.time(who) - this.with > 400L) {
            if (who.trip() == this.trip) {
                who.stop();
            }

            this.trip = -1;
            LongOpenHashSet cell2 = steppedTo2 ? null : WalledIn.closes2(WalledIn.world(who), ErrandWorld.block(who), null);
            if (cell2 != null) {
                McFriend.LOGGER.info("Боря: замуровал — встал в {}, а выхода нет: не вышел, ломаю дальше", PositionText.format(ErrandWorld.block(who)));
                site.your = null;
                this.again(who, cell2);
                return;
            }

            McFriend.LOGGER.info("Боря: замуровал — вышел, я в {}", PositionText.format(ErrandWorld.block(who)));
            this.phase = Phase.WAIT;
            this.endStory("вышел");
        }
    }

    private void again(BoryaEntity who, LongOpenHashSet cell2) {
        if (who.trip() == this.trip) {
            who.stop();
        }

        this.trip = -1;
        site.you = WalledIn.nearby(who);
        who.walled(site.your != null ? site.your : ErrandWorld.block(who), site.you == null ? null : ErrandWorld.id(site.you));
        this.pocket = cell2;
        this.lid = false;
        site.goals2 = null;
        this.phase = Phase.BREAKS;
    }

    private void breaks(BoryaEntity who) {
        if (site.goals2 == null || WalledIn.world(who).getBlockState(site.goals2).isAir()) {
            LongOpenHashSet cell2 = WalledIn.closes2(WalledIn.world(who), ErrandWorld.block(who), null);
            if (cell2 == null) {
                this.exitExists(who);
                return;
            }

            this.pocket = cell2;
            site.goals2 = WalledIn.next(WalledIn.world(who), who);
            this.made = 0.0;
            if (site.goals2 == null) {
                this.nothingBreaks(who);
                return;
            }

            McFriend.LOGGER.info("Боря: замуровал — ломаю {}", PositionText.format(site.goals2));
        }

        site.where = site.goals2;
        site.state = WalledIn.world(who).getBlockState(site.where);
        site.center = ErrandWorld.center(site.where);
        if (ErrandWorld.eyes(who).distanceTo(site.center) > 4.0) {
            if (who.trip() != this.trip && ErrandWorld.age(who) - this.sendIIn >= 40) {
                site.nearest = WalledIn.alongNearest(WalledIn.world(who), who, site.where);
                if (site.nearest.equals(ErrandWorld.block(who))) {
                    site.goals2 = null;
                    this.nothingBreaks(who);
                    return;
                }

                this.sendIIn = ErrandWorld.age(who);
                who.eyes().release2();
                who.hurry(true);
                ErrandWorld.send(who, site.nearest);
                this.trip = who.trip();
            }
        } else {
            if (who.trip() == this.trip) {
                who.stop();
            }

            this.trip = -1;
            Gaze.eye3(who, site.center);
            double asideX = site.center.x - who.getX();
            double asideZ = site.center.z - who.getZ();
            if (!(asideX * asideX + asideZ * asideZ > 1.0) || !(Gaze.asideTo(who, site.center) > 25.0)) {
                if (this.swing++ % 5 == 0) {
                    WalledIn.strike(who, site);
                }

                this.made = this.made + 1.0 / Math.max(1.0, Breaking.ticks(WalledIn.world(who), site.where, site.state, who));
                WalledIn.progress(who, site.where, Math.min(9, (int)(this.made * 10.0)));
                if (this.made >= 1.0) {
                    WalledIn.progress(who, site.where, -1);
                    WalledIn.destroy(who, site.where);
                    site.broke2 = site.where;
                    site.goals2 = null;
                    this.tryName.add(site.where.asLong());
                    if (this.filledIn.contains(site.where.asLong())) {
                        this.brokeFilledIn = true;
                        McFriend.LOGGER.info("Боря: замуровал — снова сломал то, что ты заложил после предупреждения");
                    }
                }
            }
        }
    }

    private void beganStory(BoryaEntity who, long now2) {
        this.story = true;
        this.tryName.clear();
        this.filledIn.clear();
        this.warnedIn = -1L;
        this.warned = null;
        this.finishedSayingIn = -1L;
        this.brokeFilledIn = false;
        this.pocketBegan = WalledIn.closes2(WalledIn.world(who), ErrandWorld.block(who), null);
        this.bookmarkLookIn = now2;
        McFriend.LOGGER.info("Боря: замуровал — история со стеной началась");
    }

    private void endStory(String whySo) {
        if (this.story) {
            McFriend.LOGGER.info("Боря: замуровал — история со стеной кончилась ({}), предупреждение забыто", whySo);
        }

        this.story = false;
        this.tryName.clear();
        this.filledIn.clear();
        this.warnedIn = -1L;
        this.warned = null;
        this.finishedSayingIn = -1L;
        this.brokeFilledIn = false;
        this.pocketBegan = null;
    }

    private boolean sheltered2(BoryaEntity who) {
        LongOpenHashSet cell2 = WalledIn.closes2(WalledIn.world(who), ErrandWorld.block(who), null);
        if (!WalledIn.inside(cell2, site.you)) {
            return false;
        }

        McFriend.LOGGER.info("Боря: замуровал — ты запрыгнул ко мне: укрытие, не злюсь");
        if (site.goals2 != null) {
            WalledIn.progress(who, site.goals2, -1);
            site.goals2 = null;
        }

        who.hurtTo(this.hurtWas);
        who.walled(null, null);
        site.willSayBehind = null;
        this.phase = Phase.WAIT;
        this.endStory("укрытие");
        Remark.say2(who, Lines.WALLED_SHELTERED, null);
        Gaze.eye3(who, site.you);
        return true;
    }

    private boolean inPassageWay() {
        long toward = site.where.asLong();
        if (this.tryName.contains(toward)) {
            return true;
        }

        if (this.pocketBegan != null && this.pocketBegan.contains(toward)) {
            return false;
        }

        return WalledIn.adjacent(this.tryName, site.where);
    }

    private boolean bookmarkNoticed(BoryaEntity who) {
        if (ErrandWorld.time(who) % 5L != 0L) {
            return false;
        }

        long now2 = ErrandWorld.time(who);
        if (this.warnedIn >= 0L && this.finishedSayingIn < 0L && who.bubble().phraseNow() != this.warned) {
            this.finishedSayingIn = now2;
            McFriend.LOGGER.info("Боря: замуровал — договорил предупреждение: дальше заклад в счёт");
        }

        site.fresh = Placed.of(WalledIn.world(who)).fresh(ErrandWorld.block(who), 32, this.bookmarkLookIn);
        this.bookmarkLookIn = now2;

        for (int i = 0; i < site.fresh.size(); i++) {
            site.where = site.fresh.get(i);
            if (!WalledIn.empty(WalledIn.world(who), site.where, null) && this.inPassageWay()) {
                site.you = WalledIn.nearby(who, site.where);
                LongOpenHashSet cell2 = WalledIn.closes2(WalledIn.world(who), ErrandWorld.block(who), null);
                if (WalledIn.inside(cell2, site.you)) {
                    McFriend.LOGGER.info("Боря: заклад {} — ты внутри со мной, укрытие, не в счёт", PositionText.format(site.where));
                } else if (WalledIn.angryNearby(who, site.you)) {
                    McFriend.LOGGER.info("Боря: заклад {} — рядом злой, ты мог закрывать от него, не в счёт", PositionText.format(site.where));
                } else if (WalledIn.lavaBy(WalledIn.world(who), site.where)) {
                    McFriend.LOGGER.info("Боря: заклад {} — у прохода лава или огонь, не в счёт", PositionText.format(site.where));
                } else if (this.warnedIn < 0L) {
                    this.warnedIn = now2;
                    this.filledIn.add(site.where.asLong());
                    this.brokeFilledIn = false;
                    McFriend.LOGGER.info("Боря: заклад {} — ты заложил мой проход, предупреждаю", PositionText.format(site.where));
                    Departure.warned2(who, site.you);
                    this.warned = who.bubble().phraseNow();
                    this.finishedSayingIn = this.warned == null ? now2 : -1L;
                } else {
                    if (this.finishedSayingIn >= 0L && now2 - this.warnedIn >= 100L && this.brokeFilledIn) {
                        this.leave3(who);
                        return true;
                    }

                    this.filledIn.add(site.where.asLong());
                    McFriend.LOGGER
                        .info(
                            "Боря: заклад {} — {}",
                            PositionText.format(site.where),
                            this.finishedSayingIn < 0L
                                ? "ещё говорю предупреждение, за тот же раз"
                                : (now2 - this.warnedIn < 100L ? "одним махом с прошлым, одно предупреждение" : "заложенное ещё не сломал, не в счёт")
                        );
                }
            }
        }

        return false;
    }

    private void leave3(BoryaEntity who) {
        McFriend.LOGGER.info("Боря: ты снова заложил мой проход после предупреждения — ухожу навсегда");
        if (site.goals2 != null) {
            WalledIn.progress(who, site.goals2, -1);
            site.goals2 = null;
        }

        if (who.trip() == this.trip) {
            who.stop();
        }

        who.stop();
        this.trip = -1;
        this.phase = Phase.LEAVE;
        this.leaveWith = ErrandWorld.time(who);
        site.leaveWhomDat = site.you;
        Departure.sayGoodbye(who, site.you);
    }

    private void leave2(BoryaEntity who) {
        if (site.leaveWhomDat != null && site.leaveWhomDat.isAlive()) {
            Gaze.eye3(who, site.leaveWhomDat);
        }

        long pastTense = ErrandWorld.time(who) - this.leaveWith;
        if (pastTense > 10L && !who.bubble().say() || pastTense > 400L) {
            this.endStory("ушёл навсегда");
            Departure.leave(who, WalledIn.world(who));
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.phase == Phase.LEAVE && ErrandWorld.server(who) && !WalledIn.removed(who)) {
            this.endStory("ушёл навсегда");
            Departure.leave(who, WalledIn.world(who));
        }

        if (ErrandWorld.server(who) && site.goals2 != null) {
            WalledIn.progress(who, site.goals2, -1);
        }

        site.goals2 = null;
        if (who.trip() == this.trip) {
            who.stop();
        }

        this.trip = -1;
        this.phase = Phase.WAIT;
        who.hurry(false);
        who.eyes().release2();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return who.walled() == null
            && this.phase != Phase.EXIT
            && this.phase != Phase.LEAVE
            && !(ErrandWorld.server(who) && hold3(who));
    }

    private enum Phase {
        WAIT,
        BREAKS,
        GRUMBLING,
        EXIT,
        LEAVE;
    }
}
