package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.entity.ModEntities;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;

public final class LegacyOrderAcceptance {
    private static void repeatedBlast(ServerWorld world) {
        var who = ModEntities.BORYA.create(world);
        var pos = new net.minecraft.util.math.BlockPos(6, 201, 6);
        if (!world.isAir(pos)) throw new IllegalStateException("repair fixture occupied");
        who.setPosition(5.5, 201, 6.5);
        who.home().setDown2(new net.donila.friend.home.HomeMemory.Home(6, 6, 201, 204,
                new float[0], new float[0], net.donila.friend.home.HomeGuess.Tier.HOME, 1, true, 0, UUID.randomUUID()));
        var repair = who.homeRepair();
        try {
            repair.recordBlast(who, world, java.util.Map.of(pos, Blocks.COBBLESTONE.getDefaultState()));
            if (!repair.prepareCi(who, null) || !repair.acceptCi(who)) throw new IllegalStateException("first blast");
            repair.pauseCi();
            repair.recordBlast(who, world, java.util.Map.of(pos, Blocks.BRICKS.getDefaultState()));
            var tag = new NbtCompound();
            repair.save(tag);
            repair.load(tag);
            if (!repair.resumeCi(who) || !repair.acceptCi(who)) throw new IllegalStateException("lost paused repair");
            who.bag().setStack(0, new ItemStack(Items.BRICKS));
            repair.tick(who);
            if (world.getBlockState(pos).getBlock() != Blocks.BRICKS || repair.remaining() != 0
                    || !who.bag().getStack(0).isEmpty()) throw new IllegalStateException("stale repair or wrong debit");
            System.out.println("CI_REPAIR_SECOND_BLAST_OK");
        } finally {
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        }
    }

    public static void check(ServerWorld world) {
        repeatedBlast(world);
        var player = world.getPlayers().get(0);
        var inventory = player.inventory;
        var previous = inventory.writeNbt(new net.minecraft.nbt.NbtList());
        var who = ModEntities.BORYA.create(world);
        var order = who.tasks().craftingOrder();
        var id = player.getUuid();
        try {
            inventory.clear();
            who.bag().setStack(0, new ItemStack(Items.POTATO, 2));
            who.bag().setStack(1, new ItemStack(Items.LAVA_BUCKET));
            if (order.start(id, Items.BAKED_POTATO, 65) || order.start(id, Items.BAKED_POTATO, 0)
                    || !order.start(id, Items.BAKED_POTATO, 2)) throw new IllegalStateException("order limits");
            order.cancel(UUID.randomUUID());
            if (!order.active()) throw new IllegalStateException("cancelled by a stranger");
            var slots = order.stock(who, world, player);
            var step = order.plan(world, slots).step();
            if (step == null || !order.commit(slots, step) || !order.active()
                    || who.bag().getStack(0).getCount() != 1 || !who.bag().getStack(1).isEmpty())
                throw new IllegalStateException("first bake");
            var tag = new NbtCompound();
            order.save(tag);
            var after = new CraftingOrder();
            after.load(tag);
            slots = after.stock(who, world, player);
            step = after.plan(world, slots).step();
            if (step == null || !after.commit(slots, step) || after.active() || !who.bag().getStack(0).isEmpty())
                throw new IllegalStateException("second bake");
            after.collect(player);
            after.collect(player);
            if (after.occupied() || inventory.count(Items.BAKED_POTATO) != 2 || inventory.count(Items.BUCKET) != 1)
                throw new IllegalStateException("wrong refund");
            who.bag().setStack(0, new ItemStack(Items.BIRCH_LOG));
            if (!after.start(id, Items.STICK, 4)) throw new IllegalStateException("second order");
            for (int i = 0; i < 2; i++) {
                slots = after.stock(who, world, player);
                step = after.plan(world, slots).step();
                if (step == null || !after.commit(slots, step)) throw new IllegalStateException("planks to sticks " + i);
            }
            after.collect(player);
            if (inventory.count(Items.STICK) != 4 || inventory.count(Items.BIRCH_PLANKS) != 2
                    || !who.bag().getStack(0).isEmpty()) throw new IllegalStateException("lost intermediate products");
            System.out.println("CI_LEGACY_ORDER_OK baked=2 bucket=1 sticks=4 birch=2");
        } finally {
            inventory.clear();
            inventory.readNbt(previous);
        }
    }
}
