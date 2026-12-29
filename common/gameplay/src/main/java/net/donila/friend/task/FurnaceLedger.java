package net.donila.friend.task;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.talk.Lines;

/** The furnace ledger distinguishes the companion's ore, other deposits and player debts. */
public abstract class FurnaceLedger<W, P, I, D, U, F, S> {
    abstract long time(W world);
    abstract IronThings.Spread count(BoryaEntity who, W world);
    final boolean furnaceDoes(BoryaEntity who, W world) {
        return who.home().home() != null && MakesThings.smelter3(count(who, world)) > 0 && noFurnace(who, world);
    }
    abstract P immutable(P pos);
    abstract long pack(P pos);
    abstract P position(long packed);
    abstract String describe(P pos);
    abstract String itemKey(I item);
    abstract I itemByKey(String name);
    abstract F station(W world, P pos);
    abstract boolean loaded(W world, P pos);
    boolean locked(W world, F furnace) { return false; }
    abstract boolean noFurnace(BoryaEntity who, W world);
    abstract int ore(F furnace);
    abstract int ingots(F furnace);
    abstract int fuelCount(F furnace);
    abstract I fuelType(F furnace);
    abstract int fullDuration(W world, F furnace);
    abstract int burnTime(W world, F furnace);
    abstract boolean depositFuel(BoryaEntity who, S stack);
    abstract boolean iron(S stack);
    abstract boolean mayReplace(W world, BoryaEntity who, P pos);
    abstract P replacement(W world, BoryaEntity who, P pos);
    abstract boolean place(W world, BoryaEntity who, P pos);

    final void tookOff(W world) {
        F furnace = smelter2 == null ? null : station(world, smelter2);
        if (furnace == null) {
            wasOre = -1;
            return;
        }
        if (locked(world, furnace)) return;
        wasOre = ore(furnace);
        wasIngot = ingots(furnace);
        wasFuel = fuelCount(furnace);
        wasFuel2 = fuelType(furnace);
    }

    final boolean approachDebt(BoryaEntity who, S stack) {
        return debtWhat == IronStock.What.FUEL ? depositFuel(who, stack) : iron(stack);
    }

    public final boolean asked3(BoryaEntity who, S stack) {
        return requested(debt > 0 && approachDebt(who, stack), iron(stack));
    }

    final void check(BoryaEntity who, W world) { track(who, world); }
    final void track(BoryaEntity who, W world) {
        if (smelter2 == null || !loaded(world, smelter2)) return;
        F furnace = station(world, smelter2);
        if (furnace == null) {
            furnaceBroke(who, world);
        } else if (locked(world, furnace)) {
            // Access may return later. Preserve the active station and all deposits.
            return;
        } else if (wasOre < 0) {
            tookOff(world);
        } else {
            int fuelCount = fuelCount(furnace);
            boolean consumed = fuelCount < wasFuel;
            int full = consumed ? fullDuration(world, furnace) : 0;
            account(world, ore(furnace), ingots(furnace), fuelCount, fuelType(furnace),
                full, consumed ? burnTime(world, furnace) : 0);
        }
    }
    abstract UUID user(W world, P pos);
    abstract UUID giver(BoryaEntity.PickedUp pickup);
    abstract boolean matchesDebt(BoryaEntity who, BoryaEntity.PickedUp pickup);

    private final I air;
    private final I ironIngot;
    private final I ironOre;

    FurnaceLedger(I air, I ingot, I ore) {
        this.air = air;
        this.ironIngot = ingot;
        this.ironOre = ore;
        this.fuel = this.wasFuel2 = this.debtThing = air;
    }

    static final int COUNTS = 20;
    static final int RETURN_WAIT = 200;
    static final long POUTS = 1200L;
    IronThings.Spread spread = new IronThings.Spread();
    long spreadIn = -4611686018427387904L;
    int inWindow;
    boolean asked2;
    int askedNeed;
    boolean askedStone2;
    P furnace;
    boolean street;
    boolean placesFurnace;
    P smelter2;
    int placed;
    int tookAway;
    int foreign;
    I fuel;
    int wasOre = -1;
    int wasIngot;
    int wasFuel;
    I wasFuel2;
    boolean willSayFurnace;
    int debt;
    IronStock.What debtWhat = IronStock.What.INGOT;
    UUID debtWho;
    I debtThing;
    int fuelTookAway;
    UUID fuelWho;
    P broke;
    boolean brokeOwn;
    UUID brokeWho;
    int withGround;
    int withGroundFuel;
    int withGroundWas;
    long sawTo = Long.MIN_VALUE;

    public IronThings.Spread spread(BoryaEntity who, W world3) {
        long now2 = time(world3);
        if (now2 - this.spreadIn >= 20L || now2 < this.spreadIn) {
            this.spreadIn = now2;
            this.spread = count(who, world3);
        }

        return this.spread;
    }

    public void recount() {
        this.spreadIn = -4611686018427387904L;
    }

    public boolean needIron() {
        return this.spread.need > 0;
    }

    public int inWindow() {
        return this.inWindow;
    }

    boolean asked2() {
        return this.asked2 && this.spread.need <= this.askedNeed;
    }

    void asked() {
        this.asked2 = true;
        this.askedNeed = this.spread.need;
    }

    boolean askedStone2() {
        return this.askedStone2;
    }

    void askedStone() {
        this.askedStone2 = true;
    }

    boolean stoneOnPrepFurnace(BoryaEntity who, W world3, BoryaEntity.PickedUp p) {
        if (!this.askedStone2 || p == null || p.offFrom() == null || !WoodenThings.stone2(p.what()) || Furnace.inSack(who)) {
            return false;
        }

        if (WoodStock.stoneNotGrip(who, p, who.stockTree().need2())) {
            return false;
        }

        int atOnce = 0;

        for (BoryaEntity.PickedUp d3 : who.picksUp()) {
            if (d3.whenName() == p.whenName() && d3.offFrom() != null && WoodenThings.stone2(d3.what())) {
                atOnce += d3.what().getCount();
            }
        }

        return Math.max(0, WoodenThings.stoneByHim(who) - atOnce) < 8 && this.furnaceDoes(who, world3);
    }

    public P furnace() {
        return this.furnace;
    }

    void furnace(P where, boolean onPrepStreet) {
        this.furnace = where == null ? null : immutable(where);
        this.street = where != null && onPrepStreet;
    }

    boolean street() {
        return this.furnace != null && this.street;
    }

    public P smelter2() {
        return this.smelter2;
    }

    public int myInFurnace() {
        return this.smelter2 == null ? 0 : Math.max(0, this.placed - this.tookAway);
    }

    boolean willSayFurnace() {
        return this.willSayFurnace;
    }

    void willSayFurnace(boolean yes) {
        this.willSayFurnace = yes;
    }

    void began2(W world3, P where) {
        this.smelter2 = immutable(where);
        this.placed = 0;
        this.tookAway = 0;
        this.foreign = 0;
        this.willSayFurnace = false;
        this.fuelTookAway = 0;
        this.tookOff(world3);
        McFriend.LOGGER.info("Боря: железо — плавлю в печке {}", describe(where));
    }

    void placedOre(W world3, int howMany) {
        this.placed += howMany;
        this.tookOff(world3);
        this.recount();
    }

    void placedFuel(W world3, I what) {
        this.fuel = what;
        this.tookOff(world3);
    }

    void tookAwayIngot(W world3, int howMany) {
        this.tookAway += howMany;
        this.tookOff(world3);
        this.recount();
        if (this.myInFurnace() <= 0 && this.debt <= 0) {
            this.ended();
        }
    }

    void ended() {
        if (this.smelter2 != null) {
            McFriend.LOGGER
                .info("Боря: железо — плавка в {} кончена (положил {}, забрал {})", new Object[]{describe(this.smelter2), this.placed, this.tookAway});
        }

        this.smelter2 = null;
        this.placed = 0;
        this.tookAway = 0;
        this.foreign = 0;
        this.wasOre = -1;
        this.willSayFurnace = false;
        this.fuelTookAway = 0;
        this.recount();
    }

    public int debt() {
        return this.debt;
    }

    IronStock.What debtWhat() {
        return this.debtWhat;
    }

    int fuelTookAway() {
        return this.fuelTookAway;
    }

    void fuelSlippedUnder() {
        this.fuelTookAway = 0;
    }

    void debtBehindFuel() {
        if (this.fuelTookAway > 0 && this.fuelWho != null) {
            this.debt = this.fuelTookAway;
            this.debtWhat = IronStock.What.FUEL;
            this.debtWho = this.fuelWho;
            this.debtThing = this.wasFuel2 != air ? this.wasFuel2 : this.fuel;
            this.fuelTookAway = 0;
            McFriend.LOGGER.info("Боря: железо — топить нечем, прошу вернуть топливо: {} шт.", this.debt);
        }
    }

    P broke() {
        return this.broke;
    }

    void brokeForgets() {
        this.broke = null;
        this.withGround = 0;
        this.withGroundFuel = 0;
        this.brokeWho = null;
    }

    private void pickedUp(BoryaEntity who, W world3, List<BoryaEntity.PickedUp> newOne) {
        int far2 = 0;
        BoryaEntity.PickedUp source = null;
        BoryaEntity.PickedUp stone2 = null;

        for (BoryaEntity.PickedUp p : newOne) {
            if (p.offFrom() != null) {
                if (this.debt > 0 && this.debtWho != null && this.debtWho.equals(giver(p)) && matchesDebt(who, p)) {
                    int n = Math.min(this.debt, p.what().getCount());
                    this.debt -= n;
                    this.recount();
                    McFriend.LOGGER.info("Боря: железо — ты вернул броском {} {}, долг теперь {}", new Object[]{n, p.what().getItem(), this.debt});
                } else if (IronThings.makes() && IronThings.iron(p.what())) {
                    far2 += p.what().getCount();
                    source = p;
                } else if (WoodenThings.stone2(p.what())) {
                    stone2 = p;
                }
            }
        }

        if (stone2 != null && this.stoneOnPrepFurnace(who, world3, stone2)) {
            boolean FEW = WoodenThings.stoneByHim(who) < 8;
            who.answer2(FEW ? Lines.FURNACE_STONE_FEW : Lines.FURNACE_STONE_THANKS, stone2.offFrom());
            McFriend.LOGGER
                .info(
                    "Боря: железо — ты дал булыжника на печку, у него теперь {} из {}, он просил: {}",
                    new Object[]{WoodenThings.stoneByHim(who), 8, FEW ? "спасибо, но мало" : "спасибо"}
                );
        }

        if (far2 > 0) {
            IronThings.Spread r2 = count(who, world3);
            int was = Math.max(0, r2.all2() - far2);
            if (was < r2.need) {
                who.answer2(this.asked2 ? Lines.IRON_THANKS : Lines.IRON_WITHOUT_REQUEST_WORD, source.offFrom());
            }

            this.recount();
            McFriend.LOGGER
                .info("Боря: железо — ты дал железа {}, было {}, нужно {}, {}", new Object[]{far2, was, r2.need, this.asked2 ? "он просил" : "он не просил"});
        }
    }

    final void update(BoryaEntity who, W world3, int age) {
        BoryaEntity.PickedUp last = who.pickedUp();
        if (last != null && last.whenName() > this.sawTo) {
            List<BoryaEntity.PickedUp> newOne = new ArrayList<>();

            for (BoryaEntity.PickedUp p : who.picksUp()) {
                if (p.whenName() > this.sawTo) {
                    newOne.add(p);
                }
            }

            this.sawTo = last.whenName();
            this.pickedUp(who, world3, newOne);
        }

        if (age % COUNTS == 0) {
            IronThings.Spread r2 = this.spread(who, world3);
            this.inWindow = IronThings.mask(r2);
            if (r2.notGrip() <= 0) {
                this.asked2 = false;
            }

            if (WoodenThings.stoneByHim(who) >= 8 || Furnace.inSack(who)) {
                this.askedStone2 = false;
            }
        }

        this.track(who, world3);
    }

    abstract UUID breaker(W world);
    abstract boolean breakerAlive(W world);
    abstract List<D> drops(W world, double radius);
    abstract boolean ironDrop(D drop);
    abstract boolean furnaceDrop(D drop);
    abstract boolean fuelDrop(D drop);
    abstract int amount(D drop);
    abstract int collect(BoryaEntity who, D drop, int amount);
    final P replaceFurnace(BoryaEntity who, W world) {
        P at = mayReplace(world, who, broke) ? broke : replacement(world, who, broke);
        return at != null && place(world, who, at) ? at : null;
    }
    abstract int recoverDebt(U player);
    abstract void removeIngots(W world, int amount);
    abstract void returnIngots(BoryaEntity who, int amount);
    abstract void complain(BoryaEntity who, U player, long until);

    static int recoverable(int iron, int fuel, int available, boolean ore, boolean sameFuel, boolean ownFurnace) {
        if (iron > 0 && ore) return Math.min(iron, available);
        if (fuel > 0 && sameFuel) return Math.min(fuel, available);
        return ownFurnace ? Math.min(available, 1) : 0;
    }

    final boolean requested(boolean matches, boolean iron) {
        return debt > 0 && matches || IronThings.makes() && iron && spread.need > spread.ingot + spread.raw + spread.inFurnace;
    }

    final void furnaceBroke(BoryaEntity who, W world3) {
        this.broke = this.smelter2;
        this.withGroundWas = IronThings.ingotByHim(who) + IronThings.rawByHim(who);
        this.brokeOwn = this.smelter2.equals(this.furnace);
        this.withGround = this.myInFurnace();
        this.withGroundFuel = Math.max(0, this.wasFuel);
        this.brokeWho = breaker(world3);
        if (this.brokeOwn) {
            this.furnace = null;
        }

        McFriend.LOGGER
            .info(
                "Боря: железо — печки {} больше нет ({}), моего было: железа {}, топлива {}; сломал {}",
                new Object[]{
                    describe(this.smelter2),
                    this.brokeOwn ? "моя" : "не моя",
                    this.withGround,
                    this.withGroundFuel,
                    this.brokeWho == null ? "не игрок" : "игрок"
                }
            );
        I than = this.wasFuel2;
        this.ended();
        this.wasFuel2 = than;
    }

    void underBackWithGround(BoryaEntity who, W world3) {
        if (this.broke != null) {
            List<D> lying = drops(world3, 5.0);
            int self = Math.max(0, IronThings.ingotByHim(who) + IronThings.rawByHim(who) - this.withGroundWas);
            int iron = Math.max(0, this.withGround - self);
            int fuel = this.withGroundFuel;
            boolean furnace = false;

            for (D e : lying) {
                boolean ore = ironDrop(e);
                boolean ownFurnace = furnaceDrop(e);
                int amount = recoverable(iron, fuel, amount(e), ore, wasFuel2 != air && fuelDrop(e), brokeOwn && !furnace && ownFurnace);
                if (amount <= 0) continue;
                int accepted = collect(who, e, amount);
                if (ore) iron -= accepted;
                else if (ownFurnace) furnace = accepted > 0;
                else fuel -= accepted;
            }

            McFriend.LOGGER
                .info(
                    "Боря: железо — подобрал у сломанной печки: железа {} из {} (сам по дороге {}), топлива {} из {}, печку {}",
                    new Object[]{this.withGround - iron, this.withGround, self, this.withGroundFuel - fuel, this.withGroundFuel, furnace}
                );
            if (iron > 0 && breakerAlive(world3)) {
                this.debt = iron;
                this.debtWhat = IronStock.What.ORE;
                this.debtWho = brokeWho;
                this.debtThing = ironOre;
                McFriend.LOGGER.info("Боря: железо — {} моего железа с земли подобрал ты: прошу вернуть", iron);
            }

            if (this.brokeOwn && Furnace.inSack(who)) {
                P whereTo = replaceFurnace(who, world3);
                if (whereTo != null) {
                    this.furnace = immutable(whereTo);
                    McFriend.LOGGER.info("Боря: железо — поставил свою печку снова {}", describe(whereTo));
                }
            }

            this.brokeForgets();
            this.recount();
        }
    }

    void punish(BoryaEntity who, W world3, U who2) {
        if (smelter2 != null && myInFurnace() > 0) {
            if (!loaded(world3, smelter2)) return;
            F furnace = station(world3, smelter2);
            if (furnace == null || locked(world3, furnace)) return;
        }
        int tookAway = who2 == null ? 0 : recoverDebt(who2);
        int my2 = this.myInFurnace();
        int ingot = my2 + (this.debtWhat == IronStock.What.FUEL ? 0 : this.debt);
        if (this.smelter2 != null && my2 > 0) {
            removeIngots(world3, my2);
        }

        McFriend.LOGGER
            .info(
                "Боря: железо — не вернул: долг {} {}, отнял у тебя {}, беру всё сплавленное: {} слитков",
                new Object[]{this.debt, this.debtWhat, tookAway, ingot}
            );
        int remained = ingot;

        while (remained > 0) {
            int n = Math.min(remained, 64);
            returnIngots(who, n);
            remained -= n;
        }

        this.debt = 0;
        this.debtWho = null;
        this.ended();
        if (who2 != null) {
            long to = time(world3) + POUTS;
            complain(who, who2, to);
            who.hurtBehindFurnace(to);
        }
    }

    final void account(W world3, int ore, int ingot, int fuelCount, I fuelItem, int full, int burns) {
        int delta = ore + ingot - this.wasOre - this.wasIngot;
        if (delta > 0) {
            int returned = this.debt > 0 && this.debtWhat != IronStock.What.FUEL ? Math.min(this.debt, delta) : 0;
            this.debt -= returned;
            this.placed += returned;
            this.foreign += delta - returned;
            this.recount();
            McFriend.LOGGER
                .info("Боря: железо — в мою печку подложили {}: вернул долг {}, твоего теперь {}", new Object[]{delta, returned, this.foreign});
        } else if (delta < 0) {
            int went = -delta;
            int your = Math.min(this.foreign, went);
            this.foreign -= your;
            went -= your;
            if (went > 0) {
                UUID who2 = user(world3, this.smelter2);
                went = Math.min(went, this.myInFurnace());
                this.placed -= went;
                if (who2 != null && went > 0) {
                    boolean INGOT = ingot < this.wasIngot;
                    this.debt = (this.debtWhat == IronStock.What.FUEL ? 0 : this.debt) + went;
                    this.debtWhat = INGOT ? IronStock.What.INGOT : IronStock.What.ORE;
                    this.debtWho = who2;
                    this.debtThing = INGOT ? ironIngot : ironOre;
                    McFriend.LOGGER.info("Боря: железо — ты забрал из моей печки {} {}, долг {}", new Object[]{went, this.debtWhat, this.debt});
                } else {
                    McFriend.LOGGER.info("Боря: железо — из моей печки пропало {} железа, рядом никого", went);
                }

                this.recount();
            }
        }

        if (fuelCount < this.wasFuel) {
            int went = this.wasFuel - fuelCount;
            if (full > 0 && burns >= full - 2) {
                went--;
            }

            UUID who2 = went > 0 ? user(world3, this.smelter2) : null;
            if (who2 != null) {
                this.fuelTookAway += went;
                this.fuelWho = who2;
                McFriend.LOGGER.info("Боря: железо — ты забрал из моей печки топливо: {} шт.", went);
            }
        } else if (fuelCount > this.wasFuel && this.debt > 0 && this.debtWhat == IronStock.What.FUEL) {
            this.debt = Math.max(0, this.debt - (fuelCount - this.wasFuel));
            McFriend.LOGGER.info("Боря: железо — топливо вернули в печку, долг {}", this.debt);
        }

        this.wasOre = ore;
        this.wasIngot = ingot;
        this.wasFuel = fuelCount;
        if (fuelCount > 0) this.wasFuel2 = fuelItem;
    }

    public void reset() {
        this.ended();
        this.furnace = null;
        this.street = false;
        this.asked2 = false;
        this.askedNeed = 0;
        this.askedStone2 = false;
        this.debt = 0;
        this.debtWho = null;
        this.fuelTookAway = 0;
        this.fuelWho = null;
        this.brokeForgets();
        this.placesFurnace = false;
        this.recount();
    }

    public void assignedFurnace(P where) {
        this.furnace(where, false);
    }

    final void write(CompanionTag t) {
        t.putBoolean("ЖелезоПросил", this.asked2);
        t.putInt("ЖелезоПросилНужно", this.askedNeed);
        t.putBoolean("ЖелезоПросилКамень", this.askedStone2);
        if (this.furnace != null) {
            t.putLong("ЖелезоПечка", pack(this.furnace));
            t.putBoolean("ЖелезоПечкаНаУлице", this.street);
        }

        if (this.smelter2 != null) {
            t.putLong("ЖелезоПлавит", pack(this.smelter2));
            t.putInt("ЖелезоПоложил", this.placed);
            t.putInt("ЖелезоЗабрал", this.tookAway);
            t.putInt("ЖелезоЧужого", this.foreign);
            t.putBoolean("ЖелезоСказалУПечки", this.willSayFurnace);
        }

        if (this.debt > 0 && this.debtWho != null) {
            t.putInt("ЖелезоДолг", this.debt);
            t.putInt("ЖелезоДолгЧто", this.debtWhat.ordinal());
            t.putUuid("ЖелезоДолгКто", this.debtWho);
            t.putString("ЖелезоДолгВещь", itemKey(this.debtThing));
        }

        if (this.broke != null) {
            t.putLong("ЖелезоСломана", pack(this.broke));
            t.putBoolean("ЖелезоСломанаСвоя", this.brokeOwn);
            t.putInt("ЖелезоСЗемли", this.withGround);
            t.putInt("ЖелезоСЗемлиТоплива", this.withGroundFuel);
            t.putString("ЖелезоТопливо", itemKey(this.wasFuel2));
            if (this.brokeWho != null) {
                t.putUuid("ЖелезоСломалКто", this.brokeWho);
            }
        }
    }

    final void read(CompanionTag t) {
        this.asked2 = t.getBoolean("ЖелезоПросил");
        this.askedNeed = t.getInt("ЖелезоПросилНужно");
        this.askedStone2 = t.getBoolean("ЖелезоПросилКамень");
        this.furnace = t.contains("ЖелезоПечка") ? position(t.getLong("ЖелезоПечка")) : null;
        this.street = t.getBoolean("ЖелезоПечкаНаУлице");
        this.smelter2 = t.contains("ЖелезоПлавит") ? position(t.getLong("ЖелезоПлавит")) : null;
        this.placed = t.getInt("ЖелезоПоложил");
        this.tookAway = t.getInt("ЖелезоЗабрал");
        this.foreign = t.getInt("ЖелезоЧужого");
        this.willSayFurnace = t.getBoolean("ЖелезоСказалУПечки");
        this.wasOre = -1;
        this.debt = t.uuid("ЖелезоДолгКто") != null ? t.getInt("ЖелезоДолг") : 0;
        this.debtWhat = IronStock.What.values()[Math.floorMod(t.getInt("ЖелезоДолгЧто"), IronStock.What.values().length)];
        this.debtWho = t.uuid("ЖелезоДолгКто");
        this.debtThing = itemByKey(t.getString("ЖелезоДолгВещь"));
        this.broke = t.contains("ЖелезоСломана") ? position(t.getLong("ЖелезоСломана")) : null;
        this.brokeOwn = t.getBoolean("ЖелезоСломанаСвоя");
        this.withGround = t.getInt("ЖелезоСЗемли");
        this.withGroundFuel = t.getInt("ЖелезоСЗемлиТоплива");
        this.wasFuel2 = itemByKey(t.getString("ЖелезоТопливо"));
        this.brokeWho = t.uuid("ЖелезоСломалКто");
        this.recount();
    }
}
