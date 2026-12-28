package net.donila.friend.task;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.box.Box;
import java.util.Collections;

/** Shared material conversion, crafting and furnace inventory operations. */
final class WorkshopMaterials {
    private WorkshopMaterials() {}

    static boolean pack(BoryaEntity who, HouseholdAccess.Area area) {
        if (!ToolOrders.setNeed()) return true;
        if (!WoodenThings.craftingTableInSack(who) && !WoodenThings.withDoesCraftingTable(who, area.world)) return false;
        int reserve = ToolOrders.setWithPlanks() ? 3 : 0;
        if (!sticks(who, area, 2, reserve)) return false;
        if (reserve > 0) planks(who, area, reserve);
        return ToolOrders.setFull(who);
    }

    static boolean table(BoryaEntity who, HouseholdAccess.Area area) {
        planks(who, area, ToolOrders.PLANK_ON_PREP_CRAFTING_TABLE);
        if (!WoodenThings.takeOut(who, WoodenThings::plank, ToolOrders.PLANK_ON_PREP_CRAFTING_TABLE)) return false;
        WoodenThings.giveTable(who);
        return true;
    }

    static int logs(BoryaEntity who, HouseholdAccess.Area area, java.util.List<WoodenThings.Order> orders, int borrowed) {
        WoodenThings.Tree wood = WoodenThings.own(who, area.world, borrowed);
        int need = ToolOrders.plankOnPrep(orders, !WoodenThings.craftingTableExists(who, area.world), wood.stick())
            + ToolOrders.plankOnPrepSet(who);
        return logsNeeded(need, wood.inPlank());
    }

    static int logsNeeded(int needed, int stock) {
        int missing = needed + ToolOrders.STOCK * ToolOrders.PLANK_IN_LOG - stock;
        return missing <= 0 ? 0 : (missing + ToolOrders.PLANK_IN_LOG - 1) / ToolOrders.PLANK_IN_LOG;
    }

    static int planks(BoryaEntity who, HouseholdAccess.Area area, int must) {
        int used = 0;
        for (int i = 0; i < HouseholdAccess.size(who) && Box.count(who.bag(), WoodenThings::plank) < must; i++) {
            while (WoodenThings.log(HouseholdAccess.stack(who, i)) && Box.count(who.bag(), WoodenThings::plank) < must) {
                if (!WoodenThings.convert(who, area.world, i)) break;
                used++;
            }
        }
        return used;
    }

    static boolean sticks(BoryaEntity who, HouseholdAccess.Area area, int must, int reserve) {
        while (Box.count(who.bag(), WoodenThings::stick) < must) {
            planks(who, area, reserve + 2);
            if (!WoodenThings.takeOut(who, WoodenThings::plank, 2)) return false;
            WoodenThings.giveSticks(who, 4);
        }
        return true;
    }

    static boolean craft(BoryaEntity who, HouseholdAccess.Area area, WoodenThings.Order order) {
        if (!WoodenThings.grip2(WoodenThings.inSack(who), Collections.singletonList(order), false)
                || WoodenThings.stoneByHim(who) < order.stone2()) return false;
        if (!sticks(who, area, order.stick(), order.plank2())) return false;
        if (order.tier() == WoodenThings.Tier.IRON && IronThings.ingotByHim(who) < order.iron()) return false;
        if (order.tier() == WoodenThings.Tier.TREE) planks(who, area, order.plank2());
        if (!WoodenThings.takeOut(who, WoodenThings::stick, order.stick())) return false;
        boolean paid;
        if (order.tier() == WoodenThings.Tier.IRON) paid = IronThings.takeOutIngot(who, order.iron());
        else if (order.tier() == WoodenThings.Tier.STONE) paid = WoodenThings.takeOutStone(who, order.stone2());
        else paid = WoodenThings.takeOut(who, WoodenThings::plank, order.plank2());
        if (!paid) WoodenThings.giveSticks(who, order.stick());
        return paid;
    }

    static boolean heat(BoryaEntity who, HouseholdAccess.Area area, Furnace.Load load, int ore) {
        int need = ore * IronThings.TICK_ON_PREP_ITEM_PIECE - Furnace.fire(area.world, load.furnace);
        if (need <= 0) return true;
        load.select(who, Furnace.FUEL, IronThings::coal);
        if (load.material != null) {
            int put = load.fill(who, Furnace.FUEL, (need + 1599) / 1600);
            if (put > 0) who.stockIron().placedFuel(area.world, load.material);
            need -= put * 1600;
        }
        if (need <= 0) return true;
        if (!load.slot(Furnace.FUEL).isEmpty() && !WoodenThings.plank(load.slot(Furnace.FUEL))) return false;
        int planks = (need + 299) / 300;
        planks(who, area, planks);
        load.select(who, Furnace.FUEL, WoodenThings::plank);
        if (load.material != null) {
            int put = load.fill(who, Furnace.FUEL, planks);
            if (put > 0) who.stockIron().placedFuel(area.world, load.material);
            need -= put * 300;
        }
        return need <= 0;
    }

    static int ore(BoryaEntity who, Furnace.Load load, int count) {
        load.select(who, Furnace.ENTRANCE, IronThings::raw);
        return load.material == null ? 0 : load.fill(who, Furnace.ENTRANCE, count);
    }
}
