package net.donila.friend.task;
import java.util.List;
import net.donila.friend.talk.Lines;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.MineProgress;

/** Approach, clear obstructions, mine and account for drops for one vein. */
abstract class VeinWork<W, P, V, S, I, T> extends OreExtraction<P, V> {
    static final int RANK = 11;
    public static volatile double standsIn = -1.0;
    static final double[] LUCK = {0.0, 0.25, 1.0 / 3.0, 0.5};
    public static volatile int doubleName;

    static List<Mines.FirstTime> discoveries() {
        return java.util.Arrays.asList(
            new Mines.FirstTime(Mines.COAL, MineProgress::firstCoal, MineProgress::firstCoalWillSay, Lines.MINE_FIRST_COAL),
            new Mines.FirstTime(Mines.RAW_IRON, MineProgress::firstIron, MineProgress::firstIronSaid, Lines.MINE_FIRST_IRON),
            new Mines.FirstTime(Mines.LAPIS_LAZULI, MineProgress::firstLapis, MineProgress::firstLapisWillSay, Lines.MINE_FIRST_LAPIS),
            new Mines.FirstTime(Mines.RAW_GOLD, () -> MineProgress.firstWas("золото"), () -> MineProgress.firstWillSay("золото"), Lines.MINE_FIRST_GOLD),
            new Mines.FirstTime(Mines.REDSTONE, () -> MineProgress.firstWas("красная"), () -> MineProgress.firstWillSay("красная"), Lines.MINE_FIRST_RED),
            new Mines.FirstTime(Mines.DIAMOND, () -> MineProgress.firstWas("алмаз"), () -> MineProgress.firstWillSay("алмаз"), Lines.MINE_FIRST_DIAMOND),
            new Mines.FirstTime(Mines.EMERALD, () -> MineProgress.firstWas("изумруд"), () -> MineProgress.firstWillSay("изумруд"), Lines.MINE_FIRST_EMERALD)
        );
    }

    static boolean discovery(Object item) {
        for (Mines.FirstTime first : Mines.FIRST) if (item == first.piece3()) return true;
        return false;
    }

    static final double HAND = 4.5;
    static final int INTERFERENCE = 4;
    static final int WILL_REACH = 240;
    static final int RESEND = 20;
    static final int SWING = 6;
    static final int SHIFT_N = 2;

    private P placeFor;
    private double made;
    private int swing;
    private int beatWith;

    static boolean timedOut(int now, int lastProgress) { return now - lastProgress > WILL_REACH; }

    static final class Standing<P, V> {
        final V eye;
        final P support;
        Standing(V eye, P support) {
            this.eye = eye;
            this.support = support;
        }
    }

    abstract W server(BoryaEntity who);
    abstract P standing(W world, BoryaEntity who);
    abstract P feet(BoryaEntity who);
    abstract P freeze(P pos);
    abstract P below(P pos);
    abstract long key(P pos);
    abstract boolean grounded(BoryaEntity who);
    abstract V eye(BoryaEntity who);
    abstract double surface(W world, P p);
    abstract V eyeAbove(BoryaEntity who, double top);

    static boolean belowFeet(double top, double y) {
        return top <= y + 0.01;
    }

    private Standing<P, V> stands(W world, BoryaEntity who) {
        if (!grounded(who)) {
            P under = feet(who);
            for (int i = 0; i <= 4; i++, under = below(under)) {
                double top = surface(world, under);
                if (belowFeet(top, who.getY())) return new Standing<>(eyeAbove(who, top), under);
            }
        }
        return new Standing<>(eye(who), below(feet(who)));
    }
    abstract double reach(P pos, V eye);
    abstract double distance(BoryaEntity who, P pos);
    abstract boolean reaches(W world, BoryaEntity who, V eye, P pos, double range);
    abstract boolean mayUnderSelf(W world, P pos);
    abstract boolean nearer(BoryaEntity who, P place, P target);
    abstract P nearPlace(W world, BoryaEntity who, P target);
    abstract P buildingPlace(W world, BoryaEntity who, P target);
    abstract P withoutRay(W world, BoryaEntity who, P target);
    abstract P screen(W world, BoryaEntity who, P target);
    abstract P blocking(W world, BoryaEntity who, P target);
    abstract boolean lava(W world, BoryaEntity who, P target);
    abstract boolean clear(BoryaEntity who, W world, P pos);
    abstract boolean send(BoryaEntity who, P target, boolean exact);
    abstract void unreachable(Pickaxe toward, W world, P target);
    abstract void bad(Pickaxe toward, P target);
    abstract void byLava(Pickaxe toward, W world, P target);
    abstract void defer(Pickaxe toward, P target);
    abstract boolean supportsPlayer(W world, P pos);
    abstract S oreState(W world, P pos);
    abstract boolean protectPick(BoryaEntity who, S state);
    abstract void equip(BoryaEntity who, S state);

    private void choose(BoryaEntity who, Pickaxe toward, S state) {
        toward.otherPickaxe = protectPick(who, state);
        try {
            equip(who, state);
        } finally {
            toward.otherPickaxe = false;
        }
    }
    abstract T held(BoryaEntity who);
    abstract boolean suitable(T tool, S state);
    abstract double strike(BoryaEntity who, W world, P pos, S state, boolean swing);
    abstract void cracks(W world, BoryaEntity who, P pos, int stage);
    abstract boolean formerOwner(T tool);
    abstract Map<I, Integer> inventory(BoryaEntity who);
    abstract boolean harvest(W world, BoryaEntity who, P pos, S state);
    abstract double random(BoryaEntity who);
    abstract void bonus(W world, BoryaEntity who, P pos, S state);
    abstract void collect(BoryaEntity who, P pos);
    abstract boolean floor(BoryaEntity who, P pos);
    abstract void repair(Pickaxe tool, P pos);
    abstract boolean wears(T tool);
    abstract void wear(BoryaEntity who, T tool);
    abstract void gained(Pickaxe toward, I item, int amount);
    abstract boolean empty(T stack);
    abstract int remaining(T stack);
    abstract int remainingOwner(T stack);
    abstract String itemName(T stack);

    private String durability(T stack) {
        return empty(stack) ? "сломалась" : remaining(stack) + " осталось";
    }

    private String nameOf(T stack) {
        if (formerOwner(stack)) return "хозяйки";
        return empty(stack) ? "-" : itemName(stack);
    }
    abstract void inTrip(BoryaEntity who, P pos, Underground.Ore ore);
    abstract void displayFirst(BoryaEntity who, Mines.FirstTime p);
    abstract boolean hasContainer(BoryaEntity who);
    abstract T addCopy(BoryaEntity who, T stack);
    abstract int amount(T stack);
    abstract T none();
    abstract void setMain(BoryaEntity who, T stack);

    private void storeRight(BoryaEntity who) {
        T stack = held(who);
        if (empty(stack) || !hasContainer(who)) return;
        T left = addCopy(who, stack);
        if (empty(left)) setMain(who, none());
        else if (amount(left) != amount(stack)) setMain(who, left);
    }

    abstract P found(W world, BoryaEntity who, Pickaxe toward);
    abstract boolean begin(W world, BoryaEntity who, Pickaxe toward, P first);
    abstract boolean loaded(W world, P pos);
    abstract boolean matches(W world, P pos, Underground.Ore ore);

    @Override final boolean startVein(BoryaEntity who, Pickaxe toward) {
        W world = server(who);
        P first = found(world, who, toward);
        return first != null && begin(world, who, toward, first);
    }

    @Override final boolean stillOre(BoryaEntity who, P position, Underground.Ore ore) {
        W world = server(who);
        return loaded(world, position) && matches(world, position, ore);
    }
    abstract void storeLeft(BoryaEntity who);
    abstract boolean leftEmpty(BoryaEntity who);
    abstract void display(BoryaEntity who, T stack);
    abstract V displayPosition(BoryaEntity who);
    abstract void lookAt(BoryaEntity who, V position);

    private boolean showFirst(BoryaEntity who, Set<I> arrived) {
        for (Mines.FirstTime first : Mines.FIRST) {
            if (!arrived.contains(first.piece3()) || first.was().getAsBoolean()) continue;
            first.willSay().run();
            if (first.piece3() == Mines.DIAMOND) {
                net.donila.friend.entity.LivingSocial.record(who,
                    net.donila.friend.entity.SharedAccess.owner(who), "first_diamond", "");
            }
            displayFirst(who, first);
            return true;
        }
        return false;
    }

    final void show2(BoryaEntity who, T stack, java.util.function.BooleanSupplier speak) {
        storeRight(who);
        who.stop();
        if (!leftEmpty(who)) storeLeft(who);
        if (leftEmpty(who)) display(who, stack);
        who.show2(true);
        hand = displayPosition(who);
        lookAt(who, hand);
        step2 = Step.SAY;
        if (!speak.getAsBoolean()) byTakeShow(who);
    }

    @Override final void say(BoryaEntity who) {
        if (hand != null) lookAt(who, hand);
        if (!who.bubble().my(this)) byTakeShow(who);
    }

    private void byTakeShow(BoryaEntity who) {
        Pickaxe.byTakeShow(who);
        if (who.pickaxe().oreVein != null) who.toolFor(who.pickaxe().oreVein.ore());
        if (hand != null) releaseGaze(who, hand);
        hand = null;
        step2 = Step.GO;
    }
    private boolean cracking(T tool) { return !empty(tool) && remainingOwner(tool) <= 5; }
    abstract void showCrack(BoryaEntity who, T tool);

    @Override void towardVein(BoryaEntity who, Pickaxe toward) {
        W world3 = server(who);
        boolean sentOff;
        P closes;
        P nearby;
        boolean fromHere;
        P interference;
        boolean tookOut2;
        P b = this.goals2;
        P there = standing(world3, who);
        tookOut2 = grounded(who) && reaches(world3, who, eye(who), b, HAND) && (!b.equals(below(feet(who))) || mayUnderSelf(world3, b));
        if (tookOut2 && !this.building && !b.equals(this.withHand) && !reaches(world3, who, eye(who), b, 2.5)) {
            if (!b.equals(this.placeFor)) {
                this.place3 = nearPlace(world3, who, b);
                this.placeFor = freeze(b);
            }
            if (this.place3 != null && feet(who).equals(this.onFootNoFromWhere) && this.onFootNo.contains(key(place3))) {
                McFriend.LOGGER.info("Боря: добыча — к месту поближе {} у {} пешком отсюда не дойти (уже искал), бью отсюда", this.place3, b);
                this.withHand = freeze(b);
            } else {
                tookOut2 = this.place3 == null || !nearer(who, this.place3, b) || there.equals(this.place3);
            }
        }
        if (tookOut2) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
                this.trip = -1;
            }
            this.beat(who, world3, toward, b);
            return;
        }
        this.beat2 = null;
        if (this.screen != null) {
            if (grounded(who)) {
                if (reach(screen, eye(who)) <= 20.25) {
                    this.towardGoalsWith = ErrandWorld.age(who);
                    if (clear(who, world3, screen)) {
                        ++this.interference;
                        McFriend.LOGGER.info("Боря: добыча — руду {} с моей стороны закрывал блок {}: выбил его ({} из {})", new Object[]{b, this.screen, this.interference, 4});
                        this.screen = null;
                        this.place3 = null;
                        this.building = false;
                        this.placeFor = null;
                    }
                    return;
                }
            }
            this.screen = null;
        }
        if (grounded(who) && this.interference < INTERFERENCE && !reaches(world3, who, eye(who), b, HAND) && (interference = blocking(world3, who, b)) != null) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
                this.trip = -1;
            }
            this.towardGoalsWith = ErrandWorld.age(who);
            if (clear(who, world3, interference)) {
                ++this.interference;
                this.place3 = null;
                this.building = false;
                this.placeFor = null;
                McFriend.LOGGER.info("Боря: добыча — руду {} закрывал блок {}: выкопал его ({} из {})", new Object[]{b, interference, this.interference, 4});
            }
            return;
        }
        double to = distance(who, place3 != null ? place3 : b);
        if (to < this.nearest - 0.5) {
            this.nearest = to;
            this.towardGoalsWith = ErrandWorld.age(who);
        }
        if (this.trip >= 0 && who.trip() == this.trip && who.goalsMove() != null && !who.searchRoad() && this.wasThere.add(key(feet(who)))) {
            this.towardGoalsWith = ErrandWorld.age(who);
        }
        if (timedOut(ErrandWorld.age(who), towardGoalsWith)) {
            McFriend.LOGGER.info("Боря: добыча — до {} не добраться за {} с, этот блок пока не трогаю", b, 12);
            unreachable(toward, world3, b);
            this.goals2 = null;
            return;
        }
        Standing<P,V> stands = stands(world3, who);
        fromHere = reaches(world3, who, stands.eye, b, HAND) && (!b.equals(stands.support) || mayUnderSelf(world3, b));
        if (this.place3 != null && this.place3.equals(this.towardPlace) && this.trip >= 0 && who.trip() == this.trip && nearer(who, this.place3, b) && !there.equals(this.place3)) {
            if (fromHere && !this.onFootSentOff) {
                who.stop();
                this.trip = -1;
                this.sentOffIn = -1073741824;
            } else {
                if (who.searchRoad()) {
                    return;
                }
                if (!who.getRoute().reached() && grounded(who) && fromHere) {
                    McFriend.LOGGER.info("Боря: добыча — к месту вплотную {} у {} не пройти ({}), бью отсюда", new Object[]{this.place3, b, who.getRoute().why()});
                    this.withHand = freeze(b);
                    return;
                }
            }
        }
        if (!this.building && this.onFootSentOff && this.place3 != null && this.place3.equals(this.sentOffWhereTo) && this.trip >= 0 && who.trip() != this.trip && !who.searchRoad() && grounded(who) && fromHere && !there.equals(this.place3)) {
            McFriend.LOGGER.info("Боря: добыча — к месту поближе {} у {} пешком не дойти ({}), бью отсюда", new Object[]{this.place3, b, who.getRoute().why()});
            if (!feet(who).equals(this.onFootNoFromWhere)) {
                this.onFootNo.clear();
                this.onFootNoFromWhere = freeze(feet(who));
            }
            this.onFootNo.add(key(place3));
            this.withHand = freeze(b);
            this.trip = -1;
            return;
        }
        if (!this.building && this.shiftN >= SHIFT_N && fromHere && grounded(who)) {
            McFriend.LOGGER.info("Боря: добыча — к {} подходил то пешком, то с копанием ({} смены): не мечусь, бью отсюда; я в {}", new Object[]{b, this.shiftN, feet(who)});
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.withHand = freeze(b);
            this.trip = -1;
            return;
        }
        P whereTo = this.place3;
        if (whereTo != null && whereTo.equals(this.sentOffWhereTo) && this.trip >= 0 && who.trip() == this.trip && who.goalsMove() != null && (this.building || this.onFootSentOff == fromHere)) {
            return;
        }
        if (this.building && this.place3 != null && this.place3.equals(this.sentOffWhereTo) && this.trip >= 0 && who.trip() != this.trip && !who.searchRoad() && grounded(who) && !there.equals(this.place3)) {
            McFriend.LOGGER.info("Боря: добыча — к точке {} у {} ходок не довёл ({}), беру другую", new Object[]{this.place3, b, who.getRoute().why()});
            bad(toward, this.place3);
            this.place3 = null;
            this.building = false;
            this.sentOffWhereTo = null;
            this.trip = -1;
        }
        if (this.place3 == null && !grounded(who) && !ErrandWorld.wet(who) && b.equals(stands.support) && fromHere) {
            return;
        }
        if (ErrandWorld.age(who) - this.sentOffIn < RESEND) {
            return;
        }
        this.sentOffIn = ErrandWorld.age(who);
        if (this.place3 == null) {
            this.place3 = nearPlace(world3, who, b);
            this.building = false;
        }
        if (this.place3 == null) {
            this.place3 = buildingPlace(world3, who, b);
            this.building = this.place3 != null;
            if (this.building) {
                McFriend.LOGGER.info("Боря: добыча — готового места у {} нет: строю к точке {}, я в {}, блоков {}", new Object[]{b, this.place3, feet(who), Burrow.block(who)});
            }
        }
        if (this.place3 == null && lava(world3, who, b)) {
            McFriend.LOGGER.info("Боря: добыча — у {} встать можно только ближе трёх клеток к лаве: не беру, мимо; я в {}", b, feet(who));
            byLava(toward, world3, b);
            this.goals2 = null;
            return;
        }
        if (this.place3 == null && this.interference < INTERFERENCE && (nearby = withoutRay(world3, who, b)) != null && !there.equals(nearby)) {
            this.place3 = nearby;
            this.placeFor = freeze(b);
            return;
        }
        if (this.place3 == null && grounded(who) && this.interference < INTERFERENCE && (closes = screen(world3, who, b)) != null) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
                this.trip = -1;
            }
            McFriend.LOGGER.info("Боря: добыча — к {} ни встать, ни построить, а с моей стороны её закрывает {}: выбиваю его, я в {}", new Object[]{b, closes, feet(who)});
            this.screen = closes;
            this.towardGoalsWith = ErrandWorld.age(who);
            return;
        }
        if (this.place3 == null) {
            McFriend.LOGGER.info("Боря: добыча — к {} ни встать, ни построить ({}): пока откладываю", b, (who.existsThanBuilding() ? "точки рядом нет" : "строить нечем"));
            defer(toward, b);
            this.goals2 = null;
            return;
        }
        if (there.equals(this.place3) && grounded(who)) {
            bad(toward, this.place3);
            this.place3 = null;
            this.building = false;
            return;
        }
        if (this.building) {
            who.onFoot(false);
            this.onFootSentOff = false;
            if (toward.self()) {
                who.digBehindBlock(true);
                this.digOreCrude = true;
            }
            sentOff = send(who, place3, true);
        } else {
            if (this.wentOnFoot != null && this.wentOnFoot != fromHere) {
                ++this.shiftN;
            }
            this.wentOnFoot = fromHere;
            who.onFoot(fromHere);
            this.onFootSentOff = fromHere;
            if (toward.self()) {
                who.digBehindBlock(!fromHere);
                this.digOreCrude = true;
            }
            sentOff = send(who, place3, false);
        }
        if (sentOff) {
            this.trip = who.trip();
            this.towardPlace = this.place3;
            this.sentOffWhereTo = this.place3;
        } else {
            bad(toward, this.place3);
            this.place3 = null;
            this.building = false;
            this.placeFor = null;
        }
    }

    private void beat(BoryaEntity who, W world3, Pickaxe toward, P b) {
        T pickaxe;
        Pickaxe.Vein oreVein = toward.oreVein;
        if (supportsPlayer(world3, b)) {
            this.goals2 = null;
            return;
        }
        if (b.equals(below(feet(who)))) {
            if (!mayUnderSelf(world3, b)) {
                McFriend.LOGGER.info("Боря: добыча — руда {} под ногами, а под ней лава или пусто: не бью, пока стою на ней", b);
                defer(toward, b);
                this.goals2 = null;
                return;
            }
            if (!b.equals(this.beat2)) {
                McFriend.LOGGER.info("Боря: добыча — руда {} под ногами: бью под собой, опущусь на её место; я в {}", b, feet(who));
            }
        }
        S s = oreState(world3, b);
        if (!b.equals(this.beat2)) {
            this.beat2 = b;
            this.made = 0.0;
            this.swing = 0;
            this.beatWith = ErrandWorld.age(who);
            choose(who, toward, s);
        }
        if (!suitable(pickaxe = held(who), s)) {
            this.beat2 = null;
            return;
        }
        double tick2 = Math.max(1.0, strike(who, world3, b, s, swing++ % SWING == 0));
        this.made += 1.0 / tick2;
        cracks(world3, who, b, Math.min(9, (int)(this.made * 10.0)));
        if (this.made < 1.0) {
            return;
        }
        clearCracks(who, b);
        this.beat2 = null;
        boolean owners = formerOwner(pickaxe);
        Map<I, Integer> was = inventory(who);
        if (!harvest(world3, who, b, s)) return;
        int luck = MineProgress.luck();
        if (luck > 0 && random(who) < Mines.LUCK[luck]) {
            bonus(world3, who, b, s);
            ++Mines.doubleName;
            McFriend.LOGGER.info("Боря: удача {} — двойная добыча в {}", luck, b);
        }
        collect(who, b);
        ++oreVein.mines;
        if (toward.self() && floor(who, b)) {
            repair(toward, freeze(b));
            McFriend.LOGGER.info("Боря: добыча — руда {} была полом моего хода: выбил, пол починю, когда кончу жилу", b);
        }
        if (wears(pickaxe)) {
            wear(who, pickaxe);
        }
        Map<I, Integer> became = inventory(who);
        HashSet<I> arrived = new HashSet<I>();
        for (Map.Entry<I, Integer> e : became.entrySet()) {
            int howMany = e.getValue() - was.getOrDefault(e.getKey(), 0);
            if (howMany <= 0) continue;
            gained(toward, e.getKey(), howMany);
            arrived.add(e.getKey());
        }
        int levelN = MineProgress.addExperience(Mines.weight(oreVein.which));
        Mines.standsIn = Math.sqrt(reach(b, eye(who)));
        McFriend.LOGGER.info("Боря: добыча — выкопал {} в {} за {} тиков (как ты: {}), +{} опыта ({} из {}{}), кирка: {}, {}, стоял в {} бл",
            new Object[]{oreVein.which.mark, b, ErrandWorld.age(who) - beatWith, (int)Math.ceil(tick2),
                weight(oreVein.which), MineProgress.experience(), MineProgress.needExperience(),
                levelN > 0 ? ", уровень " + levelN : "", durability(pickaxe), nameOf(pickaxe),
                String.format(Locale.ROOT, "%.1f", Mines.standsIn)});
        if (toward.self()) {
            inTrip(who, b, oreVein.which);
            return;
        }
        if (showFirst(who, arrived)) return;
        if (owners && cracking(pickaxe) && !toward.crackleWillSay) {
            toward.crackleWillSay = true;
            showCrack(who, pickaxe);
        }
    }
}
