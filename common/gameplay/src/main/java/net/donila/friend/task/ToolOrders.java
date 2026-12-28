package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.donila.friend.box.Box;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.WoodenThings.Order;
import net.donila.friend.task.WoodenThings.Thing;
import net.donila.friend.task.WoodenThings.Tier;
import net.donila.friend.task.WoodenThings.Tree;
import net.donila.friend.entity.BoryaEntity;

/** Tool priorities and material budgets independent of item registries and world mappings. */
public abstract class ToolOrders {
    ToolOrders() {}

    public static final int CRAFTING_TABLE_FAR = 32;
    public static final int ALMOST = 10;
    public static final int STOCK = 8;
    public static final int PLANK_IN_LOG = 4;
    public static final int PLANK_ON_PREP_CRAFTING_TABLE = 4;
    public static boolean minesOnPrepWall;
    public static boolean stoneOnPrepWall;
    private static final boolean WALL = System.getProperty("fabric-api.gametest") != null;
    public static boolean ironOnPrepWall;
    public static final int SET_STICK = 2;
    public static final int SET_PLANK = 3;
    public static final double YOU_NEARBY = 16.0;

    public static List<Order> wooden(List<Thing> thing) {
        return thing.stream().map(Order::tree).collect(java.util.stream.Collectors.toList());
    }

    public static boolean mines2() {
        return minesOnPrepWall || OpenSkills.mines2();
    }

    public static boolean stoneHowWiggle() {
        return !WALL || stoneOnPrepWall;
    }

    public static boolean ironHowWiggle() {
        return !WALL || ironOnPrepWall;
    }

    public static Tier best(Thing in) {
        if (WoodenThings.can(in, Tier.STONE)) {
            return Tier.STONE;
        } else {
            return WoodenThings.can(in, Tier.TREE) ? Tier.TREE : null;
        }
    }

    public static boolean need(BoryaEntity who, Thing in) {
        return whichNeed(who, in) != null;
    }

    public static Tier whichNeed(BoryaEntity who, Thing in) {
        Tier best = best(in);
        if (IronThings.needIron(who, in) && IronThings.goals2(who, in)) {
            return Tier.IRON;
        } else if (best == null) {
            return null;
        } else {
            return WoodenThings.needsReplacement(who, in, best) ? best : null;
        }
    }

    public static List<Order> need2(BoryaEntity who) {
        return mines2() ? needAlways(who) : new ArrayList<>();
    }

    public static List<Order> needAlways(BoryaEntity who) {
        List<Order> list2 = new ArrayList<>();

        for (Thing in : Thing.values()) {
            Tier with = whichNeed(who, in);
            if (with != null) {
                list2.add(new Order(in, with));
            }
        }

        return list2;
    }

    public static int stoneOnPrep(List<Order> order) {
        return order.stream().mapToInt(Order::stone2).sum();
    }

    public static List<Order> stone(List<Order> order) {
        return order.stream().filter(z2 -> z2.tier() == Tier.STONE).collect(java.util.stream.Collectors.toList());
    }

    interface ToolChoice {
        Order select(Order target, int availableStone);
    }

    /** Only make a wooden fallback if mining the stone for the replacement isn't feasible. */
    static Order choose(BoryaEntity who, Order target, int availableStone,
                        BooleanSupplier ironReady, BooleanSupplier canMine) {
        if (target.tier() == Tier.IRON) return ironReady.getAsBoolean() ? target : null;
        if (target.tier() == Tier.TREE || availableStone >= target.stone2()) return target;
        if (!WoodenThings.my(who, target.thing2()).isEmpty() || !WoodenThings.can(target.thing2(), Tier.TREE)) return null;
        return target.thing2() == target.tier().means || !canMine.getAsBoolean() ? Order.tree(target.thing2()) : null;
    }

    static List<Order> allocate(List<Order> orders, int availableStone, ToolChoice choice) {
        List<Order> planned = new ArrayList<>();
        for (Order target : orders) {
            Order order = choice.select(target, availableStone);
            if (order != null) {
                availableStone -= order.stone2();
                planned.add(order);
            }
        }
        return planned;
    }

    public static List<Order> waitStone(List<Order> need2, int stone2Exists) {
        List<Order> wait = new ArrayList<>();
        int stone2 = stone2Exists;

        for (Order z2 : need2) {
            if (z2.tier() == Tier.STONE) {
                if (stone2 >= z2.stone2()) {
                    stone2 -= z2.stone2();
                } else {
                    wait.add(z2);
                }
            }
        }

        return wait;
    }

    static List<Order> prepareWood(List<Order> orders, int stone, ToolChoice choice) {
        List<Order> all = allocate(orders, stone, choice);
        for (Order order : waitStone(orders, stone)) {
            if (!all.contains(order)) all.add(order);
        }
        return all;
    }

    public static boolean setNeed() {
        return mines2() && stoneHowWiggle() && Pickaxe.tierPickaxe() >= 1;
    }

    public static boolean setWithPlanks() {
        return setNeed() && Pickaxe.tierPickaxe() < 2;
    }

    public static boolean setFull(BoryaEntity who) {
        return !setNeed()
            || WoodenThings.craftingTableInSack(who) && Box.count(who.bag(), WoodenThings::stick) >= 2 && (!setWithPlanks() || Box.count(who.bag(), WoodenThings::plank) >= 3);
    }

    public static int plankOnPrepSet(BoryaEntity who) {
        if (!setNeed()) {
            return 0;
        }

        int plank2 = WoodenThings.craftingTableInSack(who) ? 0 : 4;
        if (Box.count(who.bag(), WoodenThings::stick) < 2) {
            plank2 += 2;
        }

        if (setWithPlanks()) {
            plank2 += Math.max(0, 3 - Box.count(who.bag(), WoodenThings::plank));
        }

        return plank2;
    }

    public static int plankOnPrep(List<Order> thing, boolean craftingTable, int stickExists) {
        int plank2 = 0;
        int stick = 0;

        for (Order z2 : thing) {
            plank2 += z2.plank2();
            stick += z2.stick();
        }

        int stickDoes = Math.max(0, stick - stickExists);
        plank2 += 2 * ((stickDoes + 3) / 4);
        return plank2 + (craftingTable ? 4 : 0);
    }

    public static boolean grip2(Tree exists, List<Order> thing, boolean craftingTable) {
        return exists.inPlank() >= plankOnPrep(thing, craftingTable, exists.stick());
    }

    public static int logNotGrip(Tree exists, List<Order> thing, boolean craftingTable) {
        int no = plankOnPrep(thing, craftingTable, exists.stick()) - exists.inPlank();
        return no <= 0 ? 0 : (no + 4 - 1) / 4;
    }

    /** Bag slots, ingredient counts, and labels must match on every loader. */
    enum Pattern {
        SWORD(31, 2, 1, "деревянный меч", "каменный меч", "железный меч", "делает меч"),
        PICKAXE(27, 3, 2, "деревянная кирка", "каменная кирка", "железная кирка", "делает кирку"),
        AXE(28, 3, 2, "деревянный топор", "каменный топор", "железный топор", "делает топор"),
        SHOVEL(29, 1, 2, "деревянная лопата", "каменная лопата", "железная лопата", "делает лопату"),
        HOE(30, 2, 2, "деревянная мотыга", "каменная мотыга", "железная мотыга", "делает мотыгу");

        final int cell, planks, sticks;
        final String wood, stone, iron, action;
        Pattern(int cell, int planks, int sticks, String wood, String stone, String iron, String action) {
            this.cell = cell;
            this.planks = planks;
            this.sticks = sticks;
            this.wood = wood;
            this.stone = stone;
            this.iron = iron;
            this.action = action;
        }
    }

    static <T> T material(Tier tier, T wood, T stone, T iron) {
        return tier == Tier.IRON ? iron : tier == Tier.STONE ? stone : wood;
    }

    public interface Recipe extends WoodenThings.Product {
        Thing thing2();
        @Override default String displayName() { return thing2().name(tier()); }
        @Override default String task2() { return thing2().task2; }
        @Override default int iron() { return tier() == Tier.IRON ? thing2().plank2 : 0; }
        @Override default int plankWithTop() { return 0; }
        default int plank2() { return tier() == Tier.TREE ? thing2().plank2 : 0; }
        default int stick() { return thing2().stick; }
        default int stone2() { return tier() == Tier.STONE ? thing2().stone2() : 0; }
        default int bit() { return 1 << (thing2().ordinal() + tier().ordinal() * Thing.values().length); }
    }

    public interface WoodSupply {
        int log();
        int plank2();
        int stick();
        default int inPlank() { return log() * PLANK_IN_LOG + plank2(); }
        default Tree plus(Tree more) {
            return new Tree(log() + more.log(), plank2() + more.plank2(), stick() + more.stick());
        }
    }

    public static boolean can(Thing tool) {
        return WoodenThings.can(tool, Tier.TREE);
    }

    static boolean selfSupply(BoryaEntity who, HouseholdAccess.Area area, Tier tier) {
        return tier != Tier.STONE || Pickaxe.tierPickaxe() >= 1 && !who.stockTree().stoneNo(area.world);
    }

    static Order makeNow(BoryaEntity who, HouseholdAccess.Area area, Order target, int stone) {
        return choose(who, target, stone, () -> IronThings.now2(who, area.world, target.thing2()),
            () -> selfSupply(who, area, target.tier()));
    }

    static List<Order> affordable(BoryaEntity who, HouseholdAccess.Area area, List<Order> orders, int stone) {
        return allocate(orders, stone, (target, available) -> makeNow(who, area, target, available));
    }

    static Order axe(BoryaEntity who, HouseholdAccess.Area area) {
        Tier with = best(Thing.AXE);
        return with == null ? null : makeNow(who, area, new Order(Thing.AXE, with), WoodenThings.stoneByHim(who));
    }

    static List<Order> prepare(BoryaEntity who, HouseholdAccess.Area area) {
        List<Order> orders = need2(who);
        if (stone(orders).isEmpty()) return orders;
        int available = WoodenThings.stoneByHim(who)
            + (who.home().home() == null ? 0 : WoodenThings.stoneIntoChest(who, area.world));
        return prepareWood(orders, available, (target, remaining) -> makeNow(who, area, target, remaining));
    }
}
