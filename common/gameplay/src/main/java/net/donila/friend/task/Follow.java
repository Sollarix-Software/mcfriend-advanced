package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Appearance;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.wood.Request;

final class Follow extends FollowWorld {
    static final int RANK = 10;
    static final int INNER = 2;
    static final int OUTER = 4;
    static final double CLOSE = 4.5;
    static final double REAIM = 3.0;
    static final int CHECK = 10;
    static final int GIVE_UP = 1200;
    static final double MINUTE_NEAREST = 30.0;
    static final int REST = 40;
    static final int NOT_STEPPED_TO = 3;
    static final int REST_LONG = 200;
    static final int DOWN = 4;
    static final int UP = 3;
    static final int ALONG_LOOK_OFF_FROM = 100;
    static final int ALONG_LOOK_TO = 240;
    static final int LOOK_OFF_FROM = 30;
    static final int LOOK_TO = 60;
    static final int NOTICED = 40;
    static final double RUN_FAR = 6.0;
    static final int WATCHED_UNTIL = 20;
    static final double LAGGED_FAR = 20.0;
    static final int LAGGED_TICK = 60;
    static final long LAGGED_REMEMBERS = 6000L;
    static final double YOU_GO = 0.5;
    static final int YOU_WENT_RECENTLY = 20;
    static final int LOOK = 20;
    static final int NOT_WILL_REACH_TICK = 300;
    static final double NOT_WILL_REACH_SHIFT = 3.0;
    static final int NOT_WILL_REACH_LOOK = 20;
    private long notWillReachWith = -1L;
    private boolean notWillReachSurely;
    private boolean byYourFeet;

    private boolean caughtUp;
    private int trip = -1;
    private int walked;
    private double minuteFar = -1.0;
    private int rest;
    private int notSteppedTo;
    private int nextCheck;
    private final Survey inspects = new Survey();
    private int alongLook;
    private int lookTo;
    private boolean onPrepGazeWillSay;
    private boolean walking;
    private long laggedWith = -1L;
    private int youWentTick = -1000;
    private int lookTo2;
    static final double LEASH_FIRST_BOTTOM = 16.0;
    static final double LEASH_TRAINING = 8.0;
    static final long RELEASE_TICK = 600L;
    static final double RELEASE_FAR = 32.0;
    static final int RELEASE_DOWN = 5;
    private boolean asked3;
    private int askedTick = -1000;
    static final double TUNNEL_FAR = 16.0;
    static final double GO_ON_PREP_HIM = 2.0;
    static final int AHEAD = 3;
    static final int TUNNEL_RING_SHAPE = 3;
    static final double TUNNEL_NEAREST = 3.5;
    static final int GO_ON_PREP_HIM_STEP = 2;
    static final int ASIDE_FAR = 4;
    static final int FROM_THE_SIDE_LONG = 60;
    private int fromTheSideTo;
    private int youWasTick;
    private int backTo;
    private int backIn;
    private final LongArrayList youBreaks2 = new LongArrayList();
    static final int DIG_BREAKS = 3;
    static final int DIG_BEHIND = 200;
    static final double WIDTH_NEAREST = 7.0;
    static final int WIDTH_OFF_FROM = 4;
    static final int WIDTH_TO = 6;
    private boolean underGround;
    private int aheadTo;
    private boolean youOnPrepWater;
    private boolean saw2 = true;
    private int sawCheck = -1000;
    static final int SAW_TIME_N_IN = 10;
    private long notNearbyWith = -1L;
    private int nextLook;

    static boolean onPrepMove(BoryaEntity who) {
        Task active = who.tasks().current();
        if (!(active instanceof Follow)) return false;
        Follow task2 = (Follow)active;
        return !task2.caughtUp && (task2.walking && task2.mine(who) || ErrandWorld.age(who) - task2.youWentTick <= 20);
    }

    static boolean standsWithYou(BoryaEntity who) {
        Task active = who.tasks().current();
        if (!(active instanceof Follow)) return false;
        Follow task2 = (Follow)active;
        return !task2.caughtUp && !onPrepMove(who);
    }

    static boolean selfStands(BoryaEntity who) {
        Task active = who.tasks().current();
        if (!(active instanceof Follow)) return false;
        Follow task2 = (Follow)active;
        return !task2.caughtUp && (!task2.walking || !task2.mine(who));
    }

    @Override
    public String name() {
        return "ходить за мной";
    }

    @Override
    public int rank() {
        return 10;
    }

    boolean standsNearby(BoryaEntity who) {
        if (this.leadInTunnel(who)) {
            return false;
        } else {
            return !this.walking && !this.caughtUp ? true : !this.caughtUp && this.player != null && who.distanceTo(this.player) <= 4.5;
        }
    }

    @Override
    public String doing() {
        if (this.rest > 0) {
            return "пережидает";
        } else if (this.caughtUp) {
            return "догоняет тебя";
        } else {
            return this.walking ? "идёт за тобой" : "рядом";
        }
    }

    private boolean behindByYou(BoryaEntity who) {
        if (who.switched("ходить за мной")) {
            return true;
        }

        if (who.inPathHome()) {
            return false;
        }

        if (this.inTunnel(who) && !firewoodAlongRequestWord(who) && !(who.tasks().current() instanceof DigsStone)) {
            return true;
        }

        if (ErrandWorld.age(who) - this.askedTick >= 20) {
            this.askedTick = ErrandWorld.age(who);
            this.asked3 = Tiredness.rested(who) && !Sleep.existsWhereLieDown(who);
        }

        return this.asked3;
    }

    private static boolean firewoodAlongRequestWord(BoryaEntity who) {
        Request r2 = who.firewood();
        return r2 != null && (r2.go2() || Wood.givingNow(who));
    }

    private boolean inTunnel(BoryaEntity who) {
        return this.player != null && who.cramped() && who.distanceTo(this.player) <= 16.0;
    }

    public boolean leadInTunnel(BoryaEntity who) {
        return ErrandWorld.age(who) < this.aheadTo && this.walking;
    }

    private boolean aheadInTunnel(BoryaEntity who) {
        if (!this.inTunnel(who)) {
            this.youWasInTunnel = null;
            this.aheadTo = 0;
            this.fromTheSide = null;
            return false;
        }
        int now = ErrandWorld.age(who);
        boolean leads = this.leadInTunnel(who) && this.mine(who);
        if (this.youWasInTunnel != null && now - this.youWasTick < 5) return leads;

        Tunnel route = new Tunnel();
        route.you = ErrandWorld.position(this.player);
        route.previous = this.youWasInTunnel;
        this.youWasInTunnel = route.you;
        this.youWasTick = now;
        if (route.previous == null || this.walking && !leads) return leads;

        if (leads && this.fromTheSide != null) {
            if (ErrandWorld.position(who).distanceTo(ErrandWorld.bottom(this.fromTheSide)) > 0.7 && now < this.fromTheSideTo) {
                this.aheadTo = now + 40;
                return true;
            }
            McFriend.LOGGER.info("Боря: в тоннеле встал сбоку, {} — пропускаю тебя", PositionText.format(this.fromTheSide));
            this.fromTheSide = null;
            return stopLeading(who);
        }

        route.towardHim = ErrandWorld.position(who).subtract(route.you).multiply(1.0, 0.0, 1.0);
        route.step = route.you.subtract(route.previous).multiply(1.0, 0.0, 1.0);
        boolean moving = route.step.length() >= 0.2;
        boolean away = moving && route.towardHim.length() > 0.001 && dot(route.step.normalize(), route.towardHim.normalize()) < -0.3;
        if (leads && (!moving || away)) {
            McFriend.LOGGER.info("Боря: в тоннеле ты встал — встал и я");
            return stopLeading(who);
        }
        if (!moving || dot(route.step, route.towardHim) <= 0.0 || route.towardHim.length() > CLOSE) return leads;
        if (leads && this.aim != null && ErrandWorld.position(who).distanceTo(ErrandWorld.bottom(this.aim)) > 1.5) {
            this.aheadTo = now + 40;
            return true;
        }
        double height = ErrandWorld.height(who);
        route.start = AlongTunnel.cell(ErrandWorld.level(who), ErrandWorld.block(player), height);
        route.here = AlongTunnel.cell(ErrandWorld.level(who), ErrandWorld.block(who), height);
        if (route.start == null || route.here == null) return leads;
        AlongTunnel road = AlongTunnel.offFrom(ErrandWorld.level(who), route.start, route.here, height);
        int distance = road == null ? -1 : road.step2(route.here);
        if (distance < 0 || distance > (leads ? TUNNEL_RING_SHAPE : GO_ON_PREP_HIM_STEP)) return leads;

        route.path = road.pathPast(route.step);
        int index = route.path.indexOf(route.here);
        if (index < 0 || index >= route.path.size() - 1) {
            if (leads) return stopLeading(who);
            this.aheadTo = 0;
            return false;
        }
        route.side = road.fromTheSide(route.path, index, ASIDE_FAR);
        route.goal = route.side != null ? route.side : route.path.get(Math.min(index + AHEAD, route.path.size() - 1));
        if (route.side != null) {
            McFriend.LOGGER.info("Боря: в тоннеле ты идёшь на меня — отхожу в сторону, {}, пропущу тебя", PositionText.format(route.side));
        } else if (!leads) {
            McFriend.LOGGER.info("Боря: в тоннеле ты идёшь на меня — иду к выходу первым, {}", PositionText.format(route.goal));
        }
        who.hurry(false);
        ErrandWorld.send(who, route.goal);
        this.aim = route.goal;
        this.aimedFrom = route.you;
        started(who);
        this.aheadTo = now + 40;
        this.fromTheSide = route.side;
        this.fromTheSideTo = now + FROM_THE_SIDE_LONG;
        return true;
    }

    private boolean stopLeading(BoryaEntity who) {
        who.stop();
        this.walking = false;
        this.aheadTo = 0;
        return false;
    }

    private void started(BoryaEntity who) {
        this.trip = who.trip();
        this.walking = true;
        this.walked = 0;
        this.minuteFar = who.distanceTo(this.player);
        this.nextCheck = ErrandWorld.age(who) + CHECK;
    }

    private boolean eyeInTunnel(BoryaEntity who) {
        if (this.inTunnel(who) && !this.walking) {
            long world3 = ErrandWorld.time(who);

            while (heardDigging(who, world3)) {
                this.youBreaks2.add(world3);
            }

            while (!this.youBreaks2.isEmpty() && world3 - this.youBreaks2.getLong(0) > 200L) {
                this.youBreaks2.removeLong(0);
            }

            if (this.youBreaks2.size() >= 3) {
                who.crouch(true);
            } else if (this.youBreaks2.isEmpty()) {
                who.crouch(false);
            }

            int now2 = ErrandWorld.age(who);
            if (this.backIn == 0) {
                this.backIn = now2 + this.between(who, 60, 120);
            }

            if (now2 >= this.backIn) {
                ErrandWorld.Look backward = new ErrandWorld.Look();
                backward.point = ErrandWorld.position(who).subtract(ErrandWorld.position(player)).multiply(1.0, 0.0, 1.0);
                if (backward.point.length() > 0.001) {
                    who.eyes().look2(ErrandWorld.eyes(who).add(backward.point.normalize().multiply(8.0, 8.0, 8.0)), false);
                    this.backTo = now2 + this.between(who, 25, 40);
                }

                this.backIn = now2 + this.between(who, 80, 140);
            }

            return now2 < this.backTo;
        } else {
            return false;
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        this.look(who);
        if (this.player == null || !who.allowsControl(this.player)
                || who.switched("ходить за мной") && !net.donila.friend.entity.SharedAccess.orders(who, ErrandWorld.id(this.player))
                || who.keepsDistance(ErrandWorld.id(this.player))) {
            return false;
        }

        if (who.mine().cannotBehindByYou()) {
            return false;
        }

        if (who.inPathHome()) {
            return false;
        }

        if (!who.switched("ходить за мной") && Wood.givingNow(who)) {
            return false;
        }

        if (who.ownMine().inTrip()) {
            return false;
        }

        if (this.behindByYou(who)) {
            if (Blocks.digNearbyWithYou(who) && !Blocks.youLeave(who)) {
                return false;
            } else if ((!DigsStone.digNearbyWithYou(who) || DigsStone.youLeave(who))
                && !who.stockTree().doesNearby()
                && (!MakesThings.makesNearbyWithYou(who) || MakesThings.youLeave(who))) {
                return Hide.withByYouHid(who) ? false : !Sleep.timeToSleep(who);
            } else {
                return false;
            }
        } else if (!Blocks.youLeave(who) && !DigsStone.youLeave(who)) {
            Task now2 = who.tasks().current();
            double LEASH = who.mine().met(who)
                ? 4.5
                : (this.underGround ? 7.0 : (who.mine().self().trainingNights(who) ? 8.0 : (Appearance.firstBottom(ErrandWorld.level(who)) ? 16.0 : 32.0)));
            return (now2 == null || now2 instanceof NothingToDo)
                && !who.byHome()
                && who.distanceTo(this.player) > LEASH
                && !who.weather().inSheltered()
                && (!who.weather().inDryByRain() || !ErrandWorld.rainingAbove(this.player))
                && !Sleep.timeToSleep(who)
                && !who.stockBlock().holdThere(ErrandWorld.time(who))
                && !who.grove().hold2(ErrandWorld.time(who));
        } else {
            return !Sleep.timeToSleep(who);
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.walked = 0;
        this.minuteFar = -1.0;
        this.rest = 0;
        this.notSteppedTo = 0;
        this.nextCheck = 0;
        this.walking = false;
        this.notWillReachWith = -1L;
        this.notWillReachSurely = false;
        this.notNearbyWith = -1L;
        this.byYourFeet = false;
        this.caughtUp = !this.behindByYou(who);
        this.alongLook = 0;
        this.lookTo = 0;
        this.laggedWith = -1L;
        this.lookWhereTo = null;
        if (this.caughtUp) {
            McFriend.LOGGER.info("Боря: догоняю тебя — ты в {} бл", String.format("%.0f", who.distanceTo(this.player)));
        } else {
            McFriend.LOGGER.info("Боря: иду за тобой");
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (this.player == null || !who.allowsControl(this.player)
                || who.switched("ходить за мной") && !net.donila.friend.entity.SharedAccess.orders(who, ErrandWorld.id(this.player))
                || who.keepsDistance(ErrandWorld.id(this.player)) || who.mine().cannotBehindByYou()) {
            return true;
        } else if (this.behindByYou(who)) {
            return Sleep.timeToSleep(who)
                || who.stockBlock().mayNearby()
                || who.stockTree().stoneNearby()
                || who.stockTree().doesNearby()
                || Hide.withByYouHid(who);
        } else {
            return this.swimWithYou(who) && !Sleep.timeToSleep(who)
                ? false
                : !this.caughtUp || who.distanceTo(this.player) <= (this.underGround && !this.inTunnel(who) ? 7.0 : 4.5) || Sleep.timeToSleep(who);
        }
    }

    private boolean swimWithYou(BoryaEntity who) {
        return this.youOnPrepWater && wet3(who) && !Tiredness.tired(who);
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.mine(who)) {
            who.stop();
        }

        who.hurry(false);
        who.caughtUp(false);
        who.swimming(false);
        who.building3(false);
        this.inspects.reset(who);
        Gaze.release2(who, this.player);
        Gaze.release2(who, this.lookWhereTo);
        this.lookWhereTo = null;
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.walking = false;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.player != null && !ErrandWorld.sameLevel(this.player, who)) {
            McFriend.LOGGER.info("Боря: ты в другом мире — к тебе не иду");
            this.player = null;
            this.nextLook = ErrandWorld.age(who);
        }

        this.look(who);
        if (this.player != null) {
            if (!breathable(who)) return;
            if (this.caughtUp && this.behindByYou(who)) {
                this.caughtUp = false;
            }

            if (this.swimWithYou(who)) {
                who.swimmingTo(ErrandWorld.time(who) + 40L);
            }

            if (!this.lagged(who)) {
                if (!this.release2(who)) {
                    if (this.caughtUp || !Wood.helpAlongButton(who)) {
                        if (!this.aheadInTunnel(who)) {
                            this.feet(who);
                        }

                        this.noticed(who);
                        this.eye2(who);
                    }
                }
            }
        }
    }

    private void noticed(BoryaEntity who) {
        if (onPrepMove(who)) {
            ErrandWorld.Look target = new ErrandWorld.Look();
            target.point = Foe.noticedOnPrepRun(who, this);
            if (target.point != null && !this.gazeHold(who)) {
                this.lookWhereTo = Gaze.inBoundPupil(who, target.point);
                this.lookTo2 = ErrandWorld.age(who) + 20;
                this.inspects.reset(who);
                who.eyes().look(this.lookWhereTo);
            }
        }
    }

    private boolean gazeHold(BoryaEntity who) {
        return who.aboutRain().holdGaze() || who.water().crumples() || !"НЕТ".equals(who.water().onPrepShore());
    }

    private boolean release2(BoryaEntity who) {
        if (this.caughtUp || !who.switched("ходить за мной")) return false;
        long now = ErrandWorld.time(who);
        if (who.mine().locked() || who.behindMeFar() || who.behindMePlace() == null
                || Math.hypot(player.getX() - who.behindMePlace().getX(), player.getZ() - who.behindMePlace().getZ()) > RELEASE_FAR) {
            who.behindMeFromHere(ErrandWorld.block(player), now);
            return false;
        }
        if (OpenSkills.mine()) {
            int height = ErrandWorld.block(player).getY();
            if (height > who.behindMePlace().getY()) {
                who.behindMeFromHere(atHeight(who.behindMePlace(), height), who.behindMeWith());
            }
            if (who.behindMePlace().getY() - height >= RELEASE_DOWN) {
                who.behindMeFromHere(ErrandWorld.block(player), now);
                return false;
            }
        }
        if (now - who.behindMeWith() < RELEASE_TICK) return false;
        who.flip("ходить за мной", false);
        Remark.say2(who, Lines.BEHIND_ME_GRIP, this);
        McFriend.LOGGER.info("Боря: ты остановился — «иди за мной» выключилась, живу рядом сам");
        return true;
    }

    private boolean lagged(BoryaEntity who) {
        if (!this.caughtUp
            && who.switched("ходить за мной")
            && Tiredness.step(who)
            && !(who.distanceTo(this.player) <= 20.0)
            && !who.mine().locked()
            && !who.behindMeFar()) {
            long now2 = ErrandWorld.time(who);
            if (this.laggedWith < 0L) {
                this.laggedWith = now2;
                return false;
            }

            if (now2 - this.laggedWith < 60L) {
                return false;
            }

            this.laggedWith = -1L;
            who.flip("ходить за мной", false);
            who.willSayWhenYouWillCome(Lines.LAGGED, this.player, 6000L);
            tooTired(who);
            McFriend.LOGGER
                .info("Боря: ты убежал — отстал, за тобой больше не иду (ты в {} бл)", String.format(Locale.ROOT, "%.0f", who.distanceTo(this.player)));
            return true;
        } else {
            this.laggedWith = -1L;
            return false;
        }
    }

    private void feet(BoryaEntity who) {
        double away = who.distanceTo(this.player);
        this.withBelievesRoad(who, away);
        if (this.rest > 0) {
            this.rest--;
        } else if (this.nearby(who, away)) {
            this.notSteppedTo = 0;
            this.arrived(who);
        } else if (this.walking && !this.mine(who) && this.aim != null && ErrandWorld.position(who).distanceTo(ErrandWorld.bottom(this.aim)) > 1.5) {
            this.notWillReachFromHere(who);
            this.pause(who);
            if (++this.notSteppedTo >= 3) {
                this.rest = 200;
            }
        } else if (this.walking && this.mine(who)) {
            this.onTheWay(who);
        } else {
            this.aimAt(who);
        }
    }

    private void eye2(BoryaEntity who) {
        if (!this.gazeHold(who)) {
            if (this.lookWhereTo != null) {
                if (ErrandWorld.age(who) < this.lookTo2) {
                    return;
                }

                Gaze.release2(who, this.lookWhereTo);
                this.lookWhereTo = null;
            }

            if (this.walking && this.mine(who)) {
                this.onPrepYouDat(who);
            } else {
                int now2 = ErrandWorld.age(who);
                Watched gaze = who.watched();
                if (gaze.look3() && gaze.who2() == this.player && gaze.piggyBank() >= 40) {
                    this.lookTo = Math.max(this.lookTo, now2 + 20);
                    if (!this.onPrepGazeWillSay && gaze.piggyBank() >= 120) {
                        this.onPrepGazeWillSay = true;
                        Remark.say2(who, Lines.STARED, this);
                    }
                } else if (gaze.piggyBank() < 40) {
                    this.onPrepGazeWillSay = false;
                }

                if (this.alongLook == 0) {
                    this.alongLook = now2 + this.between(who, 100, 240);
                }

                if (now2 >= this.alongLook) {
                    this.lookTo = Math.max(this.lookTo, now2 + this.between(who, 30, 60));
                    this.alongLook = now2 + this.between(who, 100, 240);
                }

                if (now2 < this.lookTo) {
                    this.onPrepYouDat(who);
                } else {
                    Gaze.release2(who, this.player);
                    if (!this.eyeInTunnel(who)) {
                        this.inspects.tick(who);
                    }
                }
            }
        }
    }

    private void onPrepYouDat(BoryaEntity who) {
        if (!this.sawYouDat(who)) {
            Gaze.release2(who, this.player);
            if (!this.walking) {
                this.inspects.tick(who);
            } else {
                this.inspects.reset(who);
            }
        } else {
            this.inspects.reset(who);
            Gaze.eye3(who, this.player);
        }
    }

    private boolean sawYouDat(BoryaEntity who) {
        if (ErrandWorld.age(who) - this.sawCheck >= 10 || ErrandWorld.age(who) < this.sawCheck) {
            this.sawCheck = ErrandWorld.age(who);
            this.saw2 = this.player != null && Sights.sawYouDat(who, this.player);
        }

        return this.saw2;
    }

    private int between(BoryaEntity who, int least, int most) {
        return least + IdleWorld.random(who).nextInt(most - least + 1);
    }

    private void arrived(BoryaEntity who) {
        if (this.walking) {
            if (this.mine(who)) {
                who.stop();
            }

            who.hurry(false);
            who.caughtUp(false);
            this.walking = false;
            this.aim = null;
            this.aimedFrom = null;
            this.trip = -1;
        }
    }

    private void onTheWay(BoryaEntity who) {
        if (++this.walked > net.donila.friend.skills.FriendshipMind.followGiveUp(who)) {
            double far = who.distanceTo(this.player);
            if (!(this.minuteFar >= 0.0) || !(this.minuteFar - far >= 30.0)) {
                McFriend.LOGGER
                    .info(
                        "Боря: за тобой не поспеть, пережду (за минуту ближе на {} бл)",
                        this.minuteFar >= 0.0 ? String.valueOf((int)(this.minuteFar - far)) : "?"
                    );
                this.pause(who);
                return;
            }

            McFriend.LOGGER.info("Боря: минуту иду за тобой, стал ближе на {} бл — иду дальше", (int)(this.minuteFar - far));
            this.walked = 0;
            this.minuteFar = far;
        }

        if (this.player != null && who.distanceTo(this.player) > 12.0
            && net.donila.friend.skills.FriendshipMind.dontGetLost(who)) {
            who.hurry(true);
        }

        if (ErrandWorld.age(who) >= this.nextCheck) {
            this.nextCheck = ErrandWorld.age(who) + 10;
            if (this.aimedFrom != null && ErrandWorld.position(player).distanceTo(this.aimedFrom) > REAIM) {
                this.aimAt(who);
            }
        }
    }

    private void aimAt(BoryaEntity who) {
        Destination goal = new Destination();
        goal.footing = youStands(who);
        goal.you = ErrandWorld.position(player);
        goal.water = Tiredness.tired(who) ? null : waterAboveByYou(who);
        goal.spot = wet3(who) ? goal.water : null;
        goal.allowed = levelWith(who);
        if (Cramped.underGround(ErrandWorld.level(who), ErrandWorld.block(who))) {
            goal.allowed = goal.allowed.and(p -> !Cramped.underStalactite(ErrandWorld.level(who), p))
                .and(p -> !Buildings.bySpawner(who, p));
        }
        if (goal.spot == null && inTunnel(who)) findSpot(who, goal, INNER, TUNNEL_RING_SHAPE, 0);
        if (goal.spot == null && underGround && !inTunnel(who)) findSpot(who, goal, WIDTH_OFF_FROM, WIDTH_TO, WIDTH_NEAREST);
        if (goal.spot == null) findSpot(who, goal, INNER, OUTER, CLOSE);
        if (goal.spot == null) findSpot(who, goal, INNER, OUTER, 0);
        if (goal.spot == null) findSpot(who, goal, 1, OUTER, 0);
        if (goal.spot == null && Buildings.bySpawner(who, goal.footing)) {
            pause(who);
            return;
        }
        boolean pillar = false;
        if (goal.spot == null) goal.spot = goal.water;
        if (goal.spot == null) {
            notWillReachFromHere(who);
            goal.spot = pillarTowardYou(who);
            pillar = goal.spot != null;
        }
        this.byYourFeet = goal.spot != null && goal.spot.equals(ErrandWorld.block(who));
        if (goal.spot == null || byYourFeet) {
            pause(who);
            return;
        }
        who.hurry(true);
        who.caughtUp(who.distanceTo(player) > RUN_FAR || player.isSprinting());
        who.swimming(true);
        who.building3(true);
        if (!(walking && mine(who) && who.reaim(goal.spot, pillar))) {
            if (pillar) who.sendToExact(goal.spot);
            else ErrandWorld.send(who, goal.spot);
        }
        this.aim = goal.spot;
        this.aimedFrom = goal.you;
        started(who);
    }

    private static void findSpot(BoryaEntity who, Destination goal, int inner, int outer, double limit) {
        goal.spot = Spots.near(ErrandWorld.level(who), Spots.of(ErrandWorld.level(who)), goal.footing, inner, outer,
            DOWN, UP, ErrandWorld.block(who), ErrandWorld.height(who),
            p -> (limit == 0 || ErrandWorld.bottom(p).distanceTo(goal.you) <= limit) && goal.allowed.test(p));
    }

    private void withBelievesRoad(BoryaEntity who, double away) {
        if (!this.nearby(who, away) && !this.byYourFeet) {
            if (ErrandWorld.age(who) % 20 == 0) {
                Road.Answer road = Road.askedQuestion(who, this.player);
                if (road == Road.Answer.NO) {
                    this.notWillReachFromHere(who);
                    this.notWillReachSurely = true;
                } else if (road == Road.Answer.EXISTS && this.notWillReachSurely) {
                    this.notWillReachWith = -1L;
                    this.notWillReachSurely = false;
                }
            }

            if (this.notWillReachWith >= 0L && !this.notWillReachSurely && ErrandWorld.position(who).distanceTo(this.notWillReachWhere) > 3.0) {
                this.notWillReachWith = -1L;
            }

            long now2 = ErrandWorld.time(who);
            if (!(away <= 8.0) && (Cramped.underGround(ErrandWorld.level(who), ErrandWorld.block(who)) || Cramped.underGround(ErrandWorld.level(who), ErrandWorld.block(player)))) {
                if (this.notNearbyWith < 0L) {
                    this.notNearbyWith = now2;
                } else if (now2 - this.notNearbyWith >= 300L) {
                    if (this.notWillReachWith < 0L || this.notWillReachWith > this.notNearbyWith) {
                        this.notWillReachWith = this.notNearbyWith;
                        this.notWillReachWhere = ErrandWorld.position(who);
                        McFriend.LOGGER.info("Боря: под землёй дорога к тебе дольше {} с — как «дороги нет», телепорт", 15);
                    }

                    this.notWillReachSurely = true;
                }
            } else {
                this.notNearbyWith = -1L;
            }
        } else {
            this.notWillReachWith = -1L;
            this.notWillReachSurely = false;
            this.notNearbyWith = -1L;
        }
    }

    private boolean nearby(BoryaEntity who, double away) {
        if (away > (this.inTunnel(who) ? 3.5 : (this.underGround ? 7.0 : 4.5))) {
            return false;
        } else {
            return who.existsThanBuilding() && !flies(this.player) ? grounded(who) && this.levelWith(who).test(ErrandWorld.block(who)) : true;
        }
    }

    private void notWillReachFromHere(BoryaEntity who) {
        if (this.notWillReachWith < 0L) {
            this.notWillReachWith = ErrandWorld.time(who);
            this.notWillReachWhere = ErrandWorld.position(who);
            McFriend.LOGGER.info("Боря: дороги к тебе нет, через {} с телепорт", 15);
        }
    }

    boolean notWillReach(BoryaEntity who) {
        return this.notWillReachWith >= 0L && ErrandWorld.time(who) - this.notWillReachWith >= 300L;
    }

    private void pause(BoryaEntity who) {
        if (this.mine(who)) {
            who.stop();
        }

        who.hurry(false);
        who.caughtUp(false);
        this.walking = false;
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.rest = 40;
    }

    private boolean mine(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private void look(BoryaEntity who) {
        int now = ErrandWorld.age(who);
        if (player != null && (!who.otherWorld().canFollow(ErrandWorld.id(player))
                || who.keepsDistance(ErrandWorld.id(player)))) nextLook = 0;
        if (now < nextLook) return;
        nextLook = now + CHECK;
        player = nearest(who, net.donila.friend.skills.FriendshipMind.followSearch(who));
        if (player == null && !who.wasNearby()) player = nearest(who, -1.0);
        youOnPrepWater = player != null && waterAboveByYou(who) != null;
        underGround = player != null && Cramped.underGround(ErrandWorld.level(who), ErrandWorld.block(player));
        if (player != null) {
            if (youWas != null && ErrandWorld.position(player).distanceTo(youWas) > YOU_GO) youWentTick = now;
            youWas = ErrandWorld.position(player);
        }
    }
}
