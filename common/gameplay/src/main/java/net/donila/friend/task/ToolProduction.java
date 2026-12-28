package net.donila.friend.task;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;

/** Tool production and smelting lifecycle. Concrete tasks operate stations and native item stacks. */
abstract class ToolProduction<W, P, U, V> implements Task {
    abstract W world(BoryaEntity who);
    abstract void startStations(BoryaEntity who);
    abstract void closeStations(BoryaEntity who);
    abstract void askMaterial(BoryaEntity who, W level, long now, boolean iron);
    abstract Step decision2(BoryaEntity who, W world3);
    abstract void byChest(BoryaEntity who, W world3, long now2);
    abstract void craftingTable(BoryaEntity who, W world3, long now2);
    abstract void makes(BoryaEntity who, W world3);
    abstract void trip(BoryaEntity who, W world3);
    abstract void asked3(BoryaEntity who, W world3, long now2);
    abstract void street(BoryaEntity who, W world3, long now2);
    abstract void askedStone(BoryaEntity who, W world3, long now2);
    abstract void smelter2(BoryaEntity who, W world3);
    abstract void returnName(BoryaEntity who, W world3, long now2);
    abstract void underBack(BoryaEntity who, W world3, long now2);
    abstract void streetFurnace(BoryaEntity who, W world3, long now2);

    Step decision;
    Step step2;
    boolean ended;
    int stoneMust;
    final List<WoodenThings.Order> does = new ArrayList<>();
    final List<IronThings.ArmorPiece> armorPiece = new ArrayList<>();
    Workshop workshop;
    Smeltery smelter;
    Places places;
    boolean placesFurnace;
    boolean askedReturn;
    boolean willSayBroke;
    boolean temporary;
    P whereTo;
    boolean byYouDat;
    U you;
    int trip = -1;
    P sentOff;
    int notLeftPlace;
    long stepWith;
    boolean byChest;
    P opens;
    boolean movedOver;
    long pauseTo;
    V youStands;

    enum Places {
        WITH_DOES,
        DECISION,
        TOWARD_YOU_DAT,
        WAIT_ANSWER,
        WAIT_SHOW,
        GO,
        SET_DOWN;
    }

    enum Step {
        READY,
        TREE,
        CRAFTING_TABLE,
        MAKES,
        EXCESS,
        TRIP,
        ASKED,
        STREET2,
        STONE,
        STONE_GIVE,
        SET,
        DIG_STONE,
        IRON,
        FUEL,
        IRON_GIVE,
        FURNACE,
        SMELTER,
        RETURN,
        UNDER_BACK,
        STREET,
        FURNACE_STONE;
    }

    @Override
    public String name() {
        if (this.step2 == null) {
            return "делает себе вещи";
        }

        switch (this.step2) {
            case READY: return "берёт инструмент из сундука";
            case TREE: return "берёт дерево из сундука";
            case CRAFTING_TABLE: return "ставит верстак";
            case MAKES: return this.workshop != null && this.workshop.now2() != null ? this.workshop.now2().task2() : "делает себе вещи";
            case EXCESS: return "кладёт дерево в сундук";
            case TRIP: return "идёт за деревом";
            case ASKED: return "просит дерево";
            case STREET2: return "забирает свой верстак";
            case STONE: return "берёт булыжник из сундука";
            case STONE_GIVE: return "просит булыжник";
            case SET: return "делает себе вещи";
            case DIG_STONE: return "идёт за камнем";
            case IRON: return "берёт железо из сундука";
            case FUEL: return "берёт топливо из сундука";
            case IRON_GIVE: return "просит железо";
            case FURNACE: return "ставит печку";
            case SMELTER: return "плавит железо";
            case RETURN: return "просит вернуть";
            case UNDER_BACK: return "подбирает своё у печки";
            case STREET: return "забирает свою печку";
            case FURNACE_STONE: return "просит булыжник";
            default: throw new IllegalStateException();
        }
    }

    @Override
    public String doing() {
        return (this.step2 == null ? "" : this.step2.name().toLowerCase())
            + (this.does.isEmpty() ? "" : " " + this.does)
            + (this.armorPiece.isEmpty() ? "" : " " + this.armorPiece)
            + (this.places == null ? "" : ", верстак: " + this.places.name().toLowerCase());
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (ErrandWorld.server(who)
            && WoodenThings.mines2()
            && !who.ordered()
            && !who.isSleeping()
            && !ErrandWorld.wet(who)
            && !who.inFaint()
            && (!who.angry() || who.angryBehindFurnace())
            && who.firewood() == null) {
            Task now2 = who.tasks().current();
            if (now2 != null && !(now2 instanceof NothingToDo) && !(now2 instanceof HomeIdle) && !(now2 instanceof AtEntrance)) {
                return false;
            }

            if (ErrandWorld.age(who) % 40 != 0) return false;
            this.decision = this.decision2(who, world(who));
            return this.decision != null;
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.step2 = this.decision;
        this.decision = null;
        this.ended = false;
        this.workshop = null;
        this.temporary = false;
        this.places = this.step2 != Step.CRAFTING_TABLE && this.step2 != Step.FURNACE ? null : Places.WITH_DOES;
        this.placesFurnace = this.step2 == Step.FURNACE;
        who.stockIron().placesFurnace = this.placesFurnace;
        this.askedReturn = false;
        this.willSayBroke = false;
        this.whereTo = null;
        this.byYouDat = false;
        this.you = null;
        this.trip = -1;
        this.sentOff = null;
        this.notLeftPlace = 0;
        this.stepWith = MinePort.now(who);
        this.byChest = false;
        this.opens = null;
        this.movedOver = false;
        this.pauseTo = 0L;
        startStations(who);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.workshop != null) {
            this.workshop.throwName2(who);
        }

        if (this.smelter != null) {
            this.smelter.throwName2(who);
            this.smelter = null;
        }

        who.stockIron().placesFurnace = false;
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        this.trip = -1;
        who.swimming(false);
        WoodStock z2 = who.stockTree();
        if (z2.waitAnswer() || this.places == Places.WAIT_SHOW) {
            z2.question = "";
            z2.answer = "";
            z2.showEnded();
        }
        closeStations(who);
        this.temporary = false;
        this.workshop = null;
        this.step2 = null;
        this.youStands = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who) && this.step2 != null) {
            W world3 = world(who);
            long now2 = MinePort.now(who);
            if (!who.answer3()) {
                switch (this.step2) {
                    case READY:
                    case TREE:
                    case EXCESS:
                    case STONE:
                    case IRON:
                    case FUEL:
                        this.byChest(who, world3, now2);
                        break;
                    case CRAFTING_TABLE:
                    case FURNACE:
                        this.craftingTable(who, world3, now2);
                        break;
                    case MAKES:
                        this.makes(who, world3);
                        break;
                    case TRIP:
                        this.trip(who, world3);
                        break;
                    case ASKED:
                        this.asked3(who, world3, now2);
                        break;
                    case STREET2:
                        this.street(who, world3, now2);
                        break;
                    case STONE_GIVE:
                        this.askedStone(who, world3, now2);
                        break;
                    case SET:
                        boolean full = WoodenThings.withTakeSet(who, MinePort.server(who));
                        McFriend.LOGGER
                            .info(
                                "Боря: добыча — набор с собой {}: верстак {}, палок {}, досок {}",
                                new Object[]{
                                    full ? "собран" : "собран не весь",
                                    WoodenThings.craftingTableInSack(who),
                                    Box.count(who.bag(), WoodenThings::stick),
                                    Box.count(who.bag(), WoodenThings::plank)
                                }
                            );
                        this.ended = true;
                        break;
                    case DIG_STONE:
                        who.stockTree().digStone(this.stoneMust);
                        McFriend.LOGGER
                            .info(
                                "Боря: добыча — камня не хватает на {}: иду копать себе {} камня",
                                WoodenThings.waitStone(WoodenThings.need2(who), WoodenThings.stoneByHim(who)),
                                this.stoneMust
                            );
                        this.ended = true;
                        break;
                    case IRON_GIVE:
                        askMaterial(who, world3, now2, true);
                        break;
                    case SMELTER:
                        this.smelter2(who, world3);
                        break;
                    case RETURN:
                        this.returnName(who, world3, now2);
                        break;
                    case UNDER_BACK:
                        this.underBack(who, world3, now2);
                        break;
                    case STREET:
                        this.streetFurnace(who, world3, now2);
                        break;
                    case FURNACE_STONE:
                        askMaterial(who, world3, now2, false);
                }
            }
        } else {
            this.ended = true;
        }
    }

    static <P> P readyAt(Iterable<P> positions, java.util.function.Predicate<P> suitable) {
        for (P pos : positions) if (suitable.test(pos)) return pos;
        return null;
    }

    static boolean craftingTableFits(BoryaEntity who) {
        return WoodenThings.craftingTableInSack(who)
            || ProductionSite.bagTakesAfter(who, ProductionSite.tableStack(), WoodenThings::plank, 4);
    }

    static boolean setFits(BoryaEntity who) {
        return craftingTableFits(who) && (Box.count(who.bag(), WoodenThings::stick) >= 2
            || ProductionSite.bagTakesAfter(who, ProductionSite.sticks(4), WoodenThings::plank, 2));
    }

    static <T extends WoodenThings.Product> List<T> madeFits(BoryaEntity who, List<T> what) {
        List<T> fits = new ArrayList<>();
        for (T product : what) {
            if (ProductionSite.bagTakesAfter(who, ProductionSite.product(product), IronThings::ingot, product.iron())) {
                fits.add(product);
            }
        }
        return fits;
    }

    // Only slots exhausted by the exact debit sequence can hold the crafted item.
    static boolean afterDebit(int size, int cost, java.util.function.IntUnaryOperator available,
            java.util.function.IntPredicate fits) {
        for (int i = 0; i < size && cost > 0; i++) {
            int amount = available.applyAsInt(i);
            if (amount < 0) continue;
            int take = Math.min(cost, amount);
            cost -= take;
            if (take == amount && fits.test(i)) return true;
        }
        return false;
    }

    static boolean furnaceFits(BoryaEntity who) {
        return ProductionSite.bagTakesAfter(who, ProductionSite.furnaceStack(), WoodenThings::stone2, Furnace.COBBLE);
    }

    static boolean noIngotSpace(BoryaEntity who, int ingots, IronStock ledger) {
        return Math.min(ingots, ledger.myInFurnace()) > 0 && !ProductionSite.bagTakes(who, ProductionSite.ingotStack());
    }
}
