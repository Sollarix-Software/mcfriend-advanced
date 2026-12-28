/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.shim.Stacks;
import java.util.LinkedHashMap;

import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;

import net.minecraft.block.ChestBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

abstract class OreAccess extends HouseholdAccess.ChestTarget {
    BlockPos chest;
    BlockPos opens;

    static boolean storage(ServerWorld world3, BlockPos p) {
        return world3.getBlockState(p).getBlock() instanceof ChestBlock || world3.getBlockState(p).getBlock() instanceof BarrelBlock;
    }

    static boolean loaded(ServerWorld world, BlockPos p) { return world.canSetBlock(p); }
    static double distance(BoryaEntity who, BlockPos p) { return who.squaredDistanceTo(Vec3d.ofCenter(p)); }
    static BlockPos immutable(BlockPos p) { return p.toImmutable(); }

    static final class Cargo extends LinkedHashMap<Item, Integer> {
        BlockPos best;
        int type = Integer.MAX_VALUE;
        double nearest = Double.POSITIVE_INFINITY;
        Inventory box;

        Iterable<BlockPos> around(HomeMemory.Home home, int radius) {
            int x = (int) Math.floor(home.x());
            int z = (int) Math.floor(home.z());
            return BlockPos.iterate(x - radius, home.lower() - 1, z - radius, x + radius, home.top() + 1, z + radius);
        }

        void open(BoryaEntity who, BlockPos p) { box = Box.at(HouseholdAccess.world(who), who.home().home(), p); }
        int sizeOfBox() { return box.size(); }
        ItemStack item(int slot) { return box.getStack(slot); }
        int limit(int slot) { return item(slot).getMaxCount(); }
        int insert(BoryaEntity who, int slot, int amount) {
            ItemStack copy = Stacks.copyWithCount(HouseholdAccess.stack(who, slot), amount);
            return amount - HopperBlockEntity.transfer(who.bag(), box, copy, Direction.UP).getCount();
        }
        void debit(BoryaEntity who, int slot, int amount) {
            ItemStack stack = HouseholdAccess.stack(who, slot);
            stack.decrement(amount);
            who.bag().setStack(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        void changed(BoryaEntity who) {
            box.markDirty();
            who.bag().markDirty();
        }
    }
}
