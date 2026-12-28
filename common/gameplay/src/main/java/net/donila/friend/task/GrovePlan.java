package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import net.donila.friend.platform.CompanionTag;
import net.donila.friend.talk.Lines;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.wood.Trees;

/** Grove site selection, felling history and the two sapling collection passes. */
public abstract class GrovePlan<W, P, I, R> {
    static final int CELL2 = 5;
    static final int CELL = 4;
    static final int SIDES = 20;
    static final double OFF_FROM_HOME = 32.0;
    static final double TO_HOME = 64.0;
    public static final double BY_HOME = 64.0;
    static final int GO_WITH = 10;
    static final long WITH_TAKE_AFTER = 1200L;
    static final long WILL_VANISH = 6000L;
    static final double BEHIND_SAPLING_TO = 64.0;
    static final int LOG_HOUSE = 12;
    static final long SEARCH_AGAIN = 1200L;
    static final int BAD = 24;
    static final int CANDIDATE = 400;
    static final int STACK = 64;
    static final double YOU_DAT_LISTEN = 16.0;
    static final int CHEST_TO = 24;
    static final long SECOND_NOT_LATER = 4800L;
    static final long HOLD = 60L;
    public static boolean onPrepWall = Boolean.getBoolean("mcfriend.grove.stand");
    static final boolean WALL = System.getProperty("fabric-api.gametest") != null;
    P corner2;
    int[] top;
    boolean planted2;
    boolean plantMore;
    final List<Grove.Felled> logHouse2 = new ArrayList<>();
    long holdTo = -4611686018427387904L;
    long searchIn = -4611686018427387904L;
    Object answerOnPrep;

    public static boolean off() {
        return WALL && !onPrepWall;
    }

    public boolean exists() {
        return this.corner2 != null && this.planted2;
    }

    boolean plantMore() {
        return this.plantMore;
    }

    void plantMore(boolean yes) {
        this.plantMore = yes;
    }

    public Set<String> mark2() {
        return java.util.Collections.singleton(this.exists() ? "роща есть" : "рощи нет");
    }

    public boolean inGrove(P p) {
        return this.corner2 != null
            && x(p) >= x(this.corner2)
            && x(p) < x(this.corner2) + 20
            && z(p) >= z(this.corner2)
            && z(p) < z(this.corner2) + 20;
    }

    public boolean own(Trees.Tree d3) {
        return d3 != null && !off() && this.inGrove(lower(d3));
    }

    public boolean giant(Trees.Tree d3) {
        return d3 != null && d3.giant() && !this.own(d3);
    }

    public static boolean byHome(BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        return home != null && BlockStock.offFromEdgeHome(home, who.getX(), who.getZ()) <= 64.0;
    }

    public void logHouse(W world3, Trees.Tree d3) {
        if (d3 != null && !off()) {
            long now2 = time(world3);
            this.logHouse2.removeIf(with -> with.lower().equals(d3.lower()) || now2 - with.whenName() >= 6000L || with.whenName() > now2);
            this.logHouse2.add(felled(d3, now2, this.inGrove(lower(d3))));

            while (this.logHouse2.size() > 12) {
                this.logHouse2.remove(0);
            }

            McFriend.LOGGER.info("Боря: роща — срубил дерево {}{}, через минуту за саженцами", PositionText.format(d3.lower()), this.inGrove(lower(d3)) ? " (в роще)" : "");
        }
    }

    List<Grove.Felled> call(W world3, BoryaEntity who) {
        long now2 = time(world3);
        this.logHouse2.removeIf(withX -> now2 - withX.whenName() >= 6000L || withX.whenName() > now2);
        long last2 = Long.MIN_VALUE;
        long earlySecond = Long.MAX_VALUE;

        for (Grove.Felled with : this.logHouse2) {
            last2 = Math.max(last2, with.whenName());
            if (with.call() > 0) {
                earlySecond = Math.min(earlySecond, with.whenName());
            }
        }

        boolean first = last2 != Long.MIN_VALUE && now2 - last2 >= 1200L;
        boolean second = earlySecond != Long.MAX_VALUE && (now2 - earlySecond >= 4800L || !this.leafHang(world3));
        if (second) {
            this.logHouse2.removeIf(withX -> withX.call() > 0 && loaded(world3, lower(withX)) && !hasSapling(world3, withX));
        }

        List<Grove.Felled> whereTo = new ArrayList<>();

        for (Grove.Felled with : this.logHouse2) {
            if ((with.call() == 0 ? first : second) && loaded(world3, lower(with)) && !(Math.sqrt(distanceSquared(who, with)) > 64.0)) {
                whereTo.add(with);
            }
        }

        if (whereTo.stream().noneMatch(withX -> hasSapling(world3, withX))) {
            return java.util.Collections.emptyList();
        }

        whereTo.sort(Comparator.comparingDouble(withX -> distanceSquared(who, withX)));
        return whereTo;
    }

    void withTake(List<Grove.Felled> which) {
        for (Grove.Felled with : which) {
            int i = this.logHouse2.indexOf(with);
            if (i >= 0) {
                if (with.call() == 0) {
                    this.logHouse2.set(i, new Grove.Felled(with.lower(), with.frameBox(), with.whenName(), with.inGrove(), 1));
                } else {
                    this.logHouse2.remove(i);
                }
            }
        }
    }

    public boolean hold2(long now2) {
        return now2 < this.holdTo;
    }

    void hold(long now2) {
        this.holdTo = now2 + 60L;
    }

    void release2() {
        this.holdTo = -4611686018427387904L;
    }

    boolean place3(W world3, BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        if (home == null) {
            return false;
        }

        if (this.corner2 != null) {
            double offFrom = BlockStock.offFromEdgeHome(home, x(this.corner2) + 10.0, z(this.corner2) + 10.0);
            if (offFrom > 32.0 && offFrom <= 104.0) {
                return true;
            }

            McFriend.LOGGER.info("Боря: роща — дом теперь в {} блоках от неё, ищу новое место", Math.round(offFrom));
            this.corner2 = null;
            this.top = null;
            this.planted2 = false;
            this.plantMore = false;
        }

        long now2 = time(world3);
        if (now2 - this.searchIn < 1200L) {
            return false;
        }

        this.searchIn = now2;
        return this.found(world3, who, home);
    }

    private boolean found(W world3, BoryaEntity who, HomeMemory.Home home) {
        double minX = home.x();
        double maxX = home.x();
        double minZ = home.z();
        double maxZ = home.z();

        for (float x : home.cornerX()) {
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
        }

        for (float z : home.cornerZ()) {
            minZ = Math.min(minZ, z);
            maxZ = Math.max(maxZ, z);
        }

        List<double[]> candidate = new ArrayList<>();

        for (int x = (int)Math.floor(minX - 64.0 - 20.0); x <= (int)Math.ceil(maxX + 64.0); x += 4) {
            for (int z = (int)Math.floor(minZ - 64.0 - 20.0); z <= (int)Math.ceil(maxZ + 64.0); z += 4) {
                double ts = BlockStock.offFromEdgeHome(home, x + 10.0, z + 10.0);
                if (!(ts > 64.0)
                    && !(BlockStock.offFromEdgeHome(home, x, z) < 32.0)
                    && !(BlockStock.offFromEdgeHome(home, x + 20, z) < 32.0)
                    && !(BlockStock.offFromEdgeHome(home, x, z + 20) < 32.0)
                    && !(BlockStock.offFromEdgeHome(home, x + 20, z + 20) < 32.0)
                    && !(BlockStock.offFromEdgeHome(home, x + 10.0, z) < 32.0)
                    && !(BlockStock.offFromEdgeHome(home, x + 10.0, z + 20) < 32.0)
                    && !(BlockStock.offFromEdgeHome(home, x, z + 10.0) < 32.0)
                    && !(BlockStock.offFromEdgeHome(home, x + 20, z + 10.0) < 32.0)) {
                    candidate.add(new double[]{x, z, ts});
                }
            }
        }

        candidate.sort((a, b) -> Double.compare(a[2], b[2]));
        BlockStock.Pit pit = who.stockBlock().place3();
        int checked = 0;

        for (double[] toward : candidate) {
            if (checked++ >= 400) {
                break;
            }

            int x = (int)toward[0];
            int z = (int)toward[1];
            if (pit == null || pit.center.getX() <= x - 12 || pit.center.getX() >= x + 20 + 12 || pit.center.getZ() <= z - 12 || pit.center.getZ() >= z + 20 + 12) {
                int[] height = tookOff(world3, x, z);
                if (height != null) {
                    this.corner2 = position(x, height[0], z);
                    this.top = height;
                    this.planted2 = false;
                    McFriend.LOGGER
                        .info(
                            "Боря: роща — место {} … {}, середина в {} блоках от края дома",
                            new Object[]{
                                describe(this.corner2), describe(position(x + 19, height[height.length - 1], z + 19)), Math.round(toward[2])
                            }
                        );
                    return true;
                }
            }
        }

        McFriend.LOGGER.info("Боря: роща — места нет (кандидатов {}, проверил {})", candidate.size(), Math.min(checked, candidate.size()));
        return false;
    }

    private int[] tookOff(W world3, int x0, int z0) {
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                if (!suitable(world3, x0 + i * 4 + 1, z0 + j * 4 + 1)) {
                    return null;
                }
            }
        }

        int[] top = new int[400];
        int bad = 0;
        int lower = Integer.MAX_VALUE;
        int height = Integer.MIN_VALUE;

        for (int dx = 0; dx < 20; dx++) {
            for (int dz = 0; dz < 20; dz++) {
                int x = x0 + dx;
                int z = z0 + dz;
                if (!loaded(world3, position(x, 0, z))) {
                    return null;
                }

                int y = elevation(world3, x, z);
                top[dx * 20 + dz] = y;
                if (!suitable(world3, x, z)) {
                    if (++bad > 24) {
                        return null;
                    }
                } else {
                    lower = Math.min(lower, y);
                    height = Math.max(height, y);
                }
            }
        }

        P ts = position(x0 + 10, (lower + height) / 2, z0 + 10);
        if (protectedSite(world3, ts)) {
            return null;
        }

        for (P p : box(x0 - 4, lower - 1, z0 - 4, x0 + 20 + 3, height + 1, z0 + 20 + 3)) {
            if (farmland(world3, p)) {
                return null;
            }
        }

        return top;
    }

    final int top(int x, int z) {
        return this.top[(x - x(this.corner2)) * 20 + z - z(this.corner2)];
    }

    P middle() {
        if (this.corner2 == null) {
            return null;
        }

        int x = x(this.corner2) + 10;
        int z = z(this.corner2) + 10;
        return position(x, this.top(x, z) + 1, z);
    }

    int must(W world3) {
        if (this.corner2 == null) {
            return 25;
        }

        int n = 0;

        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                if (this.cell(world3, i, j) == Grove.Cell.EMPTY) {
                    n++;
                }
            }
        }

        return n;
    }

    public P cellForCheck(int i, int j) {
        if (this.corner2 == null) {
            return null;
        }

        int x = x(this.corner2) + i * 4;
        int z = z(this.corner2) + j * 4;
        return position(x, this.top(x, z) + 1, z);
    }

    public P corner2() {
        return this.corner2;
    }

    public boolean foundForCheck(W world3, BoryaEntity who) {
        this.searchIn = -4611686018427387904L;
        return this.place3(world3, who);
    }

    public static int sides() {
        return 20;
    }

    public String brief() {
        return this.corner2 == null
            ? "рощи нет"
            : "роща " + describe(this.corner2) + (this.planted2 ? ", сажал" : ", ещё не сажал") + ", срубленных " + this.logHouse2.size();
    }

    static boolean free(BoryaEntity who) {
        if (!off() && !who.ordered() && !who.isSleeping() && !ErrandWorld.wet(who) && !who.inFaint()) {
            Task task2 = who.tasks().current();
            return task2 == null || task2 instanceof NothingToDo || task2 instanceof HomeIdle;
        } else {
            return false;
        }
    }

    abstract long time(W world);
    abstract int x(P p);
    abstract int z(P p);
    abstract String describe(P p);
    abstract P position(int x, int y, int z);
    abstract P lower(Trees.Tree tree);
    abstract P lower(Grove.Felled tree);
    abstract Grove.Felled felled(Trees.Tree tree, long time, boolean own);
    abstract boolean loaded(W world, P p);
    abstract double distanceSquared(BoryaEntity who, Grove.Felled tree);
    abstract boolean hasSapling(W world, Grove.Felled tree);
    abstract int elevation(W world, int x, int z);
    abstract boolean protectedSite(W world, P p);
    abstract boolean farmland(W world, P p);
    abstract Iterable<P> box(int x0, int y0, int z0, int x1, int y1, int z1);

    Grove.Cell cell(W world3, int i, int j) {
        for (int dx = 0; dx < 4; dx++) {
            for (int dz = 0; dz < 4; dz++) {
                int x = x(this.corner2) + i * 4 + dx;
                int z = z(this.corner2) + j * 4 + dz;
                P above = position(x, this.top(x, z) + 1, z);
                if (!loaded(world3, above)) {
                    return Grove.Cell.CANNOT;
                }

                if (occupied(world3, above)) {
                    return Grove.Cell.OCCUPIED;
                }
            }
        }

        return Grove.Cell.EMPTY;
    }

    List<Grove.SeedHole> plan(W world3, BoryaEntity who, R caseName) {
        List<Grove.SeedHole> plan = new ArrayList<>();
        if (this.corner2 == null) {
            return plan;
        }

        List<int[]> free = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                if (this.cell(world3, i, j) == Grove.Cell.EMPTY) {
                    free.add(new int[]{i, j});
                }
            }
        }

        shuffle(free, caseName);
        List<I> singles = new ArrayList<>();
        int dark = saplings(who, singles);
        shuffle(singles, caseName);
        int quad = dark / 4;
        List<int[]> darkCell = new ArrayList<>();

        for (int[] toward : free) {
            if (quad == 0 && singles.isEmpty()) {
                break;
            }

            if (quad > 0
                && (singles.isEmpty() || next(caseName, quad + singles.size()) < quad)
                && !this.darkerNearby(world3, toward[0], toward[1], darkCell)) {
                P p = this.seedHole(world3, toward[0], toward[1], true, darkOak(), caseName);
                if (p != null) {
                    plan.add(seed(p, darkOak(), true));
                    darkCell.add(toward);
                    quad--;
                    continue;
                }
            }

            if (!singles.isEmpty()) {
                I what = singles.get(singles.size() - 1);
                P p = this.seedHole(world3, toward[0], toward[1], false, what, caseName);
                if (p != null) {
                    plan.add(seed(p, what, false));
                    singles.remove(singles.size() - 1);
                }
            }
        }

        return plan;
    }

    private boolean darkerNearby(W world3, int i, int j, List<int[]> inPlan) {
        for (int[] toward : inPlan) {
            if (Math.abs(toward[0] - i) <= 1 && Math.abs(toward[1] - j) <= 1) {
                return true;
            }
        }

        for (int di = -1; di <= 1; di++) {
            for (int dj = -1; dj <= 1; dj++) {
                int ci = i + di;
                int cj = j + dj;
                if ((di != 0 || dj != 0) && ci >= 0 && cj >= 0 && ci < 5 && cj < 5) {
                    for (int dx = 0; dx < 4; dx++) {
                        for (int dz = 0; dz < 4; dz++) {
                            int x = x(this.corner2) + ci * 4 + dx;
                            int z = z(this.corner2) + cj * 4 + dz;
                            if (darkAt(world3, position(x, this.top(x, z) + 1, z))) {
                                return true;
                            }
                        }
                    }
                }
            }
        }

        return false;
    }

    private P seedHole(W world3, int i, int j, boolean quad, I sapling, R caseName) {
        List<int[]> shift = new ArrayList<>();
        shift.add(new int[]{0, 0});
        if (!quad) {
            shift.add(new int[]{0, 1});
            shift.add(new int[]{1, 0});
            shift.add(new int[]{1, 1});
        }
        shuffle(shift, caseName);
        for (int[] with : shift) {
            int x = x(corner2) + i * CELL + with[0];
            int z = z(corner2) + j * CELL + with[1];
            int y = top(x, z) + 1;
            P p = position(x, y, z);
            if (!fits(world3, p, sapling)) continue;
            if (!quad || sameLevel(world3, x + 1, y, z, sapling)
                    && sameLevel(world3, x, y, z + 1, sapling)
                    && sameLevel(world3, x + 1, y, z + 1, sapling)) return p;
        }
        return null;
    }

    private boolean sameLevel(W world, int x, int y, int z, I sapling) {
        return top(x, z) + 1 == y && fits(world, position(x, y, z), sapling);
    }

    boolean planted(W world, BoryaEntity who, Grove.SeedHole hole) {
        if (Grove.saplingState(hole.what()).isAir()) return false;
        if (!allFit(world, hole) || count(who, hole) < hole.where().size()) return false;
        if (net.donila.friend.module.dynamictrees.DynamicTreesModule.seed(hole.what())) {
            if (hole.where().size() != 1 || !plantDynamic(world, who, hole)) return false;
            consume(who, hole);
        } else {
            consume(who, hole);
            plantVanilla(world, who, hole);
        }
        planted2 = true;
        return true;
    }

    private <T> void shuffle(List<T> what, R random) {
        for (int i = what.size() - 1; i > 0; i--) {
            java.util.Collections.swap(what, i, next(random, i + 1));
        }
    }

    abstract boolean occupied(W world, P p);
    abstract boolean darkAt(W world, P p);
    abstract boolean fits(W world, P p, I sapling);
    abstract I darkOak();
    abstract Grove.SeedHole seed(P p, I item, boolean quad);
    abstract int next(R random, int bound);
    abstract int count(BoryaEntity who, Grove.SeedHole hole);
    abstract boolean plantDynamic(W world, BoryaEntity who, Grove.SeedHole hole);
    abstract void consume(BoryaEntity who, Grove.SeedHole hole);
    abstract void plantOne(W world, BoryaEntity who, P p, I item);
    abstract void announcePlanting(W world, BoryaEntity who, Grove.SeedHole hole);

    private void plantVanilla(W world, BoryaEntity who, Grove.SeedHole hole) {
        for (P p : locations(hole)) plantOne(world, who, p, species(hole));
        announcePlanting(world, who, hole);
    }

    static boolean onGround(double height, int base, java.util.function.BooleanSupplier leaves) {
        return !(height > base + 1.5) && !leaves.getAsBoolean();
    }

    final void writeGrove(CompanionTag tag) {
        if (this.corner2 != null && this.top != null) {
            tag.putLong("РощаУгол", pack(corner2));
            tag.putIntArray("РощаВерх", this.top);
        }

        tag.putBoolean("РощаСажал", this.planted2);
        tag.putBoolean("РощаДосадить", this.plantMore);
        List<CompanionTag> list2 = new ArrayList<>();

        for (Grove.Felled with : this.logHouse2) {
            CompanionTag t = new CompanionTag();
            t.putLong("Низ", with.lower().asLong());
            t.putLong("Когда", with.whenName());
            t.putBoolean("ВРоще", with.inGrove());
            t.putInt("Заходов", with.call());
            t.putDouble("X0", with.frameBox().minX);
            t.putDouble("Y0", with.frameBox().minY);
            t.putDouble("Z0", with.frameBox().minZ);
            t.putDouble("X1", with.frameBox().maxX);
            t.putDouble("Y1", with.frameBox().maxY);
            t.putDouble("Z1", with.frameBox().maxZ);
            list2.add(t);
        }

        tag.putChildren("РощаСрубленные", list2);
    }

    final void readGrove(CompanionTag tag, long now2) {
        this.corner2 = null;
        this.top = null;
        if (tag.contains("РощаУгол") && tag.contains("РощаВерх")) {
            int[] in = tag.getIntArray("РощаВерх");
            if (in.length == 400) {
                this.corner2 = unpack(tag.getLong("РощаУгол"));
                this.top = in;
            }
        }

        this.planted2 = tag.getBoolean("РощаСажал");
        this.plantMore = tag.getBoolean("РощаДосадить");
        this.logHouse2.clear();
        for (CompanionTag entry : tag.children("РощаСрубленные")) {
            logHouse2.add(felled(unpack(entry.getLong("Низ")), Math.min(entry.getLong("Когда"), now2),
                    entry.getBoolean("ВРоще"), entry.getInt("Заходов"),
                    entry.getDouble("X0"), entry.getDouble("Y0"), entry.getDouble("Z0"),
                    entry.getDouble("X1"), entry.getDouble("Y1"), entry.getDouble("Z1")));
        }
    }

    boolean timeToPlanted(W world3, BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        if (home != null && Grove.mayGo(Wood.world(who), who)) {
            int exists = Grove.inChest(Wood.world(who), home) + Grove.inSack(who);
            return exists >= 10 || this.plantMore && exists > 0 ? this.place3(world3, who) && !rain(world3, this.middle()) && this.must(world3) > 0 : false;
        } else {
            return false;
        }
    }

    boolean plantMoreStill(W world3) {
        return this.plantMore && this.corner2 != null && this.must(world3) > 0;
    }

    boolean nearby(BoryaEntity who) {
        if (who.stockBlock().byOwnHome(who)) {
            return true;
        }

        P ts = this.corner2 == null ? null : this.middle();
        return ts != null && Math.hypot(who.getX() - (x(ts) + 0.5), who.getZ() - (z(ts) + 0.5)) <= 20.0;
    }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who) && ErrandWorld.age(who) % 5 == 0 && !off()) {
            W world3 = world(who);
            BoryaEntity.PickedUp p = who.pickedUp();
            if (p != null && p != this.answerOnPrep) {
                this.answerOnPrep = p;
                if (p.offFrom() != null && Grove.sapling(p.what())) {
                    HomeMemory.Home home = who.home().home();
                    if (home != null) {
                        int was = Grove.inSack(who) - p.what().getCount() + Grove.inChest(Wood.world(who), home);
                        int must = this.must(world3);
                        if (was < must) {
                            who.answer2(Lines.SAPLING_THANKS, p.offFrom(), this.mark2());
                        } else if (was >= must + 64) {
                            who.answer2(Lines.SAPLING_MANY, p.offFrom(), this.mark2());
                        }
                    }
                }
            }
        }
    }

    public String forMark(W world3, BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        long search = time(world3) - this.searchIn;
        String searching = this.corner2 != null
            ? ""
            : (this.searchIn <= -2305843009213693952L ? ", место ещё не искал" : ", места нет (искал " + search / 20L + " с назад)");
        return this.brief()
            + searching
            + "; саженцев в сундуках дома "
            + (home == null ? "— (дома нет)" : Grove.inChest(Wood.world(who), home))
            + ", с собой "
            + Grove.inSack(who)
            + (off() ? "; роща выключена (стенд)" : "");
    }

    public void setDownForCheck(W world3, P corner2, boolean planted2) {
        int[] in = new int[400];

        for (int dx = 0; dx < 20; dx++) {
            for (int dz = 0; dz < 20; dz++) {
                in[dx * 20 + dz] = elevation(world3, x(corner2) + dx, z(corner2) + dz);
            }
        }

        this.corner2 = position(x(corner2), in[0], z(corner2));
        this.top = in;
        this.planted2 = planted2;
    }

    boolean leafHang(W world3) {
        for (Grove.Felled with : this.logHouse2) {
            if (with.call() != 0 && loaded(world3, lower(with))) {

                for (P p : box(
                    (int)Math.floor(with.frameBox().minX),
                    (int)Math.floor(with.frameBox().minY),
                    (int)Math.floor(with.frameBox().minZ),
                    (int)Math.ceil(with.frameBox().maxX) - 1,
                    (int)Math.ceil(with.frameBox().maxY) - 1,
                    (int)Math.ceil(with.frameBox().maxZ) - 1
                )) {
                    if (decay(world3, p)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private boolean suitable(W world, int x, int z) {
        if (!loaded(world, position(x, 0, z))) return false;
        int y = elevation(world, x, z);
        return ground(world, position(x, y, z)) && exposed(world, position(x, y + 1, z));
    }

    private boolean allFit(W world, Grove.SeedHole hole) {
        for (P p : locations(hole)) if (!fits(world, p, species(hole))) return false;
        return true;
    }

    private int saplings(BoryaEntity who, List<I> singles) {
        int dark = 0;
        for (int i = 0; i < slots(who); i++) {
            I item = seedAt(who, i);
            if (item == null) continue;
            int count = amount(who, i);
            if (item == darkOak()) dark += count;
            else for (int n = 0; n < count; n++) singles.add(item);
        }
        return dark;
    }

    static int cells(int count, int dark) { return count - dark + dark / 4; }

    static boolean canPlant(boolean day, boolean sleeping, double energy) {
        return day && !sleeping && energy >= 5.0;
    }

    static boolean stopPlanting(boolean sunset, boolean sleeping, double energy) {
        return sunset || sleeping || energy < 3.0;
    }

    abstract W world(BoryaEntity who);
    abstract long pack(P p);
    abstract P unpack(long pos);
    abstract Grove.Felled felled(P lower, long when, boolean own, int visits,
                                 double x0, double y0, double z0, double x1, double y1, double z1);
    abstract boolean decay(W world, P p);
    abstract boolean rain(W world, P p);
    abstract boolean ground(W world, P p);
    abstract boolean exposed(W world, P above);
    abstract List<P> locations(Grove.SeedHole hole);
    abstract I species(Grove.SeedHole hole);
    abstract int slots(BoryaEntity who);
    abstract int amount(BoryaEntity who, int slot);
    abstract I seedAt(BoryaEntity who, int slot);
}
