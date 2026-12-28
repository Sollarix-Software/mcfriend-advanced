package net.donila.friend.task;

import net.donila.friend.entity.ModEntities;
import net.donila.friend.skills.FriendshipMind;
import net.donila.friend.skills.FriendshipLoot;
import net.donila.friend.skills.FriendshipRules;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.WorldSkills;
import net.minecraft.entity.ItemEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;

public final class FriendshipAcceptance {
    private static void furnace(ServerWorld world) {
        BlockPos at = new BlockPos(6, 199, 6);
        if (!world.isAir(at)) throw new IllegalStateException("fixture occupied");
        ItemStack fuel = new ItemStack(Items.COAL, 4);
        try {
            world.setBlockState(at, Blocks.FURNACE.getDefaultState(), 3);
            var first = (AbstractFurnaceBlockEntity) world.getBlockEntity(at);
            world.setBlockState(at, Blocks.AIR.getDefaultState(), 3);
            world.setBlockState(at, Blocks.FURNACE.getDefaultState(), 3);
            var next = (AbstractFurnaceBlockEntity) world.getBlockEntity(at);
            next.setStack(0, new ItemStack(Items.POTATO));
            HouseholdHelp.fuel(world, at, first, fuel);
            if (fuel.getCount() != 4 || !next.getStack(1).isEmpty()) throw new IllegalStateException("replacement");
            HouseholdHelp.fuel(world, at, next, fuel);
            if (!fuel.isEmpty() || next.getStack(1).getCount() != 4) throw new IllegalStateException("fuel count");
            ItemStack second = new ItemStack(Items.COAL, 9);
            HouseholdHelp.fuel(world, at, next, second);
            if (second.getCount() != 9 || next.getStack(1).getCount() != 4) throw new IllegalStateException("fuel debit");
        } finally {
            ((AbstractFurnaceBlockEntity) world.getBlockEntity(at)).clear();
            world.setBlockState(at, Blocks.AIR.getDefaultState(), 3);
        }
    }

    public static void check(ServerWorld world) {
        var player = world.getPlayers().get(0);
        var saved = WorldSkills.get().writeNbt(new NbtCompound());
        var inventory = player.inventory;
        var slots = inventory.writeNbt(new net.minecraft.nbt.NbtList());
        var who = ModEntities.BORYA.create(world);
        who.setPosition(player.getX(), player.getY() + 2, player.getZ());
        try {
            OpenSkills.opens2("borya", FriendshipRules.UNLOCK);
            inventory.clear();
            for (int i = 0; i < 36; i++) inventory.setStack(i, new ItemStack(Items.STONE, 64));
            inventory.setStack(0, new ItemStack(Items.APPLE, 63));
            FriendshipMind.offerGift(who, player, new ItemStack(Items.APPLE, 3));
            var tag = new NbtCompound();
            who.writeCustomDataToNbt(tag);
            var loaded = ModEntities.BORYA.create(world);
            loaded.setPosition(who.getX(), who.getY(), who.getZ());
            loaded.readCustomDataFromNbt(tag);
            if (!FriendshipMind.acceptGift(loaded, player) || FriendshipMind.acceptGift(loaded, player)
                    || inventory.getStack(0).getCount() != 64) throw new IllegalStateException("gift acceptance");
            var drops = world.getEntitiesByClass(ItemEntity.class, loaded.getBoundingBox().expand(1),
                    e -> e.getStack().getItem() == Items.APPLE);
            if (drops.size() != 1 || drops.get(0).getStack().getCount() != 2)
                throw new IllegalStateException("wrong gift remainder");
            drops.get(0).remove();
            tag = new NbtCompound();
            loaded.writeCustomDataToNbt(tag);
            if (tag.contains("FriendshipGift")) throw new IllegalStateException("repeated gift");
            inventory.clear();
            who.bag().setStack(0, new ItemStack(Items.BREAD, 4));
            if (!ShareSupplies.giveFood(who, player) || ShareSupplies.giveFood(who, player)
                    || who.bag().getStack(0).getCount() != 2 || inventory.count(Items.BREAD) != 2)
                throw new IllegalStateException("lost food reserve");
            furnace(world);
            var id = player.getUuid();
            var other = java.util.UUID.randomUUID();
            var drop = new ItemEntity(world, 6, 199, 6, new ItemStack(Items.DIAMOND, 7));
            ((FriendshipLoot.Origin) drop).mcfriendMark(id);
            var origin = new NbtCompound();
            drop.writeCustomDataToNbt(origin);
            var restored = new ItemEntity(world, 6, 199, 6, new ItemStack(Items.STONE));
            restored.readCustomDataFromNbt(origin);
            if (!id.equals(FriendshipLoot.origin(restored))) throw new IllegalStateException("lost death origin");
            var rescue = new FriendshipLoot();
            var data = new NbtCompound();
            data.putUuid("RescueOwner", id);
            data.put("RescueSlot0", new ItemStack(Items.DIAMOND, 62).writeNbt(new NbtCompound()));
            for (int i = 1; i < 3; i++)
                data.put("RescueSlot" + i, new ItemStack(Items.STONE, 64).writeNbt(new NbtCompound()));
            rescue.read(data);
            ((FriendshipLoot.Origin) drop).mcfriendMark(other);
            rescue.rescue(drop);
            rescue.rescue(restored);
            if (drop.getStack().getCount() != 7 || restored.getStack().getCount() != 5)
                throw new IllegalStateException("foreign or partial rescue");
            restored.setStack(new ItemStack(Items.IRON_INGOT));
            if (FriendshipLoot.origin(restored) != null) throw new IllegalStateException("replacement claimed");
            data = new NbtCompound();
            rescue.write(data);
            var after = new FriendshipLoot();
            after.read(data);
            inventory.clear();
            if (!after.returnTo(who, player) || after.returnTo(who, player) || inventory.count(Items.DIAMOND) != 64)
                throw new IllegalStateException("rescued loot was lost or returned twice");
            System.out.println("CI_LEGACY_LOOT_OK foreign=7 rescued=64 left=5");
            System.out.println("CI_LEGACY_FRIENDSHIP_ITEMS_OK gift=1+2 food=2+2 fuel=0+4");
        } finally {
            inventory.clear();
            inventory.readNbt(slots);
            WorldSkills.get().fromTag(saved);
        }
    }
}
