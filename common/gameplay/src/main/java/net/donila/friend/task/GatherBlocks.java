package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.Set;
import java.util.HashSet;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;

/** Decide between stocking a chest, working at the mine entrance and gathering nearby. */
abstract class GatherBlocks<W,U,P> extends Worksite<W,U> {
    abstract boolean acceptsDirt(BoryaSack sack);
    abstract boolean wetPit(W level, BlockStock.Pit at);
    abstract boolean wetPlayer();
    abstract P center(BlockStock.Pit at);
    abstract P above(P p);
    abstract P freeze(P p);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract String label(P p);
    abstract double distance(P a, P b);
    abstract double distance(BoryaEntity who, P p);
    abstract P chestAt(BoryaEntity who, W world, HomeMemory.Home home, boolean deposit);
    abstract boolean available(BoryaEntity who, W world);
    abstract void open(W world);
    abstract void close(BoryaEntity who);
    abstract void face(BoryaEntity who);
    abstract void swing(BoryaEntity who);
    abstract int transfer(BoryaEntity who, W world, boolean take, int count);
    abstract void depart(BoryaEntity who, W world, boolean moving);
    abstract void answer(BoryaEntity who, boolean leaving);
    abstract BlockStock.Pit nearby(BoryaEntity who, W world, BlockStock stock);
    abstract boolean valid(W world, P p, HomeMemory.Home home);
    abstract P next(BoryaEntity who, W world, HomeMemory.Home home);
    abstract boolean reachable(BoryaEntity who, W world, P p);
    abstract boolean dig(BoryaEntity who, W world, P p);
    abstract void skip(P p);
    abstract void clearCracks(BoryaEntity who, P p);
    abstract P offset(P pos, int x, int y, int z);
    abstract double workDistance(W world, BoryaEntity who, P feet, P target);

    final P place3(W world, BoryaEntity who, P target) {
        P best = null;
        double nearest = Double.MAX_VALUE;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -3; dy <= 2; dy++) {
                    P spot = offset(target, dx, dy, dz);
                    if (notBecame.contains(spot)) continue;
                    double d = workDistance(world, who, spot, target);
                    if (d < nearest) {
                        nearest = d;
                        best = spot;
                    }
                }
            }
        }
        return best;
    }

    interface Ray { boolean clear(double x, double y, double z); }
    private static final double[] SAMPLES = {0.05, 0.5, 0.95};

    static boolean exposed(double distance, boolean underfoot, Ray ray) {
        if (distance > 4.5) return false;
        if (underfoot) return true;
        for (double x : SAMPLES) {
            for (double y : SAMPLES) {
                for (double z : SAMPLES) {
                    int edges = (x == 0.5 ? 0 : 1) + (y == 0.5 ? 0 : 1) + (z == 0.5 ? 0 : 1);
                    if (edges != 2 && ray.clear(x, y, z)) return true;
                }
            }
        }
        return false;
    }

    abstract boolean send(BoryaEntity who, P pos);
    enum Step {
        TAKE,
        PLACED,
        DIG,
        NEARBY,
        ENTRANCE;
    }
    Step decision;
    Step step2;
    BlockStock.Pit pit;
    long lookIn = -20L;
    @Override
    public boolean claims(BoryaEntity who) {
        if (!BlockStock.off()
            && !who.ordered()
            && !who.isSleeping()
            && !ErrandWorld.wet(who)
            && !who.inFaint()
            && ErrandWorld.server(who)) {
            Task now2 = who.tasks().current();
            if (now2 != null && !(now2 instanceof NothingToDo) && !(now2 instanceof HomeIdle) && !(now2 instanceof AtEntrance)) {
                return false;
            } else {
                BlockStock stock = who.stockBlock();
                if (now2 instanceof AtEntrance) {
                    this.decision = stock.mayEntrance() ? Step.ENTRANCE : null;
                    this.you = null;
                    return this.decision != null;
                } else if (stock.mayNearby()) {
                    this.decision = Step.NEARBY;
                    this.you = nearbyPlayer(who);
                    return this.you != null;
                } else if (stock.mayThere()) {
                    this.decision = Step.NEARBY;
                    this.you = null;
                    return true;
                } else {
                    long t = MinePort.now(who);
                    if (t - this.lookIn >= 20L) {
                        this.lookIn = t;
                        this.decision = this.whatHome(who, world(who), stock);
                        this.you = null;
                        return this.decision != null;
                    } else {
                        return this.decision != null && this.decision != Step.NEARBY;
                    }
                }
            }
        } else {
            return false;
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who) && !this.ended) {
            W world3 = world(who);
            long now2 = MinePort.now(who);
            switch (this.step2) {
                case TAKE:
                case PLACED:
                    this.byChest(who, world3, now2);
                    break;
                case DIG:
                case ENTRANCE:
                    this.digOnPrepPlace(who, world3, now2);
                    break;
                case NEARBY:
                    this.dig2(who, world3, now2, who.home().home());
                    if (this.ended && this.you != null) {
                        who.stockBlock().nearbyEmpty();
                    } else if (this.ended) {
                        who.stockBlock().thereEmpty(who);
                    }
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (ended || !ErrandWorld.server(who)) {
            return true;
        }

        if (this.step2 == Step.TAKE || this.step2 == Step.PLACED) {
            return false;
        }

        if (BlockStock.all2(who) >= 128 || finishedForDay(who)) {
            return true;
        }

        if (this.step2 == Step.DIG) {
            return this.pit != null && wetPit(world(who), pit);
        }

        if (this.step2 == Step.ENTRANCE) {
            return !who.mine().waitEntrance(who) || this.pit != null && wetPit(world(who), pit);
        }

        if (this.you != null && who.stockBlock().release2()) {
            if (who.stockBlock().byOwnHome(who)) {
                return true;
            }

            this.you = null;
            McFriend.LOGGER.info("Боря: блоки — ты отпустил, пока копал рядом с тобой: копаю тут же, молча");
        }

        return this.you == null
            ? !who.stockBlock().release2() || ErrandWorld.rainingAbove(who)
            : lostPlayer(who) || wetPlayer();
    }

    static final int RANK = 1;
    static final int LOOK_EVERY = 20;
    static final int GO_LONG = 400;
    static final int WILL_REACH_LONG = 1200;
    static final int PLACE = 3;
    static final double HAND = 4.5;
    static final double YOU_LEAVE = 8.0;
    static final double YOU_WILL_VANISH = 24.0;
    static final int BY_CHEST = 10;
    P goals2;
    P became;
    int place;
    final Set<P> notBecame = new HashSet<>();
    int trip = -1;
    P sentOff;
    long goTo;
    long stepWith;
    boolean arrivedHe;
    P chest;
    P opens;
    boolean byChest;
    boolean movedOver;
    long pauseTo;
    int diggingOut;
    long diggingOutIn;
    static final int WITHOUT_SENSE = 600;
    int willReach = 1200;
    int notLeftPlace;
    double farSentOff = Double.MAX_VALUE;
    long goNotEarly;

    @Override
    public String name() {
        if (this.step2 == Step.TAKE) {
            return "берёт блоки из сундука";
        } else {
            return this.step2 == Step.PLACED ? "кладёт лишние блоки в сундук" : "копает себе землю";
        }
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public String doing() {
        if (this.step2 == Step.DIG && !this.arrivedHe) {
            return "идёт на своё место";
        } else if (this.step2 == Step.ENTRANCE && !this.arrivedHe) {
            return "идёт к месту у входа";
        } else {
            return this.goals2 == null ? "" : "копает " + label(goals2) + ", выкопал " + this.diggingOut;
        }
    }

    static boolean digNearbyWithYou(BoryaEntity who) {
        Task active = who.tasks().current();
        return active instanceof Blocks && ((Blocks)active).step2 == Step.NEARBY && ((Blocks)active).you != null;
    }

    static boolean digThere(BoryaEntity who) {
        Task active = who.tasks().current();
        return active instanceof Blocks && ((Blocks)active).step2 == Step.NEARBY && ((Blocks)active).you == null;
    }

    static boolean youLeave(BoryaEntity who) {
        Task active = who.tasks().current();
        if (!(active instanceof Blocks)) return false;
        Blocks blocks = (Blocks) active;
        return blocks.you != null && !who.stockBlock().release2() && who.distanceTo(blocks.you) > YOU_LEAVE;
    }

    private Step whatHome(BoryaEntity who, W level, BlockStock stock) {
        if (who.homeRepair().defersRestock(MinePort.now(who))) return null;
        HomeMemory.Home home = who.home().home();
        if (home == null || !stock.byOwnHome(who) || !(who.bag() instanceof BoryaSack)) return null;
        BoryaSack sack = (BoryaSack) who.bag();
        if (sack.blockInSack() >= 64 && chestAt(who, level, home, true) != null) return Step.PLACED;
        if (BlockStock.all2(who) < 128 && acceptsDirt(sack) && chestAt(who, level, home, false) != null) return Step.TAKE;
        if (!stock.need() || !BlockStock.day(MinePort.server(who)) || Sleep.youLayDown(MinePort.server(who), who)
            || who.meters().value("энергия") < 5.0) return null;
        BlockStock.Pit at = stock.place3(who, MinePort.server(who), home);
        return at != null && !wetPit(level, at) ? Step.DIG : null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.step2 = this.decision == null ? Step.DIG : this.decision;
        this.decision = null;
        this.lookIn = -20L;
        this.ended = false;
        this.newName();
        this.trip = -1;
        this.sentOff = null;
        this.arrivedHe = false;
        this.chest = null;
        this.opens = null;
        this.byChest = false;
        this.movedOver = false;
        this.diggingOut = 0;
        this.diggingOutIn = MinePort.now(who);
        this.pit = null;
        this.notLeftPlace = 0;
        this.goNotEarly = 0L;
        this.willReach = 1200;
        this.farSentOff = Double.MAX_VALUE;
        if (ErrandWorld.server(who)) {
            W world3 = world(who);
            who.building3(who.existsThanBuilding());
            who.digBehindBlock(true);
            this.stepWith = MinePort.now(who);
            BlockStock stock = who.stockBlock();
            HomeMemory.Home home = who.home().home();
            switch (this.step2) {
                case TAKE:
                case PLACED:
                    this.chest = home == null ? null : chestAt(who, world3, home, this.step2 == Step.PLACED);
                    this.ended = this.chest == null;
                    McFriend.LOGGER
                        .info(
                            "Боря: блоки — {} {}",
                            this.step2 == Step.TAKE ? "иду взять из сундука" : "несу лишнее в сундук",
                            this.chest == null ? "—" : label(chest)
                        );
                    break;
                case DIG:
                    this.pit = home == null ? null : stock.place3(who, MinePort.server(who), home);
                    this.ended = this.pit == null;
                    if (this.pit != null && !stock.willSayDeparture()) {
                        depart(who, world3, stock.moveHouse());
                        stock.willSayDeparture(true);
                    }

                    McFriend.LOGGER
                        .info(
                            "Боря: блоки — иду копать землю на своё место {}, блоков {}",
                            this.pit == null ? "—" : PositionText.format(this.pit.center),
                            BlockStock.all2(who)
                        );
                    break;
                case NEARBY:
                    this.pit = nearby(who, world3, stock);
                    if (this.you != null && stock.nearbySay(MinePort.now(who))) {
                        answer(who, false);
                    }

                    McFriend.LOGGER
                        .info("Боря: блоки — копаю рядом {}, блоков {}", this.you != null ? "с тобой" : "с собой: ты отпустил", BlockStock.all2(who));
                    break;
                case ENTRANCE:
                    this.pit = stock.pitEntrance(MinePort.server(who), who);
                    this.ended = this.pit == null;
                    McFriend.LOGGER
                        .info(
                            "Боря: блоки — иду копать у входа в шахту {}, блоков {}",
                            this.pit == null ? "—" : PositionText.format(this.pit.center),
                            BlockStock.all2(who)
                        );
            }

            P whereTo = this.chest != null ? this.chest : (this.pit != null ? center(pit) : null);
            if (whereTo != null) {
                this.willReach = Math.max(1200, (int)(Math.sqrt(distance(who, whereTo)) * 10.0));
            }
        } else {
            this.ended = true;
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        if (this.goals2 != null) {
            clearCracks(who, goals2);
        }

        if (this.opens != null) {
            close(who);
            this.opens = null;
        }

        if (this.step2 == Step.NEARBY && this.you != null && who.tasks().pushesOut() instanceof Follow) {
            answer(who, true);
        }

        if (this.diggingOut > 0) {
            McFriend.LOGGER.info("Боря: блоки — выкопал {}, блоков {}", this.diggingOut, BlockStock.all2(who));
        }

        who.hurry(false);
        who.building3(false);
        who.digBehindBlock(false);
        this.newName();
        this.trip = -1;
        this.you = null;
        this.pit = null;
    }

    private void byChest(BoryaEntity who, W level, long now) {
        if (chest == null || !available(who, level)) {
            ended = true;
        } else if (byChest) {
            face(who);
            if (now < pauseTo) return;
            if (movedOver) {
                close(who);
                opens = null;
                ended = true;
                return;
            }
            boolean take = step2 == Step.TAKE;
            int delta = 128 - BlockStock.all2(who);
            int moved = transfer(who, level, take, take ? delta : -delta);
            McFriend.LOGGER.info("Боря: блоки — {} {} шт., блоков {}",
                take ? "взял из сундука" : "положил в сундук", moved, BlockStock.all2(who));
            swing(who);
            movedOver = true;
            pauseTo = now + BY_CHEST;
        } else if (alongWillReach(who, chest, 1.8)) {
            who.stop();
            trip = -1;
            open(level);
            opens = chest;
            face(who);
            byChest = true;
            pauseTo = now + BY_CHEST;
        } else if (now - stepWith > willReach || notLeftPlace >= 3) {
            McFriend.LOGGER.info("Боря: блоки — до сундука {} не дошёл", label(chest));
            ended = true;
        }
    }

    private void digOnPrepPlace(BoryaEntity who, W world3, long now2) {
        if (this.pit == null) {
            this.ended = true;
        } else {
            if (!this.arrivedHe) {
                double to = Math.hypot(who.getX() - (this.pit.center.getX() + 0.5), who.getZ() - (this.pit.center.getZ() + 0.5));
                if (to > this.pit.radius + 3.0) {
                    if (!this.alongWillReach(who, above(center(pit)), this.pit.radius + 2.0) && (now2 - this.stepWith > this.willReach || this.notLeftPlace >= 3)) {
                        this.bad(who);
                        this.ended = true;
                    }

                    return;
                }

                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                }

                this.trip = -1;
                this.arrivedHe = true;
                who.hurry(false);
                this.diggingOutIn = now2;
            }

            this.dig2(who, world3, now2, who.home().home());
        }
    }

    private void dig2(BoryaEntity who, W world3, long now2, HomeMemory.Home home) {
        if (this.pit == null) {
            this.ended = true;
        } else {
            if (this.goals2 != null && !valid(world3, goals2, home)) {
                clearCracks(who, goals2);
                this.newName();
            }

            if (this.goals2 == null) {
                if (!Faint.grounded(who)) {
                    return;
                }

                if (now2 - this.diggingOutIn > 600L) {
                    McFriend.LOGGER.info("Боря: блоки — {} с ни одного блока, тут не выходит", 30);
                    this.bad(who);
                    this.ended = true;
                    return;
                }

                this.goals2 = next(who, world3, home);
                if (this.goals2 == null) {
                    McFriend.LOGGER.info("Боря: блоки — тут копать больше нечего, {}", PositionText.format(this.pit.center));
                    this.ended = true;
                    return;
                }
            }

            P b = this.goals2;
            if (Faint.grounded(who) && reachable(who, world3, b)) {
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                }

                this.trip = -1;
                who.digDoes();
                if (dig(who, world3, b)) {
                    this.diggingOut++;
                    this.diggingOutIn = now2;
                    this.newName();
                }
            } else if (this.trip < 0 || who.trip() != this.trip || now2 >= this.goTo) {
                if (this.became != null) {
                    if (this.trip >= 0 && who.trip() == this.trip) {
                        who.stop();
                    }

                    this.notBecame.add(this.became);
                    this.place++;
                }

                this.trip = -1;
                this.became = this.place < 3 ? this.place3(world3, who, b) : null;
                if (this.became == null) {
                    skip(b);
                    this.newName();
                } else {
                    who.building3(false);
                    who.swimming(false);
                    who.hurry(false);
                    if (send(who, this.became)) {
                        this.trip = who.trip();
                    }

                    this.goTo = now2 + 400L;
                }
            }
        }
    }

    private void bad(BoryaEntity who) {
        if (this.step2 == Step.DIG) {
            who.stockBlock().badPlace2();
        } else if (this.step2 == Step.ENTRANCE) {
            who.stockBlock().badEntrance();
        }
    }

    private void newName() {
        this.goals2 = null;
        this.became = null;
        this.place = 0;
        this.notBecame.clear();
    }

    private boolean alongWillReach(BoryaEntity who, P whereTo, double nearest) {
        double dx = who.getX() - (x(whereTo) + 0.5);
        double dz = who.getZ() - (z(whereTo) + 0.5);
        if (Math.hypot(dx, dz) <= nearest && Math.abs(who.getY() - y(whereTo)) < 2.5) {
            return true;
        }

        boolean go2 = this.trip >= 0 && who.trip() == this.trip;
        boolean went = this.sentOff == null || distance(sentOff, whereTo) > 9.0;
        long now2 = MinePort.now(who);
        if ((!go2 || went) && now2 >= this.goNotEarly) {
            double far = Math.hypot(dx, dz);
            if (!go2 && !went && this.trip >= 0 && far > this.farSentOff - 1.0) {
                this.notLeftPlace++;
            }

            who.swimming(true);
            who.building3(who.existsThanBuilding());
            who.digBehindBlock(true);
            who.hurry(far > 16.0);
            if (send(who, whereTo)) {
                this.trip = who.trip();
                this.sentOff = freeze(whereTo);
            } else {
                this.notLeftPlace++;
            }

            this.farSentOff = far;
            this.goNotEarly = now2 + 20L;
        }

        return false;
    }
}
