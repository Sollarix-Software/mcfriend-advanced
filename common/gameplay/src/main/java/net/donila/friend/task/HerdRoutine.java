package net.donila.friend.task;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.BranchPerks;
import net.donila.friend.skills.BranchEvents;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.SkillTiers;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Разведение животных кормом и стрижка овец ножницами. */
abstract class HerdRoutine<A, S extends A, I, P> implements Task {
    static final int RANK = 2;
    private static final double TOOK_OUT = 7.84;
    abstract List<A> animals(BoryaEntity who, double range);
    abstract S sheep(BoryaEntity who, double range);
    abstract boolean shearable(S sheep);
    abstract boolean ready(A animal);
    abstract double distance(A a, A b);
    abstract double distance(BoryaEntity who, A animal);
    abstract void approach(Parcel parcel, BoryaEntity who, A animal, double range);
    abstract void look(BoryaEntity who, A animal);
    abstract String name(A animal);
    abstract void feed(BoryaEntity who, A animal);
    abstract void cut(BoryaEntity who, S sheep);
    abstract boolean empty(I stack);
    abstract boolean precious(I stack);
    abstract boolean eats(A animal, I stack);

    final Predicate<I> fodderFor(A animal) {
        return stack -> !empty(stack) && !precious(stack) && animal != null && eats(animal, stack);
    }

    static boolean breedable(boolean alive, boolean baby, int age, boolean inLove, boolean sitting) {
        return alive && !baby && age == 0 && !inLove && !sitting;
    }

    static <D> void collectWool(java.util.function.Supplier<List<D>> around, Runnable shear,
                                Predicate<D> wool, java.util.function.Consumer<D> take) {
        java.util.Set<D> existing = new java.util.HashSet<>(around.get());
        shear.run();
        for (D drop : around.get()) if (!existing.contains(drop) && wool.test(drop)) take.accept(drop);
    }

    abstract Predicate<I> shears();
    abstract P center(BoryaEntity who);
    abstract P find(BoryaEntity who, Predicate<I> filter);
    abstract void go(BoryaEntity who, ToTheChest trip, P chest);
    abstract ToTheChest.Result take(BoryaEntity who, ToTheChest trip, Predicate<I> filter, int amount);
    abstract boolean has(BoryaEntity who, Predicate<I> filter);
    abstract boolean spend(BoryaEntity who, Predicate<I> filter);
    abstract int count(BoryaEntity who, Predicate<I> filter);

    private enum Mode {
        FODDER,
        HAIRCUT,
        FODDER_FROM_CHEST,
        SHEARS_FROM_CHEST
    }

    private Mode mode2;
    private A first;
    private A second;
    private S sheep;
    private boolean alongFodderFirst;
    private int steamReady;
    private int onPrepPoints;
    private long trackTimeN;
    private long noChestTo;
    private long sayNoAfter;
    private boolean willSay;
    private P chest;
    private A forFodder;
    private final Parcel parcel = new Parcel();
    private final ToTheChest toChest = new ToTheChest();

    @Override
    public String name() {
        return "помогает разводить зверей";
    }

    @Override
    public String doing() {
        if (this.mode2 == Mode.HAIRCUT && this.sheep != null) {
            return name(this.sheep);
        }
        return this.first == null ? "" : name(this.first);
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!OpenSkills.husbandry() || !HouseholdChests.mayWork(who)) {
            return false;
        }
        if (HouseholdAccess.world(who) == null) {
            return false;
        }
        boolean ask = who.askedBeast2();
        if (!ask && ErrandWorld.time(who) < this.trackTimeN) {
            return false;
        }
        P center = center(who);
        if (center == null) {
            return false;
        }

        if (!this.foundWork(who, center)) {
            if (ask) {
                who.resetRequestWordBeast();
                this.sayNotGrip(who);
            }
            return false;
        }
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.steamReady = 0;
        this.alongFodderFirst = false;
        this.willSay = false;
        this.parcel.reset();
        if (this.mode2 == Mode.FODDER_FROM_CHEST || this.mode2 == Mode.SHEARS_FROM_CHEST) {
            go(who, toChest, chest);
        } else if (Remark.say2(who, Lines.HUSBANDRY, this)) {
            this.willSay = true;
        }
        McFriend.LOGGER.info("Боря: занялся животными (режим {})", this.mode2);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (HouseholdAccess.world(who) == null || this.mode2 == null) {
            this.clearAway();
            return;
        }

        if (this.mode2 == Mode.FODDER_FROM_CHEST || this.mode2 == Mode.SHEARS_FROM_CHEST) {
            Predicate<I> filter = this.mode2 == Mode.SHEARS_FROM_CHEST
                ? shears()
                : fodderFor(this.forFodder);
            int howMany = this.mode2 == Mode.SHEARS_FROM_CHEST ? 1 : 8;
            ToTheChest.Result result = take(who, toChest, filter, howMany);
            if (result == ToTheChest.Result.GO) {
                return;
            }
            if (result == ToTheChest.Result.NOT_STEPPED_TO) {
                this.noChestTo = ErrandWorld.time(who) + 400L;
            }
            this.nextTask(who);
            return;
        }

        if (this.mode2 == Mode.HAIRCUT) {
            this.tickHaircut(who);
            return;
        }

        this.tickFodder(who);
    }

    @Override
    public void end(BoryaEntity who) {
        if (HouseholdAccess.world(who) != null) {
            this.toChest.closes2(HouseholdAccess.world(who));
            int lvl = SkillTiers.tier(OpenSkills.HERD);
            long pause = Math.max(80L, 240L - lvl * 30L);
            if (BranchPerks.exists(OpenSkills.HERD, BranchPerks.APPLE)) {
                pause = (long)(pause * 0.8);
            }
            if (OpenSkills.opens(OpenSkills.BORYA, BoryaSkills.BEAST)) {
                pause = (long)(pause * 0.9);
            }
            this.trackTimeN = ErrandWorld.time(who) + pause;
        }
        who.resetRequestWordBeast();
        this.clearAway();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.mode2 == null;
    }

    private void tickFodder(BoryaEntity who) {
        A goals2 = this.alongFodderFirst ? this.second : this.first;
        if (goals2 == null || !ready(goals2)) {
            this.nextTask(who);
            return;
        }
        if (distance(who, goals2) > TOOK_OUT) {
            approach(parcel, who, goals2, 1.5);
            return;
        }

        who.stop();
        look(who, goals2);
        if (!this.willSay && Remark.say2(who, Lines.HUSBANDRY, this)) {
            this.willSay = true;
        }

        Predicate<I> fodder = fodderFor(goals2);
        boolean save = BranchPerks.exists(OpenSkills.HERD, BranchPerks.GOLD_CARROT) && who.getRandom().nextDouble() < 0.35;
        if (!has(who, fodder)) {
            this.nextTask(who);
            return;
        }
        if (!save && !spend(who, fodder)) {
            this.nextTask(who);
            return;
        }

        HouseholdAccess.swing(who);
        feed(who, goals2);

        if (!this.alongFodderFirst) {
            this.alongFodderFirst = true;
            this.parcel.reset();
            return;
        }

        this.steamReady++;
        this.countedPoints(who);
        if (this.steamReady >= this.limitSteam()) {
            this.clearAway();
            return;
        }
        this.nextTask(who);
    }

    private void tickHaircut(BoryaEntity who) {
        if (this.sheep == null || !shearable(this.sheep) || !has(who, shears())) {
            this.nextTask(who);
            return;
        }
        if (distance(who, this.sheep) > TOOK_OUT) {
            approach(parcel, who, this.sheep, 1.5);
            return;
        }

        who.stop();
        look(who, this.sheep);
        if (!this.willSay && Remark.say2(who, Lines.HUSBANDRY, this)) {
            this.willSay = true;
        }

        HouseholdAccess.swing(who);
        cut(who, this.sheep);
        this.steamReady++;
        this.countedPoints(who);
        if (this.steamReady >= this.limitSteam()) {
            this.clearAway();
            return;
        }
        this.nextTask(who);
    }

    private void countedPoints(BoryaEntity who) {
        this.onPrepPoints++;
        if (this.onPrepPoints >= 2) {
            this.onPrepPoints = 0;
            BranchEvents.earned2(who, OpenSkills.HERD, 1);
        }
    }

    private void nextTask(BoryaEntity who) {
        P ts = center(who);
        if (ts == null || !this.foundWork(who, ts)) {
            this.clearAway();
            return;
        }
        this.alongFodderFirst = false;
        this.parcel.reset();
        if (this.mode2 == Mode.FODDER_FROM_CHEST || this.mode2 == Mode.SHEARS_FROM_CHEST) {
            go(who, toChest, chest);
        }
    }

    private boolean foundWork(BoryaEntity who, P center) {
        this.mode2 = null;
        this.first = null;
        this.second = null;
        this.sheep = null;
        this.chest = null;
        this.forFodder = null;

        double r = 8.0 + 2.0 * SkillTiers.tier(OpenSkills.HERD);
        List<A> beast = animals(who, r);

        A candidateWithoutFodder = null;
        for (int i = 0; i < beast.size(); i++) {
            A a = beast.get(i);
            Predicate<I> fodder = fodderFor(a);
            int inSack = count(who, fodder);
            for (int j = i + 1; j < beast.size(); j++) {
                A b = beast.get(j);
                if (a.getClass() == b.getClass() && distance(a, b) <= 64.0) {
                    if (inSack >= 2) {
                        this.mode2 = Mode.FODDER;
                        this.first = a;
                        this.second = b;
                        return true;
                    }
                    if (candidateWithoutFodder == null) {
                        candidateWithoutFodder = a;
                    }
                }
            }
        }

        boolean mayHaircut = BranchPerks.exists(OpenSkills.HERD, BranchPerks.WHEAT);
        S candidateSheep = null;
        if (mayHaircut) {
            candidateSheep = sheep(who, r);
            if (candidateSheep != null) {
                if (has(who, shears())) {
                    this.mode2 = Mode.HAIRCUT;
                    this.sheep = candidateSheep;
                    return true;
                }
            }
        }

        if (ErrandWorld.time(who) >= this.noChestTo) {
            if (candidateWithoutFodder != null) {
                P boxN = find(who, fodderFor(candidateWithoutFodder));
                if (boxN != null) {
                    this.mode2 = Mode.FODDER_FROM_CHEST;
                    this.chest = boxN;
                    this.forFodder = candidateWithoutFodder;
                    return true;
                }
            }
            if (candidateSheep != null) {
                P boxN = find(who, shears());
                if (boxN != null) {
                    this.mode2 = Mode.SHEARS_FROM_CHEST;
                    this.chest = boxN;
                    return true;
                }
            }
            if (candidateWithoutFodder != null || candidateSheep != null) {
                this.noChestTo = ErrandWorld.time(who) + 400L;
            }
        }

        if (candidateWithoutFodder != null || candidateSheep != null) {
            this.sayNotGrip(who);
        }
        return false;
    }

    private void sayNotGrip(BoryaEntity who) {
        if (ErrandWorld.time(who) >= this.sayNoAfter && Remark.say2(who, Lines.HUSBANDRY_NO, this)) {
            this.sayNoAfter = ErrandWorld.time(who) + 1200L;
        }
    }

    private int limitSteam() {
        int lvl = SkillTiers.tier(OpenSkills.HERD);
        int steam = 1 + Math.max(0, lvl - 2);
        if (BranchPerks.exists(OpenSkills.HERD, BranchPerks.GOLD_CARROT)) {
            steam++;
        }
        return steam;
    }

    private void clearAway() {
        this.mode2 = null;
        this.first = null;
        this.second = null;
        this.sheep = null;
        this.chest = null;
        this.forFodder = null;
        this.alongFodderFirst = false;
        this.parcel.reset();
    }
}
