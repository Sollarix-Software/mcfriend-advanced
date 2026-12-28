package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.Set;
import java.util.HashSet;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.talk.Lines;

/** Collection thresholds, release timing, pit selection and storage for the building reserve. */
public abstract class BlockReserve<W> {
    abstract boolean forFurnace(W world, BoryaEntity who, BoryaEntity.PickedUp pickup);
    abstract void select(W world, BoryaEntity who, HomeMemory.Home home, boolean atEntrance);
    abstract void testSurface(W world, int x, int z);

    final StockObserver observer = new StockObserver();
    final BlockStock.Positions sites = new BlockStock.Positions();
    private BlockStock.Pit pitEntrance;
    boolean unclear;
    private long searchIn = -1200L;
    private long searchEntranceIn = -1200L;
    private long thereSearchIn;
    private static final int[][] NEIGHBOR_THERE = {{5, 0}, {-5, 0}, {0, 5}, {0, -5}, {4, 4}, {4, -4}, {-4, 4}, {-4, -4}};

    void thereEmpty(BoryaEntity who) {
        sites.thereEmptyWhere = ErrandWorld.position(who);
        there = false;
    }

    void nearbyEmpty() {
        observer.markEmpty();
        nearby = false;
    }

    private void clearEntrance() {
        pitEntrance = null;
        sites.entrancePit = null;
    }

    private boolean available(BoryaEntity who) {
        return need && !byOwnHome(who) && !who.ordered() && !who.isSleeping() && !ErrandWorld.wet(who)
            && !who.inFaint() && !Sleep.youLayDown(HouseholdAccess.world(who), who);
    }

    private boolean conditions(BoryaEntity who, boolean byPlayer) {
        return BlockStock.day(HouseholdAccess.world(who)) && who.meters().value("энергия") >= 5.0
            && (!HouseholdAccess.world(who).isRaining()
                || !(byPlayer ? ErrandWorld.rainingAbove(observer.player) : ErrandWorld.rainingAbove(who)));
    }

    private boolean countsNearby(BoryaEntity who, long now) {
        if (release2 || now - observer.since < YOU_STANDS || observer.searched()
                || !observer.canReach(who, YOU_NEARBY) || !available(who) || !conditions(who, true)) return false;
        Task task = who.tasks().current();
        if (task != null && !(task instanceof NothingToDo) && !(task instanceof Blocks)
                && !(task instanceof Follow && ((Follow)task).standsNearby(who))) return false;
        return BlockStock.Pit.nearby(HouseholdAccess.world(who), ErrandWorld.block(observer.player))
            .fit(HouseholdAccess.world(who), who.home().home(), observer.player, FIT_NEARBY) >= FIT_NEARBY;
    }

    private boolean countsEntrance(W world, BoryaEntity who) {
        Task task = who.tasks().current();
        return need && (task instanceof AtEntrance || task instanceof Blocks) && who.mine().waitEntrance(who)
            && !ErrandWorld.wet(who) && conditions(who, false) && pitEntrance(world, who) != null;
    }

    private boolean countsThere(W world, BoryaEntity who) {
        if (!release2 || !available(who) || !conditions(who, false)) return false;
        Task task = who.tasks().current();
        if (task != null && !(task instanceof NothingToDo) && !(task instanceof Blocks)) return false;
        sites.feet = sites.test = ErrandWorld.block(who);
        if (suitable(who)) return true;
        long now = ErrandWorld.time(who);
        if (now - thereSearchIn < 20L) return false;
        thereSearchIn = now;
        for (int[] offset : NEIGHBOR_THERE) {
            testSurface(world, sites.feet.getX() + offset[0], sites.feet.getZ() + offset[1]);
            if (Math.abs(sites.test.getY() - sites.feet.getY()) <= 3 && suitable(who)) return true;
        }
        return false;
    }

    private boolean suitable(BoryaEntity who) {
        if (sites.thereEmptyWhere != null && ErrandWorld.bottom(sites.test).distanceTo(sites.thereEmptyWhere) < 3.0) return false;
        if (BlockStock.Pit.nearby(HouseholdAccess.world(who), sites.test)
                .fit(HouseholdAccess.world(who), who.home().home(), null, FIT_NEARBY) < FIT_NEARBY) return false;
        sites.thereWhere = sites.test;
        return true;
    }

    void badPlace2() {
        if (this.place3 != null) {
            sites.bad.add(this.place3.center);
            McFriend.LOGGER.info("Боря: блоки — до места {} не дойти, ищу другое", PositionText.format(this.place3.center));
            this.place3 = null;
            this.searchIn = -1200L;
        }
    }

    void badEntrance() {
        if (this.pitEntrance != null) {
            sites.bad.add(this.pitEntrance.center);
            McFriend.LOGGER.info("Боря: блоки — у входа место {} не выходит, ищу другое", PositionText.format(this.pitEntrance.center));
            this.pitEntrance = null;
            this.searchEntranceIn = -1200L;
        }
    }

    BlockStock.Pit pitEntrance(W world3, BoryaEntity who) {
        sites.entrance = who.mine().entrance();
        if (sites.entrance == null) {
            return null;
        }

        if (this.pitEntrance != null && sites.entrance.equals(sites.entrancePit) && !this.pitEntrance.ended) {
            return this.pitEntrance;
        }

        long now2 = ErrandWorld.time(who);
        if (now2 - this.searchEntranceIn < 1200L) {
            return null;
        }

        this.searchEntranceIn = now2;
        this.pitEntrance = null;
        select(world3, who, who.home().home(), true);
        if (sites.candidate == null) {
            BlockStock.Pit there = BlockStock.Pit.byFeet(HouseholdAccess.world(who), ErrandWorld.block(who), 8, 2, 2);
            if (there.fit(HouseholdAccess.world(who), who.home().home(), null, 4) >= 4) {
                this.pitEntrance = there;
                sites.entrancePit = OreAccess.immutable(sites.entrance);
                McFriend.LOGGER.info("Боря: блоки — у входа {} места нет, копаю ямой вокруг себя", PositionText.format(sites.entrance));
                return this.pitEntrance;
            }
        }

        if (sites.candidate == null) {
            if (this.unclear) {
                this.searchEntranceIn = now2 - 1200L + 200L;
                McFriend.LOGGER.info("Боря: блоки — у входа {} не понял, куда дойду, жду", PositionText.format(sites.entrance));
            } else {
                McFriend.LOGGER.info("Боря: блоки — у входа {} земли до {} блоков нет", PositionText.format(sites.entrance), 64);
            }

            return null;
        } else {
            this.pitEntrance = BlockStock.Pit.tookOff(HouseholdAccess.world(who), sites.candidate, 8, 2, 2);
            sites.entrancePit = OreAccess.immutable(sites.entrance);
            McFriend.LOGGER
                .info(
                    "Боря: блоки — место у входа в шахту {}, от входа {} бл",
                    PositionText.format(sites.candidate),
                    String.format("%.0f", Math.hypot(sites.candidate.getX() - sites.entrance.getX(), sites.candidate.getZ() - sites.entrance.getZ()))
                );
            return this.pitEntrance;
        }
    }

    BlockStock.Pit place3(BoryaEntity who, W world3, HomeMemory.Home home) {
        if (this.place3 != null) {
            if (offFromEdgeHome(home, this.place3.center.getX() + 0.5, this.place3.center.getZ() + 0.5) <= 32.0) {
                McFriend.LOGGER.info("Боря: блоки — дом подрос, моё место {} теперь у дома, ищу новое", PositionText.format(this.place3.center));
                this.place3 = null;
                this.moveHouse = true;
                this.searchIn = -1200L;
            } else {
                if (!this.place3.ended) {
                    return this.place3;
                }

                McFriend.LOGGER.info("Боря: блоки — место {} выкопано, ищу новое", PositionText.format(this.place3.center));
                this.place3 = null;
                this.searchIn = -1200L;
            }
        }

        long now2 = ErrandWorld.time(who);
        if (now2 - this.searchIn < 1200L) {
            return null;
        }

        this.searchIn = now2;
        select(world3, who, home, false);
        if (sites.candidate == null && this.unclear) {
            this.searchIn = now2 - 1200L + 200L;
            return null;
        }

        if (sites.candidate == null) {
            if (!this.nowhere) {
                McFriend.LOGGER.info("Боря: блоки — земли до {} блоков от дома нет", 64);
            }

            this.nowhere = true;
            return null;
        } else {
            this.nowhere = false;
            this.place3 = BlockStock.Pit.tookOff(HouseholdAccess.world(who), sites.candidate, 8, 2, 2);
            McFriend.LOGGER
                .info("Боря: блоки — место копать {}, от дома {} бл", PositionText.format(sites.candidate), String.format("%.0f", offFromEdgeHome(home, sites.candidate.getX() + 0.5, sites.candidate.getZ() + 0.5)));
            return this.place3;
        }
    }

    abstract boolean requestBlocks(W world, BoryaEntity who);
    abstract BlockStock.Pit restore(long center, int[] heights, int radius);

    public static final int FULL = 128;
    public static final int FEW = 16;
    public static final int STACK = 64;
    public static boolean onPrepWall = Boolean.getBoolean("mcfriend.blocks.stand");
    private static final boolean WALL = System.getProperty("fabric-api.gametest") != null;
    static final double HOME = 32.0;
    static final double SEARCH_TO = 64.0;
    static final int BOUND_HOME = 8;
    static final int RADIUS_WITH = 2;
    static final int BOUND_NEARBY = 5;
    static final int YOU_STANDS = 60;
    static final double YOU_NEARBY = 6.0;
    static final double YOU_SHIFT = 1.0;
    static final long DAY_TO = 11000L;
    static final long SUNSET = 11500L;
    static final int SEARCH_AGAIN = 1200;
    static final int FIT_BY_PLACE = 15;
    static final int FIT_NEARBY = 4;
    static final int NEARBY_SAY_AGAIN = 600;
    boolean need;
    BlockStock.Pit place3;
    boolean moveHouse;
    boolean willSayDeparture;
    boolean nowhere;
    boolean nearby;
    boolean byEntrance;
    boolean there;
    boolean release2;
    private boolean asked2;
    private BoryaEntity.PickedUp sawGift;
    private long thereIn = -1L;
    private long nearbyWillSayIn = -600L;
    private long releaseIn;
    static final long THERE_BETWEEN = 400L;

    static boolean off() {
        return WALL && !onPrepWall;
    }

    public boolean need() {
        return this.need;
    }

    public float shareInWindow(BoryaEntity who) {
        return this.need ? Math.min(1.0F, BlockStock.all2(who) / 128.0F) : -1.0F;
    }

    boolean mayNearby() {
        return this.nearby;
    }

    boolean mayEntrance() {
        return this.byEntrance;
    }

    boolean release2() {
        return this.release2;
    }

    boolean mayThere() {
        return this.there;
    }

    boolean holdThere(long now2) {
        return this.release2 && this.need && this.thereIn >= 0L && now2 - this.thereIn <= 400L;
    }

    public void release() {
        this.release2 = true;
        this.releaseIn = 0L;
        this.thereIn = -1L;
        McFriend.LOGGER.info("Боря: блоки — ты отпустил: не в походе, рядом с тобой не копаю");
    }

    BlockStock.Pit place3() {
        return this.place3;
    }

    boolean moveHouse() {
        return this.moveHouse;
    }

    boolean willSayDeparture() {
        return this.willSayDeparture;
    }

    void willSayDeparture(boolean was) {
        this.willSayDeparture = was;
        this.moveHouse = false;
    }

    boolean nearbySay(long now2) {
        if (now2 - this.nearbyWillSayIn < 600L) {
            return false;
        }

        this.nearbyWillSayIn = now2;
        return true;
    }

    final void update(W world3, BoryaEntity who, int age) {
        boolean disabled = off();
        if (!disabled) {
            BoryaEntity.PickedUp pickup = who.pickedUp();
            if (pickup != null && pickup != sawGift) {
                sawGift = pickup;
                gift2(world3, who, pickup);
            }
        }
        if (age % 10 == 0 && who.bag() instanceof BoryaSack) {
            ((BoryaSack) who.bag()).collectMoreBlock();
        }
        if (disabled) {
            need = nearby = byEntrance = there = false;
            return;
        }
        if (age % 10 != 0) return;
        long now2 = ErrandWorld.time(who);
        int all2 = BlockStock.all2(who);
        if (all2 < FEW && !this.need) {
            this.need = true;
            McFriend.LOGGER.info("Боря: блоки — осталось {}, нужны", all2);
        }

        if (all2 >= FULL && this.need) {
            this.need = false;
            this.willSayDeparture = false;
            McFriend.LOGGER.info("Боря: блоки — полно, {}", all2);
        }

        if (all2 >= FEW) {
            this.asked2 = false;
        }

        if (this.release2 && this.releaseIn == 0L) {
            this.releaseIn = now2;
        }

        if (this.release2 && (who.switched("ходить за мной") || who.tasks().current() instanceof Follow) && now2 - this.releaseIn > 40L) {
            this.release2 = false;
            McFriend.LOGGER.info("Боря: блоки — снова за тобой: поход");
        }

        if (!who.mine().waitEntrance(who)) {
            clearEntrance();
        }

        observer.observe(who, 8.0, now2);
        this.nearby = this.countsNearby(who, now2);
        this.byEntrance = this.countsEntrance(world3, who);
        this.there = this.countsThere(world3, who);
        if (this.there || net.donila.friend.task.Blocks.digThere(who)) {
            this.thereIn = now2;
        }

        if (!asked2 && nowhere && all2 < FEW && !who.angry() && age % 40 == 0) {
            Task current = who.tasks().current();
            if ((current == null || current instanceof NothingToDo || current instanceof HomeIdle || current instanceof Follow)
                    && requestBlocks(world3, who)) {
                asked2 = true;
                McFriend.LOGGER.info("Боря: блоки — земли рядом нет, попросил у тебя");
            }
        }
    }

    private void gift2(W world3, BoryaEntity who, BoryaEntity.PickedUp p) {
        if (p.offFrom() != null && BoryaSack.block(p.what())) {
            int to = BlockStock.all2(who) - p.what().getCount();
            if (WoodStock.stoneNotGrip(who, p, who.stockTree().need2())) {
                McFriend.LOGGER
                    .info("Боря: блоки — ты дал {} {}, было {}: спасибо — за камень на вещи", new Object[]{p.what().getCount(), p.what().getItem(), to});
            } else if (forFurnace(world3, who, p)) {
                McFriend.LOGGER
                    .info("Боря: блоки — ты дал {} {}, было {}: спасибо — за булыжник на печку", new Object[]{p.what().getCount(), p.what().getItem(), to});
            } else {
                if (to < 128) {
                    who.answer2(Lines.BLOCK_THANKS, p.offFrom());
                } else if (to >= 192) {
                    who.answer2(Lines.BLOCK_MANY, p.offFrom());
                }

                McFriend.LOGGER.info("Боря: блоки — ты дал {} {}, было {}", new Object[]{p.what().getCount(), p.what().getItem(), to});
            }
        }
    }

    boolean byOwnHome(BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        if (home == null) {
            return false;
        } else {
            return offFromEdgeHome(home, who.getX(), who.getZ()) <= 32.0
                ? true
                : this.place3 != null
                    && Math.hypot(who.getX() - (this.place3.center.getX() + 0.5), who.getZ() - (this.place3.center.getZ() + 0.5)) <= this.place3.radius + 8;
        }
    }

    public static double offFromEdgeHome(HomeMemory.Home home, double x, double z) {
        float[] xs = home.cornerX();
        float[] zs = home.cornerZ();
        int n = xs.length;
        if (n < 3) {
            return Math.hypot(x - home.x(), z - home.z());
        }

        boolean inside = true;

        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            if ((xs[j] - xs[i]) * (z - zs[i]) - (zs[j] - zs[i]) * (x - xs[i]) < -1.0E-9) {
                inside = false;
                break;
            }
        }

        if (inside) {
            return 0.0;
        }

        double nearest = Double.MAX_VALUE;

        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double ax = xs[i];
            double az = zs[i];
            double bx = xs[j];
            double bz = zs[j];
            double dx = bx - ax;
            double dz = bz - az;
            double length = dx * dx + dz * dz;
            double t = length <= 1.0E-9 ? 0.0 : Math.max(0.0, Math.min(1.0, ((x - ax) * dx + (z - az) * dz) / length));
            nearest = Math.min(nearest, Math.hypot(x - (ax + t * dx), z - (az + t * dz)));
        }

        return nearest;
    }

    final void write(CompanionTag tag) {
        tag.putBoolean("БлокиНужда", this.need);
        tag.putBoolean("БлокиСказалУход", this.willSayDeparture);
        tag.putBoolean("БлокиПереехало", this.moveHouse);
        tag.putBoolean("БлокиОтпущен", this.release2);
        if (this.place3 != null) {
            tag.putLong("БлокиМесто", this.place3.center.asLong());
            tag.putIntArray("БлокиВерх", this.place3.top);
            tag.putInt("БлокиРадиус", this.place3.radius);
        }
    }

    final void read(CompanionTag tag) {
        this.need = tag.getBoolean("БлокиНужда");
        this.willSayDeparture = tag.getBoolean("БлокиСказалУход");
        this.moveHouse = tag.getBoolean("БлокиПереехало");
        this.release2 = tag.getBoolean("БлокиОтпущен");
        this.releaseIn = 0L;
        this.place3 = null;
        if (tag.contains("БлокиМесто") && tag.contains("БлокиВерх")) {
            int[] top = tag.getIntArray("БлокиВерх");
            int n = 17;
            if (top.length == n * n) {
                this.place3 = restore(tag.getLong("БлокиМесто"), top, Math.max(2, tag.getInt("БлокиРадиус")));
            }
        }
    }

    static abstract class Excavation<L, P, U> {
        abstract P cell(int dx, int y, int dz);
        abstract boolean diggable(L world, P pos, HomeMemory.Home home, U player);
        abstract long packed(P pos);
        abstract double distance(BoryaEntity who, P pos);

        final P center;
        final int bound;
        final int layer;
        final int[] top;
        int radius;
        boolean ended;
        final Set<Long> skipped = new HashSet<>();
        static final int NEARBY_ALONG_HEIGHT = 2;

        Excavation(P center, int bound, int layer, int[] top, int radius) {
            this.center = center;
            this.bound = bound;
            this.layer = layer;
            this.top = top;
            this.radius = Math.min(radius, bound);
        }

        private int top(int dx, int dz) {
            int n = 2 * this.bound + 1;
            return this.top[(dx + this.bound) * n + dz + this.bound];
        }

        P next(L world3, BoryaEntity who, HomeMemory.Home home, U you) {
            while (true) {
                P best = null;
                double nearest = Double.MAX_VALUE;

                for (int layer2 = 0; layer2 < this.layer; layer2++) {
                    int r = this.radius - layer2;

                    for (int dx = -r; dx <= r; dx++) {
                        for (int dz = -r; dz <= r; dz++) {
                            int in = this.top(dx, dz);
                            if (in != Integer.MIN_VALUE) {
                                P toward = cell(dx, in - layer2, dz);
                                if (!this.skipped.contains(packed(toward)) && diggable(world3, toward, home, you)) {
                                    double d3 = distance(who, toward);
                                    if (d3 < nearest) {
                                        nearest = d3;
                                        best = toward;
                                    }
                                }
                            }
                        }
                    }
                }

                if (best != null) {
                    return best;
                }

                if (this.radius >= this.bound) {
                    this.ended = true;
                    return null;
                }

                this.radius++;
            }
        }

        int fit(L world3, HomeMemory.Home home, U you, int grip2) {
            int fit = 0;

            for (int layer2 = 0; layer2 < this.layer; layer2++) {
                int r = this.radius - layer2;

                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        int in = this.top(dx, dz);
                        if (in != Integer.MIN_VALUE && diggable(world3, cell(dx, in - layer2, dz), home, you)) {
                            if (++fit >= grip2) {
                                return fit;
                            }
                        }
                    }
                }
            }

            return fit;
        }
    }
}
