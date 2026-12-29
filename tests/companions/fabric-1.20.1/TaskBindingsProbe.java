package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.platform.ResourceIds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

/** Run against the 1.20.1 registries, without a world or any optional integrations. */
public final class TaskBindingsProbe {
    private TaskBindingsProbe() {}

    public static void verify() {
        check(Food.chewTicks(new ItemStack(Items.APPLE)) == 32, "apple");
        check(Food.chewTicks(new ItemStack(Items.DRIED_KELP)) == 16, "kelp");
        check(Food.chewTicks(new ItemStack(Items.HONEY_BOTTLE)) == 40, "honey");
        meal(Items.MUSHROOM_STEW, Items.BOWL);
        meal(Items.SUSPICIOUS_STEW, Items.BOWL);
        meal(Items.HONEY_BOTTLE, Items.GLASS_BOTTLE);
        fullBag();
        containers();
        check(StockTools.tool(new ItemStack(Items.WOODEN_PICKAXE)), "digger");
        check(StockTools.tool(new ItemStack(Items.WOODEN_SWORD)), "sword");
        check(StockTools.tool(new ItemStack(Items.SHEARS)), "shears");
        check(!StockTools.tool(new ItemStack(Items.BOW)), "not a storage tool");
        ItemStack log = new ItemStack(Items.OAK_LOG);
        var input = RecipeInputs.grid(1, 1, List.of(log));
        check(input.getContainerSize() == 1 && input.getItem(0) == log, "single log input");
        check(!TrialContent.trialKey(ResourceIds.of("minecraft", "trial_chambers")), "missing trial blocks");
        check(KitchenOrder.create() == null && LootrOrder.create() == null, "absent order providers");
        System.out.println("CI_TASK_BINDINGS_OK");
    }

    private static void meal(Item item, Item vessel) {
        SimpleContainer bag = new SimpleContainer(1);
        ItemStack portion = new ItemStack(item);
        bag.setItem(0, portion);
        List<ItemStack> received = new ArrayList<>();
        check(Eat.consume(bag, portion, false, ignored -> {}, received::add) > 0, "consumed");
        check(bag.isEmpty() && received.size() == 1 && received.get(0).is(vessel)
            && received.get(0).getCount() == 1, "one container");
        check(Eat.consume(bag, portion, false, ignored -> {}, received::add) == 0, "empty portion");
        bag.setItem(0, new ItemStack(item));
        Eat.consume(bag, bag.getItem(0), true, ignored -> {}, received::add);
        check(bag.isEmpty() && received.size() == 1, "hand already returned the container");
    }

    private static void fullBag() {
        SimpleContainer bag = new SimpleContainer(1);
        bag.setItem(0, new ItemStack(Items.HONEY_BOTTLE, 2));
        List<ItemStack> dropped = new ArrayList<>();
        Eat.consume(bag, bag.getItem(0), false, ignored -> {}, rest -> dropped.add(bag.addItem(rest)));
        check(bag.getItem(0).getCount() == 1 && dropped.size() == 1
            && dropped.get(0).is(Items.GLASS_BOTTLE) && dropped.get(0).getCount() == 1, "full bag overflow");
    }

    private static void containers() {
        SimpleContainer small = new SimpleContainer(1) {
            @Override public int getMaxStackSize() { return 7; }
        };
        check(Box.capacity(small, new ItemStack(Items.DIRT)) == 7, "container capacity");
        check(Box.capacity(small, new ItemStack(Items.IRON_SWORD)) == 1, "item capacity");
        // 1.20 snapshots need no level. Never call getItem on a chest with pending loot.
        var chest = new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        CompoundTag loot = new CompoundTag();
        loot.putString("LootTable", "minecraft:chests/simple_dungeon");
        chest.load(loot);
        check(!Box.unlocked(null, chest) && chest.saveWithoutMetadata().contains("LootTable"), "unopened loot");
        var stove = new FurnaceBlockEntity(BlockPos.ZERO, Blocks.FURNACE.defaultBlockState());
        var visit = new HouseholdHelp.Stove(null, BlockPos.ZERO, stove);
        check(visit.unlocked(), "initially accessible");
        CompoundTag saved = stove.saveWithoutMetadata();
        saved.putString("Lock", "key");
        stove.load(saved);
        check(!visit.unlocked() && visit.select(null) == -1, "locked after selection");
        // The absent transfer adapter makes any slot read before rechecking the lock fail.
        new ChoreRoutine.Refuelling<ItemStack, FurnaceBlockEntity>(null, stove, false) {
            boolean present() { return true; }
            boolean unlocked() { return visit.unlocked(); }
            boolean burning() { throw new AssertionError(); }
            boolean protectedFuel(BoryaEntity who, int slot, ItemStack stack) { throw new AssertionError(); }
            boolean coalBlock(ItemStack stack) { throw new AssertionError(); }
            boolean same(ItemStack a, ItemStack b) { throw new AssertionError(); }
            String key(ItemStack stack) { throw new AssertionError(); }
        }.refillFromBag(null);
        activeFurnace(stove);
    }

    private static void activeFurnace(FurnaceBlockEntity stove) {
        CompoundTag old = new CompoundTag();
        old.putLong("ЖелезоПлавит", BlockPos.ZERO.asLong());
        old.putInt("ЖелезоПоложил", 4);
        old.putInt("ЖелезоЗабрал", 1);
        IronStock ledger = new IronStock();
        ledger.readIt(old);
        // No world is available: looking for a new furnace (or asking for stone) would fail.
        check(!ledger.noFurnace(null, null), "active station prevents replacement while unloaded");
        var area = new HouseholdAccess.Area(null);
        var probe = new ProductionSite.Smelting();
        probe.block = stove;
        check(!ProductionPlan.usableFurnace(area, ledger, probe), "locked station cannot be refuelled");
        check(ledger.myInFurnace() == 3, "locked deposits retained");
        CompoundTag saved = stove.saveWithoutMetadata();
        saved.remove("Lock");
        stove.load(saved);
        check(ProductionPlan.usableFurnace(area, ledger, probe), "resume after unlocking");
        probe.block = null;
        check(!ProductionPlan.usableFurnace(area, ledger, probe), "missing station cannot be used");
        ledger.ended(); // furnaceBroke releases the reservation after recording recoverable drops.
        check(ledger.smelter2() == null, "destroyed furnace no longer reserves the station");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
