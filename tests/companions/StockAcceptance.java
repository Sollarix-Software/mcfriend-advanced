package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.platform.CompanionTag;

/** Load native world data through the same inventory rules on either side of the mapping boundary. */
public final class StockAcceptance {
    private StockAcceptance() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void verify() {
        CompanionTag old = new CompanionTag();
        old.putLong("ДеревоНетДо", Long.MAX_VALUE);
        old.putLong("КаменьНетДо", 52);
        old.putLong("КаменьЛесенка", 12345678L);
        old.putInt("КаменьЛесенкаКуда", 3);
        old.putInt("КаменьЛесенкаГлубже", 5);
        old.putBoolean("КаменьПросил", true);

        WoodStock wood = new WoodStock();
        wood.readIt(old.value(), 40);
        CompanionTag saved = new CompanionTag();
        wood.saved(saved.value());
        check(saved.getLong("ДеревоНетДо") == 12040 && saved.getLong("КаменьНетДо") == 52,
            "restored resource cooldowns");
        check(wood.stoneAsked() && wood.ladderDeeper() == 5 && saved.getLong("КаменьЛесенка") == 12345678L
            && saved.getInt("КаменьЛесенкаКуда") == 3, "stone ladder and request");
        UUID player = UUID.randomUUID();
        wood.waitShow(player);
        check(wood.waitShow2(player) && !wood.waitShow2(UUID.randomUUID()), "crafting table owner");
        wood.showEnded();
        check(!wood.showWait(), "finished crafting table request");

        old.putLong("БлокиМесто", 12345678L);
        old.putInt("БлокиРадиус", 100);
        old.putIntArray("БлокиВерх", new int[288]);
        BlockStock blocks = new BlockStock();
        blocks.readIt(old.value());
        check(blocks.place3() == null, "incomplete pit data");
        old.putIntArray("БлокиВерх", new int[289]);
        blocks.readIt(old.value());
        blocks.saved(saved.value());
        check(saved.getInt("БлокиРадиус") == 8 && saved.getLong("БлокиМесто") == 12345678L,
            "pit extent and location");

        old.putLong("ЖелезоПлавит", 12345678L);
        old.putInt("ЖелезоПоложил", 4);
        old.putInt("ЖелезоЗабрал", 2);
        old.putInt("ЖелезоДолг", 3);
        old.putInt("ЖелезоДолгЧто", IronStock.What.INGOT.ordinal());
        old.putString("ЖелезоДолгВещь", "minecraft:iron_ingot");
        IronStock iron = new IronStock();
        iron.readIt(old.value());
        check(iron.debt() == 0, "missing debtor");
        old.putUuid("ЖелезоДолгКто", player);
        iron.readIt(old.value());
        check(iron.myInFurnace() == 2 && iron.debt() == 3, "furnace ledger");
        iron.wasOre = 2;
        iron.wasFuel = 1;
        // A newly ignited furnace consumed one fuel. Two ingots settle part of the debt.
        iron.account(null, 2, 2, 0, iron.wasFuel2, 1600, 1599);
        iron.saved(saved.value());
        check(iron.myInFurnace() == 4 && iron.debt() == 1 && iron.fuelTookAway() == 0
            && player.equals(saved.uuid("ЖелезоДолгКто")), "partial repayment");
        iron.account(null, 2, 5, 0, iron.wasFuel2, 0, 0);
        check(iron.myInFurnace() == 5 && iron.debt() == 0 && iron.foreign == 2, "foreign iron");
        var pick = new WoodenThings.Order(WoodenThings.Thing.PICKAXE, WoodenThings.Tier.STONE);
        var axe = new WoodenThings.Order(WoodenThings.Thing.AXE, WoodenThings.Tier.STONE);
        var queue = java.util.List.of(pick, axe);
        check(WoodenThings.waitStone(queue, 3).equals(java.util.List.of(axe)), "stone allocation order");
        check(WoodenThings.plankOnPrep(queue, true, 0) == 6, "stick batch and crafting table");
        CraftingOrder order = new CraftingOrder();
        UUID guest = UUID.randomUUID();
        check(!order.startForHome(guest, player, pick.object(), 1), "guest cannot start home order");
        check(!order.start(player, pick.object(), 65), "oversized order");
        check(order.startForHome(player, player, pick.object(), 2), "owner starts home order");
        order.cancel(guest);
        check(order.active() && order.belongsTo(player), "guest cannot cancel order");
        order.cancel(player);
        check(order.occupied() && !order.active(), "cancelled order awaits collection");
        System.out.println("CI_STOCK_STATE_OK");
    }
}
