package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.task.OwnMine.Goal;
import net.donila.friend.task.OwnMine.Step;
import net.donila.friend.task.OwnMine.Expedition;

/** Runtime mine memory. Coordinates and the saved goal names remain native to each world. */
public abstract class MineState<P> extends MinePreparation<P> {
    public static final int NORM_OFF_FROM = 8;
    public static final int NORM_TO = 32;
    public static final long TRIP_NOT_LONG = 24000L;
    public static final int BELT = 3;
    public static final int CORRIDOR = 64;
    public static final int BRANCH = 16;
    public static final int BETWEEN = 3;
    public static final int STOREY_STEP = 5;
    static final int DANGEROUS_CLOSE = 6;
    static final int DANGEROUS_GO_AROUND = 14;
    static final int DANGEROUS_PRICE = 150;
    public static final double FAR = 200.0;

    public static int belt(int y) {
        return y >= OwnMine.UPPER_BOUNDARY ? 0 : (y >= OwnMine.MIDDLE_BOUNDARY ? 1 : 2);
    }

    public static boolean canCraftIronPickaxe(BoryaEntity who) {
        return ErrandWorld.server(who) && new MinePort(who).ironAvailable();
    }

    public static int carriedTorchCount(BoryaEntity who) { return OwnMine.TORCH.carried(who); }
    public static boolean prepareTorchesFromBag(BoryaEntity who) { return TorchBatch.prepare(who); }

    static boolean placeTorch(BoryaEntity who, java.util.function.BooleanSupplier place) {
        return OwnMine.TORCH.place(who, place);
    }

    final void requestFrom(BoryaEntity who, UUID player, Goal goal) {
        if (MinePort.valid(who, player)) ask(who, player, MinePort.now(who), goal);
    }

    final void finishChest(BoryaEntity who, boolean sameWorld) {
        if (sameWorld) MinePrep.arrive(who, MinePort.reached(who));
    }

    abstract OwnMine.DroveOff encounter(P angry, List<P> wall, long when);

    public void droveAway(P angry, List<P> wall, long when) {
        droveAway2 = encounter(frozen(angry), wall == null ? java.util.Collections.emptyList() : java.util.Collections.unmodifiableList(new ArrayList<>(wall)), when);
    }

    public static String missing(BoryaEntity who, Goal goal) {
        return supplies(who, goal, false);
    }

    private static String supplies(BoryaEntity who, Goal goal, boolean commit) {
        if (goal == Goal.DIAMOND && (Pickaxe.tierPickaxe() < 3 || !OwnMine.hasDiamondMiningPick(who))) {
            return "Нужна железная кирка или лучше";
        }
        if (goal == Goal.TOP && !OwnMine.hasIronMiningPick(who)) {
            return "Нужна каменная кирка или лучше";
        }
        if (!HimselfIntoMine.existsFood(who)) return "Нужна еда в дорогу";
        if (OwnMine.carriedTorchCount(who) < 4 && !new MineTorches(who).batch(commit)) return "Нужны хотя бы четыре факела";
        return "";
    }

    public static boolean provision(BoryaEntity who, Goal goal) {
        return supplies(who, goal, true).isEmpty();
    }

    public static boolean heightFloorN(int belt, int y) {
        if (OwnMine.belt(y) != belt) return false;
        int base = OwnMine.FLOOR_N[belt];
        return Math.floorMod(base - y, OwnMine.STOREY_STEP) == 0 && (belt == 2 ? y >= base : y <= base);
    }

    static String goalLabel(Goal goal) {
        switch (goal) {
            case ALL: return "За разной рудой";
            case TOP: return "За углём и железом";
            case DIAMOND: return "За алмазами";
            default: throw new IllegalStateException(goal.name());
        }
    }

    // The old status panel includes ore counts, while the wheel uses the phase alone.
    public String status() {
        if (deepWorld()) return wheelStatus();
        if (preparing()) return goalLabel(goal) + " · " + preparationStatus();
        if (trip == null) return "";
        String state = returning() ? "возвращаюсь" : trip.step2 == Step.PLACE ? "ищу вход" : "добываю";
        return goalLabel(trip.goal()) + " · " + state + " " + trip.all2() + "/" + trip.norm;
    }

    public String wheelStatus() {
        Goal selected = trip == null ? (preparing() ? goal : null) : trip.goal();
        if (selected == null) return "";
        String phase = trip == null ? "Готовится к шахте" : returning() ? "Возвращается с вылазки"
            : trip.step2 == Step.PLACE ? "Ищет вход в шахту" : "В шахте";
        return phase + " · " + goalLabel(selected);
    }

    final boolean returning() {
        return (!deepWorld() && !trip.throwName.isEmpty()) || trip.step2 == Step.UP ||
            trip.step2 == Step.FROM_GIVE || trip.step2 == Step.AT_MET;
    }

    abstract P frozen(P pos);
    abstract double distance(P first, P second);
    abstract double distance(P point, int x, int y, int z);
    abstract boolean ownerPresent(BoryaEntity who);
    abstract void setGoal(OwnMine.Expedition trip, OwnMine.Goal goal);
    abstract boolean deepWorld();
    abstract P position(BoryaEntity who);
    abstract P offset(P p, int x, int y, int z);
    abstract long pack(P p);
    abstract P unpack(long key);
    abstract int height(P p);
    abstract double feetDistance(BoryaEntity who, P p);
    abstract MineLevel<P> level(int index);
    abstract P end(OwnMine.WorkingFace face);
    abstract String savedStep(Step step);
    abstract Step readStep(String key);
    abstract String savedGoal(Goal goal);
    abstract Goal readGoal(String key);
    abstract void finishTrip(BoryaEntity who, HimselfIntoMine current);

    P entrance;
    final List<P> step = new ArrayList<>();
    final Set<Long> floor22 = new HashSet<>();
    final Set<Long> own = new HashSet<>();
    final Set<Long> place2 = new HashSet<>();
    final Map<Long, Integer> move22 = new HashMap<>();
    final OwnMine.Storey[] floorN = new OwnMine.Storey[]{new OwnMine.Storey(), new OwnMine.Storey(), new OwnMine.Storey()};
    final List<P> crumbs2 = new ArrayList<>();
    final List<P> danger = new ArrayList<>();
    final List<P> wall2 = new ArrayList<>();
    OwnMine.DroveOff droveAway2;
    boolean upSelf;
    final Set<P> notDig = new HashSet<>();
    P window;
    long calmWith = -1L;
    long boxWith = -1L;
    long boxSaw = -1L;
    OwnMine.Expedition trip;
    boolean returnButton;

    public void crumbs(P where) {
        if (!this.wasThere(where, 1.0)) {
            this.crumbs2.add(frozen(where));
            if (this.crumbs2.size() > 600) {
                this.crumbs2.remove(0);
            }
        }
    }

    public boolean wasThere(P where, double nearest) {
        for (P crumbs : this.crumbs2) {
            if (distance(crumbs, where) < nearest * nearest) {
                return true;
            }
        }

        return false;
    }

    public void dangerous(P where) {
        if (!this.dangerousNearest(where, 3.0)) {
            this.danger.add(frozen(where));
            if (this.danger.size() > 24) {
                this.danger.remove(0);
            }
        }
    }

    public List<P> danger() {
        return this.danger;
    }

    public boolean dangerousNearest(P where, double nearest) {
        for (P o : this.danger) {
            if (distance(o, where) < nearest * nearest) {
                return true;
            }
        }

        return false;
    }

    int priceDanger(int x, int y, int z, P startN) {
        int price = 0;

        for (P o : this.danger) {
            double far = distance(o, x, y, z);
            if (far < 36.0 && far <= distance(o, startN)) {
                return -1;
            }

            if (far < 196.0) {
                price += 150;
            }
        }

        return price;
    }

    public void wall(P where) {
        this.wall2.add(frozen(where));
        if (this.wall2.size() > 64) {
            this.wall2.remove(0);
        }
    }

    public List<P> wall2() {
        return this.wall2;
    }

    public OwnMine.DroveOff takeDroveAway() {
        OwnMine.DroveOff with = this.droveAway2;
        this.droveAway2 = null;
        return with;
    }

    public void upSelf(boolean self) {
        this.upSelf = self;
    }

    public boolean upSelf() {
        return this.upSelf;
    }

    public Set<P> notDig() {
        return this.notDig;
    }

    public void ban(Set<P> wall2) {
        this.notDig.clear();
        this.notDig.addAll(wall2);
    }

    public P window() {
        return this.window;
    }

    public void window(P window) {
        this.window = window == null ? null : frozen(window);
    }

    public long calmWith() {
        return this.calmWith;
    }

    public void calmWith(long with) {
        this.calmWith = with;
    }

    public long boxWith() {
        return this.boxWith;
    }

    public void boxWith(long with) {
        this.boxWith = with;
    }

    public long boxSaw() {
        return this.boxSaw;
    }

    public void boxSaw(long with) {
        this.boxSaw = with;
    }

    public OwnMine.Expedition trip() {
        return this.trip;
    }

    public boolean inTrip() {
        return this.trip != null && this.trip.go2();
    }

    public OwnMine.Expedition began2(UUID whose, long now2, int norm, boolean behindMe) {
        return this.began2(whose, now2, norm, behindMe, OwnMine.Goal.ALL);
    }

    public OwnMine.Expedition began2(UUID whose, long now2, int norm, boolean behindMe, OwnMine.Goal goals2) {
        clearPreparation();
        OwnMine.Expedition p = new OwnMine.Expedition();
        setGoal(p, goals2 == null ? OwnMine.Goal.ALL : goals2);
        p.start(whose, now2, norm, behindMe, exists(), deepWorld());
        this.trip = p;
        this.returnButton = false;
        this.notDig.clear();
        return p;
    }

    public void ended(boolean button) {
        this.trip = null;
        this.upSelf = false;
        this.notDig.clear();
        this.returnButton = button;
    }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.age(who) % 20 == 0 && ErrandWorld.server(who)) {
            MinePrep.update(who);
            if (this.returnButton) {
                if (OreIntoChest.carry(who).isEmpty() || ownerPresent(who)) {
                    this.returnButton = false;
                    if (!who.mine().cannotBehindByYou()) {
                        who.flip("ходить за мной", true);
                    }
                }
            }
        }
    }

    final void forgetsFloorN() {
        move22.clear();
        crumbs2.clear();
        danger.clear();
        wall2.clear();
        for (OwnMine.Storey level : floorN) level.reset();
    }

    public void forgets() {
        clearPreparation();
        clearShaft();
    }

    private void clearShaft() {
        this.entrance = null;
        this.step.clear();
        this.floor22.clear();
        this.own.clear();
        this.place2.clear();
        this.forgetsFloorN();
        this.trip = null;
        this.returnButton = false;
    }

    public UUID requesterId() { return trip == null ? requester : trip.whose; }

    public boolean canFinish(UUID owner) {
        return owner != null && (trip == null ? ownsPreparation(owner)
            : owner.equals(trip.whose) && trip.outbound() && trip.throwName.isEmpty());
    }

    public boolean finish(BoryaEntity who, UUID owner) {
        if (!canFinish(owner) || !ErrandWorld.server(who)) return false;
        Task current = who.tasks().current();
        if (trip == null) {
            clearPreparation();
            if (current instanceof MinePrep) who.stop();
            who.bubble().say2("Ладно, в шахту сегодня не пойду.");
        } else {
            finishTrip(who, current instanceof HimselfIntoMine ? (HimselfIntoMine)current : null);
        }
        return true;
    }

    public boolean finish(UUID owner) {
        if (!canFinish(owner)) return false;
        if (trip == null) clearPreparation();
        else trip.throwName = "по просьбе";
        return true;
    }

    public OwnMine.Storey storey(int belt) { return floorN[belt]; }

    private static final int[][] NEIGHBOURS = {{0, 0}, {0, -1}, {0, 1}, {1, 0}, {-1, 0}};
    public int storeyWhere(BoryaEntity who) {
        P here = position(who);
        for (int[] d : NEIGHBOURS) {
            Integer belt = move22.get(pack(offset(here, d[0], 0, d[1])));
            if (belt != null) return belt;
        }
        return -1;
    }

    public int storeyCell(P feet) { return move22.getOrDefault(pack(feet), -1); }

    public void beganStorey(int belt, P platform, int along) {
        level(belt).began2(platform, along);
    }

    public void pastTense(int belt, OwnMine.WorkingFace face) {
        level(belt).pastTense(face);
        accountForMove(belt, end(face));
    }

    private void accountForMove(int belt, P feet) {
        accountFor(feet, 2);
        move22.put(pack(feet), belt);
    }

    private void accountFor(P feet, int clearance) {
        place2.add(pack(feet));
        floor22.add(pack(offset(feet, 0, -1, 0)));
        for (int dy = 0; dy < clearance; dy++) own.add(pack(offset(feet, 0, dy, 0)));
    }

    public void add(P feet) {
        P point = frozen(feet);
        step.add(point);
        accountFor(point, 3);
    }

    public boolean exists() { return entrance != null && !step.isEmpty(); }
    public P entrance() { return entrance; }
    public List<P> step() { return step; }
    public P lower() { return step.isEmpty() ? null : step.get(step.size() - 1); }
    public boolean floor2(P where) { return floor22.contains(pack(where)); }
    public boolean own2(P where) { return own.contains(pack(where)); }
    public boolean place3(P feet) { return place2.contains(pack(feet)); }

    public boolean storeyPlanned(P where) {
        for (int i = 0; i < floorN.length; i++) if (level(i).planned(where)) return true;
        return false;
    }

    public void foundOn(P point) {
        entrance = frozen(point);
        step.clear();
        floor22.clear();
        own.clear();
        place2.clear();
        forgetsFloorN();
        add(point);
    }

    public int trim(int to) {
        if (to < 0 || to >= step.size() - 1) return 0;
        int previous = step.size();
        Set<Long> removed = new HashSet<>();
        for (int i = to + 1; i < previous; i++) removed.add(pack(step.get(i)));
        step.subList(to + 1, previous).clear();
        floor22.clear();
        own.clear();
        place2.clear();
        move22.clear();
        for (P point : step) accountFor(point, 3);
        for (int i = 0; i < floorN.length; i++) {
            MineLevel<P> level = level(i);
            if (level.began() && removed.contains(pack(level.platform()))) level.reset();
            for (P cell : level.cell2()) accountForMove(i, cell);
        }
        return previous - step.size();
    }

    enum Fill { GRASS, DIRT, STONE, DEEP }
    interface Terrain<P> {
        int ground(P p);
        boolean empty(P p);
        void restore(P p, Fill material);
    }

    final void backfill(Terrain<P> terrain) {
        List<P> cells = new ArrayList<>(step);
        for (int i = 0; i < floorN.length; i++) cells.addAll(level(i).cell2());
        for (P cell : cells) {
            int ground = terrain.ground(cell);
            for (int i = 0; i < 3; i++) {
                P p = offset(cell, 0, i, 0);
                int y = height(p);
                if (y >= ground || !terrain.empty(p)) continue;
                terrain.restore(p, y == ground - 1 ? Fill.GRASS : y >= ground - 4 ? Fill.DIRT : y >= 0 ? Fill.STONE : Fill.DEEP);
            }
        }
        clearShaft();
    }

    public int whereI(BoryaEntity who) { return nearest(who, true); }
    public int nearest2(BoryaEntity who) { return nearest(who, false); }

    private int nearest(BoryaEntity who, boolean nearby) {
        int best = -1;
        double nearest = nearby ? 1.6 * 1.6 : Double.MAX_VALUE;
        int y = height(position(who));
        for (int i = 0; i < step.size(); i++) {
            P point = step.get(i);
            if (nearby && Math.abs(height(point) - y) > 1) continue;
            double far = feetDistance(who, point);
            if (far < nearest) {
                nearest = far;
                best = i;
            }
        }
        return best;
    }

    public static int norm(int levelN, int last) {
        if (last <= 1) {
            return 32;
        }

        int by = Math.max(1, Math.min(last, levelN));
        return 8 + Math.round((float)(24 * (by - 1)) / (last - 1));
    }

    public boolean guest() {
        return this.trip != null && this.trip.guest;
    }

    private long[] packed(List<P> points) {
        long[] result = new long[points.size()];
        for (int i = 0; i < result.length; i++) result[i] = pack(points.get(i));
        return result;
    }

    final void writeMine(CompanionTag tag) {
        CompanionTag tr = new CompanionTag();
        if (entrance != null) {
            tr.putLong("entry", pack(entrance));
            tr.putLongArray("steps", packed(step));
            for (int i = 0; i < floorN.length; i++) tr.put("floor" + i, level(i).save());
            tr.putLongArray("crumbs", packed(crumbs2));
            tr.putLongArray("danger", packed(danger));
            tr.putLongArray("walls", packed(wall2));
        }
        tr.putBoolean("button", this.returnButton);
        if (waitRain()) {
            tr.putString("rainGoal", savedGoal(this.goal));
            tr.putUuid("rainOwner", this.requester);
            tr.putLong("rainSince", this.since);
        }
        if (this.trip != null) {
            CompanionTag p = new CompanionTag();
            if (this.trip.whose != null) {
                p.putUuid("owner", this.trip.whose);
            }
            p.putString("goal", savedGoal(this.trip.goal()));
            p.putLong("start", this.trip.began);
            p.putInt("quota", this.trip.norm);
            p.putIntArray("share", this.trip.share2);
            p.putIntArray("got", this.trip.mines);
            p.putIntArray("kinds", this.trip.kind2);
            p.putString("step", savedStep(this.trip.step2));
            p.putBoolean("follow", this.trip.behindMe);
            p.putString("quit", this.trip.throwName);
            p.putLong("notBefore", this.trip.notEarly);
            p.putBoolean("guest", this.trip.guest);
            p.putInt("scared", this.trip.droveAway2);
            p.putBoolean("upself", this.upSelf);
            tr.put("trip", p);
        }
        tag.put("СвояШахта", tr);
    }

    final void readMine(CompanionTag tag, long now2) {
        forgets();
        droveAway2 = null;
        upSelf = false;
        window = null;
        notDig.clear();
        if (!tag.contains("СвояШахта")) return;
        CompanionTag tr = tag.child("СвояШахта");
        UUID rainOwner = tr.uuid("rainOwner");
        if (rainOwner != null) {
            phase = Phase.RAIN;
            goal = readGoal(tr.getString("rainGoal"));
            requester = rainOwner;
            since = Math.min(tr.getLong("rainSince"), now2);
        }
        if (tr.contains("entry")) {
            entrance = unpack(tr.getLong("entry"));
            for (long tier : tr.getLongArray("steps")) add(unpack(tier));
            if (step.isEmpty()) add(entrance);
            for (int i = 0; i < floorN.length; i++) {
                level(i).load(tr.child("floor" + i));
                for (P cell : level(i).cell2()) accountForMove(i, cell);
            }
            for (long value : tr.getLongArray("crumbs")) crumbs2.add(unpack(value));
            for (long value : tr.getLongArray("danger")) danger.add(unpack(value));
            for (long value : tr.getLongArray("walls")) wall2.add(unpack(value));
        }
        this.returnButton = tr.getBoolean("button");
        if (tr.contains("trip")) {
            CompanionTag p = tr.child("trip");
            Expedition trip = new Expedition();
            setGoal(trip, readGoal(p.getString("goal")));
            trip.whose = p.uuid("owner");
            trip.began = Math.min(p.getLong("start"), now2);
            trip.norm = Math.max(1, p.getInt("quota"));
            int[] share2 = p.getIntArray("share");
            int[] mines = p.getIntArray("got");
            for (int i = 0; i < 3; ++i) {
                trip.share2[i] = i < share2.length ? share2[i] : 0;
                trip.mines[i] = i < mines.length ? mines[i] : 0;
            }
            int[] kind2 = p.getIntArray("kinds");
            for (int i = 0; i < trip.kind2.length && i < kind2.length; ++i) {
                trip.kind2[i] = kind2[i];
            }
            try {
                trip.step2 = readStep(p.getString("step"));
            }
            catch (IllegalArgumentException unknown) {
                trip.step2 = Step.UP;
            }
            trip.behindMe = p.getBoolean("follow");
            trip.throwName = p.getString("quit");
            trip.notEarly = p.contains("notBefore") ? Math.min(p.getLong("notBefore"), now2 + 1200L) : -1L;
            trip.guest = p.getBoolean("guest");
            trip.droveAway2 = p.getInt("scared");
            this.upSelf = p.getBoolean("upself");
            if (!this.exists() && trip.step2 == Step.DOWN) {
                trip.step2 = Step.PLACE;
            }
            this.trip = trip;
        }
    }

}
