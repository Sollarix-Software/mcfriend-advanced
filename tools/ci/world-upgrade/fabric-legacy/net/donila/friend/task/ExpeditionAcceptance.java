package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.entity.ModEntities;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class ExpeditionAcceptance {
    private static void require(boolean passed, String condition) {
        if (!passed) throw new IllegalStateException(condition);
    }

    private static void shearing(ServerWorld level) {
        UUID owner = UUID.randomUUID();
        var who = ModEntities.BORYA.create(level);
        who.refreshPositionAndAngles(6, 180, 5, 0, 0);
        who.bag().clear();
        var diamonds = new ItemEntity(level, 6, 180, 5, new ItemStack(Items.DIAMOND, 5));
        diamonds.setOwner(owner);
        diamonds.setPickupDelay(100);
        var wool = new ItemEntity(level, 6, 180, 5, new ItemStack(Items.WHITE_WOOL, 7));
        require(level.spawnEntity(diamonds) && level.spawnEntity(wool), "old sheep drops");
        var first = net.minecraft.entity.EntityType.SHEEP.create(level);
        var second = net.minecraft.entity.EntityType.SHEEP.create(level);
        first.refreshPositionAndAngles(6, 180, 5, 0, 0);
        second.refreshPositionAndAngles(6, 180, 5, 0, 0);
        first.setColor(net.minecraft.util.DyeColor.WHITE);
        second.setColor(net.minecraft.util.DyeColor.WHITE);
        Husbandry.shear(level, who, first);
        int collected = 0;
        for (int i = 0; i < who.bag().size(); i++) {
            ItemStack stack = who.bag().getStack(i);
            if (stack.getItem() == Items.WHITE_WOOL) collected += stack.getCount();
            require(stack.getItem() != Items.DIAMOND, "foreign diamond in bag");
        }
        require(first.isSheared() && !second.isSheared() && collected >= 1 && collected <= 3, "first sheep");
        for (int i = 0; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++)
            who.bag().setStack(i, new ItemStack(Items.DIRT, 64));
        Husbandry.shear(level, who, second);
        int ground = 0;
        for (var item : level.getEntitiesByClass(ItemEntity.class, who.getBoundingBox().expand(4),
                e -> e.isAlive() && e != wool && e.getStack().getItem() == Items.WHITE_WOOL)) {
            ground += item.getStack().getCount();
            item.remove();
        }
        require(second.isSheared() && ground >= 1 && ground <= 3, "second sheep with full bag");
        require(wool.isAlive() && wool.getStack().getCount() == 7, "old wool");
        var data = new NbtCompound();
        diamonds.writeNbt(data);
        require(diamonds.isAlive() && diamonds.getStack().getCount() == 5 && data.getShort("PickupDelay") == 100
                && owner.equals(diamonds.getOwner()), "reserved diamonds");
        diamonds.remove();
        wool.remove();
        System.out.println("CI_SHEARING_OK diamonds=5 oldWool=7 bag=" + collected + " ground=" + ground);
    }

    public static void check(ServerWorld world) {
        shearing(world);
        UUID owner = UUID.randomUUID(), guest = UUID.randomUUID();
        for (int belt = 0; belt < 3; belt++) {
            int y = OwnMine.FLOOR_N[belt];
            require(y >= 11 && y < 256 && OwnMine.heightFloorN(belt, y), "legacy ore layer");
        }
        var mine = new OwnMine();
        var copy = new OwnMine();
        var tag = new NbtCompound();
        mine.afterRain(owner, 1, OwnMine.Goal.TOP);
        mine.save(tag);
        copy.load(tag, 20);
        require(copy.waitRain() && copy.status().contains(OwnMine.Goal.TOP.label), "rain goal");
        require(!copy.finish(guest) && copy.finish(owner) && !copy.finish(owner), "cancel rain once");
        require(copy.wheelStatus().isEmpty(), "cancelled trip still visible in R");
        var top = mine.began2(owner, 10, 8, false, OwnMine.Goal.TOP);
        require(top.inTally(0, Underground.Ore.COAL) && top.inTally(0, Underground.Ore.IRON)
                && !top.inTally(0, Underground.Ore.GOLD), "coal and iron only");
        mine.ended(false);
        var trip = mine.began2(owner, 12, 8, true, OwnMine.Goal.DIAMOND);
        require(!trip.must(0) && !trip.must(1) && trip.inTally(2, Underground.Ore.DIAMOND)
                && !trip.inTally(2, Underground.Ore.COAL), "diamond layer");
        trip.diggingOut(2, Underground.Ore.DIAMOND);
        mine.save(tag);
        copy.load(tag, 20);
        require(copy.trip().goal == OwnMine.Goal.DIAMOND && copy.trip().behindMe, "saved goal and follow");
        require(!copy.finish(guest) && copy.finish(owner) && !copy.finish(owner), "finish once by owner");
        require(copy.wheelStatus().equals("Возвращается с вылазки · За алмазами"), "return label in R");
        require(copy.trip().all2() == 1 && !copy.trip().throwName.isEmpty(), "keep ore on return");
        tag.getCompound("СвояШахта").getCompound("trip").remove("goal");
        copy.load(tag, 20);
        require(copy.trip().goal == OwnMine.Goal.ALL, "1.0.9 default goal");

        var who = ModEntities.BORYA.create(world);
        who.bag().clear();
        who.bag().setStack(0, new ItemStack(Items.BREAD));
        for (int n : new int[]{0, 1, 3, 4, 16}) {
            who.bag().setStack(1, n == 0 ? ItemStack.EMPTY : new ItemStack(Items.TORCH, n));
            require(OwnMine.missing(who, OwnMine.Goal.ALL).isEmpty() == (n >= 4), "torch threshold " + n);
            require(!OwnMine.placeTorch(who, () -> false) && OwnMine.torches(who) == n, "torch refund " + n);
        }
        require(OwnMine.placeTorch(who, () -> true) && OwnMine.torches(who) == 15, "successful torch debit");
        who.bag().setStack(0, ItemStack.EMPTY);
        require(!OwnMine.missing(who, OwnMine.Goal.ALL).isEmpty(), "require food");
        for (var fuel : new net.minecraft.item.Item[]{Items.COAL, Items.CHARCOAL}) {
            who.bag().clear();
            who.bag().setStack(0, new ItemStack(Items.BREAD));
            who.bag().setStack(1, new ItemStack(fuel, 2));
            who.bag().setStack(2, new ItemStack(Items.STICK, 2));
            for (int i = 3; i < net.donila.friend.skills.BoryaSkills.bagSlots(); i++)
                who.bag().setStack(i, new ItemStack(Items.DIAMOND));
            require(!OwnMine.provision(who, OwnMine.Goal.ALL), "no room");
            require(who.bag().getStack(1).getCount() == 2 && who.bag().getStack(2).getCount() == 2, "no debit");
            who.bag().setStack(2, new ItemStack(Items.STICK));
            require(OwnMine.missing(who, OwnMine.Goal.ALL).isEmpty() && OwnMine.torches(who) == 0, "preview");
            require(OwnMine.provision(who, OwnMine.Goal.ALL) && OwnMine.provision(who, OwnMine.Goal.ALL), "prepare");
            require(OwnMine.torches(who) == 4 && who.bag().getStack(1).getCount() == 1
                && who.bag().getStack(2).getItem() == Items.TORCH, "one recipe");
            who.bag().setStack(2, new ItemStack(Items.TORCH, 3));
            who.bag().setStack(3, new ItemStack(Items.STICK, 2));
            require(OwnMine.provision(who, OwnMine.Goal.ALL) && OwnMine.torches(who) == 7, "merge result");
            require(who.bag().getStack(1).isEmpty() && who.bag().getStack(3).getCount() == 1, "merge debit");
        }
        who.bag().clear();
        who.bag().setStack(0, new ItemStack(Items.CHARCOAL));
        who.bag().setStack(1, new ItemStack(Items.BIRCH_LOG));
        require(MineTorches.supply(who, false) && OwnMine.torches(who) == 0
                && who.bag().count(Items.BIRCH_LOG) == 1 && who.bag().count(Items.CHARCOAL) == 1, "wood preview");
        require(OwnMine.prepareTorchesFromBag(who) && OwnMine.torches(who) == 4
                && who.bag().count(Items.BIRCH_PLANKS) == 2 && who.bag().count(Items.STICK) == 3
                && who.bag().count(Items.CHARCOAL) == 0, "birch recipe and remainders");
        var log = new ItemStack(Items.OAK_LOG, 2);
        var planks = WoodenThings.plankFrom(world, log);
        require(planks.getItem() == Items.OAK_PLANKS && planks.getCount() == 4 && log.getCount() == 2, "plank preview");
        var pos = new BlockPos(5, 180, 5);
        var old = world.getBlockState(pos);
        var ore = Blocks.COAL_ORE.getDefaultState();
        try {
            world.setBlockState(pos, ore, 3);
            require(!Pickaxe.harvest(world, who, pos, Blocks.GOLD_ORE.getDefaultState(), true), "stale hit");
            require(Pickaxe.harvest(world, who, pos, ore, true), "break coal");
            require(!Pickaxe.harvest(world, who, pos, ore, true), "duplicate hit");
            var drops = world.getEntitiesByClass(ItemEntity.class, new Box(pos).expand(1),
                e -> e.getStack().getItem() == Items.COAL);
            require(drops.size() == 1 && drops.get(0).getStack().getCount() == 1, "one coal");
            drops.get(0).remove();
        } finally {
            world.setBlockState(pos, old, 3);
        }
        System.out.println("CI_LEGACY_EXPEDITION_OK");
    }
}
