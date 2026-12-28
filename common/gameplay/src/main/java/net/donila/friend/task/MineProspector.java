package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.task.Pickaxe.Vein;
import net.donila.friend.task.Pickaxe.Decision;

/** Keep lessons, loot ownership and the active vein in one place. A recently uncovered
 * ore belongs to the player. A stalled vein becomes eligible again after moving away.
 */
public abstract class MineProspector<W,P,U,V,S,I,C extends P> extends PickaxeRoutine<P> {
    abstract long pack(P pos);
    abstract P unpack(long key);
    abstract P pos(int x, int y, int z);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract P freeze(P p);
    abstract double squared(P a, P b);
    abstract String label(P p);
    abstract long time(W level);
    abstract P here(BoryaEntity who);
    abstract U player(W level, BoryaEntity who, double range);
    abstract boolean together(W level, BoryaEntity who, U player);
    abstract boolean underground(W level, BoryaEntity who);
    abstract V eyes(BoryaEntity who);
    abstract P point(V eye);
    abstract double distance(P p, V point);
    abstract double playerDistance(P p, U player);
    abstract double away(P p, BoryaEntity who);
    abstract C cursor();
    abstract void set(C cursor, int x, int y, int z);
    abstract S state(W level, P pos);
    abstract boolean loaded(W level, P pos);
    abstract Underground.Ore kind(S state);
    abstract boolean skilled(S state);
    abstract boolean canMine(BoryaEntity who, S state);
    abstract boolean visible(W level, BoryaEntity who, P p);
    abstract boolean shownLava(W level, BoryaEntity who, P p, Decision decision);
    abstract boolean playerMining(BoryaEntity who, P p);
    abstract boolean playerOn(W level, P p);
    abstract boolean built(W level, P p);
    abstract boolean oreAt(W level, P p, Underground.Ore ore);
    abstract boolean open(W level, P p);
    abstract boolean hot(W level, BoryaEntity who, P p);
    abstract boolean wet(W level, P p);
    abstract Set<P> vein(W level, P p, Underground.Ore ore);
    abstract Vein vein(Set<P> points, Underground.Ore ore, S sample);
    abstract Set<P> cells(Vein vein);
    abstract Decision decide(W level, BoryaEntity who, P p);
    abstract int carried(BoryaEntity who, I item);
    abstract String key(I item);
    abstract String key(Underground.Ore ore);
    abstract Underground.Ore readOre(String key);
    abstract I readItem(String key);
    abstract boolean isPick(I what);
    abstract U findOwner(BoryaEntity who, UUID id);
    abstract boolean available(U player);
    abstract double ownerDistance(BoryaEntity who, U player);
    abstract W current(BoryaEntity who);
    abstract Iterable<P> placed(W level, P origin, int radius, long since);
    abstract boolean bed(S state);
    abstract P headboard(P pos, S state);
    abstract void lesson(U player);
    abstract I offhand(BoryaEntity who);
    abstract boolean showing(BoryaEntity who);
    abstract boolean displayed(BoryaEntity who, I item);
    abstract void clearDisplay(BoryaEntity who);

    public static final long IN_PLACE_MUST = 12000L;
    public static final long IN_PLACE_SELF = 36000L;
    public static final double IN_PLACE_NEAREST = 20.0;
    public static final int ORE_MUST = 2;
    static final long REMEMBERS_SHOW = 24000L;
    static final int SHOW = 32;
    static final String IRON = "к3";
    private final List<Shown> show = new ArrayList<>();
    private final Map<I, Integer> own2 = new LinkedHashMap<>();
    P selfOffFrom;
    static final double LEASH = 16.0;
    static final int ORE_VEIN_TICK = 600;
    static final double OFF_FROM_YOU_DAT = 24.0;
    static final long YOU_OPENED_WAIT = 100L;
    static final long THROW_NOT_TOUCHES_IT = 3600L;
    static final long NOT_TOOK_OUT = 1200L;
    static final int LAVA_AROUND = 2;
    static final int LAVA_UNDER = 4;
    long griefTo = -1L;
    Pickaxe.Vein oreVein;
    final Set<P> floorKnockedOut = new LinkedHashSet<>();
    final Set<P> placeLava = new HashSet<>();
    boolean crackleWillSay;
    private final Map<P, Long> notTouchesIt = new HashMap<>();
    final Set<Long> badPlace = new HashSet<>();
    private final List<YouBroke> youBroke = new ArrayList<>();
    private int searchIn = -1073741824;
    private P found2;
    public static boolean skillOnPrepWall;
    private static final boolean WALL = System.getProperty("fabric-api.gametest") != null;
    boolean otherPickaxe;
    static final double[] POINT_FACES = new double[]{0.0, -0.35, 0.35};
    static final double NEAREST = 2.5;
    static final double HAND_BUILDING = 3.7;
    private String selfLogBook;
    private int selfLogBookIn = -1073741824;
    private final Map<P, int[]> banOffFrom = new HashMap<>();
    private final Map<P, Integer> deferred2 = new HashMap<>();
    I show2;
    long oreYouDatIn = -1L;
    UUID oreYouDatWhomDat;
    static final long ASKED_ACROSS_PREP = 1200L;
    static final int BED_NEARBY = 8;
    static final long BED_FRESH = 2400L;
    static final double YOU_THERE = 8.0;
    P bedAfterSleep;
    boolean youWasThere;
    long wokeIn = -1L;
    boolean carryBed;
    public P thankedBehind;

    public static boolean can() {
        return MineProgress.take("к1");
    }

    public static boolean timeToLearns() {
        if (!can() && OpenSkills.mine()) {
            long inPlace = MineProgress.inPlaceInMine();
            return inPlace >= 36000L || inPlace >= 12000L && MineProgress.oreLearns().size() >= 2;
        } else {
            return false;
        }
    }

    @Override void expireShown(long now) { show.removeIf(p -> now - p.whenName() > 24000L); }
    public void show(BoryaEntity who, P where, Underground.Ore which) {
        if (where != null && which != null && !can()) {
            this.show.add(new Shown(freeze(where), which, MinePort.now(who)));

            while (this.show.size() > 32) {
                this.show.remove(0);
            }
        }
    }

    void youMines(W world3, BoryaEntity who, U you, P where, S what) {
        if (OpenSkills.mine() && together(world3, who, you)) {
            if (!MineProgress.take("к3")) {
                int levelN = MineProgress.addExperience(1);
                McFriend.LOGGER
                    .info(
                        "Боря: шахта — ты добыл руду при мне, +1 опыта ({} из {}{})",
                        new Object[]{MineProgress.experience(), MineProgress.needExperience(), levelN > 0 ? ", уровень " + levelN : ""}
                    );
            }

            Underground.Ore which = kind(what);
            if (which != null && !can()) {
                for (Shown p : this.show) {
                    if (p.which() == which && nearShown(p.where(), where)) {
                        if (MineProgress.plusOre(which.mark)) {
                            McFriend.LOGGER
                                .info(
                                    "Боря: учёба кирке — ты добыл руду, что я показал: {} (всего {} {})",
                                    new Object[]{which.mark, MineProgress.oreLearns().size(), MineProgress.oreLearns()}
                                );
                        }

                        return;
                    }
                }
            }
        }
    }

    private boolean nearShown(P shown, P where) {
        return squared(shown, where) <= 64.0;
    }

    public void mines(I what, int howMany) {
        if (howMany > 0) {
            this.own2.merge(what, howMany, Integer::sum);
        }
    }

    public int own2(BoryaEntity who, I what) {
        Integer n = this.own2.get(what);
        return n == null ? 0 : Math.min(n, carried(who, what));
    }

    public Map<I, Integer> own2(BoryaEntity who) {
        Map<I, Integer> exists = new LinkedHashMap<>();

        for (I what : this.own2.keySet()) {
            int n = this.own2(who, what);
            if (n > 0) {
                exists.put(what, n);
            }
        }

        return exists;
    }

    public void fromGave(I what, int howMany) {
        Integer n = this.own2.get(what);
        if (n != null) {
            if (n - howMany <= 0) {
                this.own2.remove(what);
            } else {
                this.own2.put(what, n - howMany);
            }
        }
    }

    boolean self() {
        return this.selfOffFrom != null;
    }

    boolean myOreVein(P where) {
        return this.my.stream().anyMatch(m -> squared(m, where) <= 9.0);
    }

    public static int tierPickaxe() {
        return howWiggle() ? trainedTier() : 5;
    }

    static int trainedTier() {
        if (MineProgress.take("к5")) {
            return 5;
        } else if (MineProgress.take("к4")) {
            return 4;
        } else if (MineProgress.take("к3")) {
            return 3;
        } else if (MineProgress.take("к2")) {
            return 2;
        } else {
            return can() ? 1 : 0;
        }
    }

    static String pickName(int tier) {
        switch (tier) {
            case 5: return "незеритовая кирка";
            case 4: return "алмазная кирка";
            case 3: return "железная кирка";
            case 2: return "каменная кирка";
            default: return "деревянная кирка";
        }
    }

    static String whichCan() { return pickName(trainedTier()); }

    public static boolean howWiggle() {
        return !WALL || skillOnPrepWall;
    }

    public static boolean masterNInDoes(BoryaEntity who) {
        return howWiggle() && can() && Pickaxe.existsMasterN(who) && !who.pickaxe().otherPickaxe;
    }

    P found(W world3, BoryaEntity who) {
        if (ErrandWorld.age(who) - this.searchIn < 20 && ErrandWorld.age(who) >= this.searchIn) {
            return this.found2;
        }

        this.searchIn = ErrandWorld.age(who);
        this.found2 = this.search(world3, who);
        return this.found2;
    }

    private P search(W world3, BoryaEntity who) {
        boolean self = this.self();
        if (can() && !Tiredness.tired(who) && (self || underground(world3, who)) && !(who.getHealth() <= who.getMaxHealth() / 2.0F)) {
            U you = player(world3, who, 40.0);
            if (you == null && !self) {
                return null;
            }

            long now2 = time(world3);
            this.notTouchesIt.values().removeIf(to -> to <= now2);
            this.tookOffBanAlongPlace();
            this.youBroke.removeIf(tr -> now2 - tr.whenName() > 100L);
            V eye2 = eyes(who);
            P center = point(eye2);
            int r = 16;
            List<P> fit = new ArrayList<>();
            OwnMine.Expedition expedition = self ? who.ownMine().trip() : null;
            C toward = cursor();

            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (dx * dx + dy * dy + dz * dz <= r * r) {
                            set(toward, x(center) + dx, y(center) + dy, z(center) + dz);
                            S s = state(world3, toward);
                            if (skilled(s)
                                && (expedition == null || expedition.accepts(kind(s)))
                                && !this.notTouchesIt.containsKey(toward)
                                && (self ? !(squared(toward, this.selfOffFrom) > 256.0) : !(playerDistance(toward, you) > 24.0))) {
                                fit.add(freeze(toward));
                            }
                        }
                    }
                }
            }

            fit.sort(Comparator.comparingDouble(bX -> distance(bX, eye2)));
            Set<P> past = new HashSet<>();
            int notSee = 0;
            int notTake = 0;
            int lavaWater = 0;

            for (P b : fit) {
                if (past.contains(b)) {
                    lavaWater++;
                } else {
                    S s = state(world3, b);
                    if (!canMine(who, s)) {
                        notTake++;
                    } else if (!visible(world3, who, b)) {
                        notSee++;
                    } else if (!playerMining(who, b) && !playerOn(world3, b) && !built(world3, b) && !this.youOpenedRecently(b)) {
                        Pickaxe.Decision r2 = decide(world3, who, b);
                        if (r2 == Pickaxe.Decision.WILL_GET) {
                            return b;
                        }

                        past.addAll(vein(world3, b, kind(s)));
                        lavaWater++;
                        if (!self && (r2 == Pickaxe.Decision.LAVA_BY || r2 == Pickaxe.Decision.LAVA_BEHIND) && shownLava(world3, who, b, r2)) {
                            return null;
                        }
                    }
                }
            }

            if (self && !fit.isEmpty()) {
                String result = fit.size() + " бл, не вижу " + notSee + ", у лавы или воды " + lavaWater + ", кирка не берёт " + notTake;
                if (!result.equals(this.selfLogBook) && ErrandWorld.age(who) - this.selfLogBookIn >= 200) {
                    this.selfLogBook = result;
                    this.selfLogBookIn = ErrandWorld.age(who);
                    McFriend.LOGGER
                        .info(
                            "Боря: добыча — руда не дальше {} бл от моего хода: {}; не беру; я в {}, смотрю от {}",
                            new Object[]{16, result, label(here(who)), label(this.selfOffFrom)}
                        );
                }
            }

            return null;
        } else {
            return null;
        }
    }

    private boolean youOpenedRecently(P b) {
        for (YouBroke tr : this.youBroke) {
            if (squared(tr.where(), b) <= 3.0) {
                return true;
            }
        }

        return false;
    }

    void youBrokeBlock(W world3, P where) {
        this.youBroke.add(new YouBroke(freeze(where), time(world3)));

        while (this.youBroke.size() > 32) {
            this.youBroke.remove(0);
        }
    }

    boolean began2(W world3, BoryaEntity who, P began) {
        S s = state(world3, began);
        Underground.Ore which = kind(s);
        OwnMine.Expedition expedition = this.self() ? who.ownMine().trip() : null;
        if (which == null || expedition != null && !expedition.accepts(which)) {
            return false;
        }

        this.oreVein = vein(vein(world3, began, which), which, s);
        this.my.addAll(cells(this.oreVein));
        this.badPlace.clear();
        this.deferred2.clear();
        this.found2 = null;
        this.searchIn = -1073741824;
        McFriend.LOGGER
            .info(
                "Боря: добыча — беру жилу: {} в {}, блоков {}, ты в {} бл",
                new Object[]{
                    which.mark,
                    label(began),
                    cells(this.oreVein).size(),
                    String.format(Locale.ROOT, "%.0f", away(began, who))
                }
            );
        return true;
    }

    P next(W world3, BoryaEntity who, P pastTense) {
        if (this.oreVein == null) {
            return null;
        }

        V eye2 = eyes(who);
        P best = null;
        double nearest = Double.MAX_VALUE;

        for (P b : cells(this.oreVein)) {
            double d3 = distance(b, eye2);
            if (!(d3 >= nearest)
                && loaded(world3, b)
                && oreAt(world3, b, this.oreVein.which)
                && open(world3, b)
                && !this.notTouchesIt.containsKey(b)
                && !playerOn(world3, b)
                && !built(world3, b)
                && !hot(world3, who, b)
                && !wet(world3, b)
                && !this.deferred(b)) {
                best = b;
                nearest = d3;
            }
        }

        return best;
    }

    int remained(W world3) {
        if (this.oreVein == null) {
            return 0;
        }

        int n = 0;

        for (P b : cells(this.oreVein)) {
            if (oreAt(world3, b, this.oreVein.which)) {
                n++;
            }
        }

        return n;
    }

    boolean dugTo2(W world3, BoryaEntity who) {
        return this.oreVein != null
            && (this.self() || player(world3, who, 24.0) != null)
            && who.getHealth() > who.getMaxHealth() / 2.0F
            && !Tiredness.tired(who)
            && Pickaxe.existsThan(who, this.oreVein.sample)
            && this.remained(world3) > 0
            && this.oreVein.withoutYouDat <= 600;
    }

    void noAvailableOre(W level) {
        // A player can step away on the very next tick. Keep the vein discoverable.
        if (this.oreVein != null) {
            for (P block : cells(this.oreVein)) {
                if (playerOn(level, block) && oreAt(level, block, this.oreVein.which)) {
                    this.releaseVein();
                    return;
                }
            }
        }
        this.throwName2(level, "докапывать нельзя");
    }

    void throwName2(W world3, String whySo) {
        if (this.oreVein != null) {
            long to = time(world3) + (this.self() ? 24000L : 3600L);

            for (P b : cells(this.oreVein)) {
                this.notTouchesIt.put(b, to);
            }

            McFriend.LOGGER
                .info(
                    "Боря: добыча — бросаю жилу ({}): {}, добыл {}, копал {} с",
                    new Object[]{whySo, this.oreVein.which.mark, this.oreVein.mines, this.oreVein.tick2 / 20}
                );
            this.deferred2.clear();
            this.oreVein = null;
        }
    }

    void dugTo(W world3) {
        if (this.oreVein != null) {
            for (P b : this.deferred2.keySet()) {
                if (oreAt(world3, b, this.oreVein.which)) {
                    this.cannotReach2(world3, b);
                }
            }
        }

        this.deferred2.clear();
        this.oreVein = null;
    }

    void releaseVein() {
        this.oreVein = null;
        this.deferred2.clear();
        this.found2 = null;
        this.searchIn = -1073741824;
    }

    void cannotReach2(W world3, P b) {
        this.notTouchesIt.put(freeze(b), time(world3) + (this.self() ? 24000L : 1200L));
        if (this.self()) {
            int[] was = this.banOffFrom.get(b);
            this.banOffFrom.put(freeze(b), new int[]{x(this.selfOffFrom), y(this.selfOffFrom), z(this.selfOffFrom), was == null ? 0 : was[3] + 1});
        }
    }

    private void tookOffBanAlongPlace() {
        if (this.self() && !this.banOffFrom.isEmpty()) {
            for (Entry<P, int[]> e : this.banOffFrom.entrySet()) {
                int[] o = e.getValue();
                if (o[3] < 2 && squared(this.selfOffFrom, pos(o[0], o[1], o[2])) >= 9.0) {
                    this.notTouchesIt.remove(e.getKey());
                    o[3]++;
                    o[0] = -536870912;
                }
            }
        }
    }

    void deferred3(P b) {
        if (this.oreVein != null) {
            this.deferred2.put(freeze(b), this.oreVein.mines);
        }
    }

    private boolean deferred(P b) {
        Integer was = this.deferred2.get(b);
        return was != null && this.oreVein != null && was >= this.oreVein.mines;
    }

    void badPlace2(P toward) {
        this.badPlace.add(pack(toward));
    }

    private final class Shown {
        private final P point;
        private final Underground.Ore ore;
        private final long tick;
        Shown(P point, Underground.Ore ore, long tick) { this.point = point; this.ore = ore; this.tick = tick; }
        P where() { return point; }
        Underground.Ore which() { return ore; }
        long whenName() { return tick; }
    }

    private final class YouBroke {
        private final P point;
        private final long tick;
        YouBroke(P point, long tick) { this.point = point; this.tick = tick; }
        P where() { return point; }
        long whenName() { return tick; }
    }

    final void writePickaxe(CompanionTag tag) {
        List<CompanionTag> items = new ArrayList<>();
        for (Entry<I, Integer> item : own2.entrySet()) {
            CompanionTag entry = new CompanionTag();
            entry.putString("id", key(item.getKey()));
            entry.putInt("n", item.getValue());
            items.add(entry);
        }
        tag.putChildren("КиркаСвояРуда", items);
        List<CompanionTag> points = new ArrayList<>();
        for (Shown point : show) {
            CompanionTag entry = new CompanionTag();
            entry.putLong("где", pack(point.where()));
            entry.putString("руда", key(point.which()));
            entry.putLong("когда", point.whenName());
            points.add(entry);
        }
        tag.putChildren("КиркаПоказал", points);
        tag.putBoolean("КиркаОкноЖдёт", this.windowWait);
        tag.putBoolean("КиркаТрещала", this.crackleWillSay);
        tag.putLong("КиркаСломалась", this.brokeIn);
        tag.putBoolean("КиркаПросил", this.askedBehindDescent);
        if (this.bedAfterSleep != null) {
            tag.putLong("КиркаКроватьСна", pack(this.bedAfterSleep));
        }

        tag.putBoolean("КиркаТыБылТут", this.youWasThere);
        tag.putLong("КиркаПроснулся", this.wokeIn);
        tag.putBoolean("КиркаНесётКровать", this.carryBed);
    }

    final void readPickaxe(CompanionTag tag) {
        own2.clear();
        for (CompanionTag entry : tag.children("КиркаСвояРуда")) {
            I item = readItem(entry.getString("id"));
            if (item != null) mines(item, entry.getInt("n"));
        }
        show.clear();
        for (CompanionTag entry : tag.children("КиркаПоказал")) {
            try {
                show.add(new Shown(unpack(entry.getLong("где")), readOre(entry.getString("руда")), entry.getLong("когда")));
            } catch (IllegalArgumentException unknown) {
                // Ignore ore names no longer present in this version.
            }
        }
        this.windowWait = tag.getBoolean("КиркаОкноЖдёт");
        this.crackleWillSay = tag.getBoolean("КиркаТрещала");
        this.brokeIn = tag.contains("КиркаСломалась") ? tag.getLong("КиркаСломалась") : -1L;
        this.askedBehindDescent = tag.getBoolean("КиркаПросил");
        this.bedAfterSleep = tag.contains("КиркаКроватьСна") ? unpack(tag.getLong("КиркаКроватьСна")) : null;
        this.youWasThere = tag.getBoolean("КиркаТыБылТут");
        this.wokeIn = tag.contains("КиркаПроснулся") ? tag.getLong("КиркаПроснулся") : -1L;
        this.carryBed = tag.getBoolean("КиркаНесётКровать");
    }

    void byLava(W world3, P b) {
        if (placeLava.size() > 256) placeLava.clear();
        placeLava.add(freeze(b));
        cannotReach2(world3, b);
    }

    U oreYouDat(BoryaEntity who) {
        U you = oreYouDatWhomDat == null ? null : findOwner(who, oreYouDatWhomDat);
        return you != null && available(you) && ownerDistance(who, you) <= 64.0 ? you : null;
    }

    public void broke(BoryaEntity who, I what) {
        if (!isPick(what) || !ErrandWorld.server(who)) return;
        boolean hasOwnerPick = Pickaxe.existsMasterN(who);
        boolean owners = wasMasterN && !hasOwnerPick;
        wasMasterN = hasOwnerPick;
        brokeIn = MinePort.now(who);
        if (owners) griefTo = brokeIn + 60L;
        Remark.say2(who, owners ? Lines.MINE_PICKAXE_OWNER_ALL : Lines.MINE_PICKAXE_ALL, null);
        McFriend.LOGGER.info("Боря: кирка сломалась — {}", owners ? "кирка хозяйки" : what);
    }

    public P youSetDownBed(BoryaEntity who) {
        if (!ErrandWorld.server(who)) return null;
        W level = current(who);
        for (P p : placed(level, here(who), 8, time(level) - 2400L)) {
            S s = state(level, p);
            if (bed(s)) return headboard(p, s);
        }
        return null;
    }

    public void wokeInMine(BoryaEntity who, W world3, P bed) {
        U you = player(world3, who, 512.0);
        bedAfterSleep = bed == null ? null : freeze(bed);
        youWasThere = you != null && ownerDistance(who, you) <= 8.0;
        wokeIn = time(world3);
        McFriend.LOGGER.info("Боря: сон в шахте — выспался до 7, ты {}", you == null ? "далеко" : String.format(Locale.ROOT, "в %.0f бл", ownerDistance(who, you)));
    }

    @Override void recoverOffhand(BoryaEntity who) {
        if (showing(who)) {
            show2 = offhand(who);
            byTakeShow(who);
        }
    }

    static void byTakeShow(BoryaEntity who) {
        who.show2(false);
        Received.byTakeFromHand(who);
        who.pickaxe().finishDisplay(who);
    }

    final void finishDisplay(BoryaEntity who) {
        if (show2 != null && displayed(who, show2)) clearDisplay(who);
        show2 = null;
    }

    @Override void openLesson(BoryaEntity who) {
        U owner = player(current(who), who, 64.0);
        if (owner != null) {
            windowWait = false;
            lesson(owner);
        }
    }
}
